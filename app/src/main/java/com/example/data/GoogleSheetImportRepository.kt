package com.example.data

import android.util.Log
import com.example.model.NbaFranchises
import com.example.model.ParsedManagerDraft
import com.example.model.SheetImportPreview
import com.example.model.SheetLayoutMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private const val SHEET_TAG = "GoogleSheetImport"

data class SheetUrlParts(
    val spreadsheetId: String,
    val gid: String
)

class GoogleSheetImportRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {

    fun parseSheetUrl(rawUrl: String): SheetUrlParts? {
        val trimmed = rawUrl.trim()
        val idRegex = Regex("""/spreadsheets/d/([a-zA-Z0-9-_]+)""")
        val idMatch = idRegex.find(trimmed) ?: return null
        val spreadsheetId = idMatch.groupValues[1]

        val gidRegex = Regex("""[?#&]gid=(\d+)""")
        val gid = gidRegex.find(trimmed)?.groupValues?.get(1).orEmpty()
        return SheetUrlParts(spreadsheetId = spreadsheetId, gid = gid)
    }

    suspend fun fetchAndParseSheet(
        rawUrl: String,
        layoutMode: SheetLayoutMode = SheetLayoutMode.AUTO
    ): Result<SheetImportPreview> = withContext(Dispatchers.IO) {
        val parts = parseSheetUrl(rawUrl)
            ?: return@withContext Result.failure(
                IllegalArgumentException(
                    "Invalid Google Sheets link. Paste a full URL containing docs.google.com/spreadsheets/d/..."
                )
            )

        val csvUrl = buildString {
            append("https://docs.google.com/spreadsheets/d/")
            append(parts.spreadsheetId)
            append("/export?format=csv")
            if (parts.gid.isNotBlank()) {
                append("&gid=")
                append(parts.gid)
            }
        }

        try {
            val request = Request.Builder()
                .url(csvUrl)
                .header("Accept", "text/csv,text/plain,*/*")
                .header("User-Agent", "OgNbaWinsLeagueAndroid/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val hint = if (response.code == 401 || response.code == 403 || response.code == 404) {
                        "Make sure the Google Sheet sharing is set to 'Anyone with the link can view' (HTTP ${response.code})."
                    } else {
                        "Google Sheets returned HTTP ${response.code}."
                    }
                    return@withContext Result.failure(IllegalStateException(hint))
                }
                val contentType = response.header("Content-Type").orEmpty()
                val body = response.body?.string().orEmpty()

                if (body.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("The linked Google Sheet appears to be empty."))
                }
                if (contentType.contains("text/html", ignoreCase = true) ||
                    body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
                    body.trimStart().startsWith("<html", ignoreCase = true)
                ) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "This Google Sheet is private. In Google Sheets, open Share -> General access -> Anyone with the link (Viewer), then retry."
                        )
                    )
                }

                val grid = parseCsv(body)
                if (grid.isEmpty()) {
                    return@withContext Result.failure(IllegalStateException("No rows found in Google Sheet."))
                }

                val preview = analyzeGrid(
                    originalUrl = rawUrl.trim(),
                    parts = parts,
                    grid = grid,
                    requestedMode = layoutMode
                )

                if (preview.managers.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Could not detect managers and NBA teams in this sheet. Try switching the layout mode (Columns vs Rows vs Pick Log)."
                        )
                    )
                }

                Result.success(preview)
            }
        } catch (e: Exception) {
            Log.e(SHEET_TAG, "Failed to fetch or parse Google Sheet", e)
            Result.failure(e)
        }
    }

    internal fun parseCsv(csv: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < csv.length) {
            val ch = csv[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < csv.length && csv[i + 1] == '"') {
                            cell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        cell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(cell.toString().trim())
                    cell.clear()
                }
                ch == '\r' -> {
                    // Wait for optional \n
                    if (i + 1 < csv.length && csv[i + 1] == '\n') i++
                    currentRow.add(cell.toString().trim())
                    cell.clear()
                    if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                    currentRow.clear()
                }
                ch == '\n' -> {
                    currentRow.add(cell.toString().trim())
                    cell.clear()
                    if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString().trim())
            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
        }
        return rows
    }

    private fun analyzeGrid(
        originalUrl: String,
        parts: SheetUrlParts,
        grid: List<List<String>>,
        requestedMode: SheetLayoutMode
    ): SheetImportPreview {
        if (requestedMode != SheetLayoutMode.AUTO) {
            val managers = when (requestedMode) {
                SheetLayoutMode.COLUMNS_ARE_MANAGERS -> parseColumnsAsManagers(grid)
                SheetLayoutMode.ROWS_ARE_MANAGERS -> parseRowsAsManagers(grid)
                SheetLayoutMode.DRAFT_LOG -> parseDraftLog(grid)
                SheetLayoutMode.AUTO -> emptyList()
            }
            return buildPreview(originalUrl, parts, requestedMode, managers)
        }

        val candidates = listOf(
            SheetLayoutMode.DRAFT_LOG to parseDraftLog(grid),
            SheetLayoutMode.ROWS_ARE_MANAGERS to parseRowsAsManagers(grid),
            SheetLayoutMode.COLUMNS_ARE_MANAGERS to parseColumnsAsManagers(grid)
        )

        val best = candidates.maxByOrNull { (_, managers) ->
            val teamCount = managers.sumOf { it.teamAbbrevs.size }
            val uniqueTeams = managers.flatMap { it.teamAbbrevs }.toSet().size
            val managerCount = managers.size
            // Prefer layouts that match many distinct NBA teams across multiple managers
            (uniqueTeams * 10) + teamCount + (if (managerCount in 2..20) 15 else 0)
        } ?: (SheetLayoutMode.ROWS_ARE_MANAGERS to emptyList())

        return buildPreview(originalUrl, parts, best.first, best.second)
    }

    private fun buildPreview(
        originalUrl: String,
        parts: SheetUrlParts,
        mode: SheetLayoutMode,
        rawManagers: List<ParsedManagerDraft>
    ): SheetImportPreview {
        val claimedTeams = mutableSetOf<String>()
        val warnings = mutableListOf<String>()
        val deduped = rawManagers.mapNotNull { mgr ->
            val cleanName = mgr.displayName.trim().take(50)
            if (cleanName.isBlank()) return@mapNotNull null
            val keptTeams = mutableListOf<String>()
            mgr.teamAbbrevs.forEach { abbrev ->
                if (claimedTeams.add(abbrev)) {
                    keptTeams.add(abbrev)
                } else {
                    warnings.add("Duplicate team $abbrev skipped for $cleanName (already assigned).")
                }
            }
            ParsedManagerDraft(
                displayName = cleanName,
                teamAbbrevs = keptTeams,
                unmatchedCells = mgr.unmatchedCells
            )
        }.filter { it.teamAbbrevs.isNotEmpty() }.take(30)

        return SheetImportPreview(
            originalUrl = originalUrl,
            spreadsheetId = parts.spreadsheetId,
            gid = parts.gid,
            detectedLayout = mode,
            managers = deduped,
            warnings = warnings
        )
    }

    private fun isIgnoredHeaderWord(value: String): Boolean {
        val lower = value.trim().lowercase()
        return lower.isBlank() ||
            lower in setOf(
                "team", "teams", "nba", "nba team", "wins", "losses", "total", "total wins",
                "w", "l", "pct", "win%", "win %", "rank", "#", "pick", "round", "rd",
                "projected", "pace", "proj", "gb", "games back", "seed", "standings", "manager",
                "owner", "player", "name", "draft", "roster", "rosters", "score", "points"
            ) ||
            lower.all { it.isDigit() || it == '.' || it == '-' || it == '%' }
    }

    private fun parseRowsAsManagers(grid: List<List<String>>): List<ParsedManagerDraft> {
        val results = mutableListOf<ParsedManagerDraft>()
        for (row in grid) {
            if (row.size < 2) continue
            val firstCell = row[0].trim()
            if (isIgnoredHeaderWord(firstCell)) continue
            if (NbaFranchises.matchFranchise(firstCell) != null) continue

            val matched = mutableListOf<String>()
            val unmatched = mutableListOf<String>()

            for (col in 1 until row.size) {
                val cellVal = row[col].trim()
                if (cellVal.isBlank() || isIgnoredHeaderWord(cellVal)) continue
                // Support comma/slash/semicolon separated teams in one cell
                val tokens = if (cellVal.contains(",") || cellVal.contains("/") || cellVal.contains(";")) {
                    cellVal.split(Regex("[,/;]+")).map { it.trim() }.filter { it.isNotBlank() }
                } else {
                    listOf(cellVal)
                }
                for (token in tokens) {
                    val franchise = NbaFranchises.matchFranchise(token)
                    if (franchise != null) {
                        if (franchise.abbrev !in matched) matched.add(franchise.abbrev)
                    } else if (!token.all { it.isDigit() || it == '.' || it == '-' || it == '%' }) {
                        unmatched.add(token)
                    }
                }
            }
            if (matched.isNotEmpty()) {
                results.add(ParsedManagerDraft(firstCell, matched, unmatched.take(3)))
            }
        }
        return results
    }

    private fun parseColumnsAsManagers(grid: List<List<String>>): List<ParsedManagerDraft> {
        if (grid.size < 2) return emptyList()
        val maxCols = grid.maxOfOrNull { it.size } ?: 0
        val results = mutableListOf<ParsedManagerDraft>()

        // Find the header row (first row with >= 2 non-NBA, non-numeric names)
        val headerRowIndex = grid.indexOfFirst { row ->
            row.count { cell ->
                val t = cell.trim()
                t.isNotBlank() && !isIgnoredHeaderWord(t) && NbaFranchises.matchFranchise(t) == null
            } >= 2
        }
        if (headerRowIndex < 0) return emptyList()

        val headerRow = grid[headerRowIndex]
        for (col in 0 until maxCols) {
            val header = headerRow.getOrNull(col)?.trim().orEmpty()
            if (isIgnoredHeaderWord(header) || NbaFranchises.matchFranchise(header) != null) continue

            val matched = mutableListOf<String>()
            val unmatched = mutableListOf<String>()
            for (r in (headerRowIndex + 1) until grid.size) {
                val cellVal = grid[r].getOrNull(col)?.trim().orEmpty()
                if (cellVal.isBlank() || isIgnoredHeaderWord(cellVal)) continue
                val franchise = NbaFranchises.matchFranchise(cellVal)
                if (franchise != null) {
                    if (franchise.abbrev !in matched) matched.add(franchise.abbrev)
                } else if (!cellVal.all { it.isDigit() || it == '.' || it == '-' || it == '%' }) {
                    unmatched.add(cellVal)
                }
            }
            if (matched.isNotEmpty()) {
                results.add(ParsedManagerDraft(header, matched, unmatched.take(3)))
            }
        }
        return results
    }

    private fun parseDraftLog(grid: List<List<String>>): List<ParsedManagerDraft> {
        if (grid.size < 2) return emptyList()
        val header = grid.first().map { it.trim().lowercase() }
        val managerCol = header.indexOfFirst {
            it.contains("manager") || it.contains("owner") || it.contains("drafter") || it.contains("player") || it == "name"
        }
        val teamCol = header.indexOfFirst {
            it.contains("team") || it.contains("franchise") || it.contains("nba") || it.contains("selection")
        }
        if (managerCol < 0 || teamCol < 0 || managerCol == teamCol) return emptyList()

        val grouped = linkedMapOf<String, MutableList<String>>()
        for (r in 1 until grid.size) {
            val row = grid[r]
            val managerName = row.getOrNull(managerCol)?.trim().orEmpty()
            val teamCell = row.getOrNull(teamCol)?.trim().orEmpty()
            if (managerName.isBlank() || teamCell.isBlank()) continue
            val franchise = NbaFranchises.matchFranchise(teamCell) ?: continue
            val list = grouped.getOrPut(managerName) { mutableListOf() }
            if (franchise.abbrev !in list) list.add(franchise.abbrev)
        }
        return grouped.map { (name, teams) -> ParsedManagerDraft(name, teams) }
    }
}
