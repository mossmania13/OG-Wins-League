package com.example.model

import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: DARK
    }
}

enum class DefaultStartTab(val label: String) {
    STANDINGS("Standings"),
    GAMES("Games"),
    RECAP("Recap");

    companion object {
        fun fromName(name: String?): DefaultStartTab =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: STANDINGS
    }
}

enum class AppThemePalette(
    val label: String,
    val subtitle: String,
    val primarySwatch: Color,
    val secondarySwatch: Color
) {
    HARDWOOD(
        label = "Hardwood",
        subtitle = "Amber & Gold",
        primarySwatch = Color(0xFFF59E0B),
        secondarySwatch = Color(0xFF38BDF8)
    ),
    PARQUET(
        label = "Parquet",
        subtitle = "Celtic Emerald",
        primarySwatch = Color(0xFF22C55E),
        secondarySwatch = Color(0xFFEAB308)
    ),
    FORUM(
        label = "Forum",
        subtitle = "Royal Purple",
        primarySwatch = Color(0xFFA855F7),
        secondarySwatch = Color(0xFFFACC15)
    ),
    UNITED(
        label = "United",
        subtitle = "Arena Crimson",
        primarySwatch = Color(0xFFEF4444),
        secondarySwatch = Color(0xFF94A3B8)
    ),
    BAY(
        label = "Bay",
        subtitle = "Golden Blue",
        primarySwatch = Color(0xFF3B82F6),
        secondarySwatch = Color(0xFFF59E0B)
    ),
    VICE(
        label = "Vice",
        subtitle = "Miami Neon",
        primarySwatch = Color(0xFFF43F5E),
        secondarySwatch = Color(0xFF06B6D4)
    ),
    GARDEN(
        label = "Garden",
        subtitle = "Court Orange",
        primarySwatch = Color(0xFFFB923C),
        secondarySwatch = Color(0xFF3B82F6)
    ),
    SILVER(
        label = "Silver",
        subtitle = "Fiesta Teal",
        primarySwatch = Color(0xFF14B8A6),
        secondarySwatch = Color(0xFF94A3B8)
    );

    companion object {
        fun fromName(name: String?): AppThemePalette =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: HARDWOOD
    }
}

data class AppAppearancePrefs(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val useDynamicColor: Boolean = false,
    val palette: AppThemePalette = AppThemePalette.HARDWOOD,
    val defaultStartTab: DefaultStartTab = DefaultStartTab.STANDINGS,
    val isLoaded: Boolean = false
)
