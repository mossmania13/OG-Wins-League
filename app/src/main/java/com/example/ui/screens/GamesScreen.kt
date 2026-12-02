package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameStatus
import com.example.model.ManagerSlot
import com.example.model.NbaGameImpact
import com.example.model.NbaGameRaw
import com.example.model.UiState
import com.example.ui.components.BroadcastCard
import com.example.ui.components.BroadcastLoadingBlock
import com.example.ui.components.EmptyBroadcastState
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.NbaTeamBadge
import com.example.ui.theme.StatNumberStyle
import com.example.ui.theme.adaptiveManagerAccentColor
import com.example.ui.theme.broadcastColors

private enum class GameFilter(val label: String) {
    ALL("All Games"),
    LEAGUE_IMPACT("League Impact"),
    MY_TEAMS("My Teams")
}

@Composable
fun GamesScreen(
    selectedDayOffset: Int,
    rawGamesState: UiState<List<NbaGameRaw>>,
    gameImpacts: List<NbaGameImpact>,
    onSelectDay: (Int) -> Unit,
    onRefresh: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var activeFilter by remember { mutableStateOf(GameFilter.ALL) }

    val filteredGames = remember(gameImpacts, activeFilter) {
        when (activeFilter) {
            GameFilter.ALL -> gameImpacts
            GameFilter.LEAGUE_IMPACT -> gameImpacts.filter { it.awayOwner != null || it.homeOwner != null }
            GameFilter.MY_TEAMS -> gameImpacts.filter { it.involvesCurrentUser }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "NBA WIN IMPACT FEED",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary
                    )
                    Text(
                        text = "Daily Scoreboard",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onBackground
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_games_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh games", tint = cs.primary)
                }
            }
        }

        // Day selector (-1 Yesterday, 0 Today, +1 Tomorrow)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-1 to "Yesterday", 0 to "Today", 1 to "Tomorrow").forEach { (offset, label) ->
                    val selected = selectedDayOffset == offset
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectDay(offset) },
                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.primary,
                            selectedLabelColor = cs.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("day_chip_$offset")
                    )
                }
            }
        }

        // Impact filters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameFilter.entries.forEach { filter ->
                    val selected = activeFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.primaryContainer,
                            selectedLabelColor = cs.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("game_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        when (rawGamesState) {
            is UiState.Loading -> {
                item { BroadcastLoadingBlock("Loading NBA games slate…") }
            }

            is UiState.Error -> {
                item { ErrorRetryBanner(message = rawGamesState.message, onRetry = onRefresh) }
            }

            is UiState.Success -> {
                if (filteredGames.isEmpty()) {
                    item {
                        EmptyBroadcastState(
                            icon = Icons.Default.SportsBasketball,
                            title = if (gameImpacts.isEmpty()) "NO NBA GAMES SCHEDULED" else "NO MATCHING GAMES",
                            subtitle = if (gameImpacts.isEmpty()) {
                                "There are no NBA games on this date. Check Yesterday or Tomorrow's slate."
                            } else {
                                "Switch to 'All Games' or claim your manager seat on the Draft Board to filter by your teams."
                            }
                        )
                    }
                } else {
                    items(filteredGames, key = { it.game.gameId }) { impact ->
                        GameImpactCard(impact = impact)
                    }
                }
            }
        }
    }
}

@Composable
private fun GameImpactCard(impact: NbaGameImpact) {
    val cs = MaterialTheme.colorScheme
    val bc = MaterialTheme.broadcastColors
    val g = impact.game

    BroadcastCard(
        highlighted = impact.isHeadToHead || impact.involvesCurrentUser,
        highlightColor = if (impact.isHeadToHead) cs.primary else bc.winPositive,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_card_${g.gameId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Status & H2H header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (g.status == GameStatus.LIVE) {
                        LivePulseBadge(g.statusDetail.ifBlank { "LIVE" })
                    } else {
                        Text(
                            text = g.statusDetail.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (g.status == GameStatus.FINAL) cs.onSurfaceVariant else cs.primary
                        )
                    }
                    if (g.broadcast.isNotBlank()) {
                        Text(
                            text = "• ${g.broadcast}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                if (impact.isHeadToHead) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = cs.primaryContainer,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(13.dp))
                            Text("HEAD-TO-HEAD", style = MaterialTheme.typography.labelSmall, color = cs.onPrimaryContainer)
                        }
                    }
                } else if (impact.involvesCurrentUser) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = bc.winPositiveContainer,
                        border = BorderStroke(1.dp, bc.winPositive.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "YOUR TEAM",
                            style = MaterialTheme.typography.labelSmall,
                            color = bc.winPositive,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Away row
            GameTeamRow(
                abbrev = g.awayAbbrev,
                name = g.awayName,
                record = g.awayRecord,
                logoUrl = g.awayLogoUrl,
                score = if (g.status == GameStatus.SCHEDULED) null else g.awayScore,
                isWinning = g.status != GameStatus.SCHEDULED && g.awayScore > g.homeScore,
                owner = impact.awayOwner
            )

            HorizontalDivider(color = cs.outline.copy(alpha = 0.6f))

            // Home row
            GameTeamRow(
                abbrev = g.homeAbbrev,
                name = g.homeName,
                record = g.homeRecord,
                logoUrl = g.homeLogoUrl,
                score = if (g.status == GameStatus.SCHEDULED) null else g.homeScore,
                isWinning = g.status != GameStatus.SCHEDULED && g.homeScore > g.awayScore,
                owner = impact.homeOwner
            )
        }
    }
}

@Composable
private fun GameTeamRow(
    abbrev: String,
    name: String,
    record: String,
    logoUrl: String,
    score: Int?,
    isWinning: Boolean,
    owner: ManagerSlot?
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NbaTeamBadge(abbrev = abbrev, logoUrl = logoUrl, size = 34.dp)
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isWinning) cs.onSurface else cs.onSurface.copy(alpha = 0.82f),
                    fontWeight = if (isWinning) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (record.isNotBlank()) {
                    Text(
                        text = record,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
            if (owner != null) {
                val accent = adaptiveManagerAccentColor(owner.accentColorKey)
                Text(
                    text = "Owned by ${owner.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            } else {
                Text(
                    text = "Undrafted",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
        if (score != null) {
            Text(
                text = "$score",
                style = StatNumberStyle.copy(fontSize = 24.sp),
                color = if (isWinning) cs.primary else cs.onSurfaceVariant
            )
        }
    }
}
