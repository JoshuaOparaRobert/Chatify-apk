package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.GenericShape
import com.example.R
import com.example.data.model.DecryptedConversation
import com.example.data.model.DecryptedMessage
import com.example.data.model.UiState
import com.example.ui.components.AvatarWithPresence
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalChatifyExtras
import com.example.util.MediaHelper
import com.example.util.PhoneUtils
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Authentic iOS WhatsApp speech bubble shape with an optional bottom corner tail.
 */
private fun iosChatBubbleShape(isFromMe: Boolean, showTail: Boolean): Shape =
    if (!showTail) {
        RoundedCornerShape(16.dp)
    } else {
        GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val r = 16f * (h.coerceAtMost(w) / 60f).coerceIn(1f, 2.2f)
            val tailW = 14f
            val path = Path()
            if (isFromMe) {
                val bw = (w - tailW).coerceAtLeast(r * 2)
                path.moveTo(r, 0f)
                path.lineTo(bw - r, 0f)
                path.quadraticTo(bw, 0f, bw, r)
                path.lineTo(bw, h - 18f)
                path.quadraticTo(bw, h - 4f, w, h)
                path.quadraticTo(bw - 6f, h + 1f, bw - 14f, h - 2f)
                path.quadraticTo(bw - 18f, h, bw - r - 6f, h)
                path.lineTo(r, h)
                path.quadraticTo(0f, h, 0f, h - r)
                path.lineTo(0f, r)
                path.quadraticTo(0f, 0f, r, 0f)
            } else {
                val startX = tailW
                path.moveTo(startX + r, 0f)
                path.lineTo(w - r, 0f)
                path.quadraticTo(w, 0f, w, r)
                path.lineTo(w, h - r)
                path.quadraticTo(w, h, w - r, h)
                path.lineTo(startX + r + 6f, h)
                path.quadraticTo(startX + 18f, h, startX + 14f, h - 2f)
                path.quadraticTo(startX + 6f, h + 1f, 0f, h)
                path.quadraticTo(startX, h - 4f, startX, h - 18f)
                path.lineTo(startX, r)
                path.quadraticTo(startX, 0f, startX + r, 0f)
            }
            path.close()
            addPath(path)
        }
    }

