package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.performSignOut
import com.example.data.local.ChatifyDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.UiState
import com.example.data.repository.ChatifyRepository
import com.example.ui.components.DynamicPillBar
import com.example.ui.screens.ActiveCallOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.SecurityHubSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatusUpdatesScreen
import com.example.ui.theme.ChatifyTheme
import com.example.ui.theme.LocalChatifyExtras
import com.example.ui.theme.PresenceIndicator
import com.example.util.NotificationHelper
import com.example.viewmodel.ChatifyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class ChatifyTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CHATS("Chats", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    STATUS("Status", Icons.Rounded.TrackChanges, Icons.Outlined.TrackChanges),
    CALLS("Calls", Icons.Rounded.Call, Icons.Outlined.Call),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        setContent {
            ChatifyRoot()
        }
    }
}

@Composable
private fun ChatifyRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        ChatifyTheme {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        key(user.uid) {
            ChatifyAuthenticatedShell(
                userId = user.uid,
                displayName = user.displayName ?: "Chatify User",
                email = user.email,
                photoUrl = user.photoUrl?.toString()
            )
        }
    }
}

@Composable
private fun ChatifyAuthenticatedShell(
    userId: String,
    displayName: String,
    email: String?,
    photoUrl: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ChatifyViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val localDb = ChatifyDatabase.getInstance(app)
                val prefs = PreferencesManager(app)
                ChatifyViewModel(
                    repository = ChatifyRepository(db, localDb.chatifyDao(), userId),
                    preferencesManager = prefs,
                    currentUserId = userId,
                    initialDisplayName = displayName,
                    initialEmail = email,
                    initialPhotoUrl = photoUrl
                )
            }
        }
    )

    val localPrefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversations.collectAsStateWithLifecycle()
    val directoryState by viewModel.directory.collectAsStateWithLifecycle()
    val statusState by viewModel.statusUpdates.collectAsStateWithLifecycle()
    val callLogsState by viewModel.callLogs.collectAsStateWithLifecycle()
    val linkedDevicesState by viewModel.linkedDevices.collectAsStateWithLifecycle()
    val backupsState by viewModel.cloudBackups.collectAsStateWithLifecycle()
    val selectedConversation by viewModel.selectedConversation.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessages.collectAsStateWithLifecycle()
    val pillBanner by viewModel.pillBanner.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val callElapsed by viewModel.callElapsedSeconds.collectAsStateWithLifecycle()
    val isCallExpanded by viewModel.isCallScreenExpanded.collectAsStateWithLifecycle()
    val pendingOutboxCount by viewModel.pendingOutboxCount.collectAsStateWithLifecycle()
    val isBackingUp by viewModel.isBackingUp.collectAsStateWithLifecycle()
    val safetyFingerprint by viewModel.safetyFingerprint.collectAsStateWithLifecycle()
    val phoneLookupState by viewModel.phoneLookupState.collectAsStateWithLifecycle()
    val isSavingPhone by viewModel.isSavingPhone.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(ChatifyTab.CHATS) }
    var showSecurityHub by remember { mutableStateOf(false) }
    var phoneEditorTrigger by remember { mutableStateOf(0) }

    val profile = (userProfileState as? UiState.Success)?.data
    val currentPresence = PresenceIndicator.fromCode(profile?.presenceIndicator)
    val customStatusText = profile?.customStatusText.orEmpty()
    val linkedCount = (linkedDevicesState as? UiState.Success)?.data?.size ?: 1
    val haptics = LocalHapticFeedback.current

    ChatifyTheme(preset = localPrefs.themePreset) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val isExpanded = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded && selectedConversation == null) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        ChatifyTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (localPrefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        // Floating Signature Dynamic Pill
                        DynamicPillBar(
                            presence = currentPresence,
                            banner = pillBanner,
                            activeCall = activeCall,
                            callElapsedSeconds = callElapsed,
                            pendingOutboxCount = pendingOutboxCount,
                            offlineMode = localPrefs.offlineQueueMode,
                            isBackingUp = isBackingUp,
                            onPillTap = { showSecurityHub = true },
                            onExpandCall = { viewModel.toggleCallExpanded(true) },
                            onToggleMute = { viewModel.toggleCallMute() },
                            onEndCall = { viewModel.endActiveCall() },
                            onSyncOutbox = { viewModel.flushOutboxNow() }
                        )

                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = {
                                fadeIn(tween(180)).togetherWith(fadeOut(tween(140)))
                            },
                            label = "chatify_tabs",
                            modifier = Modifier.weight(1f)
                        ) { tab ->
                            when (tab) {
                                ChatifyTab.CHATS -> ChatsListScreen(
                                    conversationsState = conversationsState,
                                    directoryState = directoryState,
                                    phoneLookupState = phoneLookupState,
                                    currentUserId = userId,
                                    myPhoneNumber = profile?.phoneNumber,
                                    currentPresence = currentPresence,
                                    customStatusText = customStatusText,
                                    hapticsEnabled = localPrefs.hapticsEnabled,
                                    onOpenConversation = { viewModel.selectConversation(it) },
                                    onCreateConversation = { title, isGroup, accent, peers ->
                                        viewModel.createConversation(title, isGroup, accent, peers)
                                    },
                                    onLookupPhone = { viewModel.lookupByPhone(it) },
                                    onResetPhoneLookup = { viewModel.resetPhoneLookup() },
                                    onStartChatWithPhoneEntry = { entry, onOpened ->
                                        viewModel.startChatWithPhoneEntry(entry, onOpened)
                                    },
                                    onStartThreadForUnregisteredPhone = { e164, nick, onOpened ->
                                        viewModel.startPrivateThreadForUnregisteredPhone(e164, nick, onOpened)
                                    },
                                    onAddMyPhoneTap = {
                                        phoneEditorTrigger += 1
                                        currentTab = ChatifyTab.SETTINGS
                                    },
                                    onQuickStatusTap = { showSecurityHub = true }
                                )

                                ChatifyTab.STATUS -> StatusUpdatesScreen(
                                    statusState = statusState,
                                    myDisplayName = profile?.displayName ?: displayName,
                                    myPhotoUrl = profile?.photoUrl ?: photoUrl,
                                    myPresence = currentPresence,
                                    hapticsEnabled = localPrefs.hapticsEnabled,
                                    onPostStatus = { text, accent, media ->
                                        viewModel.postStatus(text, accent, media)
                                    },
                                    onMarkViewed = { viewModel.markStatusViewed(it) }
                                )

                                ChatifyTab.CALLS -> CallsScreen(
                                    callLogsState = callLogsState,
                                    conversationsState = conversationsState,
                                    hapticsEnabled = localPrefs.hapticsEnabled,
                                    onStartCall = { peer, uids, type ->
                                        viewModel.startCall(peer, uids, type)
                                    }
                                )

                                ChatifyTab.SETTINGS -> SettingsScreen(
                                    userProfileState = userProfileState,
                                    localPrefs = localPrefs,
                                    safetyFingerprint = safetyFingerprint,
                                    linkedDevicesState = linkedDevicesState,
                                    backupsState = backupsState,
                                    isBackingUp = isBackingUp,
                                    isSavingPhone = isSavingPhone,
                                    pendingOutboxCount = pendingOutboxCount,
                                    openPhoneEditorTrigger = phoneEditorTrigger,
                                    onSelectTheme = { viewModel.setTheme(it) },
                                    onUpdatePresence = { ind, note -> viewModel.setPresence(ind, note) },
                                    onSavePhoneNumber = { e164, onResult ->
                                        viewModel.saveMyPhoneNumber(e164, onResult)
                                    },
                                    onUpdatePrivacy = { r, l, b -> viewModel.setPrivacy(r, l, b) },
                                    onToggleHaptics = { viewModel.setHaptics(it) },
                                    onToggleNotifications = { viewModel.setNotifications(it) },
                                    onToggleOfflineMode = { viewModel.setOfflineQueueMode(it) },
                                    onToggleWallpaper = { viewModel.setWallpaperEnabled(it) },
                                    onRunBackup = { viewModel.runEncryptedBackup() },
                                    onSyncOutbox = { viewModel.flushOutboxNow() },
                                    onRevokeDevice = { viewModel.revokeDevice(it) },
                                    onSignOut = {
                                        performSignOut(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onBeforeSignOut = { viewModel.clearBeforeSignOut() }
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Adaptive Bottom Navigation: iOS translucent tab bar for iOS themes, floating glass pill otherwise
                    if (!isExpanded) {
                        val isIosTheme = LocalChatifyExtras.current.isIosStyle
                        FloatingGlassNavBar(
                            currentTab = currentTab,
                            hapticsEnabled = localPrefs.hapticsEnabled,
                            isIosStyle = isIosTheme,
                            onSelectTab = { currentTab = it },
                            modifier = if (isIosTheme) {
                                Modifier.align(Alignment.BottomCenter)
                            } else {
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 18.dp, vertical = 12.dp)
                            }
                        )
                    }
                }
            }

            // Chat Detail Screen with iOS-style horizontal slide animation
            AnimatedVisibility(
                visible = selectedConversation != null,
                enter = slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(150)),
                exit = slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                ) + fadeOut(tween(120))
            ) {
                selectedConversation?.let { conv ->
                    ChatDetailScreen(
                        conversation = conv,
                        messagesState = activeMessagesState,
                        safetyFingerprint = safetyFingerprint,
                        showWallpaper = localPrefs.showWallpaper,
                        hapticsEnabled = localPrefs.hapticsEnabled,
                        offlineMode = localPrefs.offlineQueueMode,
                        onBack = { viewModel.selectConversation(null) },
                        onSendMessage = { text, type, media, replyTo ->
                            viewModel.sendMessage(text, type, media, replyTo)
                        },
                        onToggleReaction = { msg, emoji -> viewModel.toggleReaction(msg, emoji) },
                        onMarkRead = { viewModel.markMessageReadIfNeeded(it) },
                        onStartCall = { type ->
                            viewModel.startCall(conv.title, conv.memberUids, type)
                        }
                    )
                }
            }

            // Active Voice/Video Call Overlay
            AnimatedVisibility(
                visible = activeCall != null && isCallExpanded,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                activeCall?.let { session ->
                    ActiveCallOverlay(
                        session = session,
                        elapsedSeconds = callElapsed,
                        onMinimize = { viewModel.toggleCallExpanded(false) },
                        onToggleMute = { viewModel.toggleCallMute() },
                        onToggleSpeaker = { viewModel.toggleCallSpeaker() },
                        onToggleCamera = { viewModel.toggleCallCamera() },
                        onEndCall = { viewModel.endActiveCall() }
                    )
                }
            }
        }

        if (showSecurityHub) {
            SecurityHubSheet(
                safetyFingerprint = safetyFingerprint,
                currentPresence = currentPresence,
                customStatusText = customStatusText,
                linkedDeviceCount = linkedCount,
                pendingOutboxCount = pendingOutboxCount,
                onSelectPresence = { indicator ->
                    viewModel.setPresence(indicator, customStatusText)
                },
                onSyncOutbox = { viewModel.flushOutboxNow() },
                onDismiss = { showSecurityHub = false }
            )
        }
    }
}

@Composable
private fun FloatingGlassNavBar(
    currentTab: ChatifyTab,
    hapticsEnabled: Boolean,
    isIosStyle: Boolean,
    onSelectTab: (ChatifyTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalChatifyExtras.current
    val haptics = LocalHapticFeedback.current

    if (isIosStyle) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = extras.navBarSurface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.navigationBarsPadding()) {
                HorizontalDivider(color = extras.subtleDivider, thickness = 0.5.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChatifyTab.entries.forEach { tab ->
                        val selected = tab == currentTab
                        val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nav_tab_${tab.name.lowercase()}")
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(23.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint
                            )
                        }
                    }
                }
            }
        }
        return
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = extras.navBarSurface,
        border = BorderStroke(1.dp, extras.glassPillBorder),
        shadowElevation = 14.dp,
        tonalElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChatifyTab.entries.forEach { tab ->
                val selected = tab == currentTab
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_${tab.name.lowercase()}")
                        .clip(RoundedCornerShape(26.dp))
                        .clickable {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(tab)
                        },
                    shape = RoundedCornerShape(26.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
