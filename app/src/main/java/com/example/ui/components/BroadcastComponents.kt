package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.model.League
import com.example.model.NbaFranchises
import com.example.ui.theme.StatNumberStyle
import com.example.ui.theme.broadcastColors

fun shareLeagueInvite(context: Context, league: League) {
    val shareText = buildString {
        append("Join my 2026–27 NBA Wins League: ${league.name}!\n\n")
        append("League Invite Code: ${league.inviteCode}\n")
        append("Open OG NBA Wins -> Profile -> Add Shared League and enter code ${league.inviteCode} to save it to your leagues.")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Join ${league.name} (${league.season})")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(intent, "Share ${league.name}"))
}

fun copyTextToClipboard(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
}

@Composable
fun NbaTeamBadge(
    abbrev: String,
    logoUrl: String? = null,
    size: Dp = 30.dp,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val franchise = NbaFranchises.byAbbrev[NbaFranchises.normalizeAbbrev(abbrev)]
    val resolvedLogo = logoUrl?.takeIf { it.isNotBlank() } ?: franchise?.defaultLogoUrl.orEmpty()
    val bgColor = franchise?.primaryColor ?: cs.surfaceVariant

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor.copy(alpha = 0.22f))
            .border(1.dp, bgColor.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (resolvedLogo.isNotBlank()) {
            SubcomposeAsyncImage(
                model = resolvedLogo,
                contentDescription = "${franchise?.fullName ?: abbrev} logo",
                modifier = Modifier.size(size * 0.78f),
                contentScale = ContentScale.Fit,
                loading = {
                    Text(
                        text = abbrev.take(3),
                        style = StatNumberStyle.copy(fontSize = (size.value * 0.32f).sp),
                        color = cs.onSurface
                    )
                },
                error = {
                    Text(
                        text = abbrev.take(3),
                        style = StatNumberStyle.copy(fontSize = (size.value * 0.32f).sp),
                        color = cs.onSurface
                    )
                }
            )
        } else {
            Text(
                text = abbrev.take(3),
                style = StatNumberStyle.copy(fontSize = (size.value * 0.32f).sp),
                color = cs.onSurface
            )
        }
    }
}

@Composable
fun BroadcastCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    highlightColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = cs.surfaceContainer,
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) highlightColor.copy(alpha = 0.75f) else cs.outline
        ),
        tonalElevation = 1.dp
    ) {
        content()
    }
}

@Composable
fun LivePulseBadge(text: String = "LIVE") {
    val bc = MaterialTheme.broadcastColors
    val infinite = rememberInfiniteTransition(label = "live_pulse")
    val alpha by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulse_alpha"
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bc.liveAlertContainer)
            .border(1.dp, bc.liveAlert.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .alpha(alpha)
                .clip(CircleShape)
                .background(bc.liveAlert)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = bc.liveAlert,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun AnimatedPaceBar(
    progress: Float,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 240f),
        label = "pace_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(cs.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(accentColor.copy(alpha = 0.7f), accentColor)
                    )
                )
        )
    }
}

@Composable
fun InviteCodeBar(
    inviteCode: String,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(cs.primaryContainer.copy(alpha = 0.65f))
            .border(1.dp, cs.primary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "INVITE CODE",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onPrimaryContainer
            )
            Text(
                text = inviteCode,
                style = StatNumberStyle.copy(fontSize = 18.sp, letterSpacing = 2.sp),
                color = cs.onSurface
            )
        }
        IconButton(
            onClick = onCopy,
            modifier = Modifier.testTag("copy_invite_code_button")
        ) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copy invite code",
                tint = cs.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(
            onClick = onShare,
            modifier = Modifier.testTag("share_league_button")
        ) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "Share league invite",
                tint = cs.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun EmptyBroadcastState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    BroadcastCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant
            )
            if (primaryActionLabel != null && onPrimaryAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onPrimaryAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("empty_state_primary_button")
                ) {
                    Text(primaryActionLabel, fontWeight = FontWeight.Bold)
                }
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                Button(
                    onClick = onSecondaryAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.surface,
                        contentColor = cs.onSurface
                    ),
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("empty_state_secondary_button")
                ) {
                    Text(secondaryActionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ErrorRetryBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val bc = MaterialTheme.broadcastColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = bc.liveAlertContainer,
        border = BorderStroke(1.dp, bc.liveAlert.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = "Error",
                tint = bc.liveAlert,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onRetry,
                modifier = Modifier.testTag("error_retry_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Retry",
                    tint = cs.primary
                )
            }
        }
    }
}

@Composable
fun BroadcastLoadingBlock(label: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = cs.primary,
            strokeWidth = 2.5.dp
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant
        )
    }
}

@Composable
fun StreakBadge(streak: String) {
    val bc = MaterialTheme.broadcastColors
    val isHot = streak.startsWith("W", ignoreCase = true)
    val isCold = streak.startsWith("L", ignoreCase = true)
    val color = when {
        isHot -> bc.winPositive
        isCold -> bc.liveAlert
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = streak,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.Bold
    )
}
