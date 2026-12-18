package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalChatifyExtras
import com.example.ui.theme.PresenceIndicator

fun parseHexColor(hex: String?, fallback: Color = Color(0xFF10B981)): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        Color(AndroidColor.parseColor(hex))
    }.getOrDefault(fallback)
}

@Composable
fun AvatarWithPresence(
    name: String,
    photoUrl: String? = null,
    accentHex: String = "#10B981",
    size: Dp = 48.dp,
    presence: PresenceIndicator? = null,
    isGroup: Boolean = false,
    showStatusRing: Boolean = false,
    isStatusUnread: Boolean = false,
    modifier: Modifier = Modifier
) {
    val extras = LocalChatifyExtras.current
    val baseColor = parseHexColor(accentHex, MaterialTheme.colorScheme.primary)
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "C" }

    val ringModifier = if (showStatusRing) {
        val ringColor = if (isStatusUnread) extras.statusRingUnread else extras.statusRingViewed
        Modifier
            .border(2.5.dp, ringColor, CircleShape)
            .padding(3.dp)
    } else Modifier

    Box(modifier = modifier.size(if (showStatusRing) size + 10.dp else size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(ringModifier)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(baseColor.copy(alpha = 0.88f), baseColor.copy(alpha = 0.48f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!photoUrl.isNullOrBlank() && !isGroup) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "$name avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isGroup) {
                Icon(
                    imageVector = Icons.Rounded.Group,
                    contentDescription = "$name group",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.48f)
                )
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }

        if (presence != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.30f).coerceIn(11.dp, 16.dp))
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(presence.color)
            )
        }
    }
}

@Composable
fun EncryptionBadgePill(
    label: String = "E2EE",
    modifier: Modifier = Modifier
) {
    val extras = LocalChatifyExtras.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(100.dp),
        color = extras.encryptedBadgeBg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "End-to-end encrypted",
                tint = extras.encryptedBadgeFg,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = extras.encryptedBadgeFg
            )
        }
    }
}

@Composable
fun PulsingLiveDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp
) {
    val transition = rememberInfiniteTransition(label = "live_dot")
    val pulse by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    Box(
        modifier = modifier
            .size(size)
            .scale(pulse)
            .clip(CircleShape)
            .background(color)
    )
}