@Composable
fun ChatDetailScreen(
    conversation: DecryptedConversation,
    messagesState: UiState<List<DecryptedMessage>>,
    safetyFingerprint: String,
    showWallpaper: Boolean,
    hapticsEnabled: Boolean,
    offlineMode: Boolean,
    onBack: () -> Unit,
    onSendMessage: (text: String, type: String, mediaBase64: String?, replyTo: DecryptedMessage?) -> Unit,
    onToggleReaction: (DecryptedMessage, String) -> Unit,
    onMarkRead: (DecryptedMessage) -> Unit,
    onStartCall: (callType: String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val extras = LocalChatifyExtras.current
    val listState = rememberLazyListState()

    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<DecryptedMessage?>(null) }
    var showVerifyDialog by remember { mutableStateOf(false) }
    var isCompressingPhoto by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isCompressingPhoto = true
                val base64 = MediaHelper.compressUriToBase64(context, uri)
                isCompressingPhoto = false
                if (!base64.isNullOrBlank()) {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSendMessage(
                        draft.ifBlank { "Encrypted photo" },
                        "IMAGE",
                        base64,
                        replyingTo
                    )
                    draft = ""
                    replyingTo = null
                }
            }
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onStartCall("VOICE") }

    val videoPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { onStartCall("VIDEO") }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
            messages.takeLast(5).forEach { onMarkRead(it) }
        }
    }

    val subtitleText = remember(conversation) {
        when {
            conversation.groupChat -> "${conversation.memberUids.size} members · tap for info"
            !conversation.peerPhoneNumber.isNullOrBlank() -> PhoneUtils.formatPretty(conversation.peerPhoneNumber)
            else -> "tap here for encryption info"
        }
    }

    val doodleTint = if (extras.isDark) Color.White.copy(alpha = 0.035f) else Color(0xFF7B7366).copy(alpha = 0.09f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(extras.chatBackground)
            .drawBehind {
                if (showWallpaper) {
                    // Subtle iOS WhatsApp geometric wallpaper motif
                    val step = 128f
                    var y = 32f
                    var row = 0
                    while (y < size.height + step) {
                        var x = if (row % 2 == 0) 24f else 88f
                        while (x < size.width + step) {
                            // Subtle mini chat-bubble outline
                            drawCircle(
                                color = doodleTint,
                                radius = 14f,
                                center = Offset(x, y),
                                style = Stroke(width = 1.6f)
                            )
                            // Subtle diamond sparkle
                            drawLine(
                                color = doodleTint,
                                start = Offset(x + 42f, y - 10f),
                                end = Offset(x + 42f, y + 10f),
                                strokeWidth = 1.5f
                            )
                            drawLine(
                                color = doodleTint,
                                start = Offset(x + 32f, y),
                                end = Offset(x + 52f, y),
                                strokeWidth = 1.5f
                            )
                            // Subtle small lock arc dot
                            drawCircle(
                                color = doodleTint,
                                radius = 4f,
                                center = Offset(x - 28f, y + 40f)
                            )
                            x += step
                        }
                        y += step * 0.85f
                        row++
                    }
                }
            }
    ) {
        if (showWallpaper && extras.showDarkWallpaper && !extras.isIosStyle) {
            Image(
                painter = painterResource(id = R.drawable.img_chat_wallpaper_1797633561022),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.35f,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Frosted iOS-style Navigation Header
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = extras.navBarSurface,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("chat_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Back to chats",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showVerifyDialog = true }
                                .padding(end = 6.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AvatarWithPresence(
                                name = conversation.title,
                                accentHex = conversation.avatarAccent,
                                size = 38.dp,
                                isGroup = conversation.groupChat
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = conversation.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 16.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                videoPermLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                            },
                            modifier = Modifier.testTag("start_video_call_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Videocam,
                                contentDescription = "Start encrypted video call",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.testTag("start_voice_call_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Call,
                                contentDescription = "Start encrypted voice call",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = extras.subtleDivider, thickness = 0.5.dp)
                }
            }

            if (offlineMode) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = stringResource(R.string.offline_mode_banner),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                    )
                }
            }

            // Messages Stream
            Box(modifier = Modifier.weight(1f)) {
                when (messagesState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    is UiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = messagesState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    is UiState.Success -> {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item("e2ee_notice") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp, start = 18.dp, end = 18.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = extras.systemNoticeBg,
                                        shadowElevation = 0.5.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = extras.systemNoticeFg,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Messages and calls are end-to-end encrypted.",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                                color = extras.systemNoticeFg,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                            itemsIndexed(messages, key = { _, msg -> msg.id }) { index, msg ->
                                val nextMsg = messages.getOrNull(index + 1)
                                val isLastInGroup = nextMsg == null ||
                                    nextMsg.senderId != msg.senderId ||
                                    nextMsg.messageType == "SYSTEM"
                                val topGap = if (index > 0 && messages[index - 1].senderId == msg.senderId && messages[index - 1].messageType != "SYSTEM") {
                                    3.dp
                                } else {
                                    8.dp
                                }
                                Spacer(modifier = Modifier.height(topGap))
                                SwipeableMessageBubble(
                                    message = msg,
                                    showSenderName = conversation.groupChat && !msg.isFromMe,
                                    showTail = isLastInGroup,
                                    hapticsEnabled = hapticsEnabled,
                                    onSwipeReply = { replyingTo = msg },
                                    onReaction = { emoji -> onToggleReaction(msg, emoji) },
                                    onOpenUrl = { url ->
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Reply Preview Strip (iOS WhatsApp left accent bar)
            AnimatedVisibility(
                visible = replyingTo != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                replyingTo?.let { reply ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = extras.composerBarSurface
                    ) {
                        Column {
                            HorizontalDivider(color = extras.subtleDivider, thickness = 0.5.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(extras.onlineGreen)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (reply.isFromMe) "You" else reply.senderName,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = extras.onlineGreen
                                    )
                                    Text(
                                        text = reply.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { replyingTo = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Cancel reply", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Authentic iOS WhatsApp Frosted Bottom Composer Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = extras.composerBarSurface,
                tonalElevation = 0.dp
            ) {
                Column {
                    HorizontalDivider(color = extras.subtleDivider, thickness = 0.5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        IconButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isCompressingPhoto,
                            modifier = Modifier.testTag("attach_photo_button")
                        ) {
                            if (isCompressingPhoto) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Share encrypted photo",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(22.dp),
                            color = if (extras.isDark) Color(0xFF2C2C2E) else Color.White,
                            border = BorderStroke(0.6.dp, extras.subtleDivider)
                        ) {
                            TextField(
                                value = draft,
                                onValueChange = { draft = it },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.message_placeholder),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    )
                                },
                                maxLines = 4,
                                textStyle = MaterialTheme.typography.bodyLarge,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("message_input_field")
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        val hasText = draft.isNotBlank()
                        IconButton(
                            onClick = {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (hasText) {
                                    onSendMessage(draft, "TEXT", null, replyingTo)
                                    draft = ""
                                    replyingTo = null
                                } else {
                                    onSendMessage("Voice note (0:04)", "VOICE", null, replyingTo)
                                    replyingTo = null
                                }
                            },
                            modifier = Modifier.testTag("send_message_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (hasText) MaterialTheme.colorScheme.primary else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (hasText) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Mic,
                                    contentDescription = if (hasText) "Send encrypted message" else "Send voice note",
                                    tint = if (hasText) Color.White else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(if (hasText) 19.dp else 25.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVerifyDialog) {
        AlertDialog(
            onDismissRequest = { showVerifyDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = extras.onlineGreen,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { Text("Encryption & Info") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!conversation.peerPhoneNumber.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = PhoneUtils.formatPretty(conversation.peerPhoneNumber),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Text(
                        text = "Messages and calls in \"${conversation.title}\" are secured with hardware-backed AES-256-GCM encryption.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = safetyFingerprint,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVerifyDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun SwipeableMessageBubble(
    message: DecryptedMessage,
    showSenderName: Boolean,
    showTail: Boolean,
    hapticsEnabled: Boolean,
    onSwipeReply: () -> Unit,
    onReaction: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val extras = LocalChatifyExtras.current
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var showReactionBar by remember { mutableStateOf(false) }

    if (message.messageType == "SYSTEM") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = extras.systemNoticeBg,
                shadowElevation = 0.5.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = extras.systemNoticeFg,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = extras.systemNoticeFg,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val bubbleColor = if (message.isFromMe) extras.bubbleOutgoing else extras.bubbleIncoming
    val textColor = if (message.isFromMe) extras.bubbleOutgoingText else extras.bubbleIncomingText
    val timestampColor = if (message.isFromMe) extras.bubbleTimestampOutgoing else extras.bubbleTimestampIncoming
    val bubbleShape = remember(message.isFromMe, showTail) {
        iosChatBubbleShape(isFromMe = message.isFromMe, showTail = showTail)
    }

    val innerStartPad = if (!message.isFromMe && showTail) 16.dp else 11.dp
    val innerEndPad = if (message.isFromMe && showTail) 16.dp else 11.dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isFromMe) Alignment.End else Alignment.Start
    ) {
        AnimatedVisibility(visible = showReactionBar) {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                border = BorderStroke(0.5.dp, extras.subtleDivider),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)) {
                    listOf("👍", "❤️", "😂", "🔥", "🙏").forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onReaction(emoji)
                                    showReactionBar = false
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(message.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (offsetX.value > 80f) {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSwipeReply()
                            }
                            scope.launch {
                                offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            val next = (offsetX.value + dragAmount).coerceIn(0f, 130f)
                            scope.launch { offsetX.snapTo(next) }
                        }
                    )
                }
        ) {
            Surface(
                shape = bubbleShape,
                color = bubbleColor,
                shadowElevation = if (extras.isDark) 0.5.dp else 1.dp,
                modifier = Modifier
                    .widthIn(min = 76.dp, max = 300.dp)
                    .padding(
                        start = if (!message.isFromMe && !showTail) 6.dp else 0.dp,
                        end = if (message.isFromMe && !showTail) 6.dp else 0.dp
                    )
                    .clip(bubbleShape)
                    .clickable { showReactionBar = !showReactionBar }
            ) {
                Column(
                    modifier = Modifier.padding(
                        start = innerStartPad,
                        end = innerEndPad,
                        top = 6.dp,
                        bottom = 5.dp
                    )
                ) {
                    if (showSenderName) {
                        Text(
                            text = message.senderName,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }

                    if (!message.replyPreviewText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (extras.isDark) Color.Black.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.06f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(30.dp)
                                        .background(extras.onlineGreen)
                                )
                                Text(
                                    text = message.replyPreviewText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColor.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (!message.mediaBase64.isNullOrBlank()) {
                        val bmp = remember(message.mediaBase64) {
                            MediaHelper.decodeBase64ToBitmap(message.mediaBase64)
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Encrypted shared photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(185.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                        }
                    }

                    if (message.messageType == "VOICE") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Voice note",
                                tint = extras.onlineGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColor
                            )
                        }
                    } else {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.5.sp,
                                lineHeight = 20.sp
                            ),
                            color = textColor
                        )
                    }

                    if (!message.detectedUrl.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (extras.isDark) Color.Black.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.05f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenUrl(message.detectedUrl) }
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = "Link preview",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = MediaHelper.extractDomain(message.detectedUrl),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Tap to open link",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = timestampColor
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = MediaHelper.formatMessageTime(message.createdAtMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = timestampColor
                        )
                        if (message.isFromMe) {
                            Spacer(modifier = Modifier.width(3.dp))
                            val (icon, tint) = when {
                                message.isPendingLocal -> Icons.Rounded.Schedule to extras.pendingTickColor
                                message.deliveryState == "READ" -> Icons.Rounded.DoneAll to extras.readTickColor
                                message.deliveryState == "DELIVERED" -> Icons.Rounded.DoneAll to timestampColor
                                else -> Icons.Rounded.Check to timestampColor
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = message.deliveryState,
                                tint = tint,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        if (message.reactions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                border = BorderStroke(0.5.dp, extras.subtleDivider),
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = message.reactions.values.distinct().joinToString(" "),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}
