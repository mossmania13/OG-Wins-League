package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppearancePreferencesRepository
import com.example.data.LeagueFirestoreRepository
import com.example.firebase.configureAppCheck
import com.example.model.AppAppearancePrefs
import com.example.model.AppThemePalette
import com.example.model.DefaultStartTab
import com.example.model.ThemeMode
import com.example.ui.OgNbaWinsApp
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.OgNbaWinsTheme
import com.example.viewmodel.AppearanceViewModel
import com.example.viewmodel.LeagueAppViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val appearanceViewModel: AppearanceViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        AppearanceViewModel(AppearancePreferencesRepository(app))
                    }
                }
            )
            val appearancePrefs by appearanceViewModel.prefs.collectAsStateWithLifecycle()

            OgNbaWinsTheme(
                prefs = appearancePrefs,
                onResolvedDarkTheme = { isDark ->
                    val barStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(
                        statusBarStyle = barStyle,
                        navigationBarStyle = barStyle
                    )
                }
            ) {
                AppRoot(
                    appearancePrefs = appearancePrefs,
                    onSelectThemeMode = appearanceViewModel::setThemeMode,
                    onToggleDynamicColor = appearanceViewModel::setUseDynamicColor,
                    onSelectPalette = appearanceViewModel::selectPalette,
                    onSelectDefaultTab = appearanceViewModel::setDefaultStartTab
                )
            }
        }
    }
}

@Composable
private fun AppRoot(
    appearancePrefs: AppAppearancePrefs,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectPalette: (AppThemePalette) -> Unit,
    onSelectDefaultTab: (DefaultStartTab) -> Unit
) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        // Key composition and ViewModel by uid so signing out or switching accounts disposes listeners cleanly
        key(uid) {
            val leagueViewModel: LeagueAppViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        LeagueAppViewModel(
                            currentUserId = uid,
                            initialDisplayName = user.displayName.orEmpty(),
                            initialEmail = user.email.orEmpty(),
                            initialPhotoUrl = user.photoUrl?.toString(),
                            firestoreRepo = LeagueFirestoreRepository(db)
                        )
                    }
                }
            )
            OgNbaWinsApp(
                currentUserId = uid,
                viewModel = leagueViewModel,
                appearancePrefs = appearancePrefs,
                onSelectThemeMode = onSelectThemeMode,
                onToggleDynamicColor = onToggleDynamicColor,
                onSelectPalette = onSelectPalette,
                onSelectDefaultTab = onSelectDefaultTab,
                onSignedOut = { currentUser = null }
            )
        }
    }
}
