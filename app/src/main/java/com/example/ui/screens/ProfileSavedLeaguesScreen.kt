package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.model.AppAppearancePrefs
import com.example.model.AppThemePalette
import com.example.model.DefaultStartTab
import com.example.model.League
import com.example.model.NbaFranchises
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.ui.components.AppearanceSettingsCard
import com.example.ui.components.BroadcastCard
import com.example.ui.components.InviteCodeBar
import com.example.ui.components.NbaTeamBadge
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareLeagueInvite
import com.example.ui.theme.broadcastColors

@Composable
fun ProfileSavedLeaguesScreen(
    currentUserId: String,
    profile: UserProfile?,
    savedLeagues: List<League>,
    activeLeagueId: String?,
    appearancePrefs: AppAppearancePrefs,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectPalette: (AppThemePalette) -> Unit,
    onSelectDefaultTab: (DefaultStartTab) -> Unit,
    onEditProfile: () -> Unit,
    onSelectLeague: (String) -> Unit,
    onOpenCreateLeague: () -> Unit,
    onOpenSheetImport: () -> Unit,
    onOpenJoinLeague: () -> Unit,
    onLeaveOrDeleteLeague: (League) -> Unit,
    onCodeCopied: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val bc = MaterialTheme.broadcastColors
    var leaguePendingRemoval by remember { mutableStateOf<League?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ACCOUNT & HUB",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary
                    )
                    Text(
                        text = "Profile & Saved Leagues",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onBackground
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign out",
                        tint = bc.liveAlert
                    )
                }
            }
        }

        // Personal Profile Card
        item {
            val displayName = profile?.displayName?.ifBlank { "NBA Manager" } ?: "NBA Manager"
            val initials = displayName.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("")
            val favTeam = profile?.favoriteTeamAbbrev?.let { NbaFranchises.byAbbrev[it] }

            BroadcastCard(highlighted = true, highlightColor = cs.primary) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!profile?.photoUrl.isNullOrBlank()) {
                                SubcomposeAsyncImage(
                                    model = profile?.photoUrl,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    error = {
                                        Text(initials, style = MaterialTheme.typography.titleLarge, color = cs.onPrimaryContainer)
                                    }
                                )
                            } else {
                                Text(initials.ifBlank { "OG" }, style = MaterialTheme.typography.titleLarge, color = cs.onPrimaryContainer)
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!profile?.nickname.isNullOrBlank()) {
                                    Text(
                                        text = "@${profile?.nickname}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.primary
                                    )
                                }
                            }
                            if (!profile?.email.isNullOrBlank()) {
                                Text(
                                    text = profile?.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            if (!profile?.bio.isNullOrBlank()) {
                                Text(
                                    text = profile?.bio.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurface.copy(alpha = 0.85f),
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onEditProfile,
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit personal info", tint = cs.primary)
                        }
                    }

                    if (favTeam != null) {
                        HorizontalDivider(color = cs.outline)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NbaTeamBadge(abbrev = favTeam.abbrev, size = 24.dp)
                            Text(
                                text = "Favorite Franchise: ${favTeam.fullName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Appearance & Startup Customization Card
        item {
            AppearanceSettingsCard(
                prefs = appearancePrefs,
                onSelectThemeMode = onSelectThemeMode,
                onToggleDynamicColor = onToggleDynamicColor,
                onSelectPalette = onSelectPalette,
                onSelectDefaultTab = onSelectDefaultTab
            )
        }

        // Quick League Setup & Share Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ADD OR SET UP A LEAGUE",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )
                Button(
                    onClick = onOpenSheetImport,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_link_google_sheet_button")
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Link Google Sheet to Set Up League", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenJoinLeague,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_join_by_code_button")
                    ) {
                        Icon(Icons.Default.GroupAdd, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Join by Code", color = cs.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onOpenCreateLeague,
                        border = BorderStroke(1.dp, cs.outline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_create_league_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New League", color = cs.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Saved Leagues List
        item {
            Spacer(Modifier.height(2.dp))
            Text(
                text = "MY SAVED LEAGUES (${savedLeagues.size})",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant
            )
        }

        if (savedLeagues.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outline)
                ) {
                    Text(
                        text = "You haven't saved any leagues yet. Link a Google Sheet, create a new league, or enter a friend's invite code above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(savedLeagues, key = { it.id }) { league ->
                val isActive = league.id == activeLeagueId
                val isCommish = league.commissionerUid == currentUserId

                BroadcastCard(
                    highlighted = isActive,
                    highlightColor = if (isActive) bc.winPositive else cs.outline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectLeague(league.id) }
                        .testTag("saved_league_card_${league.inviteCode}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isActive) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Active league",
                                            tint = bc.winPositive,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = league.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val roleTag = if (isCommish) "Commissioner" else "Member"
                                val sheetTag = if (league.linkedSheetId.isNotBlank()) " • Sheet Linked" else ""
                                Text(
                                    text = "${league.season} • $roleTag • ${league.managerCount} managers$sheetTag",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = { leaguePendingRemoval = league },
                                modifier = Modifier.testTag("remove_saved_league_${league.inviteCode}")
                            ) {
                                Icon(
                                    imageVector = if (isCommish) Icons.Default.Delete else Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = if (isCommish) "Delete league" else "Remove from saved leagues",
                                    tint = bc.liveAlert,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        InviteCodeBar(
                            inviteCode = league.inviteCode,
                            onCopy = {
                                copyTextToClipboard(context, "League Invite Code", league.inviteCode)
                                onCodeCopied(league.inviteCode)
                            },
                            onShare = { shareLeagueInvite(context, league) }
                        )

                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = bc.winPositiveContainer
                            ) {
                                Text(
                                    text = "ACTIVE LEAGUE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bc.winPositive,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    leaguePendingRemoval?.let { target ->
        val isCommish = target.commissionerUid == currentUserId
        AlertDialog(
            onDismissRequest = { leaguePendingRemoval = null },
            containerColor = cs.surfaceContainer,
            title = {
                Text(
                    text = if (isCommish) "DELETE LEAGUE?" else "REMOVE SAVED LEAGUE?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = bc.liveAlert
                )
            },
            text = {
                Text(
                    text = if (isCommish) {
                        "Deleting '${target.name}' permanently removes its roster board, recaps, and invite code (${target.inviteCode}) for all members."
                    } else {
                        "Remove '${target.name}' from your Saved Leagues? You can rejoin later with invite code ${target.inviteCode}."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onLeaveOrDeleteLeague(target)
                        leaguePendingRemoval = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = bc.liveAlert, contentColor = cs.onError)
                ) {
                    Text(if (isCommish) "Delete" else "Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { leaguePendingRemoval = null }) {
                    Text("Cancel", color = cs.onSurfaceVariant)
                }
            }
        )
    }
}
