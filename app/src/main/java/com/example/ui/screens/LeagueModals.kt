package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LeagueInvite
import com.example.model.NbaFranchises
import com.example.model.SheetImportPreview
import com.example.model.SheetLayoutMode
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.NbaTeamBadge
import com.example.ui.theme.StatNumberStyle
import com.example.ui.theme.broadcastColors

@Composable
fun EditProfileDialog(
    profile: UserProfile,
    isOnboarding: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (displayName: String, nickname: String, favoriteTeam: String, bio: String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var nickname by remember(profile.nickname) { mutableStateOf(profile.nickname) }
    var favoriteTeam by remember(profile.favoriteTeamAbbrev) { mutableStateOf(profile.favoriteTeamAbbrev) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }

    AlertDialog(
        onDismissRequest = { if (!isOnboarding) onDismiss() },
        containerColor = cs.surfaceContainer,
        title = {
            Text(
                text = if (isOnboarding) "COMPLETE YOUR PROFILE" else "EDIT PROFILE",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.primary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isOnboarding) {
                    Text(
                        text = "Personalize your manager card for the 2026–27 NBA Wins League.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(60) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_display_name_input")
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it.take(30) },
                    label = { Text("League Handle / Nickname") },
                    placeholder = { Text("e.g. Commish, SplashBro") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_nickname_input")
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(160) },
                    label = { Text("Bio / League Tagline") },
                    placeholder = { Text("Chasing 180+ wins in 26–27") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_bio_input")
                )
                Text(
                    text = "FAVORITE NBA FRANCHISE",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NbaFranchises.all.forEach { team ->
                        val selected = favoriteTeam == team.abbrev
                        FilterChip(
                            selected = selected,
                            onClick = { favoriteTeam = if (selected) "" else team.abbrev },
                            label = { Text(team.abbrev, style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = { NbaTeamBadge(abbrev = team.abbrev, size = 20.dp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primaryContainer,
                                selectedLabelColor = cs.onPrimaryContainer
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, nickname, favoriteTeam, bio) },
                enabled = displayName.isNotBlank() && !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary
                ),
                modifier = Modifier.testTag("save_profile_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = cs.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text(if (isOnboarding) "Enter League Hub" else "Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (!isOnboarding) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = cs.onSurfaceVariant)
                }
            }
        }
    )
}

@Composable
fun CreateLeagueDialog(
    defaultManagerName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenSheetImport: () -> Unit,
    onCreate: (name: String, teamsPerManager: Int, managers: List<String>) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var leagueName by remember { mutableStateOf("OG NBA Wins League 26–27") }
    var teamsPerManager by remember { mutableIntStateOf(3) }
    var managersText by remember { mutableStateOf(defaultManagerName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainer,
        title = {
            Text(
                text = "CREATE 26–27 LEAGUE",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.primary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.primaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, tint = cs.onPrimaryContainer)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Have a Google Sheet?",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            Text(
                                text = "Import managers & drafted NBA teams in one tap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenSheetImport()
                            },
                            border = BorderStroke(1.dp, cs.primary),
                            modifier = Modifier.testTag("switch_to_sheet_import_button")
                        ) {
                            Text("Link Sheet", color = cs.primary, fontSize = 12.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = leagueName,
                    onValueChange = { leagueName = it.take(60) },
                    label = { Text("League Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_league_name_input")
                )

                Text(
                    text = "TEAMS PER MANAGER: $teamsPerManager",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4, 5, 6).forEach { count ->
                        FilterChip(
                            selected = teamsPerManager == count,
                            onClick = { teamsPerManager = count },
                            label = { Text("$count") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primaryContainer,
                                selectedLabelColor = cs.onPrimaryContainer
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = managersText,
                    onValueChange = { managersText = it },
                    label = { Text("Managers (comma or line separated)") },
                    placeholder = { Text("Justin, Alex, Jordan, Sam") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_league_managers_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = managersText
                        .split(Regex("[,\\n]+"))
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    onCreate(leagueName, teamsPerManager, parsed)
                },
                enabled = leagueName.isNotBlank() && !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary
                ),
                modifier = Modifier.testTag("confirm_create_league_button")
            ) {
                Text("Create League", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = cs.onSurfaceVariant)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoogleSheetImportDialog(
    isResyncMode: Boolean,
    initialUrl: String,
    initialLeagueName: String,
    previewState: UiState<SheetImportPreview>?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onFetchPreview: (url: String, mode: SheetLayoutMode) -> Unit,
    onConfirmImport: (leagueName: String, preview: SheetImportPreview) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val bc = MaterialTheme.broadcastColors
    var sheetUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var leagueName by remember(initialLeagueName) {
        mutableStateOf(initialLeagueName.ifBlank { "OG NBA Wins League 26–27" })
    }
    var selectedMode by remember { mutableStateOf(SheetLayoutMode.AUTO) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainer,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.TableChart, contentDescription = null, tint = cs.primary)
                Text(
                    text = if (isResyncMode) "LINK / SYNC GOOGLE SHEET" else "SETUP FROM GOOGLE SHEET",
                    style = MaterialTheme.typography.headlineSmall,
                    color = cs.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Paste a Google Sheets URL shared as 'Anyone with the link can view'. We'll auto-detect managers and match all 30 NBA franchises.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )

                if (!isResyncMode) {
                    OutlinedTextField(
                        value = leagueName,
                        onValueChange = { leagueName = it.take(60) },
                        label = { Text("League Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sheet_league_name_input")
                    )
                }

                OutlinedTextField(
                    value = sheetUrl,
                    onValueChange = { sheetUrl = it },
                    label = { Text("Google Sheets URL") },
                    placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = cs.primary) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_url_input")
                )

                Text(
                    text = "SHEET LAYOUT",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SheetLayoutMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = {
                                selectedMode = mode
                                if (sheetUrl.isNotBlank()) {
                                    onFetchPreview(sheetUrl, mode)
                                }
                            },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primaryContainer,
                                selectedLabelColor = cs.onPrimaryContainer
                            )
                        )
                    }
                }

                Button(
                    onClick = { onFetchPreview(sheetUrl, selectedMode) },
                    enabled = sheetUrl.isNotBlank() && previewState !is UiState.Loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.surface,
                        contentColor = cs.primary
                    ),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preview_sheet_button")
                ) {
                    if (previewState is UiState.Loading) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = cs.primary, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Reading Google Sheet…")
                    } else {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Fetch & Preview Rosters")
                    }
                }

                when (previewState) {
                    is UiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bc.liveAlertContainer,
                            border = BorderStroke(1.dp, bc.liveAlert.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = previewState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    is UiState.Success -> {
                        val preview = previewState.data
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bc.winPositiveContainer,
                            border = BorderStroke(1.dp, bc.winPositive.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = bc.winPositive)
                                Text(
                                    text = "Matched ${preview.managers.size} managers • ${preview.totalTeamsMatched} NBA teams (${preview.detectedLayout.label})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        preview.managers.forEach { mgr ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = cs.surface,
                                border = BorderStroke(1.dp, cs.outline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = mgr.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = cs.onSurface
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        mgr.teamAbbrevs.forEach { abbrev ->
                                            Row(
                                                modifier = Modifier
                                                    .background(cs.surfaceVariant, RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                NbaTeamBadge(abbrev = abbrev, size = 18.dp)
                                                Text(
                                                    text = abbrev,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cs.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (preview.warnings.isNotEmpty()) {
                            Text(
                                text = preview.warnings.take(3).joinToString("\n"),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.primary
                            )
                        }
                    }

                    else -> Unit
                }
            }
        },
        confirmButton = {
            val preview = (previewState as? UiState.Success)?.data
            Button(
                onClick = {
                    if (preview != null) onConfirmImport(leagueName, preview)
                },
                enabled = preview != null && !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary
                ),
                modifier = Modifier.testTag("confirm_sheet_import_button")
            ) {
                Text(
                    text = if (isResyncMode) "Sync Rosters" else "Import & Save League",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = cs.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun JoinLeagueByCodeDialog(
    lookupState: UiState<LeagueInvite>?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onLookup: (code: String) -> Unit,
    onConfirmJoin: (LeagueInvite) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val bc = MaterialTheme.broadcastColors
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainer,
        title = {
            Text(
                text = "ADD SHARED LEAGUE",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.primary
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Enter a friend's 6-character invite code to preview their league and add it to your Saved Leagues.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(10) },
                        label = { Text("Invite Code") },
                        placeholder = { Text("OG26WL") },
                        singleLine = true,
                        textStyle = StatNumberStyle.copy(fontSize = 16.sp, letterSpacing = 2.sp, color = cs.onSurface),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("invite_code_input")
                    )
                    Button(
                        onClick = { onLookup(code) },
                        enabled = code.length >= 4 && lookupState !is UiState.Loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primaryContainer,
                            contentColor = cs.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("lookup_invite_button")
                    ) {
                        Text("Find", fontWeight = FontWeight.Bold)
                    }
                }

                when (lookupState) {
                    is UiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = cs.primary, strokeWidth = 2.dp)
                            Text("Searching league invite…", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }

                    is UiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bc.liveAlertContainer,
                            border = BorderStroke(1.dp, bc.liveAlert.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = lookupState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    is UiState.Success -> {
                        val invite = lookupState.data
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, bc.winPositive.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = invite.season,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bc.winPositive
                                )
                                Text(
                                    text = invite.leagueName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "Commissioner: ${invite.commissionerName} • ${invite.managerCount} managers",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                                if (invite.hasLinkedSheet) {
                                    Text(
                                        text = "Google Sheet Connected",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.primary
                                    )
                                }
                            }
                        }
                    }

                    null -> Unit
                }
            }
        },
        confirmButton = {
            val invite = (lookupState as? UiState.Success)?.data
            Button(
                onClick = { if (invite != null) onConfirmJoin(invite) },
                enabled = invite != null && !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary
                ),
                modifier = Modifier.testTag("confirm_join_league_button")
            ) {
                Text("Add to Saved Leagues", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = cs.onSurfaceVariant)
            }
        }
    )
}
