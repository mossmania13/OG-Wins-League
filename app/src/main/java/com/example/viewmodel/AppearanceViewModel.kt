package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppearancePreferencesRepository
import com.example.model.AppAppearancePrefs
import com.example.model.AppThemePalette
import com.example.model.DefaultStartTab
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppearanceViewModel(
    private val repository: AppearancePreferencesRepository
) : ViewModel() {

    val prefs: StateFlow<AppAppearancePrefs> = repository.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppAppearancePrefs(isLoaded = false)
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            repository.setUseDynamicColor(enabled)
        }
    }

    fun selectPalette(palette: AppThemePalette) {
        viewModelScope.launch {
            repository.selectPalette(palette)
        }
    }

    fun setDefaultStartTab(tab: DefaultStartTab) {
        viewModelScope.launch {
            repository.setDefaultStartTab(tab)
        }
    }
}
