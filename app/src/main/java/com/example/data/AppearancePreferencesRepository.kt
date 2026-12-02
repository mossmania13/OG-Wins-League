package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppAppearancePrefs
import com.example.model.AppThemePalette
import com.example.model.DefaultStartTab
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "og_nba_wins_appearance"
)

class AppearancePreferencesRepository(
    context: Context
) {
    private val dataStore = context.applicationContext.appearanceDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val PALETTE_ID = stringPreferencesKey("palette_id")
        val DEFAULT_START_TAB = stringPreferencesKey("default_start_tab")
    }

    val prefsFlow: Flow<AppAppearancePrefs> = dataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            AppAppearancePrefs(
                themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
                useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
                palette = AppThemePalette.fromName(prefs[Keys.PALETTE_ID]),
                defaultStartTab = DefaultStartTab.fromName(prefs[Keys.DEFAULT_START_TAB]),
                isLoaded = true
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.USE_DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun selectPalette(palette: AppThemePalette) {
        dataStore.edit { prefs ->
            prefs[Keys.PALETTE_ID] = palette.name
            prefs[Keys.USE_DYNAMIC_COLOR] = false
        }
    }

    suspend fun setDefaultStartTab(tab: DefaultStartTab) {
        dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_START_TAB] = tab.name
        }
    }
}
