package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.LocalAppPreferences
import com.example.data.model.CloudBackup
import com.example.data.model.LinkedDevice
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.AvatarWithPresence
import com.example.ui.components.EncryptionBadgePill
import com.example.ui.components.PhoneNumberInputField
import com.example.ui.theme.ChatifyThemePreset
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalChatifyExtras
import com.example.ui.theme.PresenceIndicator
import com.example.util.MediaHelper
import com.example.util.PhoneUtils

@Composable
fun SettingsScreen(
    userProfileState: UiState<UserProfile?>,
    localPrefs: LocalAppPreferences,
    safetyFingerprint: String,
    linkedDevicesState: UiState<List<LinkedDevice>>,
    backupsState: UiState<List<CloudBackup>>,
    isBackingUp: Boolean,
    isSavingPhone: Boolean,
    pendingOutboxCount: Int,
    openPhoneEditorTrigger: Int,
    onSelectTheme: (ChatifyThemePreset) -> Unit,
    onUpdatePresence: (PresenceIndicator, String) -> Unit,
    onSavePhoneNumber: (String, (Result<Unit>) -> Unit) -> Unit,
    onUpdatePrivacy: (readReceipts: Boolean, lastSeen: Boolean, backupEnabled: Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleOfflineMode: (Boolean) -> Unit,
    onToggleWallpaper: (Boolean) -> Unit,
    onRunBackup: () -> Unit,
    onSyncOutbox: () -> Unit,
    onRevokeDevice: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val extras = LocalChatifyExtras.current
    val profile = (userProfileState as? UiState.Success)?.data
    val currentPresence = PresenceIndicator.fromCode(profile?.presenceIndicator)
    var customNote by remember(profile?.customStatusText) {
        mutableStateOf(profile?.customStatusText.orEmpty())
    }
    var showPhoneEditor by remember(openPhoneEditorTrigger) {
        mutableStateOf(openPhoneEditorTrigger > 0)
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleNotifications(granted)
    }

    val cardColor = if (extras.isIosStyle && !extras.isDark) Color.White else MaterialTheme.colorScheme.surfaceContainer
    val screenBg = if (extras.isIosStyle && !extras.isDark) Color(0xFFF2F2F7) else MaterialTheme.colorScheme.background

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
    ) {
        item("header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                EncryptionBadgePill("Vault")
            }
        }

        // Profile + Phone Number + Status Indicator Card
        item("profile_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarWithPresence(
                            name = profile?.displayName ?: "Chatify User",
                            photoUrl = profile?.photoUrl,
                            size = 60.dp,
                            presence = currentPresence
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName ?: "Chatify User",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile?.email ?: "Signed in with Google",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = safetyFingerprint,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = extras.subtleDivider, thickness = 0.5.dp)

                    // Phone Number Row (WhatsApp iOS style)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .testTag("settings_phone_row")
                            .clickable { showPhoneEditor = true }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(extras.onlineGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Phone Number",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = profile?.phoneNumber?.let { PhoneUtils.formatPretty(it) }
                                    ?: "Add number so people can reach you",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = if (!profile?.phoneNumber.isNullOrBlank()) JetBrainsMono else MaterialTheme.typography.bodySmall.fontFamily
                                ),
                                color = if (!profile?.phoneNumber.isNullOrBlank()) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Edit phone number",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = extras.subtleDivider, thickness = 0.5.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Status Indicator",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PresenceIndicator.entries) { indicator ->
                            val selected = currentPresence == indicator
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = if (selected) indicator.color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) indicator.color else Color.Transparent
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .testTag("presence_chip_${indicator.code.lowercase()}")
                                    .clickable {
                                        if (localPrefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdatePresence(indicator, customNote)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(indicator.color)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = indicator.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customNote,
                            onValueChange = { customNote = it.take(120) },
                            label = { Text("Custom status note") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onUpdatePresence(currentPresence, customNote) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }

        // Theme Studio with Authentic Mini Chat Bubble Previews
        item("themes_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Chat Themes", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(ChatifyThemePreset.entries) { preset ->
                            val isSelected = localPrefs.themePreset == preset
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = preset.previewChatBg,
                                border = BorderStroke(
                                    if (isSelected) 2.5.dp else 1.dp,
                                    if (isSelected) preset.swatchPrimary else extras.subtleDivider
                                ),
                                modifier = Modifier
                                    .width(134.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .testTag("theme_card_${preset.id}")
                                    .clickable {
                                        if (localPrefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSelectTheme(preset)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    // Mini chat bubble preview!
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(16.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(62.dp)
                                                .height(12.dp)
                                                .align(Alignment.CenterStart)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(preset.previewBubbleIn)
                                        )
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .align(Alignment.CenterEnd)
                                                    .clip(CircleShape)
                                                    .background(preset.swatchPrimary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = "Selected theme",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(14.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(72.dp)
                                                .height(12.dp)
                                                .align(Alignment.CenterEnd)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(preset.previewBubbleOut)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (preset.isDark) Color(0xFFE9EDEF) else Color(0xFF111B21),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (preset.isDark) Color(0xFF8696A0) else Color(0xFF667781),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Wallpaper,
                        title = "Chat wallpaper pattern",
                        subtitle = "Subtle geometric contours behind message bubbles",
                        checked = localPrefs.showWallpaper,
                        onCheckedChange = onToggleWallpaper
                    )
                }
            }
        }

        // Encrypted Cloud Backup Vault
        item("backup_card") {
            val latestBackup = (backupsState as? UiState.Success)?.data?.firstOrNull()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_backup_vault_1797633563496),
                        contentDescription = "Encrypted cloud backup vault",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp)
                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    )
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Encrypted Cloud Backup", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = extras.onlineGreen)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (latestBackup != null) {
                                "Latest: ${latestBackup.messageCount} messages · ${latestBackup.conversationCount} chats · ${MediaHelper.formatRelativeTime(latestBackup.createdAt?.toDate()?.time ?: 0L)}"
                            } else {
                                "Zero-knowledge AES-256-GCM snapshots synced to your vault."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onRunBackup,
                                enabled = !isBackingUp,
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("run_backup_button")
                            ) {
                                if (isBackingUp) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(if (isBackingUp) "Encrypting..." else "Back Up Now")
                            }
                            if (pendingOutboxCount > 0) {
                                OutlinedButton(
                                    onClick = onSyncOutbox,
                                    shape = RoundedCornerShape(100.dp)
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sync ($pendingOutboxCount)")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Privacy & Experience Preferences
        item("privacy_card") {
            val readReceipts = profile?.readReceiptsEnabled ?: true
            val lastSeen = profile?.lastSeenVisible ?: true
            val backupEnabled = profile?.backupEnabled ?: true
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Privacy & Experience", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSwitchRow(
                        icon = Icons.Rounded.DoneAll,
                        title = "Read receipts",
                        subtitle = "Share blue ticks when you view messages",
                        checked = readReceipts,
                        onCheckedChange = { onUpdatePrivacy(it, lastSeen, backupEnabled) }
                    )
                    HorizontalDivider(color = extras.subtleDivider, thickness = 0.5.dp)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Visibility,
                        title = "Last seen visibility",
                        subtitle = "Show your active presence to contacts",
                        checked = lastSeen,
                        onCheckedChange = { onUpdatePrivacy(readReceipts, it, backupEnabled) }
                    )
                    HorizontalDivider(color = extras.subtleDivider, thickness = 0.5.dp)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Notifications,
                        title = "Message alerts",
                        subtitle = "Local encrypted notification previews",
                        checked = localPrefs.notificationsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleNotifications(enable)
                            }
                        }
                    )
                    HorizontalDivider(color = extras.subtleDivider, thickness = 0.5.dp)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Haptic feedback",
                        subtitle = "Tactile response on swipes, sends & calls",
                        checked = localPrefs.hapticsEnabled,
                        onCheckedChange = onToggleHaptics
                    )
                    HorizontalDivider(color = extras.subtleDivider, thickness = 0.5.dp)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.CloudOff,
                        title = "Offline queue mode",
                        subtitle = "Hold outgoing messages locally in Room DB",
                        checked = localPrefs.offlineQueueMode,
                        onCheckedChange = onToggleOfflineMode
                    )
                }
            }
        }

        // Multi-Device Linked Sessions
        item("devices_card") {
            val devices = (linkedDevicesState as? UiState.Success)?.data.orEmpty()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Linked Devices (${devices.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (devices.isEmpty()) {
                        Text(
                            text = "This device is currently syncing its encrypted key session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        devices.forEach { device ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Fingerprint,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(device.deviceName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${device.platform} · ${MediaHelper.formatRelativeTime(device.lastActiveAt?.toDate()?.time ?: 0L)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (devices.size > 1) {
                                    IconButton(onClick = { onRevokeDevice(device.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Unlink ${device.deviceName}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sign Out
        item("sign_out") {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out")
            }
            Spacer(modifier = Modifier.height(104.dp))
        }
    }

    if (showPhoneEditor) {
        EditPhoneNumberSheet(
            currentPhone = profile?.phoneNumber,
            isSaving = isSavingPhone,
            onSave = { e164 ->
                onSavePhoneNumber(e164) { result ->
                    if (result.isSuccess) showPhoneEditor = false
                }
            },
            onDismiss = { showPhoneEditor = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditPhoneNumberSheet(
    currentPhone: String?,
    isSaving: Boolean,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val (initialCountry, initialLocal) = remember(currentPhone) {
        PhoneUtils.splitE164(currentPhone)
    }
    var selectedCountry by remember(currentPhone) { mutableStateOf(initialCountry) }
    var localNumber by remember(currentPhone) { mutableStateOf(initialLocal) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val normalized = remember(selectedCountry.dialCode, localNumber) {
        PhoneUtils.normalizeE164(selectedCountry.dialCode, localNumber)
    }
    val isValid = remember(normalized) { PhoneUtils.isValidE164(normalized) }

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
            Text(
                text = if (currentPhone.isNullOrBlank()) "Add Phone Number" else "Update Phone Number",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Other Chatify users can find and start an encrypted chat with you by entering your exact country code and number.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            PhoneNumberInputField(
                selectedCountry = selectedCountry,
                localNumber = localNumber,
                onCountrySelected = {
                    selectedCountry = it
                    errorMsg = null
                },
                onLocalNumberChange = {
                    localNumber = it
                    errorMsg = null
                }
            )
            errorMsg?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = {
                    if (!isValid) {
                        errorMsg = "Enter a valid phone number with country code."
                    } else {
                        onSave(normalized)
                    }
                },
                enabled = isValid && !isSaving,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_phone_number_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Saving...")
                } else {
                    Text("Save Number")
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
