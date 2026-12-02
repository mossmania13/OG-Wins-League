package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.League
import com.example.model.ManagerSlot
import com.example.model.NbaFranchise
import com.example.model.NbaFranchises
import com.example.model.NbaTeamStanding
import com.example.model.UiState
import com.example.ui.components.BroadcastCard
import com.example.ui.components.EmptyBroadcastState
import com.example.ui.components.NbaTeamBadge
import com.example.ui.theme.adaptiveManagerAccentColor
import com.example.ui.theme.broadcastColors

private enum class DraftFilter(val label: String) {
    ALL("All 30"),
    AVAILABLE("Available"),
    DRAFTED("Drafted"),
    EAST("East"),
    WEST("West")
}

@Composable
fun DraftBoardScreen(
    currentUserId: String,
    activeLeague: League?,
    managers: List<ManagerSlot>,
    nbaStandingsState: UiState<Map<String, NbaTeamStanding>>,
    onAddManager: (String) -> Unit,
    onRenameManager: (String, String) -> Unit,
    onRemoveManager: (String) -> Unit,
    onClaimSeat: (String) -> Unit,
    onAssignTeam: (teamAbbrev: String, managerId: String?) -> Unit,
    onToggleLock: () -> Unit,
    onOpenSheetImport: () -> Unit,
    onQuickResyncSheet: () -> Unit,
    onOpenCreateLeague: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val bc = MaterialTheme.broadcastColors
    val nbaMap = (nbaStandingsState as? UiState.Success)?.data.orEmpty()
    var selectedManagerId by remember(managers) {
        mutableStateOf(
            managers.firstOrNull { it.claimedByUid == currentUserId }?.id
                ?: managers.firstOrNull()?.id
        )
    }
    var draftFilter by remember { mutableStateOf(DraftFilter.ALL) }
    var showAddManagerDialog by remember { mutableStateOf(false) }
    var renamingManager by remember { mutableStateOf<ManagerSlot?>(null) }

    if (activeLeague == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyBroadcastState(
                icon = Icons.Default.TableChart,
                title = "NO ACTIVE LEAGUE",
                subtitle = "Create a 2026–27 league or link a Google Sheet to open the interactive Draft Board.",
                primaryActionLabel = "Link Google Sheet",
                onPrimaryAction = onOpenSheetImport,
                secondaryActionLabel = "Create League Manually",
                onSecondaryAction = onOpenCreateLeague
            )
        }
        return
    }

    val isCommissioner = activeLeague.commissionerUid == currentUserId
    val canEditDraft = isCommissioner || !activeLeague.draftLocked
    val ownerByTeam = remember(managers) {
        buildMap<String, ManagerSlot> {
            managers.forEach { mgr -> mgr.teamAbbrevs.forEach { abbrev -> put(abbrev, mgr) } }
        }
    }
    val totalDrafted = ownerByTeam.size
    val totalSlots = (managers.size * activeLeague.teamsPerManager.toInt()).coerceAtMost(30)
    val userHasClaimedSeat = managers.any { it.claimedByUid == currentUserId }

    // Snake Draft "On The Clock" helper
    val onTheClockManager = remember(managers, totalDrafted) {
        if (managers.isEmpty() || totalDrafted >= 30) null
        else {
            val round = totalDrafted / managers.size
            val posInRound = totalDrafted % managers.size
            val idx = if (round % 2 == 0) posInRound else (managers.size - 1 - posInRound)
            managers.getOrNull(idx)
        }
    }

    val displayedTeams = remember(draftFilter, ownerByTeam, nbaMap) {
        NbaFranchises.all.filter { team ->
            when (draftFilter) {
                DraftFilter.ALL -> true
                DraftFilter.AVAILABLE -> team.abbrev !in ownerByTeam
                DraftFilter.DRAFTED -> team.abbrev in ownerByTeam
                DraftFilter.EAST -> team.conference == "East"
                DraftFilter.WEST -> team.conference == "West"
            }
        }.sortedByDescending { nbaMap[it.abbrev]?.wins ?: 0 }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Commissioner controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DRAFT BOARD • $totalDrafted/$totalSlots PICKED",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary
                    )
                    Text(
                        text = activeLeague.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isCommissioner) {
                    Row {
                        IconButton(
                            onClick = onToggleLock,
                            modifier = Modifier.testTag("toggle_draft_lock_button")
                        ) {
                            Icon(
                                imageVector = if (activeLeague.draftLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = if (activeLeague.draftLocked) "Unlock draft" else "Lock draft",
                                tint = if (activeLeague.draftLocked) bc.liveAlert else bc.winPositive
                            )
                        }
                        IconButton(
                            onClick = { showAddManagerDialog = true },
                            modifier = Modifier.testTag("add_manager_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add manager", tint = cs.primary)
                        }
                    }
                }
            }
        }

        // Google Sheet Quick Link / Re-sync Bar
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TableChart,
                        contentDescription = null,
                        tint = if (activeLeague.linkedSheetId.isNotBlank()) bc.winPositive else cs.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeLeague.linkedSheetId.isNotBlank()) "Google Sheet Linked" else "Import from Google Sheet",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface
                        )
                        Text(
                            text = if (activeLeague.linkedSheetId.isNotBlank()) {
                                "Re-sync rosters anytime from your spreadsheet."
                            } else {
                                "Link a shared Google Sheet to auto-populate all managers & teams."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    if (isCommissioner) {
                        if (activeLeague.linkedSheetId.isNotBlank()) {
                            OutlinedButton(
                                onClick = onQuickResyncSheet,
                                border = BorderStroke(1.dp, bc.winPositive.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("quick_resync_sheet_button")
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, tint = bc.winPositive, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sync", color = bc.winPositive, fontSize = 12.sp)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onOpenSheetImport,
                                border = BorderStroke(1.dp, cs.primary),
                                modifier = Modifier.testTag("draft_link_sheet_button")
                            ) {
                                Text("Link", color = cs.primary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Snake Draft On-The-Clock Banner
        if (onTheClockManager != null && totalDrafted < totalSlots) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cs.primaryContainer.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "SNAKE DRAFT • PICK #${totalDrafted + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onPrimaryContainer
                            )
                            Text(
                                text = "On the clock: ${onTheClockManager.displayName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                        }
                        TextButton(
                            onClick = { selectedManagerId = onTheClockManager.id },
                            modifier = Modifier.testTag("select_on_clock_manager")
                        ) {
                            Text("Select", color = cs.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Manager Selector Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ASSIGNING TEAMS TO MANAGER (TAP TEAM BELOW)",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    managers.forEach { mgr ->
                        val selected = mgr.id == selectedManagerId
                        val accent = adaptiveManagerAccentColor(mgr.accentColorKey)
                        FilterChip(
                            selected = selected,
                            onClick = { selectedManagerId = mgr.id },
                            label = {
                                Text(
                                    text = "${mgr.displayName} (${mgr.teamAbbrevs.size})",
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.22f),
                                selectedLabelColor = cs.onSurface
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                selectedBorderColor = accent,
                                borderColor = cs.outline
                            ),
                            modifier = Modifier.testTag("select_manager_chip_${mgr.draftOrder}")
                        )
                    }
                }

                // Active Manager Controls (Claim Seat / Rename / Remove)
                val activeMgr = managers.firstOrNull { it.id == selectedManagerId }
                if (activeMgr != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isMySeat = activeMgr.claimedByUid == currentUserId
                        if (isMySeat) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = bc.winPositiveContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = bc.winPositive, modifier = Modifier.size(16.dp))
                                    Text("Your Manager Seat", style = MaterialTheme.typography.labelMedium, color = bc.winPositive)
                                }
                            }
                        } else if (activeMgr.claimedByUid.isBlank()) {
                            OutlinedButton(
                                onClick = { onClaimSeat(activeMgr.id) },
                                border = BorderStroke(1.dp, cs.primary),
                                modifier = Modifier.testTag("claim_manager_seat_button")
                            ) {
                                Icon(Icons.Default.PersonPin, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (userHasClaimedSeat) "Switch to Seat" else "Claim This Seat",
                                    color = cs.primary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        if (isCommissioner) {
                            IconButton(
                                onClick = { renamingManager = activeMgr },
                                modifier = Modifier.testTag("rename_manager_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Rename manager", tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                            if (managers.size > 1) {
                                IconButton(
                                    onClick = { onRemoveManager(activeMgr.id) },
                                    modifier = Modifier.testTag("remove_manager_button")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove manager", tint = bc.liveAlert, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Team Filters
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DraftFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = draftFilter == filter,
                        onClick = { draftFilter = filter },
                        label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.primaryContainer,
                            selectedLabelColor = cs.onPrimaryContainer
                        )
                    )
                }
            }
        }

        // 30 NBA Franchises List
        items(displayedTeams, key = { it.abbrev }) { team ->
            val owner = ownerByTeam[team.abbrev]
            val standing = nbaMap[team.abbrev]
            val belongsToSelected = owner != null && owner.id == selectedManagerId

            DraftTeamRow(
                franchise = team,
                standing = standing,
                owner = owner,
                belongsToSelected = belongsToSelected,
                canEdit = canEditDraft && selectedManagerId != null,
                onClick = {
                    val targetId = selectedManagerId ?: return@DraftTeamRow
                    if (belongsToSelected) {
                        onAssignTeam(team.abbrev, null)
                    } else {
                        onAssignTeam(team.abbrev, targetId)
                    }
                }
            )
        }
    }

    if (showAddManagerDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddManagerDialog = false },
            containerColor = cs.surfaceContainer,
            title = { Text("ADD MANAGER", style = MaterialTheme.typography.headlineSmall, color = cs.primary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(50) },
                    label = { Text("Manager Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_manager_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddManager(newName)
                        showAddManagerDialog = false
                    },
                    enabled = newName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier.testTag("confirm_add_manager_button")
                ) {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddManagerDialog = false }) { Text("Cancel", color = cs.onSurfaceVariant) }
            }
        )
    }

    renamingManager?.let { target ->
        var editName by remember(target.id) { mutableStateOf(target.displayName) }
        AlertDialog(
            onDismissRequest = { renamingManager = null },
            containerColor = cs.surfaceContainer,
            title = { Text("RENAME MANAGER", style = MaterialTheme.typography.headlineSmall, color = cs.primary) },
            text = {
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it.take(50) },
                    label = { Text("Manager Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameManager(target.id, editName)
                        renamingManager = null
                    },
                    enabled = editName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingManager = null }) { Text("Cancel", color = cs.onSurfaceVariant) }
            }
        )
    }
}

@Composable
private fun DraftTeamRow(
    franchise: NbaFranchise,
    standing: NbaTeamStanding?,
    owner: ManagerSlot?,
    belongsToSelected: Boolean,
    canEdit: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val accent = owner?.let { adaptiveManagerAccentColor(it.accentColorKey) } ?: cs.outline

    BroadcastCard(
        highlighted = belongsToSelected,
        highlightColor = accent,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canEdit, onClick = onClick)
            .testTag("draft_team_${franchise.abbrev}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NbaTeamBadge(
                abbrev = franchise.abbrev,
                logoUrl = standing?.logoUrl,
                size = 36.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = franchise.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val recordLine = if (standing != null) {
                    "${franchise.conference} • ${standing.wins}–${standing.losses} • Pace ${"%.1f".format(standing.projectedWins82)} W"
                } else {
                    "${franchise.conference} Conference"
                }
                Text(
                    text = recordLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            if (owner != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = if (belongsToSelected) "${owner.displayName} ✕" else owner.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (canEdit) "+ DRAFT" else "OPEN",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
