package com.example.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class NbaTeamStanding(
    val abbrev: String,
    val displayName: String,
    val shortName: String,
    val conference: String,
    val logoUrl: String,
    val wins: Int,
    val losses: Int,
    val winPct: Double,
    val streak: String,
    val lastTen: String,
    val pointDiff: String
) {
    val gamesPlayed: Int get() = wins + losses
    val projectedWins82: Double
        get() = if (gamesPlayed > 0) (wins.toDouble() / gamesPlayed.toDouble()) * 82.0 else 0.0
    val isHotStreak: Boolean get() = streak.startsWith("W", ignoreCase = true)
    val isColdStreak: Boolean get() = streak.startsWith("L", ignoreCase = true)
}

enum class GameStatus {
    SCHEDULED,
    LIVE,
    FINAL
}

data class NbaGameRaw(
    val gameId: String,
    val status: GameStatus,
    val statusDetail: String,
    val awayAbbrev: String,
    val awayName: String,
    val awayLogoUrl: String,
    val awayScore: Int,
    val awayRecord: String,
    val homeAbbrev: String,
    val homeName: String,
    val homeLogoUrl: String,
    val homeScore: Int,
    val homeRecord: String,
    val broadcast: String
)

data class NbaGameImpact(
    val game: NbaGameRaw,
    val awayOwner: ManagerSlot?,
    val homeOwner: ManagerSlot?,
    val isHeadToHead: Boolean,
    val involvesCurrentUser: Boolean
)

data class DraftedTeamDetail(
    val franchise: NbaFranchise,
    val standing: NbaTeamStanding?
)

data class ManagerStandingRow(
    val rank: Int,
    val manager: ManagerSlot,
    val totalWins: Int,
    val totalLosses: Int,
    val winPct: Double,
    val gamesBack: Double,
    val projectedTotalWins: Double,
    val teamDetails: List<DraftedTeamDetail>,
    val isCurrentUserSeat: Boolean
)

enum class SheetLayoutMode(val label: String) {
    AUTO("Auto Detect"),
    COLUMNS_ARE_MANAGERS("Columns = Managers"),
    ROWS_ARE_MANAGERS("Rows = Managers"),
    DRAFT_LOG("Pick Log")
}

data class ParsedManagerDraft(
    val displayName: String,
    val teamAbbrevs: List<String>,
    val unmatchedCells: List<String> = emptyList()
)

data class SheetImportPreview(
    val originalUrl: String,
    val spreadsheetId: String,
    val gid: String,
    val detectedLayout: SheetLayoutMode,
    val managers: List<ParsedManagerDraft>,
    val warnings: List<String> = emptyList()
) {
    val totalTeamsMatched: Int get() = managers.sumOf { it.teamAbbrevs.size }
}

enum class RecapMode(val label: String, val tagline: String) {
    WEEKLY_RECAP("Weekly Recap", "Full studio breakdown of the 26–27 wins race"),
    TONIGHTS_GUIDE("Tonight's Guide", "Key rooting interests & head-to-head swings"),
    POWER_RANKINGS("Power Rankings", "82-game pace tiers, hot streaks & sleepers")
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}
