package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.AppAppearancePrefs
import com.example.model.AppThemePalette
import com.example.model.ThemeMode

@Immutable
data class BroadcastExtendedColors(
    val isDark: Boolean,
    val winPositive: Color,
    val winPositiveContainer: Color,
    val liveAlert: Color,
    val liveAlertContainer: Color,
    val goldHighlight: Color,
    val goldHighlightContainer: Color
)

private val DarkBroadcastExtended = BroadcastExtendedColors(
    isDark = true,
    winPositive = WinPaceEmerald,
    winPositiveContainer = EmeraldContainer,
    liveAlert = BroadcastCrimson,
    liveAlertContainer = LiveCrimsonContainer,
    goldHighlight = SignalGold,
    goldHighlightContainer = DeepAmberContainer
)

private val LightBroadcastExtended = BroadcastExtendedColors(
    isDark = false,
    winPositive = WinPaceEmeraldLight,
    winPositiveContainer = EmeraldContainerLight,
    liveAlert = BroadcastCrimsonLight,
    liveAlertContainer = LiveCrimsonContainerLight,
    goldHighlight = GoldHighlightLight,
    goldHighlightContainer = GoldHighlightContainerLight
)

val LocalBroadcastColors = staticCompositionLocalOf { DarkBroadcastExtended }

val MaterialTheme.broadcastColors: BroadcastExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalBroadcastColors.current

val BroadcastShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

private fun buildDarkBroadcastScheme(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    onSecondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    background: Color = ArenaObsidian,
    surface: Color = BroadcastSlate,
    surfaceVariant: Color = ScoreboardPanel,
    surfaceHigh: Color = ElevatedPanel,
    surfaceHighest: Color = HighestPanelDark,
    outline: Color = HairlineBorder
): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = WinPaceEmerald,
    onTertiary = ArenaObsidian,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = WinPaceEmerald,
    background = background,
    onBackground = ChalkWhite,
    surface = surface,
    onSurface = ChalkWhite,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = CoolSteel,
    surfaceContainerLowest = background,
    surfaceContainerLow = surface,
    surfaceContainer = surfaceVariant,
    surfaceContainerHigh = surfaceHigh,
    surfaceContainerHighest = surfaceHighest,
    outline = outline,
    outlineVariant = outline,
    error = BroadcastCrimson,
    onError = ChalkWhite,
    errorContainer = LiveCrimsonContainer,
    onErrorContainer = BroadcastCrimson
)

private fun buildLightBroadcastScheme(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    onSecondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    background: Color = DaylightCanvas,
    surface: Color = DaylightSurface,
    surfaceVariant: Color = DaylightPanel,
    surfaceHigh: Color = DaylightElevated,
    surfaceHighest: Color = DaylightHighest,
    outline: Color = DaylightBorder
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = WinPaceEmeraldLight,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = WinPaceEmeraldLight,
    background = background,
    onBackground = DaylightInk,
    surface = surface,
    onSurface = DaylightInk,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = DaylightMutedInk,
    surfaceContainerLowest = surface,
    surfaceContainerLow = background,
    surfaceContainer = surface,
    surfaceContainerHigh = surfaceVariant,
    surfaceContainerHighest = surfaceHigh,
    outline = outline,
    outlineVariant = outline,
    error = BroadcastCrimsonLight,
    onError = Color.White,
    errorContainer = LiveCrimsonContainerLight,
    onErrorContainer = BroadcastCrimsonLight
)

