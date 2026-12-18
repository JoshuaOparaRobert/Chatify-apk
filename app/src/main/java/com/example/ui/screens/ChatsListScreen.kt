package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DecryptedConversation
import com.example.data.model.DirectoryEntry
import com.example.data.model.PhoneDirectoryEntry
import com.example.data.model.UiState
import com.example.ui.components.AvatarWithPresence
import com.example.ui.components.EncryptionBadgePill
import com.example.ui.components.PhoneNumberInputField
import com.example.ui.components.parseHexColor
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalChatifyExtras
import com.example.ui.theme.PresenceIndicator
import com.example.util.MediaHelper
import com.example.util.PhoneUtils
import com.example.viewmodel.PhoneLookupState

private enum class ChatFilter(val label: String) {
    ALL("All"), GROUPS("Groups"), PHONE("Phone"), QUEUED("Queued")
}

private enum class NewChatMode(val label: String) {
    PHONE("By Phone"), DIRECT("Direct"), GROUP("Group")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsListScreen(
    conversationsState: UiState<List<DecryptedConversation>>,
    directoryState: UiState<List<DirectoryEntry>>,
    phoneLookupState: PhoneLookupState,
    currentUserId: String,
    myPhoneNumber: String?,
    currentPresence: PresenceIndicator,
    customStatusText: String,
    hapticsEnabled: Boolean,
    onOpenConversation: (DecryptedConversation) -> Unit,
    onCreateConversation: (title: String, groupChat: Boolean, accent: String, peers: List<DirectoryEntry>) -> Unit,
    onLookupPhone: (String) -> Unit,
    onResetPhoneLookup: () -> Unit,
    onStartChatWithPhoneEntry: (PhoneDirectoryEntry, () -> Unit) -> Unit,
    onStartThreadForUnregisteredPhone: (e164: String, nickname: String, () -> Unit) -> Unit,
    onAddMyPhoneTap: () -> Unit,
    onQuickStatusTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val extras = LocalChatifyExtras.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ChatFilter.ALL) }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var initialSheetMode by remember { mutableStateOf(NewChatMode.PHONE) }
    var hidePhoneBanner by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // iOS WhatsApp-style Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 12.dp, top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Chats",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .clickable { onQuickStatusTap() }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(currentPresence.color)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = customStatusText.ifBlank { currentPresence.label },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onResetPhoneLookup()
                        initialSheetMode = NewChatMode.PHONE
                        showNewChatSheet = true
                    },
                    modifier = Modifier.testTag("dial_phone_chat_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dialpad,
                            contentDescription = "Chat by phone number",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onResetPhoneLookup()
                        initialSheetMode = NewChatMode.DIRECT
                        showNewChatSheet = true
                    },
                    modifier = Modifier.testTag("new_chat_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (extras.isIosStyle) extras.onlineGreen else MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.new_chat),
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }

        // Compact iOS Rounded Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = stringResource(R.string.search_chats_or_phone),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("search_chats_input")
        )

        // Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ChatFilter.entries) { filter ->
                val selected = activeFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeFilter = filter
                    },
                    label = {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        )
                    },
                    shape = RoundedCornerShape(100.dp),
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = if (extras.isIosStyle) extras.onlineGreen.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = if (extras.isIosStyle) {
                            if (extras.isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
                        } else MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                )
            }
        }

        // Subtle Phone Number Setup Banner if user hasn't registered their number yet
        if (myPhoneNumber.isNullOrBlank() && !hidePhoneBanner) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .testTag("add_phone_banner")
                    .clickable { onAddMyPhoneTap() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(extras.onlineGreen.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = extras.onlineGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add your phone number",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "So friends can message you by number + country code",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        HorizontalDivider(
            color = extras.subtleDivider,
            thickness = 0.5.dp,
            modifier = Modifier.padding(top = 4.dp)
        )

        when (conversationsState) {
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
                        text = conversationsState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            is UiState.Success -> {
                val filtered = conversationsState.data.filter { conv ->
                    val matchesFilter = when (activeFilter) {
                        ChatFilter.ALL -> true
                        ChatFilter.GROUPS -> conv.groupChat
                        ChatFilter.PHONE -> !conv.peerPhoneNumber.isNullOrBlank()
                        ChatFilter.QUEUED -> conv.pendingOutboxCount > 0
                    }
                    val q = searchQuery.trim()
                    val qDigits = q.filter { it.isDigit() }
                    val matchesSearch = q.isBlank() ||
                        conv.title.contains(q, ignoreCase = true) ||
                        conv.lastMessagePreview.contains(q, ignoreCase = true) ||
                        (!conv.peerPhoneNumber.isNullOrBlank() && (
                            conv.peerPhoneNumber.contains(q, ignoreCase = true) ||
                                (qDigits.length >= 3 && conv.peerPhoneNumber.filter { it.isDigit() }.contains(qDigits))
                            ))
                    matchesFilter && matchesSearch
                }

                if (filtered.isEmpty()) {
                    EmptyChatsState(
                        onStartPhoneChat = {
                            onResetPhoneLookup()
                            initialSheetMode = NewChatMode.PHONE
                            showNewChatSheet = true
                        }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 104.dp)
                    ) {
                        items(filtered, key = { it.id }) { conversation ->
                            ConversationRow(
                                conversation = conversation,
                                currentUserId = currentUserId,
                                onClick = {
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenConversation(conversation)
                                }
                            )
                            HorizontalDivider(
                                color = extras.subtleDivider,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 84.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewChatSheet) {
        NewChatBottomSheet(
            initialMode = initialSheetMode,
            directoryState = directoryState,
            phoneLookupState = phoneLookupState,
            onDismiss = {
                onResetPhoneLookup()
                showNewChatSheet = false
            },
            onCreate = { title, isGroup, accent, peers ->
                onCreateConversation(title, isGroup, accent, peers)
                showNewChatSheet = false
            },
            onLookupPhone = onLookupPhone,
            onResetPhoneLookup = onResetPhoneLookup,
            onStartChatWithPhoneEntry = { entry ->
                onStartChatWithPhoneEntry(entry) { showNewChatSheet = false }
            },
            onStartThreadForUnregisteredPhone = { e164, nickname ->
                onStartThreadForUnregisteredPhone(e164, nickname) { showNewChatSheet = false }
            }
        )
    }
}

@Composable
private fun ConversationRow(
    conversation: DecryptedConversation,
    currentUserId: String,
    onClick: () -> Unit
) {
    val extras = LocalChatifyExtras.current
    val isMineLast = conversation.lastMessageSenderId == currentUserId

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("conversation_row_${conversation.id}")
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarWithPresence(
            name = conversation.title,
            accentHex = conversation.avatarAccent,
            size = 54.dp,
            isGroup = conversation.groupChat,
            presence = if (conversation.id.startsWith("vault_")) PresenceIndicator.ENCRYPTED else null
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = conversation.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = MediaHelper.formatConversationTime(conversation.lastMessageTimeMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!conversation.peerPhoneNumber.isNullOrBlank() && conversation.title != PhoneUtils.formatPretty(conversation.peerPhoneNumber)) {
                Text(
                    text = PhoneUtils.formatPretty(conversation.peerPhoneNumber),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontSize = 10.5.sp
                    ),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (conversation.pendingOutboxCount > 0) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = "Queued offline",
                        tint = extras.pendingTickColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                } else if (isMineLast) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = "Delivered",
                        tint = extras.readTickColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                when (conversation.lastMessageType) {
                    "IMAGE" -> {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "Photo",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    "VOICE" -> {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice note",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    "LINK" -> {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = "Link",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                }
                Text(
                    text = conversation.lastMessagePreview,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (conversation.pendingOutboxCount > 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = extras.onlineGreen
                    ) {
                        Text(
                            text = "${conversation.pendingOutboxCount}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChatsState(onStartPhoneChat: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_chats_1797633563831),
            contentDescription = "No chats yet",
            modifier = Modifier
                .size(148.dp)
                .clip(RoundedCornerShape(30.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Start a conversation",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Message anyone on Chatify using their phone number + country code.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onStartPhoneChat,
            shape = RoundedCornerShape(100.dp)
        ) {
            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Chat by Phone Number")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewChatBottomSheet(
    initialMode: NewChatMode,
    directoryState: UiState<List<DirectoryEntry>>,
    phoneLookupState: PhoneLookupState,
    onDismiss: () -> Unit,
    onCreate: (title: String, groupChat: Boolean, accent: String, peers: List<DirectoryEntry>) -> Unit,
    onLookupPhone: (String) -> Unit,
    onResetPhoneLookup: () -> Unit,
    onStartChatWithPhoneEntry: (PhoneDirectoryEntry) -> Unit,
    onStartThreadForUnregisteredPhone: (e164: String, nickname: String) -> Unit
) {
    val context = LocalContext.current
    val extras = LocalChatifyExtras.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var title by remember { mutableStateOf("") }
    var nicknameForPhone by remember { mutableStateOf("") }
    val selectedPeers = remember { mutableStateListOf<DirectoryEntry>() }
    val accentChoices = listOf("#25D366", "#007AFF", "#818CF8", "#F472B6", "#F59E0B")
    var selectedAccent by remember { mutableStateOf(accentChoices.first()) }

    var selectedCountry by remember { mutableStateOf(PhoneUtils.defaultCountry()) }
    var localPhone by remember { mutableStateOf("") }
    val normalizedPhone = remember(selectedCountry.dialCode, localPhone) {
        PhoneUtils.normalizeE164(selectedCountry.dialCode, localPhone)
    }
    val isPhoneValid = remember(normalizedPhone) { PhoneUtils.isValidE164(normalizedPhone) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when (mode) {
                        NewChatMode.PHONE -> "Chat by Phone"
                        NewChatMode.DIRECT -> "New Chat"
                        NewChatMode.GROUP -> "New Group"
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
                EncryptionBadgePill("E2EE")
            }

            Spacer(modifier = Modifier.height(14.dp))

            // iOS-style Segmented Picker
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    NewChatMode.entries.forEach { option ->
                        val active = mode == option
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                            shadowElevation = if (active) 1.5.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .testTag("new_chat_mode_${option.name.lowercase()}")
                                .clickable {
                                    mode = option
                                    if (option != NewChatMode.PHONE) onResetPhoneLookup()
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (mode == NewChatMode.PHONE) {
                PhoneNumberInputField(
                    selectedCountry = selectedCountry,
                    localNumber = localPhone,
                    onCountrySelected = {
                        selectedCountry = it
                        onResetPhoneLookup()
                    },
                    onLocalNumberChange = {
                        localPhone = it
                        onResetPhoneLookup()
                    },
                    supportingLabel = "Enter country code & phone number to start an encrypted chat"
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = { onLookupPhone(normalizedPhone) },
                    enabled = isPhoneValid && phoneLookupState !is PhoneLookupState.Searching,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("find_phone_user_button")
                ) {
                    if (phoneLookupState is PhoneLookupState.Searching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Searching Chatify...")
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Find & Chat")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (phoneLookupState) {
                    is PhoneLookupState.Found -> {
                        val entry = phoneLookupState.entry
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = extras.onlineGreen.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, extras.onlineGreen.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AvatarWithPresence(
                                        name = entry.displayName,
                                        photoUrl = entry.photoUrl,
                                        size = 46.dp,
                                        presence = PresenceIndicator.fromCode(entry.presenceIndicator)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (phoneLookupState.isSelf) "${entry.displayName} (You)" else entry.displayName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            text = PhoneUtils.formatPretty(entry.phoneNumber),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    EncryptionBadgePill("Found")
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { onStartChatWithPhoneEntry(entry) },
                                    colors = ButtonDefaults.buttonColors(containerColor = extras.onlineGreen),
                                    shape = RoundedCornerShape(100.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("open_found_phone_chat_button")
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (phoneLookupState.isSelf) "Message Yourself" else "Start Encrypted Chat",
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    is PhoneLookupState.NotFound -> {
                        val pretty = PhoneUtils.formatPretty(phoneLookupState.e164Phone)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "$pretty isn't on Chatify yet",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Send them an invite link or save an encrypted contact thread for this number now.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = nicknameForPhone,
                                    onValueChange = { nicknameForPhone = it },
                                    label = { Text("Contact name (optional)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Join me on Chatify for encrypted messaging! Add your number ($pretty) so we can chat privately."
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Invite to Chatify"))
                                        },
                                        shape = RoundedCornerShape(100.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Invite")
                                    }
                                    Button(
                                        onClick = {
                                            onStartThreadForUnregisteredPhone(phoneLookupState.e164Phone, nicknameForPhone)
                                        },
                                        shape = RoundedCornerShape(100.dp),
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .testTag("start_private_phone_thread_button")
                                    ) {
                                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Start Thread")
                                    }
                                }
                            }
                        }
                    }

                    is PhoneLookupState.Error -> {
                        Text(
                            text = phoneLookupState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    else -> Unit
                }
            } else {
                val isGroup = mode == NewChatMode.GROUP
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGroup) "Group Name" else "Chat Title (optional)") },
                    placeholder = { Text(if (isGroup) "Weekend Crew" else "Private Thread") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_chat_title_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text("Accent Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    accentChoices.forEach { hex ->
                        val isSel = selectedAccent == hex
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedAccent = hex },
                            shape = CircleShape,
                            color = parseHexColor(hex),
                            border = if (isSel) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null
                        ) {
                            if (isSel) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Directory Contacts",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                val entries = (directoryState as? UiState.Success)?.data.orEmpty()
                if (entries.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No other signed-in users discovered yet. Switch to \"By Phone\" to message someone using their number + country code.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(entries, key = { it.userId }) { entry ->
                            val checked = selectedPeers.any { it.userId == entry.userId }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (checked) selectedPeers.removeAll { it.userId == entry.userId }
                                        else selectedPeers.add(entry)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AvatarWithPresence(
                                        name = entry.displayName,
                                        photoUrl = entry.photoUrl,
                                        size = 38.dp,
                                        presence = PresenceIndicator.fromCode(entry.presenceIndicator)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = entry.phoneNumber?.let { PhoneUtils.formatPretty(it) }
                                                ?: entry.safetyFingerprint.take(14),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { add ->
                                            if (add) {
                                                if (selectedPeers.none { it.userId == entry.userId }) selectedPeers.add(entry)
                                            } else {
                                                selectedPeers.removeAll { it.userId == entry.userId }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { onCreate(title, isGroup, selectedAccent, selectedPeers.toList()) },
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_conversation_confirm")
                ) {
                    Icon(
                        imageVector = if (isGroup) Icons.Rounded.GroupAdd else Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isGroup) "Create Encrypted Group" else "Create Encrypted Chat")
                }
            }
        }
    }
}
