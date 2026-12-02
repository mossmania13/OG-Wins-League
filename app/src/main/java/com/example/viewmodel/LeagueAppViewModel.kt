package com.example.viewmodel

import android.util.Log
import com.example.data.GoogleSheetImportRepository
import com.example.data.LeagueFirestoreRepository
import com.example.data.NbaApiRepository
import com.example.data.RecapAiRepository
import com.example.model.AiStreamState
import com.example.model.DraftedTeamDetail
import com.example.model.League
import com.example.model.LeagueInvite
import com.example.model.ManagerSlot
import com.example.model.ManagerStandingRow
import com.example.model.NbaFranchises
import com.example.model.NbaGameImpact
import com.example.model.NbaGameRaw
import com.example.model.NbaTeamStanding
import com.example.model.RecapEntry
import com.example.model.RecapMode
import com.example.model.RecapsBoardState
import com.example.model.RosterBoardState
import com.example.model.SheetImportPreview
import com.example.model.SheetLayoutMode
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val VM_TAG = "LeagueAppVM"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class LeagueAppViewModel(
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    initialPhotoUrl: String?,
    private val firestoreRepo: LeagueFirestoreRepository,
    private val nbaApiRepo: NbaApiRepository = NbaApiRepository(),
    private val sheetRepo: GoogleSheetImportRepository = GoogleSheetImportRepository(),
    private val aiRepo: RecapAiRepository = RecapAiRepository()
) : ViewModel() {

    private val accentKeys = listOf(
        "amber", "emerald", "cyan", "rose", "violet",
        "orange", "teal", "gold", "indigo", "lime"
    )

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    // --- 1. USER PROFILE & SAVED LEAGUES ---

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        firestoreRepo.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(VM_TAG, "Error observing profile", root)
                emit(UiState.Error(root.message ?: "Failed to load user profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val savedLeaguesState: StateFlow<UiState<List<League>>> =
        firestoreRepo.observeSavedLeagues(currentUserId)
            .map<List<League>, UiState<List<League>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(VM_TAG, "Error observing saved leagues", root)
                emit(UiState.Error(root.message ?: "Failed to load saved leagues"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _selectedLeagueIdOverride = MutableStateFlow<String?>(null)

    val activeLeague: StateFlow<League?> = combine(
        savedLeaguesState,
        userProfileState,
        _selectedLeagueIdOverride
    ) { leaguesState, profileState, overrideId ->
        val leagues = (leaguesState as? UiState.Success)?.data.orEmpty()
        if (leagues.isEmpty()) return@combine null
        val profileActiveId = (profileState as? UiState.Success)?.data?.activeLeagueId.orEmpty()
        val preferredId = overrideId ?: profileActiveId
        leagues.firstOrNull { it.id == preferredId } ?: leagues.first()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val rosterBoardState: StateFlow<UiState<RosterBoardState>> = activeLeague
        .flatMapLatest { league ->
            if (league == null) {
                flowOf(UiState.Success(RosterBoardState()))
            } else {
                firestoreRepo.observeRosterBoard(league.id)
                    .map<RosterBoardState, UiState<RosterBoardState>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = unwrapFirestoreError(error)
                        if (fsErr == null && error is CancellationException) throw error
                        val root = fsErr ?: error
                        Log.w(VM_TAG, "Error observing roster", root)
                        emit(UiState.Error(root.message ?: "Failed to load league roster"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val recapsBoardState: StateFlow<UiState<RecapsBoardState>> = activeLeague
        .flatMapLatest { league ->
            if (league == null) {
                flowOf(UiState.Success(RecapsBoardState()))
            } else {
                firestoreRepo.observeRecapsBoard(league.id)
                    .map<RecapsBoardState, UiState<RecapsBoardState>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = unwrapFirestoreError(error)
                        if (fsErr == null && error is CancellationException) throw error
                        val root = fsErr ?: error
                        Log.w(VM_TAG, "Error observing recaps", root)
                        emit(UiState.Error(root.message ?: "Failed to load league recaps"))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    // --- 2. LIVE NBA STANDINGS & DAILY SCOREBOARD ---

    private val _nbaStandingsState = MutableStateFlow<UiState<Map<String, NbaTeamStanding>>>(UiState.Loading)
    val nbaStandingsState: StateFlow<UiState<Map<String, NbaTeamStanding>>> = _nbaStandingsState.asStateFlow()

    private val _lastSyncLabel = MutableStateFlow("Syncing live NBA feed…")
    val lastSyncLabel: StateFlow<String> = _lastSyncLabel.asStateFlow()

    private val _selectedDayOffset = MutableStateFlow(0)
    val selectedDayOffset: StateFlow<Int> = _selectedDayOffset.asStateFlow()

    private val _rawGamesState = MutableStateFlow<UiState<List<NbaGameRaw>>>(UiState.Loading)
    val rawGamesState: StateFlow<UiState<List<NbaGameRaw>>> = _rawGamesState.asStateFlow()

    // --- 3. DERIVED STANDINGS & GAME IMPACTS ---

    val leaderboardRows: StateFlow<List<ManagerStandingRow>> = combine(
        rosterBoardState,
        nbaStandingsState
    ) { rosterState, standingsState ->
        val managers = (rosterState as? UiState.Success)?.data?.managers.orEmpty()
        val nbaMap = (standingsState as? UiState.Success)?.data.orEmpty()
        computeLeaderboard(managers, nbaMap, currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val gameImpacts: StateFlow<List<NbaGameImpact>> = combine(
        rawGamesState,
        rosterBoardState
    ) { gamesState, rosterState ->
        val games = (gamesState as? UiState.Success)?.data.orEmpty()
        val managers = (rosterState as? UiState.Success)?.data?.managers.orEmpty()
        val ownerByTeam = buildMap<String, ManagerSlot> {
            managers.forEach { mgr ->
                mgr.teamAbbrevs.forEach { team -> put(team, mgr) }
            }
        }
        games.map { game ->
            val awayOwner = ownerByTeam[game.awayAbbrev]
            val homeOwner = ownerByTeam[game.homeAbbrev]
            val isH2H = awayOwner != null && homeOwner != null && awayOwner.id != homeOwner.id
            val involvesMe = awayOwner?.claimedByUid == currentUserId || homeOwner?.claimedByUid == currentUserId
            NbaGameImpact(
                game = game,
                awayOwner = awayOwner,
                homeOwner = homeOwner,
                isHeadToHead = isH2H,
                involvesCurrentUser = involvesMe
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // --- 4. GOOGLE SHEET IMPORT & INVITE LOOKUP STATE ---

    private val _sheetPreviewState = MutableStateFlow<UiState<SheetImportPreview>?>(null)
    val sheetPreviewState: StateFlow<UiState<SheetImportPreview>?> = _sheetPreviewState.asStateFlow()

    private val _inviteLookupState = MutableStateFlow<UiState<LeagueInvite>?>(null)
    val inviteLookupState: StateFlow<UiState<LeagueInvite>?> = _inviteLookupState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // --- 5. AI RECAP STREAMING STATE ---

    private val _selectedRecapMode = MutableStateFlow(RecapMode.WEEKLY_RECAP)
    val selectedRecapMode: StateFlow<RecapMode> = _selectedRecapMode.asStateFlow()

    private val _aiStreamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiStreamState: StateFlow<AiStreamState> = _aiStreamState.asStateFlow()

    init {
        viewModelScope.launch {
            firestoreRepo.ensureUserProfile(
                displayName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl
            ).onFailure { err ->
                emitMessage(err.localizedMessage ?: "Could not initialize user profile.")
            }
        }
        refreshNbaData()
    }

    // --- PROFILE ACTIONS ---

    fun updateProfile(
        displayName: String,
        nickname: String,
        favoriteTeamAbbrev: String,
        bio: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = firestoreRepo.updateUserProfile(
                displayName = displayName,
                nickname = nickname,
                favoriteTeamAbbrev = favoriteTeamAbbrev,
                bio = bio,
                onboardingComplete = true
            )
            _isBusy.value = false
            result.onSuccess {
                emitMessage("Profile saved.")
                onComplete()
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Could not update profile.")
            }
        }
    }

    // --- NBA LIVE FEED ACTIONS ---

    fun refreshNbaData() {
        viewModelScope.launch {
            _nbaStandingsState.value = UiState.Loading
            val standingsRes = nbaApiRepo.fetchStandings()
            standingsRes.onSuccess { map ->
                _nbaStandingsState.value = UiState.Success(map)
                val timeStr = SimpleDateFormat("h:mm a", Locale.US).format(Date())
                _lastSyncLabel.value = "Live NBA • $timeStr"
            }.onFailure { err ->
                _nbaStandingsState.value = UiState.Error(
                    err.localizedMessage ?: "Unable to reach live NBA standings."
                )
                _lastSyncLabel.value = "Offline"
            }
        }
        loadScoreboard(_selectedDayOffset.value)
    }

    fun selectGameDay(dayOffset: Int) {
        _selectedDayOffset.value = dayOffset
        loadScoreboard(dayOffset)
    }

    private fun loadScoreboard(dayOffset: Int) {
        viewModelScope.launch {
            _rawGamesState.value = UiState.Loading
            nbaApiRepo.fetchScoreboard(dayOffset)
                .onSuccess { games -> _rawGamesState.value = UiState.Success(games) }
                .onFailure { err ->
                    _rawGamesState.value = UiState.Error(
                        err.localizedMessage ?: "Unable to load NBA games."
                    )
                }
        }
    }

    // --- SAVED LEAGUES, CREATE, JOIN & SHARE ---

    fun selectActiveLeague(leagueId: String) {
        _selectedLeagueIdOverride.value = leagueId
        _aiStreamState.value = AiStreamState.Idle
        viewModelScope.launch {
            firestoreRepo.setActiveLeagueId(leagueId)
        }
    }

    fun createManualLeague(
        leagueName: String,
        teamsPerManager: Int,
        managerNames: List<String>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val profile = (userProfileState.value as? UiState.Success)?.data
            val commishName = profile?.displayName?.ifBlank { "Commissioner" } ?: "Commissioner"
            val cleanedNames = managerNames.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            val slots = if (cleanedNames.isEmpty()) {
                listOf(
                    ManagerSlot(
                        id = "mgr_${UUID.randomUUID().toString().take(8)}",
                        displayName = commishName,
                        claimedByUid = currentUserId,
                        draftOrder = 1,
                        accentColorKey = accentKeys[0]
                    )
                )
            } else {
                cleanedNames.mapIndexed { idx, name ->
                    ManagerSlot(
                        id = "mgr_${idx + 1}_${UUID.randomUUID().toString().take(6)}",
                        displayName = name,
                        claimedByUid = if (idx == 0) currentUserId else "",
                        draftOrder = idx + 1,
                        accentColorKey = accentKeys[idx % accentKeys.size]
                    )
                }
            }

            val res = firestoreRepo.createLeagueAtomic(
                leagueName = leagueName,
                commissionerName = commishName,
                teamsPerManager = teamsPerManager,
                initialManagers = slots,
                currentSavedLeagueIds = profile?.savedLeagueIds.orEmpty()
            )
            _isBusy.value = false
            res.onSuccess { created ->
                _selectedLeagueIdOverride.value = created.id
                emitMessage("Created '${created.name}' • Code ${created.inviteCode}")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Could not create league.")
            }
        }
    }

    // --- GOOGLE SHEET IMPORT & RE-SYNC ---

    fun clearSheetPreview() {
        _sheetPreviewState.value = null
    }

    fun fetchGoogleSheetPreview(url: String, layoutMode: SheetLayoutMode = SheetLayoutMode.AUTO) {
        viewModelScope.launch {
            _sheetPreviewState.value = UiState.Loading
            sheetRepo.fetchAndParseSheet(url, layoutMode)
                .onSuccess { preview -> _sheetPreviewState.value = UiState.Success(preview) }
                .onFailure { err ->
                    _sheetPreviewState.value = UiState.Error(
                        err.localizedMessage ?: "Could not read Google Sheet."
                    )
                }
        }
    }

    fun createLeagueFromSheet(
        leagueName: String,
        preview: SheetImportPreview,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val profile = (userProfileState.value as? UiState.Success)?.data
            val commishName = profile?.displayName?.ifBlank { "Commissioner" } ?: "Commissioner"
            val maxTeams = preview.managers.maxOfOrNull { it.teamAbbrevs.size }?.coerceIn(1, 15) ?: 3
            val slots = preview.managers.mapIndexed { idx, parsed ->
                val matchesCommish = parsed.displayName.equals(commishName, ignoreCase = true) ||
                    (profile?.nickname?.isNotBlank() == true &&
                        parsed.displayName.equals(profile.nickname, ignoreCase = true))
                ManagerSlot(
                    id = "mgr_${idx + 1}_${UUID.randomUUID().toString().take(6)}",
                    displayName = parsed.displayName,
                    claimedByUid = if (matchesCommish) currentUserId else "",
                    draftOrder = idx + 1,
                    teamAbbrevs = parsed.teamAbbrevs,
                    accentColorKey = accentKeys[idx % accentKeys.size]
                )
            }

            val res = firestoreRepo.createLeagueAtomic(
                leagueName = leagueName.ifBlank { "OG NBA Wins 26-27" },
                commissionerName = commishName,
                teamsPerManager = maxTeams,
                initialManagers = slots,
                linkedSheetUrl = preview.originalUrl,
                linkedSheetId = preview.spreadsheetId,
                linkedSheetGid = preview.gid,
                currentSavedLeagueIds = profile?.savedLeagueIds.orEmpty()
            )
            _isBusy.value = false
            res.onSuccess { created ->
                _selectedLeagueIdOverride.value = created.id
                _sheetPreviewState.value = null
                emitMessage("Imported ${slots.size} managers (${preview.totalTeamsMatched} teams) from Google Sheet!")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Failed to create league from sheet.")
            }
        }
    }

    fun applySheetToActiveLeague(preview: SheetImportPreview, onSuccess: () -> Unit = {}) {
        val league = activeLeague.value ?: return
        val currentManagers = (rosterBoardState.value as? UiState.Success)?.data?.managers.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            // Preserve claimedByUid when manager names match existing slots
            val claimedLookup = currentManagers.associate {
                it.displayName.trim().lowercase() to it.claimedByUid
            }
            val updatedSlots = preview.managers.mapIndexed { idx, parsed ->
                val existingClaim = claimedLookup[parsed.displayName.trim().lowercase()].orEmpty()
                ManagerSlot(
                    id = "mgr_${idx + 1}_${UUID.randomUUID().toString().take(6)}",
                    displayName = parsed.displayName,
                    claimedByUid = existingClaim,
                    draftOrder = idx + 1,
                    teamAbbrevs = parsed.teamAbbrevs,
                    accentColorKey = accentKeys[idx % accentKeys.size]
                )
            }

            val res = firestoreRepo.saveRosterBoard(
                league = league,
                managers = updatedSlots,
                linkedSheetUrl = preview.originalUrl,
                linkedSheetId = preview.spreadsheetId,
                linkedSheetGid = preview.gid
            )
            _isBusy.value = false
            res.onSuccess {
                _sheetPreviewState.value = null
                emitMessage("Synced ${updatedSlots.size} managers from linked Google Sheet.")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Failed to sync sheet.")
            }
        }
    }

    fun quickResyncLinkedSheet() {
        val league = activeLeague.value ?: return
        if (league.linkedSheetUrl.isBlank()) {
            emitMessage("No Google Sheet linked to this league yet.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val fetchRes = sheetRepo.fetchAndParseSheet(league.linkedSheetUrl, SheetLayoutMode.AUTO)
            fetchRes.onSuccess { preview ->
                _isBusy.value = false
                applySheetToActiveLeague(preview)
            }.onFailure { err ->
                _isBusy.value = false
                emitMessage(err.localizedMessage ?: "Could not re-sync Google Sheet.")
            }
        }
    }

    // --- INVITE LOOKUP & JOIN / LEAVE ---

    fun clearInviteLookup() {
        _inviteLookupState.value = null
    }

    fun lookupInviteCode(code: String) {
        viewModelScope.launch {
            _inviteLookupState.value = UiState.Loading
            firestoreRepo.lookupInvite(code)
                .onSuccess { invite -> _inviteLookupState.value = UiState.Success(invite) }
                .onFailure { err ->
                    _inviteLookupState.value = UiState.Error(
                        err.localizedMessage ?: "Invite code not found."
                    )
                }
        }
    }

    fun joinLeagueFromInvite(invite: LeagueInvite, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val savedIds = (userProfileState.value as? UiState.Success)?.data?.savedLeagueIds.orEmpty()
            val res = firestoreRepo.joinSharedLeague(invite, savedIds)
            _isBusy.value = false
            res.onSuccess { joinedId ->
                _selectedLeagueIdOverride.value = joinedId
                _inviteLookupState.value = null
                emitMessage("Added '${invite.leagueName}' to your Saved Leagues!")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Could not join league.")
            }
        }
    }

    fun leaveOrDeleteLeague(league: League) {
        viewModelScope.launch {
            _isBusy.value = true
            val leagues = (savedLeaguesState.value as? UiState.Success)?.data.orEmpty()
            val fallbackId = leagues.firstOrNull { it.id != league.id }?.id.orEmpty()
            val savedIds = (userProfileState.value as? UiState.Success)?.data?.savedLeagueIds.orEmpty()

            val res = if (league.commissionerUid == currentUserId) {
                firestoreRepo.deleteLeagueAsCommissioner(league, savedIds, fallbackId)
            } else {
                firestoreRepo.leaveSavedLeague(league.id, savedIds, fallbackId)
            }
            _isBusy.value = false
            res.onSuccess {
                _selectedLeagueIdOverride.value = fallbackId.ifBlank { null }
                val verb = if (league.commissionerUid == currentUserId) "Deleted" else "Removed"
                emitMessage("$verb '${league.name}'.")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Action failed.")
            }
        }
    }

    // --- DRAFT BOARD & MANAGER ROSTER ACTIONS ---

    fun addManagerSlot(name: String) {
        val league = activeLeague.value ?: return
        val current = (rosterBoardState.value as? UiState.Success)?.data?.managers.orEmpty()
        val trimmed = name.trim().take(50)
        if (trimmed.isBlank()) return
        if (current.size >= 30) {
            emitMessage("Maximum of 30 managers reached.")
            return
        }
        val newSlot = ManagerSlot(
            id = "mgr_${UUID.randomUUID().toString().take(8)}",
            displayName = trimmed,
            claimedByUid = "",
            draftOrder = current.size + 1,
            teamAbbrevs = emptyList(),
            accentColorKey = accentKeys[current.size % accentKeys.size]
        )
        persistManagers(league, current + newSlot, "Added $trimmed to the draft board.")
    }

    fun renameManagerSlot(managerId: String, newName: String) {
        val league = activeLeague.value ?: return
        val current = (rosterBoardState.value as? UiState.Success)?.data?.managers.orEmpty()
        val trimmed = newName.trim().take(50)
        if (trimmed.isBlank()) return
        val updated = current.map { if (it.id == managerId) it.copy(displayName = trimmed) else it }
        persistManagers(league, updated, "Renamed manager to $trimmed.")
    }

    fun removeManagerSlot(managerId: String) {
        val league = activeLeague.value ?: return
        val current = (rosterBoardState.value as? UiState.Success)?.data?.managers.orEmpty()
        val updated = current.filterNot { it.id == managerId }
        persistManagers(league, updated, "Removed manager from draft board.")
    }

    fun claimManagerSeat(managerId: String) {
        val league = activeLeague.value ?: return
        val current = (rosterBoardState.value as? UiState.Success)?.data?.managers.orEmpty()
        val updated = current.map { slot ->
            when {
                slot.id == managerId -> slot.copy(claimedByUid = currentUserId)
                slot.claimedByUid == currentUserId -> slot.copy(claimedByUid = "")
                else -> slot
            }
        }
        val targetName = current.firstOrNull { it.id == managerId }?.displayName ?: "seat"
        persistManagers(league, updated, "Claimed $targetName as your manager seat!")
    }

    fun assignTeamToManager(teamAbbrev: String, targetManagerId: String?) {
        val league = activeLeague.value ?: return
        if (league.draftLocked && league.commissionerUid != currentUserId) {
            emitMessage("Draft is locked by the commissioner.")
            return
        }
        val canonical = NbaFranchises.normalizeAbbrev(teamAbbrev)
        val current = (rosterBoardState.value as? UiState.Success)?.data?.managers.orEmpty()

        // Ensure zero double-drafting across all managers
        val updated = current.map { slot ->
            val withoutTeam = slot.teamAbbrevs.filterNot { it == canonical }
            if (targetManagerId != null && slot.id == targetManagerId) {
                slot.copy(teamAbbrevs = (withoutTeam + canonical).distinct())
            } else {
                slot.copy(teamAbbrevs = withoutTeam)
            }
        }
        val targetName = current.firstOrNull { it.id == targetManagerId }?.displayName
        val msg = if (targetName != null) "Assigned $canonical to $targetName" else "Released $canonical to Draft Pool"
        persistManagers(league, updated, msg)
    }

    fun toggleDraftLock() {
        val league = activeLeague.value ?: return
        viewModelScope.launch {
            val next = !league.draftLocked
            firestoreRepo.toggleDraftLocked(league, next)
                .onSuccess { emitMessage(if (next) "Draft board locked." else "Draft board unlocked.") }
                .onFailure { err -> emitMessage(err.localizedMessage ?: "Could not update draft lock.") }
        }
    }

    private fun persistManagers(league: League, managers: List<ManagerSlot>, successMsg: String) {
        viewModelScope.launch {
            firestoreRepo.saveRosterBoard(league, managers)
                .onSuccess { emitMessage(successMsg) }
                .onFailure { err -> emitMessage(err.localizedMessage ?: "Could not save roster changes.") }
        }
    }

    // --- AI WEEKLY RECAPS & PUBLISHING ---

    fun selectRecapMode(mode: RecapMode) {
        _selectedRecapMode.value = mode
    }

    fun generateAiRecap() {
        val league = activeLeague.value
        if (league == null) {
            _aiStreamState.value = AiStreamState.Error("Create or select a league first to generate an AI recap.")
            return
        }
        val rows = leaderboardRows.value
        val games = gameImpacts.value
        val mode = _selectedRecapMode.value

        viewModelScope.launch {
            _aiStreamState.value = AiStreamState.Loading
            val buffer = StringBuilder()
            try {
                withTimeout(60_000L) {
                    aiRepo.streamLeagueRecap(league, rows, games, mode).collect { chunk ->
                        buffer.append(chunk)
                        _aiStreamState.value = AiStreamState.Streaming(buffer.toString())
                    }
                }
                val finalText = buffer.toString().trim()
                if (finalText.isNotBlank()) {
                    _aiStreamState.value = AiStreamState.Success(finalText)
                } else {
                    _aiStreamState.value = AiStreamState.Error("Broadcast desk returned an empty recap. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "AI recap timed out", e)
                _aiStreamState.value = AiStreamState.Error("Recap generation timed out after 60 seconds. Tap Generate to retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI recap generation failed", e)
                _aiStreamState.value = AiStreamState.Error(
                    e.localizedMessage ?: "Failed to generate broadcast recap."
                )
            }
        }
    }

    fun publishCurrentRecap() {
        val league = activeLeague.value ?: return
        val currentState = _aiStreamState.value
        val body = when (currentState) {
            is AiStreamState.Success -> currentState.text
            is AiStreamState.Streaming -> currentState.text
            else -> return
        }.trim()
        if (body.isBlank()) return

        val firstLine = body.lineSequence().firstOrNull { it.isNotBlank() }?.take(90)
            ?: "${_selectedRecapMode.value.label} • ${league.name}"
        val profile = (userProfileState.value as? UiState.Success)?.data
        val authorName = profile?.displayName?.ifBlank { "League Desk" } ?: "League Desk"
        val existingEntries = (recapsBoardState.value as? UiState.Success)?.data?.entries.orEmpty()

        val newEntry = RecapEntry(
            id = "recap_${UUID.randomUUID().toString().take(8)}",
            title = firstLine,
            mode = _selectedRecapMode.value.name,
            body = body,
            authorUid = currentUserId,
            authorName = authorName,
            createdAtMillis = System.currentTimeMillis()
        )

        viewModelScope.launch {
            _isBusy.value = true
            val res = firestoreRepo.publishRecap(league.id, existingEntries, newEntry)
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Published recap to ${league.name}!")
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Could not publish recap.")
            }
        }
    }

    private fun computeLeaderboard(
        managers: List<ManagerSlot>,
        nbaMap: Map<String, NbaTeamStanding>,
        uid: String
    ): List<ManagerStandingRow> {
        if (managers.isEmpty()) return emptyList()

        val rawRows = managers.map { slot ->
            val details = slot.teamAbbrevs.mapNotNull { abbrev ->
                val franchise = NbaFranchises.byAbbrev[abbrev] ?: return@mapNotNull null
                DraftedTeamDetail(franchise = franchise, standing = nbaMap[abbrev])
            }
            val totalWins = details.sumOf { it.standing?.wins ?: 0 }
            val totalLosses = details.sumOf { it.standing?.losses ?: 0 }
            val gp = totalWins + totalLosses
            val winPct = if (gp > 0) totalWins.toDouble() / gp.toDouble() else 0.0
            val projected = details.sumOf { it.standing?.projectedWins82 ?: 0.0 }

            ManagerStandingRow(
                rank = 1,
                manager = slot,
                totalWins = totalWins,
                totalLosses = totalLosses,
                winPct = winPct,
                gamesBack = 0.0,
                projectedTotalWins = projected,
                teamDetails = details,
                isCurrentUserSeat = slot.claimedByUid == uid
            )
        }.sortedWith(
            compareByDescending<ManagerStandingRow> { it.totalWins }
                .thenByDescending { it.projectedTotalWins }
                .thenByDescending { it.winPct }
                .thenBy { it.manager.draftOrder }
        )

        val leaderWins = rawRows.firstOrNull()?.totalWins ?: 0
        return rawRows.mapIndexed { index, row ->
            row.copy(
                rank = index + 1,
                gamesBack = (leaderWins - row.totalWins).toDouble().coerceAtLeast(0.0)
            )
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun emitMessage(msg: String) {
        _snackbarMessages.tryEmit(msg)
    }
}