fun paletteColorScheme(palette: AppThemePalette, isDark: Boolean): ColorScheme =
    when (palette) {
        AppThemePalette.HARDWOOD -> if (isDark) {
            buildDarkBroadcastScheme(
                primary = HardwoodAmber,
                onPrimary = ArenaObsidian,
                primaryContainer = DeepAmberContainer,
                onPrimaryContainer = SignalGold,
                secondary = ElectricCyan,
                onSecondary = ArenaObsidian,
                secondaryContainer = CyanContainer,
                onSecondaryContainer = ChalkWhite
            )
        } else {
            buildLightBroadcastScheme(
                primary = Color(0xFFB45309),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFEF3C7),
                onPrimaryContainer = Color(0xFF78350F),
                secondary = Color(0xFF0369A1),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE0F2FE),
                onSecondaryContainer = Color(0xFF0C4A6E),
                background = Color(0xFFF8F6F1)
            )
        }

        AppThemePalette.PARQUET -> if (isDark) {
            buildDarkBroadcastScheme(
                primary = Color(0xFF22C55E),
                onPrimary = Color(0xFF052E16),
                primaryContainer = Color(0xFF103320),
                onPrimaryContainer = Color(0xFF86EFAC),
                secondary = Color(0xFFEAB308),
                onSecondary = ArenaObsidian,
                secondaryContainer = Color(0xFF3A300B),
                onSecondaryContainer = Color(0xFFFDE047),
                background = Color(0xFF080F0C),
                surface = Color(0xFF101B16),
                surfaceVariant = Color(0xFF16261F),
                surfaceHigh = Color(0xFF1E3229),
                surfaceHighest = Color(0xFF263E33),
                outline = Color(0xFF253B30)
            )
        } else {
            buildLightBroadcastScheme(
                primary = Color(0xFF15803D),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFDCFCE7),
                onPrimaryContainer = Color(0xFF14532D),
                secondary = Color(0xFFA16207),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFFEF9C3),
                onSecondaryContainer = Color(0xFF713F12),
                background = Color(0xFFF3F8F5)
            )
        }

        AppThemePalette.FORUM -> if (isDark) {
            buildDarkBroadcastScheme(
                primary = Color(0xFFC084FC),
                onPrimary = Color(0xFF2E1065),
                primaryContainer = Color(0xFF331B54),
                onPrimaryContainer = Color(0xFFE9D5FF),
                secondary = Color(0xFFFACC15),
                onSecondary = ArenaObsidian,
                secondaryContainer = Color(0xFF3D310A),
                onSecondaryContainer = Color(0xFFFEF08A),
                background = Color(0xFF0D0A14),
                surface = Color(0xFF161124),
                surfaceVariant = Color(0xFF201833),
                surfaceHigh = Color(0xFF2A2042),
                surfaceHighest = Color(0xFF342852),
                outline = Color(0xFF34294F)
            )
        } else {
            buildLightBroadcastScheme(
                primary = Color(0xFF7E22CE),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFF3E8FF),
                onPrimaryContainer = Color(0xFF581C87),
                secondary = Color(0xFFA16207),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFFEF9C3),
                onSecondaryContainer = Color(0xFF713F12),
                background = Color(0xFFF8F5FC)
            )
        }

        AppThemePalette.UNITED -> if (isDark) {
            buildDarkBroadcastScheme(
                primary = Color(0xFFF87171),
                onPrimary = Color(0xFF450A0A),
                primaryContainer = Color(0xFF47151A),
                onPrimaryContainer = Color(0xFFFECACA),
                secondary = Color(0xFFCBD5E1),
                onSecondary = ArenaObsidian,
                secondaryContainer = Color(0xFF272D38),
                onSecondaryContainer = ChalkWhite,
                background = Color(0xFF0E0A0C),
                surface = Color(0xFF181215),
                surfaceVariant = Color(0xFF231A1E),
                surfaceHigh = Color(0xFF2E2227),
                surfaceHighest = Color(0xFF3A2B31),
                outline = Color(0xFF3B2A30)
            )
        } else {
            buildLightBroadcastScheme(
                primary = Color(0xFFDC2626),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFEE2E2),
                onPrimaryContainer = Color(0xFF991B1B),
                secondary = Color(0xFF334155),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE2E8F0),
                onSecondaryContainer = Color(0xFF0F172A),
                background = Color(0xFFFAF5F5)
            )
        }

        AppThemePalette.BAY -> if (isDark) {
            buildDarkBroadcastScheme(
                primary = Color(0xFF60A5FA),
                onPrimary = Color(0xFF0C1F4A),
                primaryContainer = Color(0xFF152C57),
                onPrimaryContainer = Color(0xFFDBEAFE),
                secondary = Color(0xFFFBBF24),
                onSecondary = ArenaObsidian,
                secondaryContainer = DeepAmberContainer,
                onSecondaryContainer = SignalGold,
                background = Color(0xFF090E18),
                surface = Color(0xFF111A2B),
                surfaceVariant = Color(0xFF18243B),
                surfaceHigh = Color(0xFF21304D),
                surfaceHighest = Color(0xFF2A3D61),
                outline = Color(0xFF263859)
            )
        } else {
            buildLightBroadcastScheme(
                primary = Color(0xFF1D4ED8),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFDBEAFE),
                onPrimaryContainer = Color(0xFF1E3A8A),
                secondary = Color(0xFFB45309),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFFEF3C7),
                onSecondaryContainer = Color(0xFF78350F),
                background = Color(0xFFF3F6FC)
            )
        }

        AppThemePalette.VICE -> if (isDark) {
            buildDarkBroadcastScheme(
                primary = Color(0xFFFB7185),
                onPrimary = Color(0xFF4C0519),
                primaryContainer = Color(0xFF4A1429),
                onPrimaryContainer = Color(0xFFFFE4E6),
                secondary = Color(0xFF22D3EE),
                onSecondary = Color(0xFF083344),
                secondaryContainer = Color(0xFF0C3442),
                onSecondaryContainer = Color(0xFFCFFAFE),
                background = Color(0xFF0D0912),
                surface = Color(0xFF16101F),
                surfaceVariant = Color(0xFF21172E),
                surfaceHigh = Color(0xFF2C1F3D),
                surfaceHighest = Color(0xFF37274D),
                outline = Color(0xFF38274A)
            )
        } else {
            buildLightBroadcastScheme(
                primary = Color(0xFFBE185D),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFCE7F3),
                onPrimaryContainer = Color(0xFF831843),
                secondary = Color(0xFF0891B2),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFCFFAFE),
                onSecondaryContainer = Color(0xFF164E63),
                background = Color(0xFFFCF4F8)
            )
        }

        AppThemePalette.GARDEN -> if (isDark) {
            buildDarkBroadcastScheme(
                primary = Color(0xFFFB923C),
                onPrimary = Color(0xFF431407),
                primaryContainer = Color(0xFF47230D),
                onPrimaryContainer = Color(0xFFFFEDD5),
                secondary = Color(0xFF60A5FA),
                onSecondary = Color(0xFF0C1F4A),
                secondaryContainer = Color(0xFF162C52),
                onSecondaryContainer = Color(0xFFDBEAFE),
                background = Color(0xFF0A0E16),
                surface = Color(0xFF131A26),
                surfaceVariant = Color(0xFF1B2436),
                surfaceHigh = Color(0xFF243047),
                surfaceHighest = Color(0xFF2D3C59),
                outline = Color(0xFF2A3750)
            )
        } else {
            buildLightBroadcastScheme(
                primary = Color(0xFFC2410C),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFFEDD5),
                onPrimaryContainer = Color(0xFF7C2D12),
                secondary = Color(0xFF1D4ED8),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFDBEAFE),
                onSecondaryContainer = Color(0xFF1E3A8A),
                background = Color(0xFFFAF6F2)
            )
        }

        AppThemePalette.SILVER -> if (isDark) {
            buildDarkBroadcastScheme(
                primary = Color(0xFF2DD4BF),
                onPrimary = Color(0xFF042F2E),
                primaryContainer = Color(0xFF0E3333),
                onPrimaryContainer = Color(0xFFCCFBF1),
                secondary = Color(0xFFCBD5E1),
                onSecondary = ArenaObsidian,
                secondaryContainer = Color(0xFF242D3B),
                onSecondaryContainer = ChalkWhite,
                background = Color(0xFF0A0E10),
                surface = Color(0xFF12181C),
                surfaceVariant = Color(0xFF1A2228),
                surfaceHigh = Color(0xFF232D35),
                surfaceHighest = Color(0xFF2C3842),
                outline = Color(0xFF2A363F)
            )
        } else {
            buildLightBroadcastScheme(
                primary = Color(0xFF0F766E),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFCCFBF1),
                onPrimaryContainer = Color(0xFF134E4A),
                secondary = Color(0xFF475569),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE2E8F0),
                onSecondaryContainer = Color(0xFF1E293B),
                background = Color(0xFFF3F8F8)
            )
        }
    }

@Composable
fun OgNbaWinsTheme(
    prefs: AppAppearancePrefs = AppAppearancePrefs(),
    onResolvedDarkTheme: (Boolean) -> Unit = {},
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    SideEffect {
        onResolvedDarkTheme(isDark)
    }

    val context = LocalContext.current
    val useDynamic = prefs.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colorScheme = when {
        useDynamic && isDark -> dynamicDarkColorScheme(context)
        useDynamic && !isDark -> dynamicLightColorScheme(context)
        else -> paletteColorScheme(prefs.palette, isDark)
    }

    val extendedColors = if (isDark) DarkBroadcastExtended else LightBroadcastExtended

    CompositionLocalProvider(LocalBroadcastColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = BroadcastShapes,
            content = content
        )
    }
}
