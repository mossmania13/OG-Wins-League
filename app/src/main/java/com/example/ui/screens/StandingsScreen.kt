package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.League
import com.example.model.ManagerStandingRow
import com.example.model.NbaTeamStanding
import com.example.model.UiState
import com.example.ui.components.AnimatedPaceBar
import com.example.ui.components.BroadcastCard
import com.example.ui.components.BroadcastLoadingBlock
import com.example.ui.components.EmptyBroadcastState
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.components.NbaTeamBadge
import com.example.ui.components.StreakBadge
import com.example.ui.components.shareLeagueInvite
import com.example.ui.theme.StatNumberStyle
import com.example.ui.theme.adaptiveManagerAccentColor
import com.example.ui.theme.broadcastColors

@Composable
fun StandingsScreen(
    activeLeague: League?,
    savedLeagues: List<League>,
    leaderboardRows: List<ManagerStandingRow>,
    nbaStandingsState: UiState<Map<String, NbaTeamStanding>>,
    lastSyncLabel: String,
    onRefreshNba: () -> Unit,
    onOpenSheetImport: () -> Unit,
    onOpenCreateLeague: () -> Unit,
    onOpenJoinLeague: () -> Unit,
    onOpenDraftTab: () -> Unit,
    onSwitchLeague: (String) -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val bc = MaterialTheme.broadcastColors
    var expandedManagerId by remember { mutableStateOf<String?>(null) }
    var showLeagueSwitcher by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeLeague == null) {
            item {
                Spacer(Modifier.height(12.dp))
                EmptyBroadcastState(
                    icon = Icons.Default.EmojiEvents,
                    title = "WELCOME TO OG NBA WINS 26–27",
                    subtitle = "Link your league's Google Sheet, start a new team draft pool, or enter a friend's invite code to save a shared league.",
                    primaryActionLabel = "Link Google Sheet to Set Up League",
                    onPrimaryAction = onOpenSheetImport,
                    secondaryActionLabel = "Add Shared League by Invite Code",
                    onSecondaryAction = onOpenJoinLeague
                )
            }
            item {
                Surface(
                    onClick = onOpenCreateLeague,
                    shape = MaterialTheme.shapes.medium,
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("empty_create_manual_league")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.GroupAdd, contentDescription = null, tint = cs.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Or Build Manually on the Draft Board", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Text("Add managers and run a live 2026–27 snake draft in-app.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
            return@LazyColumn
        }

        // Top League Broadcast Header
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    cs.primaryContainer.copy(alpha = if (bc.isDark) 0.65f else 0.55f),
                                    cs.surfaceContainer,
                                    cs.surface
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${activeLeague.season} STANDINGS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.primary
                                    )
                                    if (activeLeague.linkedSheetId.isNotBlank()) {
                                        Icon(
                                            imageVector = Icons.Default.TableChart,
                                            contentDescription = "Google Sheet linked",
                                            tint = bc.winPositive,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = activeLeague.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$lastSyncLabel • Code ${activeLeague.inviteCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (savedLeagues.size > 1) {
                                    IconButton(
                                        onClick = { showLeagueSwitcher = !showLeagueSwitcher },
                                        modifier = Modifier.testTag("switch_league_button")
                                    ) {
                                        Icon(
                                            Icons.Default.SwapHoriz,
                                            contentDescription = "Switch saved league",
                                            tint = cs.primary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { shareLeagueInvite(context, activeLeague) },
                                    modifier = Modifier.testTag("header_share_league_button")
                                ) {
                                    Icon(
                                        Icons.Default.Share,
                                        contentDescription = "Share league",
                                        tint = cs.primary
                                    )
                                }
                                IconButton(
                                    onClick = onRefreshNba,
                                    modifier = Modifier.testTag("refresh_standings_button")
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Refresh live NBA standings",
                                        tint = cs.onSurface
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showLeagueSwitcher && savedLeagues.size > 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HorizontalDivider(color = cs.outline)
                                Text(
                                    text = "SWITCH SAVED LEAGUE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                                savedLeagues.forEach { item ->
                                    val selected = item.id == activeLeague.id
                                    Surface(
                                        onClick = {
                                            onSwitchLeague(item.id)
                                            showLeagueSwitcher = false
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) cs.primaryContainer else cs.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) cs.primary else cs.outline
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (selected) cs.onPrimaryContainer else cs.onSurface
                                            )
                                            Text(
                                                text = item.inviteCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Leader Podium Strip
                        val leader = leaderboardRows.firstOrNull()
                        val runnerUp = leaderboardRows.getOrNull(1)
                        if (leader != null && leader.teamDetails.isNotEmpty()) {
                            HorizontalDivider(color = cs.outline.copy(alpha = 0.7f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("CURRENT LEADER", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                                    Text(
                                        text = leader.manager.displayName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = cs.onSurface
                                    )
                                    val leadMargin = if (runnerUp != null) {
                                        val diff = leader.totalWins - runnerUp.totalWins
                                        if (diff == 0) "Tied at top" else "+$diff wins ahead of ${runnerUp.manager.displayName}"
                                    } else {
                                        "${leader.teamDetails.size} NBA teams drafted"
                                    }
                                    Text(leadMargin, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${leader.totalWins}",
                                        style = StatNumberStyle.copy(fontSize = 36.sp),
                                        color = cs.primary
                                    )
                                    Text(
                                        text = "PACE ${"%.1f".format(leader.projectedTotalWins)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = bc.winPositive
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (nbaStandingsState is UiState.Error) {
            item {
                ErrorRetryBanner(message = nbaStandingsState.message, onRetry = onRefreshNba)
            }
        } else if (nbaStandingsState is UiState.Loading && leaderboardRows.all { it.totalWins == 0 }) {
            item {
                BroadcastLoadingBlock("Pulling live 2026–27 NBA standings…")
            }
        }

        val hasAnyTeams = leaderboardRows.any { it.teamDetails.isNotEmpty() }
        if (!hasAnyTeams) {
            item {
                EmptyBroadcastState(
                    icon = Icons.Default.TableChart,
                    title = "NO NBA TEAMS DRAFTED YET",
                    subtitle = "Assign NBA franchises on the Draft Board or link a Google Sheet to light up live 2026–27 win totals and pace projections.",
                    primaryActionLabel = "Open Draft Board",
                    onPrimaryAction = onOpenDraftTab,
                    secondaryActionLabel = "Import Rosters from Google Sheet",
                    onSecondaryAction = onOpenSheetImport
                )
            }
        } else {
            val maxProjected = leaderboardRows.maxOfOrNull { it.projectedTotalWins }?.coerceAtLeast(1.0) ?: 1.0

            items(leaderboardRows, key = { it.manager.id }) { row ->
                ManagerLeaderboardCard(
                    row = row,
                    maxProjectedWins = maxProjected,
                    expanded = expandedManagerId == row.manager.id,
                    onToggleExpand = {
                        expandedManagerId = if (expandedManagerId == row.manager.id) null else row.manager.id
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManagerLeaderboardCard(
    row: ManagerStandingRow,
    maxProjectedWins: Double,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val bc = MaterialTheme.broadcastColors
    val accent = adaptiveManagerAccentColor(row.manager.accentColorKey)
    val isFirst = row.rank == 1

    BroadcastCard(
        highlighted = isFirst || row.isCurrentUserSeat,
        highlightColor = if (isFirst) cs.primary else accent,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
            .testTag("manager_standing_card_${row.rank}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Rank medallion
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (isFirst) cs.primary else accent.copy(alpha = 0.2f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#${row.rank}",
                        style = StatNumberStyle.copy(fontSize = 15.sp),
                        color = if (isFirst) cs.onPrimary else cs.onSurface
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = row.manager.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (row.isCurrentUserSeat) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = cs.primaryContainer
                            ) {
                                Text(
                                    text = "YOU",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    val gbText = if (row.rank == 1) "LEADER" else "-${row.gamesBack.toInt()} GB"
                    Text(
                        text = "${row.totalWins}–${row.totalLosses} (${"%.1f".format(row.winPct * 100)}%) • $gbText",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${row.totalWins}",
                        style = StatNumberStyle.copy(fontSize = 26.sp),
                        color = if (isFirst) cs.primary else cs.onSurface
                    )
                    Text(
                        text = "PACE ${"%.0f".format(row.projectedTotalWins)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = bc.winPositive
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse roster" else "Expand roster",
                    tint = cs.onSurfaceVariant
                )
            }

            AnimatedPaceBar(
                progress = (row.projectedTotalWins / maxProjectedWins).toFloat(),
                accentColor = if (isFirst) cs.primary else accent
            )

            // Compact NBA Team Pills
            if (row.teamDetails.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.teamDetails.forEach { detail ->
                        val st = detail.standing
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = cs.surfaceVariant,
                            border = BorderStroke(1.dp, cs.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                NbaTeamBadge(
                                    abbrev = detail.franchise.abbrev,
                                    logoUrl = st?.logoUrl,
                                    size = 20.dp
                                )
                                Text(
                                    text = detail.franchise.abbrev,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurface
                                )
                                if (st != null) {
                                    Text(
                                        text = "${st.wins}-${st.losses}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Expandable Detailed Roster Breakdown
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = cs.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("TEAM", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1.4f))
                        Text("W–L", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(0.7f))
                        Text("L10", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(0.6f))
                        Text("STRK", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(0.6f))
                        Text("82G", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                    row.teamDetails.forEach { detail ->
                        val st = detail.standing
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1.4f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                NbaTeamBadge(detail.franchise.abbrev, st?.logoUrl, size = 22.dp)
                                Text(
                                    text = detail.franchise.nickname,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = st?.let { "${it.wins}-${it.losses}" } ?: "—",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurface,
                                modifier = Modifier.weight(0.7f)
                            )
                            Text(
                                text = st?.lastTen ?: "—",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.weight(0.6f)
                            )
                            Box(modifier = Modifier.weight(0.6f)) {
                                StreakBadge(st?.streak ?: "—")
                            }
                            Text(
                                text = st?.let { "${"%.1f".format(it.projectedWins82)}" } ?: "—",
                                style = MaterialTheme.typography.labelMedium,
                                color = bc.winPositive
                            )
                        }
                    }
                }
            }
        }
    }
}
