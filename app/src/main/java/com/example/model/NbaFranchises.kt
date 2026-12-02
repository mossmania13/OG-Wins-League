package com.example.model

import androidx.compose.ui.graphics.Color

data class NbaFranchise(
    val abbrev: String,
    val espnCode: String,
    val city: String,
    val nickname: String,
    val conference: String,
    val primaryColor: Color,
    val aliases: List<String> = emptyList()
) {
    val fullName: String get() = "$city $nickname"
    val defaultLogoUrl: String
        get() = "https://a.espncdn.com/i/teamlogos/nba/500/${espnCode.lowercase()}.png"
}

object NbaFranchises {
    val all: List<NbaFranchise> = listOf(
        NbaFranchise("ATL", "atl", "Atlanta", "Hawks", "East", Color(0xFFE03A3E), listOf("atlanta", "hawks")),
        NbaFranchise("BOS", "bos", "Boston", "Celtics", "East", Color(0xFF007A33), listOf("boston", "celtics", "cs")),
        NbaFranchise("BKN", "bkn", "Brooklyn", "Nets", "East", Color(0xFF7B8794), listOf("brk", "brooklyn", "nets")),
        NbaFranchise("CHA", "cha", "Charlotte", "Hornets", "East", Color(0xFF00788C), listOf("cho", "charlotte", "hornets")),
        NbaFranchise("CHI", "chi", "Chicago", "Bulls", "East", Color(0xFFCE1141), listOf("chicago", "bulls")),
        NbaFranchise("CLE", "cle", "Cleveland", "Cavaliers", "East", Color(0xFF860038), listOf("cleveland", "cavaliers", "cavs")),
        NbaFranchise("DAL", "dal", "Dallas", "Mavericks", "West", Color(0xFF00538C), listOf("dallas", "mavericks", "mavs")),
        NbaFranchise("DEN", "den", "Denver", "Nuggets", "West", Color(0xFF0E2240), listOf("denver", "nuggets", "nugs")),
        NbaFranchise("DET", "det", "Detroit", "Pistons", "East", Color(0xFFC8102E), listOf("detroit", "pistons")),
        NbaFranchise("GSW", "gs", "Golden State", "Warriors", "West", Color(0xFF1D428A), listOf("gs", "golden state", "warriors", "dubs")),
        NbaFranchise("HOU", "hou", "Houston", "Rockets", "West", Color(0xFFCE1141), listOf("houston", "rockets")),
        NbaFranchise("IND", "ind", "Indiana", "Pacers", "East", Color(0xFF002D62), listOf("indiana", "pacers")),
        NbaFranchise("LAC", "lac", "LA", "Clippers", "West", Color(0xFFC8102E), listOf("los angeles clippers", "la clippers", "clippers", "clips")),
        NbaFranchise("LAL", "lal", "Los Angeles", "Lakers", "West", Color(0xFF552583), listOf("los angeles lakers", "la lakers", "lakers")),
        NbaFranchise("MEM", "mem", "Memphis", "Grizzlies", "West", Color(0xFF5D76A9), listOf("memphis", "grizzlies", "grizz")),
        NbaFranchise("MIA", "mia", "Miami", "Heat", "East", Color(0xFF98002E), listOf("miami", "heat")),
        NbaFranchise("MIL", "mil", "Milwaukee", "Bucks", "East", Color(0xFF00471B), listOf("milwaukee", "bucks")),
        NbaFranchise("MIN", "min", "Minnesota", "Timberwolves", "West", Color(0xFF0C2340), listOf("minnesota", "timberwolves", "wolves", "twolves", "t-wolves")),
        NbaFranchise("NOP", "no", "New Orleans", "Pelicans", "West", Color(0xFF0C2340), listOf("no", "nor", "new orleans", "pelicans", "pels")),
        NbaFranchise("NYK", "ny", "New York", "Knicks", "East", Color(0xFFF58426), listOf("ny", "new york", "knicks")),
        NbaFranchise("OKC", "okc", "Oklahoma City", "Thunder", "West", Color(0xFF007AC1), listOf("oklahoma city", "oklahoma", "thunder")),
        NbaFranchise("ORL", "orl", "Orlando", "Magic", "East", Color(0xFF0077C0), listOf("orlando", "magic")),
        NbaFranchise("PHI", "phi", "Philadelphia", "76ers", "East", Color(0xFF006BB6), listOf("phila", "philadelphia", "76ers", "sixers")),
        NbaFranchise("PHX", "phx", "Phoenix", "Suns", "West", Color(0xFFE56020), listOf("pho", "phoenix", "suns")),
        NbaFranchise("POR", "por", "Portland", "Trail Blazers", "West", Color(0xFFE03A3E), listOf("portland", "trail blazers", "blazers")),
        NbaFranchise("SAC", "sac", "Sacramento", "Kings", "West", Color(0xFF5A2D81), listOf("sacramento", "kings")),
        NbaFranchise("SAS", "sa", "San Antonio", "Spurs", "West", Color(0xFF8A959E), listOf("sa", "san antonio", "spurs")),
        NbaFranchise("TOR", "tor", "Toronto", "Raptors", "East", Color(0xFFCE1141), listOf("toronto", "raptors", "raps")),
        NbaFranchise("UTA", "utah", "Utah", "Jazz", "West", Color(0xFF002B5C), listOf("utah", "jazz")),
        NbaFranchise("WAS", "wsh", "Washington", "Wizards", "East", Color(0xFF002B5C), listOf("wsh", "washington", "wizards", "wiz"))
    )

    val byAbbrev: Map<String, NbaFranchise> = all.associateBy { it.abbrev }

    private val lookupMap: Map<String, NbaFranchise> = buildMap {
        all.forEach { team ->
            put(cleanKey(team.abbrev), team)
            put(cleanKey(team.espnCode), team)
            put(cleanKey(team.fullName), team)
            put(cleanKey(team.nickname), team)
            put(cleanKey(team.city), team)
            team.aliases.forEach { alias -> put(cleanKey(alias), team) }
        }
        // Disambiguate LA explicitly
        remove("la")
        remove("losangeles")
        remove("newyork")
    }

    private fun cleanKey(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^a-z0-9]"), "")

    fun normalizeAbbrev(raw: String): String {
        val cleaned = cleanKey(raw)
        if (cleaned.isEmpty()) return ""
        return lookupMap[cleaned]?.abbrev ?: raw.trim().uppercase()
    }

    fun matchFranchise(raw: String): NbaFranchise? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val exact = lookupMap[cleanKey(trimmed)]
        if (exact != null) return exact

        // Handle formats like "OKC (58-24)" or "1. Oklahoma City Thunder" or "Thunder - West"
        val strippedPrefix = trimmed
            .replace(Regex("^#?\\d+[.)\\s:-]+"), "")
            .replace(Regex("\\s*\\([^)]*\\)"), "")
            .replace(Regex("\\s*[-–|]\\s*\\d+.*$"), "")
            .trim()
        val afterStrip = lookupMap[cleanKey(strippedPrefix)]
        if (afterStrip != null) return afterStrip

        // Token containment fallback for phrases like "Boston Celtics (East)"
        val lower = strippedPrefix.lowercase()
        return all.firstOrNull { team ->
            val nick = team.nickname.lowercase()
            val full = team.fullName.lowercase()
            lower == full || lower.contains(nick) && nick.length >= 4
        }
    }
}
