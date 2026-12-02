package com.example.data

import android.util.Log
import com.example.model.GameStatus
import com.example.model.NbaFranchises
import com.example.model.NbaGameRaw
import com.example.model.NbaTeamStanding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val NBA_API_TAG = "NbaApiRepository"
private const val STANDINGS_URL =
    "https://site.api.espn.com/apis/v2/sports/basketball/nba/standings"
private const val SCOREBOARD_URL =
    "https://site.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard"

class NbaApiRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {

    suspend fun fetchStandings(): Result<Map<String, NbaTeamStanding>> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(STANDINGS_URL)
                .header("Accept", "application/json")
                .header("User-Agent", "OgNbaWinsLeagueAndroid/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("NBA standings feed returned HTTP ${response.code}")
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Empty standings response"))
                }
                val parsed = parseStandingsJson(body)
                if (parsed.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalStateException("Could not read NBA standings entries.")
                    )
                }
                Result.success(parsed)
            }
        } catch (e: Exception) {
            Log.e(NBA_API_TAG, "Failed to fetch NBA standings", e)
            Result.failure(e)
        }
    }

    suspend fun fetchScoreboard(dayOffset: Int): Result<List<NbaGameRaw>> = withContext(Dispatchers.IO) {
        try {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
            val dateParam = SimpleDateFormat("yyyyMMdd", Locale.US).format(cal.time)
            val url = "$SCOREBOARD_URL?dates=$dateParam"

            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "OgNbaWinsLeagueAndroid/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("NBA scoreboard feed returned HTTP ${response.code}")
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Empty scoreboard response"))
                }
                Result.success(parseScoreboardJson(body))
            }
        } catch (e: Exception) {
            Log.e(NBA_API_TAG, "Failed to fetch NBA scoreboard", e)
            Result.failure(e)
        }
    }

    private fun parseStandingsJson(jsonStr: String): Map<String, NbaTeamStanding> {
        val root = JSONObject(jsonStr)
        val result = mutableMapOf<String, NbaTeamStanding>()
        val children = root.optJSONArray("children") ?: return result

        for (c in 0 until children.length()) {
            val conferenceObj = children.optJSONObject(c) ?: continue
            val confName = conferenceObj.optString("name", "")
            val conferenceShort = if (confName.contains("East", ignoreCase = true)) "East" else "West"
            val standings = conferenceObj.optJSONObject("standings") ?: continue
            val entries = standings.optJSONArray("entries") ?: continue

            for (i in 0 until entries.length()) {
                val entry = entries.optJSONObject(i) ?: continue
                val team = entry.optJSONObject("team") ?: continue
                val rawAbbrev = team.optString("abbreviation", "")
                val canonicalAbbrev = NbaFranchises.normalizeAbbrev(rawAbbrev)
                if (canonicalAbbrev.isBlank()) continue

                val franchise = NbaFranchises.byAbbrev[canonicalAbbrev]
                val displayName = team.optString("displayName", franchise?.fullName ?: canonicalAbbrev)
                val shortName = team.optString("shortDisplayName", franchise?.nickname ?: canonicalAbbrev)

                val logos = team.optJSONArray("logos")
                val logoUrl = logos?.optJSONObject(0)?.optString("href", "").orEmpty()
                    .ifBlank { franchise?.defaultLogoUrl.orEmpty() }

                val statsArray = entry.optJSONArray("stats")
                var wins = 0
                var losses = 0
                var winPct = 0.0
                var streak = "-"
                var lastTen = "-"
                var pointDiff = "0.0"

                if (statsArray != null) {
                    for (s in 0 until statsArray.length()) {
                        val stat = statsArray.optJSONObject(s) ?: continue
                        val name = stat.optString("name", "")
                        val type = stat.optString("type", "")
                        val displayVal = stat.optString("displayValue", "")
                        val numVal = stat.optDouble("value", Double.NaN)

                        when {
                            name == "wins" -> wins = if (!numVal.isNaN()) numVal.toInt() else displayVal.toIntOrNull() ?: 0
                            name == "losses" -> losses = if (!numVal.isNaN()) numVal.toInt() else displayVal.toIntOrNull() ?: 0
                            name == "winPercent" -> winPct = if (!numVal.isNaN()) numVal else displayVal.toDoubleOrNull() ?: 0.0
                            name == "streak" -> streak = displayVal.ifBlank { "-" }
                            name == "Last Ten Games" || type == "lasttengames" -> lastTen = displayVal.ifBlank { "-" }
                            name == "differential" || name == "avgPointsDiff" -> pointDiff = displayVal.ifBlank { "0.0" }
                        }
                    }
                }

                if (winPct == 0.0 && (wins + losses) > 0) {
                    winPct = wins.toDouble() / (wins + losses).toDouble()
                }

                result[canonicalAbbrev] = NbaTeamStanding(
                    abbrev = canonicalAbbrev,
                    displayName = displayName,
                    shortName = shortName,
                    conference = franchise?.conference ?: conferenceShort,
                    logoUrl = logoUrl,
                    wins = wins,
                    losses = losses,
                    winPct = winPct,
                    streak = streak,
                    lastTen = lastTen,
                    pointDiff = pointDiff
                )
            }
        }
        return result
    }

    private fun parseScoreboardJson(jsonStr: String): List<NbaGameRaw> {
        val root = JSONObject(jsonStr)
        val events = root.optJSONArray("events") ?: return emptyList()
        val games = mutableListOf<NbaGameRaw>()

        for (i in 0 until events.length()) {
            val event = events.optJSONObject(i) ?: continue
            val gameId = event.optString("id", "game_$i")
            val competitions = event.optJSONArray("competitions") ?: continue
            val comp = competitions.optJSONObject(0) ?: continue
            val competitors = comp.optJSONArray("competitors") ?: continue
            if (competitors.length() < 2) continue

            var homeObj: JSONObject? = null
            var awayObj: JSONObject? = null
            for (c in 0 until competitors.length()) {
                val teamComp = competitors.optJSONObject(c) ?: continue
                when (teamComp.optString("homeAway", "")) {
                    "home" -> homeObj = teamComp
                    "away" -> awayObj = teamComp
                }
            }
            if (homeObj == null || awayObj == null) continue

            val statusObj = comp.optJSONObject("status") ?: event.optJSONObject("status")
            val statusType = statusObj?.optJSONObject("type")
            val stateStr = statusType?.optString("state", "pre").orEmpty()
            val status = when (stateStr.lowercase()) {
                "in" -> GameStatus.LIVE
                "post" -> GameStatus.FINAL
                else -> GameStatus.SCHEDULED
            }
            val statusDetail = statusType?.optString("shortDetail", "")
                .orEmpty()
                .ifBlank { statusType?.optString("description", "Scheduled").orEmpty() }

            val awayTeam = awayObj.optJSONObject("team")
            val homeTeam = homeObj.optJSONObject("team")
            val awayAbbrev = NbaFranchises.normalizeAbbrev(awayTeam?.optString("abbreviation", "").orEmpty())
            val homeAbbrev = NbaFranchises.normalizeAbbrev(homeTeam?.optString("abbreviation", "").orEmpty())
            val awayFranchise = NbaFranchises.byAbbrev[awayAbbrev]
            val homeFranchise = NbaFranchises.byAbbrev[homeAbbrev]

            val awayRecord = awayObj.optJSONArray("records")?.optJSONObject(0)?.optString("summary", "").orEmpty()
            val homeRecord = homeObj.optJSONArray("records")?.optJSONObject(0)?.optString("summary", "").orEmpty()

            val broadcasts = comp.optJSONArray("broadcasts")
            val broadcastName = broadcasts?.optJSONObject(0)
                ?.optJSONArray("names")
                ?.optString(0, "")
                .orEmpty()

            games.add(
                NbaGameRaw(
                    gameId = gameId,
                    status = status,
                    statusDetail = statusDetail,
                    awayAbbrev = awayAbbrev,
                    awayName = awayTeam?.optString("shortDisplayName", awayFranchise?.nickname ?: awayAbbrev).orEmpty(),
                    awayLogoUrl = awayTeam?.optString("logo", "").orEmpty()
                        .ifBlank { awayFranchise?.defaultLogoUrl.orEmpty() },
                    awayScore = awayObj.optString("score", "0").toIntOrNull() ?: 0,
                    awayRecord = awayRecord,
                    homeAbbrev = homeAbbrev,
                    homeName = homeTeam?.optString("shortDisplayName", homeFranchise?.nickname ?: homeAbbrev).orEmpty(),
                    homeLogoUrl = homeTeam?.optString("logo", "").orEmpty()
                        .ifBlank { homeFranchise?.defaultLogoUrl.orEmpty() },
                    homeScore = homeObj.optString("score", "0").toIntOrNull() ?: 0,
                    homeRecord = homeRecord,
                    broadcast = broadcastName
                )
            )
        }

        return games.sortedWith(
            compareBy<NbaGameRaw> {
                when (it.status) {
                    GameStatus.LIVE -> 0
                    GameStatus.SCHEDULED -> 1
                    GameStatus.FINAL -> 2
                }
            }
        )
    }
}
