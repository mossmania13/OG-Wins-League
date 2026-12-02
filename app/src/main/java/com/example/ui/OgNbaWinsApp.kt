package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.firebase.signOutGoogle
import com.example.model.AppAppearancePrefs
import com.example.model.AppThemePalette
import com.example.model.DefaultStartTab
import com.example.model.ThemeMode
import com.example.model.UiState
import com.example.ui.screens.CreateLeagueDialog
import com.example.ui.screens.DraftBoardScreen
import com.example.ui.screens.EditProfileDialog
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.GoogleSheetImportDialog
import com.example.ui.screens.JoinLeagueByCodeDialog
import com.example.ui.screens.ProfileSavedLeaguesScreen
import com.example.ui.screens.RecapScreen
import com.example.ui.screens.StandingsScreen
import com.example.viewmodel.LeagueAppViewModel
import kotlinx.coroutines.launch

enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    STANDINGS("standings", "Standings", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    GAMES("games", "Games", Icons.Filled.SportsBasketball, Icons.Outlined.SportsBasketball),
    DRAFT("draft", "Draft", Icons.Filled.ViewList, Icons.Outlined.ViewList),
    RECAP("recap", "Recap", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

private fun DefaultStartTab.toAppTab(): AppTab = when (this) {
    DefaultStartTab.STANDINGS -> AppTab.STANDINGS
    DefaultStartTab.GAMES -> AppTab.GAMES
    DefaultStartTab.RECAP -> AppTab.RECAP
}

@Composable
fun OgNbaWinsApp(
    currentUserId: String,
    viewModel: LeagueAppViewModel,
    appearancePrefs: AppAppearancePrefs,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectPalette: (AppThemePalette) -> Unit,
    onSelectDefaultTab: (DefaultStartTab) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val cs = MaterialTheme.colorScheme

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val savedLeaguesState by viewModel.savedLeaguesState.collectAsStateWithLifecycle()
    val activeLeague by viewModel.activeLeague.collectAsStateWithLifecycle()
    val rosterBoardState by viewModel.rosterBoardState.collectAsStateWithLifecycle()
    val recapsBoardState by viewModel.recapsBoardState.collectAsStateWithLifecycle()
    val nbaStandingsState by viewModel.nbaStandingsState.collectAsStateWithLifecycle()
    val lastSyncLabel by viewModel.lastSyncLabel.collectAsStateWithLifecycle()
    val selectedDayOffset by viewModel.selectedDayOffset.collectAsStateWithLifecycle()
    val rawGamesState by viewModel.rawGamesState.collectAsStateWithLifecycle()
    val leaderboardRows by viewModel.leaderboardRows.collectAsStateWithLifecycle()
    val gameImpacts by viewModel.gameImpacts.collectAsStateWithLifecycle()
    val sheetPreviewState by viewModel.sheetPreviewState.collectAsStateWithLifecycle()
    val inviteLookupState by viewModel.inviteLookupState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val selectedRecapMode by viewModel.selectedRecapMode.collectAsStateWithLifecycle()
    val aiStreamState by viewModel.aiStreamState.collectAsStateWithLifecycle()

    val preferredHomeTab = appearancePrefs.defaultStartTab.toAppTab()
    var currentTab by rememberSaveable { mutableStateOf(preferredHomeTab) }
    var hasAppliedInitialTab by rememberSaveable { mutableStateOf(appearancePrefs.isLoaded) }

    // Apply user's persisted default launch tab once DataStore finishes hydrating on cold start
    LaunchedEffect(appearancePrefs.isLoaded) {
        if (appearancePrefs.isLoaded && !hasAppliedInitialTab) {
            currentTab = appearancePrefs.defaultStartTab.toAppTab()
            hasAppliedInitialTab = true
        }
    }

    var showEditProfile by remember { mutableStateOf(false) }
    var showCreateLeague by remember { mutableStateOf(false) }
    var showSheetImport by remember { mutableStateOf(false) }
    var sheetImportResyncMode by remember { mutableStateOf(false) }
    var showJoinByCode by remember { mutableStateOf(false) }

    val profile = (userProfileState as? UiState.Success)?.data
    val savedLeagues = (savedLeaguesState as? UiState.Success)?.data.orEmpty()
    val managers = (rosterBoardState as? UiState.Success)?.data?.managers.orEmpty()
    val publishedRecaps = (recapsBoardState as? UiState.Success)?.data?.entries.orEmpty()

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = currentTab != preferredHomeTab) {
        currentTab = preferredHomeTab
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = cs.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = cs.surface,
                        contentColor = cs.onSurface,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = cs.onPrimaryContainer,
                                    selectedTextColor = cs.primary,
                                    indicatorColor = cs.primaryContainer,
                                    unselectedIconColor = cs.onSurfaceVariant,
                                    unselectedTextColor = cs.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = cs.surface,
                        contentColor = cs.onSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = cs.onPrimaryContainer,
                                    selectedTextColor = cs.primary,
                                    indicatorColor = cs.primaryContainer,
                                    unselectedIconColor = cs.onSurfaceVariant,
                                    unselectedTextColor = cs.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    ) {
                        when (currentTab) {
                            AppTab.STANDINGS -> StandingsScreen(
                                activeLeague = activeLeague,
                                savedLeagues = savedLeagues,
                                leaderboardRows = leaderboardRows,
                                nbaStandingsState = nbaStandingsState,
                                lastSyncLabel = lastSyncLabel,
                                onRefreshNba = viewModel::refreshNbaData,
                                onOpenSheetImport = {
                                    sheetImportResyncMode = false
                                    viewModel.clearSheetPreview()
                                    showSheetImport = true
                                },
                                onOpenCreateLeague = { showCreateLeague = true },
                                onOpenJoinLeague = {
                                    viewModel.clearInviteLookup()
                                    showJoinByCode = true
                                },
                                onOpenDraftTab = { currentTab = AppTab.DRAFT },
                                onSwitchLeague = viewModel::selectActiveLeague
                            )

                            AppTab.GAMES -> GamesScreen(
                                selectedDayOffset = selectedDayOffset,
                                rawGamesState = rawGamesState,
                                gameImpacts = gameImpacts,
                                onSelectDay = viewModel::selectGameDay,
                                onRefresh = viewModel::refreshNbaData
                            )

                            AppTab.DRAFT -> DraftBoardScreen(
                                currentUserId = currentUserId,
                                activeLeague = activeLeague,
                                managers = managers,
                                nbaStandingsState = nbaStandingsState,
                                onAddManager = viewModel::addManagerSlot,
                                onRenameManager = viewModel::renameManagerSlot,
                                onRemoveManager = viewModel::removeManagerSlot,
                                onClaimSeat = viewModel::claimManagerSeat,
                                onAssignTeam = viewModel::assignTeamToManager,
                                onToggleLock = viewModel::toggleDraftLock,
                                onOpenSheetImport = {
                                    sheetImportResyncMode = activeLeague != null
                                    viewModel.clearSheetPreview()
                                    showSheetImport = true
                                },
                                onQuickResyncSheet = viewModel::quickResyncLinkedSheet,
                                onOpenCreateLeague = { showCreateLeague = true }
                            )

                            AppTab.RECAP -> RecapScreen(
                                activeLeague = activeLeague,
                                selectedMode = selectedRecapMode,
                                aiStreamState = aiStreamState,
                                publishedRecaps = publishedRecaps,
                                isBusy = isBusy,
                                onSelectMode = viewModel::selectRecapMode,
                                onGenerateRecap = viewModel::generateAiRecap,
                                onPublishRecap = viewModel::publishCurrentRecap,
                                onOpenCreateLeague = { showCreateLeague = true }
                            )

                            AppTab.PROFILE -> ProfileSavedLeaguesScreen(
                                currentUserId = currentUserId,
                                profile = profile,
                                savedLeagues = savedLeagues,
                                activeLeagueId = activeLeague?.id,
                                appearancePrefs = appearancePrefs,
                                onSelectThemeMode = onSelectThemeMode,
                                onToggleDynamicColor = onToggleDynamicColor,
                                onSelectPalette = onSelectPalette,
                                onSelectDefaultTab = { tab ->
                                    onSelectDefaultTab(tab)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Default launch tab set to ${tab.label}")
                                    }
                                },
                                onEditProfile = { showEditProfile = true },
                                onSelectLeague = { id ->
                                    viewModel.selectActiveLeague(id)
                                    currentTab = AppTab.STANDINGS
                                },
                                onOpenCreateLeague = { showCreateLeague = true },
                                onOpenSheetImport = {
                                    sheetImportResyncMode = false
                                    viewModel.clearSheetPreview()
                                    showSheetImport = true
                                },
                                onOpenJoinLeague = {
                                    viewModel.clearInviteLookup()
                                    showJoinByCode = true
                                },
                                onLeaveOrDeleteLeague = viewModel::leaveOrDeleteLeague,
                                onCodeCopied = { code ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Copied invite code $code")
                                    }
                                },
                                onSignOut = {
                                    signOutGoogle(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // First-time onboarding profile prompt or user-requested profile edit
    val needsOnboarding = profile != null && !profile.onboardingComplete
    if (profile != null && (needsOnboarding || showEditProfile)) {
        EditProfileDialog(
            profile = profile,
            isOnboarding = needsOnboarding,
            isBusy = isBusy,
            onDismiss = { showEditProfile = false },
            onSave = { name, nick, favTeam, bio ->
                viewModel.updateProfile(name, nick, favTeam, bio) {
                    showEditProfile = false
                }
            }
        )
    }

    if (showCreateLeague) {
        CreateLeagueDialog(
            defaultManagerName = profile?.displayName?.ifBlank { "Commissioner" } ?: "Commissioner",
            isBusy = isBusy,
            onDismiss = { showCreateLeague = false },
            onOpenSheetImport = {
                sheetImportResyncMode = false
                viewModel.clearSheetPreview()
                showSheetImport = true
            },
            onCreate = { name, teamsPerMgr, managerList ->
                viewModel.createManualLeague(name, teamsPerMgr, managerList) {
                    showCreateLeague = false
                    currentTab = AppTab.DRAFT
                }
            }
        )
    }

    if (showSheetImport) {
        GoogleSheetImportDialog(
            isResyncMode = sheetImportResyncMode,
            initialUrl = if (sheetImportResyncMode) activeLeague?.linkedSheetUrl.orEmpty() else "",
            initialLeagueName = if (sheetImportResyncMode) activeLeague?.name.orEmpty() else "OG NBA Wins League 26–27",
            previewState = sheetPreviewState,
            isBusy = isBusy,
            onDismiss = {
                showSheetImport = false
                viewModel.clearSheetPreview()
            },
            onFetchPreview = viewModel::fetchGoogleSheetPreview,
            onConfirmImport = { name, preview ->
                if (sheetImportResyncMode) {
                    viewModel.applySheetToActiveLeague(preview) {
                        showSheetImport = false
                        currentTab = AppTab.STANDINGS
                    }
                } else {
                    viewModel.createLeagueFromSheet(name, preview) {
                        showSheetImport = false
                        currentTab = AppTab.STANDINGS
                    }
                }
            }
        )
    }

    if (showJoinByCode) {
        JoinLeagueByCodeDialog(
            lookupState = inviteLookupState,
            isBusy = isBusy,
            onDismiss = {
                showJoinByCode = false
                viewModel.clearInviteLookup()
            },
            onLookup = viewModel::lookupInviteCode,
            onConfirmJoin = { invite ->
                viewModel.joinLeagueFromInvite(invite) {
                    showJoinByCode = false
                    currentTab = AppTab.STANDINGS
                }
            }
        )
    }
}
