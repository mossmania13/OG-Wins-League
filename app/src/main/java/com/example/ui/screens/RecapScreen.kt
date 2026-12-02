package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.model.AiStreamState
import com.example.model.League
import com.example.model.RecapEntry
import com.example.model.RecapMode
import com.example.ui.components.BroadcastCard
import com.example.ui.components.EmptyBroadcastState
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.components.LivePulseBadge
import com.example.ui.theme.broadcastColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RecapScreen(
    activeLeague: League?,
    selectedMode: RecapMode,
    aiStreamState: AiStreamState,
    publishedRecaps: List<RecapEntry>,
    isBusy: Boolean,
    onSelectMode: (RecapMode) -> Unit,
    onGenerateRecap: () -> Unit,
    onPublishRecap: () -> Unit,
    onOpenCreateLeague: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val bc = MaterialTheme.broadcastColors
    var expandedRecapId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "STUDIO BROADCAST DESK",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.primary
                )
                Text(
                    text = "AI League Recaps & Insights",
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground
                )
            }
        }

        if (activeLeague == null) {
            item {
                EmptyBroadcastState(
                    icon = Icons.Default.AutoAwesome,
                    title = "CREATE OR JOIN A LEAGUE",
                    subtitle = "Once you have an active league, the AI Broadcast Desk writes weekly recaps, rooting guides, and power rankings grounded in your live standings.",
                    primaryActionLabel = "Create League",
                    onPrimaryAction = onOpenCreateLeague
                )
            }
            return@LazyColumn
        }

        // Mode Selection & Generate Controls
        item {
            BroadcastCard(highlighted = true, highlightColor = cs.primary) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "SELECT BROADCAST EDITION",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecapMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedMode == mode,
                                onClick = { onSelectMode(mode) },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = cs.primaryContainer,
                                    selectedLabelColor = cs.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("recap_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = selectedMode.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )

                    Button(
                        onClick = onGenerateRecap,
                        enabled = aiStreamState !is AiStreamState.Loading && aiStreamState !is AiStreamState.Streaming,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_ai_recap_button")
                    ) {
                        if (aiStreamState is AiStreamState.Loading || aiStreamState is AiStreamState.Streaming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = cs.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("On Air • Writing Broadcast…", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate ${selectedMode.label}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Live Streaming / Generated Output Card
        when (aiStreamState) {
            is AiStreamState.Error -> {
                item {
                    ErrorRetryBanner(message = aiStreamState.message, onRetry = onGenerateRecap)
                }
            }

            is AiStreamState.Streaming, is AiStreamState.Success -> {
                val text = when (aiStreamState) {
                    is AiStreamState.Streaming -> aiStreamState.text
                    is AiStreamState.Success -> aiStreamState.text
                    else -> ""
                }
                val isStreaming = aiStreamState is AiStreamState.Streaming

                item {
                    BroadcastCard(highlighted = true, highlightColor = bc.winPositive) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isStreaming) {
                                    LivePulseBadge("ON AIR • STREAMING")
                                } else {
                                    Text(
                                        text = "READY TO PUBLISH • ${selectedMode.label.uppercase()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = bc.winPositive
                                    )
                                }
                            }

                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onSurface
                            )

                            if (!isStreaming) {
                                OutlinedButton(
                                    onClick = onPublishRecap,
                                    enabled = !isBusy,
                                    border = BorderStroke(1.dp, bc.winPositive),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("publish_recap_button")
                                ) {
                                    Icon(Icons.Default.Publish, contentDescription = null, tint = bc.winPositive, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Publish to League Archive", color = bc.winPositive, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            else -> Unit
        }

        // Published Archive Section
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "PUBLISHED LEAGUE EDITIONS (${publishedRecaps.size})",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant
            )
        }

        if (publishedRecaps.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outline)
                ) {
                    Text(
                        text = "No editions published yet. Generate a broadcast above and tap Publish so everyone in ${activeLeague.name} can read it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(publishedRecaps, key = { it.id }) { entry ->
                val expanded = expandedRecapId == entry.id
                val dateLabel = remember(entry.createdAtMillis) {
                    if (entry.createdAtMillis > 0L) {
                        SimpleDateFormat("MMM d • h:mm a", Locale.US).format(Date(entry.createdAtMillis))
                    } else "Recent"
                }
                val modeLabel = RecapMode.entries.firstOrNull { it.name == entry.mode }?.label ?: "Recap"

                BroadcastCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedRecapId = if (expanded) null else entry.id }
                        .testTag("published_recap_${entry.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$modeLabel • $dateLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.primary
                                )
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "Published by ${entry.authorName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (expanded) "Collapse recap" else "Expand recap",
                                tint = cs.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = expanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = cs.outline)
                                Text(
                                    text = entry.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
