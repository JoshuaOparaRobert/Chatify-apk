package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActiveCallSession
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalChatifyExtras
import com.example.ui.theme.PresenceIndicator
import com.example.ui.theme.RedDestructive
import com.example.util.MediaHelper
import com.example.viewmodel.DynamicPillBanner
import com.example.viewmodel.PillBannerKind

private enum class PillMode {
    ACTIVE_CALL, BANNER, BACKING_UP, OFFLINE_QUEUE, IDLE
}

@Composable
fun DynamicPillBar(
    presence: PresenceIndicator,
    banner: DynamicPillBanner?,
    activeCall: ActiveCallSession?,
    callElapsedSeconds: Long,
    pendingOutboxCount: Int,
    offlineMode: Boolean,
    isBackingUp: Boolean,
    onPillTap: () -> Unit,
    onExpandCall: () -> Unit,
    onToggleMute: () -> Unit,
    onEndCall: () -> Unit,
    onSyncOutbox: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalChatifyExtras.current
    val mode = when {
        activeCall != null -> PillMode.ACTIVE_CALL
        banner != null -> PillMode.BANNER
        isBackingUp -> PillMode.BACKING_UP
        offlineMode || pendingOutboxCount > 0 -> PillMode.OFFLINE_QUEUE
        else -> PillMode.IDLE
    }

    val borderColor = when (mode) {
        PillMode.ACTIVE_CALL -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
        PillMode.OFFLINE_QUEUE -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
        PillMode.BANNER -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> extras.glassPillBorder
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .testTag("dynamic_pill_bar")
                .clip(RoundedCornerShape(32.dp))
                .clickable {
                    when (mode) {
                        PillMode.ACTIVE_CALL -> onExpandCall()
                        PillMode.OFFLINE_QUEUE -> if (!offlineMode && pendingOutboxCount > 0) onSyncOutbox() else onPillTap()
                        else -> onPillTap()
                    }
                },
            shape = RoundedCornerShape(32.dp),
            color = extras.glassPillSurface,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 10.dp,
            shadowElevation = 12.dp
        ) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.75f)))
                        .togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.95f))
                },
                label = "dynamic_pill_content"
            ) { currentMode ->
                when (currentMode) {
                    PillMode.ACTIVE_CALL -> {
                        val call = activeCall ?: return@AnimatedContent
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniCallWaveform(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = call.peerName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${if (call.callType == "VIDEO") "Video" else "Voice"} · ${MediaHelper.formatDuration(callElapsedSeconds)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onToggleMute,
                                modifier = Modifier.testTag("pill_call_mute_button")
                            ) {
                                Icon(
                                    imageVector = if (call.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                    contentDescription = if (call.muted) "Unmute call" else "Mute call",
                                    tint = if (call.muted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onEndCall,
                                modifier = Modifier.testTag("pill_call_end_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(RedDestructive),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CallEnd,
                                        contentDescription = "End call",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    PillMode.BANNER -> {
                        val b = banner ?: return@AnimatedContent
                        val icon = when (b.kind) {
                            PillBannerKind.ENCRYPTED -> Icons.Rounded.Shield
                            PillBannerKind.OFFLINE -> Icons.Rounded.CloudOff
                            PillBannerKind.BACKUP -> Icons.Rounded.CloudDone
                            PillBannerKind.CALL -> Icons.Rounded.CallEnd
                            PillBannerKind.MESSAGE -> Icons.Rounded.Notifications
                            PillBannerKind.INFO -> Icons.Rounded.Lock
                        }
                        val tint = when (b.kind) {
                            PillBannerKind.OFFLINE -> MaterialTheme.colorScheme.tertiary
                            PillBannerKind.CALL -> RedDestructive
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(tint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = b.title,
                                    tint = tint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = b.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = b.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    PillMode.BACKING_UP -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Encrypting cloud backup...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    PillMode.OFFLINE_QUEUE -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (offlineMode) Icons.Rounded.CloudOff else Icons.Rounded.Sync,
                                contentDescription = "Offline queue",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    offlineMode && pendingOutboxCount > 0 -> "Offline · $pendingOutboxCount queued"
                                    offlineMode -> "Offline Mode · Local Queue"
                                    else -> "Tap to sync $pendingOutboxCount queued"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    PillMode.IDLE -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            PulsingLiveDot(color = presence.color, size = 8.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Chatify",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(12.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Encrypted vault active",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "E2EE · ${presence.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCallWaveform(color: Color) {
    val transition = rememberInfiniteTransition(label = "call_wave")
    val bar1 by transition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b1")
    val bar2 by transition.animateFloat(0.9f, 0.35f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "b2")
    val bar3 by transition.animateFloat(0.4f, 0.95f, infiniteRepeatable(tween(370), RepeatMode.Reverse), label = "b3")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        modifier = Modifier.height(18.dp)
    ) {
        listOf(bar1, bar2, bar3).forEach { factor ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16 * factor).dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}
