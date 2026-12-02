package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Dark Broadcast Scoreboard Neutrals
val ArenaObsidian = Color(0xFF0A0D12)
val BroadcastSlate = Color(0xFF131924)
val ScoreboardPanel = Color(0xFF1B2332)
val ElevatedPanel = Color(0xFF232E42)
val HighestPanelDark = Color(0xFF2B374E)
val HairlineBorder = Color(0xFF2B364B)

val ChalkWhite = Color(0xFFF8FAFC)
val SoftChalk = Color(0xFFCBD5E1)
val CoolSteel = Color(0xFF94A3B8)
val MutedSlate = Color(0xFF64748B)

// Daylight Broadcast Neutrals
val DaylightCanvas = Color(0xFFF4F6FA)
val DaylightSurface = Color(0xFFFFFFFF)
val DaylightPanel = Color(0xFFEDF1F7)
val DaylightElevated = Color(0xFFE3E9F2)
val DaylightHighest = Color(0xFFD8E0EC)
val DaylightBorder = Color(0xFFCBD5E1)
val DaylightInk = Color(0xFF0F172A)
val DaylightMutedInk = Color(0xFF475569)

// Default Accent References
val HardwoodAmber = Color(0xFFF59E0B)
val SignalGold = Color(0xFFFBBF24)
val DeepAmberContainer = Color(0xFF3A280A)

val BroadcastCrimson = Color(0xFFEF4444)
val LiveCrimsonContainer = Color(0xFF3B1318)

val WinPaceEmerald = Color(0xFF22C55E)
val EmeraldContainer = Color(0xFF0F2D1D)

val ElectricCyan = Color(0xFF38BDF8)
val CyanContainer = Color(0xFF0D283A)

// Light-mode high-contrast semantic status tokens
val WinPaceEmeraldLight = Color(0xFF15803D)
val EmeraldContainerLight = Color(0xFFDCFCE7)

val BroadcastCrimsonLight = Color(0xFFDC2626)
val LiveCrimsonContainerLight = Color(0xFFFEE2E2)

val GoldHighlightLight = Color(0xFFB45309)
val GoldHighlightContainerLight = Color(0xFFFEF3C7)

val ManagerAccentColorsDark = mapOf(
    "amber" to Color(0xFFF59E0B),
    "emerald" to Color(0xFF22C55E),
    "cyan" to Color(0xFF38BDF8),
    "rose" to Color(0xFFF43F5E),
    "violet" to Color(0xFFA78BFA),
    "orange" to Color(0xFFFB923C),
    "teal" to Color(0xFF2DD4BF),
    "gold" to Color(0xFFFACC15),
    "indigo" to Color(0xFF818CF8),
    "lime" to Color(0xFFA3E635),
)

val ManagerAccentColorsLight = mapOf(
    "amber" to Color(0xFFB45309),
    "emerald" to Color(0xFF15803D),
    "cyan" to Color(0xFF0369A1),
    "rose" to Color(0xFFBE123C),
    "violet" to Color(0xFF6D28D9),
    "orange" to Color(0xFFC2410C),
    "teal" to Color(0xFF0F766E),
    "gold" to Color(0xFFA16207),
    "indigo" to Color(0xFF4338CA),
    "lime" to Color(0xFF4D7C0F),
)

fun managerAccentColor(key: String, isDark: Boolean = true): Color =
    if (isDark) {
        ManagerAccentColorsDark[key] ?: HardwoodAmber
    } else {
        ManagerAccentColorsLight[key] ?: GoldHighlightLight
    }

@Composable
fun adaptiveManagerAccentColor(key: String): Color =
    managerAccentColor(key = key, isDark = LocalBroadcastColors.current.isDark)
