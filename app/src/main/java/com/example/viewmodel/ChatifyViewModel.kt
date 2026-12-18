package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalAppPreferences
import com.example.data.local.PreferencesManager
import com.example.data.model.ActiveCallSession
import com.example.data.model.CallLog
import com.example.data.model.CloudBackup
import com.example.data.model.DecryptedConversation
import com.example.data.model.DecryptedMessage
import com.example.data.model.DecryptedStatus
import com.example.data.model.DirectoryEntry
import com.example.data.model.LinkedDevice
import com.example.data.model.PhoneDirectoryEntry
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.ChatifyRepository
import com.example.ui.theme.ChatifyThemePreset
import com.example.ui.theme.PresenceIndicator
import com.example.util.PhoneUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DynamicPillBanner(
    val title: String,
    val subtitle: String,
    val kind: PillBannerKind = PillBannerKind.INFO
)

enum class PillBannerKind {
    INFO, ENCRYPTED, OFFLINE, BACKUP, CALL, MESSAGE
}

sealed interface PhoneLookupState {
    data object Idle : PhoneLookupState
    data object Searching : PhoneLookupState
    data class Found(val entry: PhoneDirectoryEntry, val isSelf: Boolean) : PhoneLookupState
    data class NotFound(val e164Phone: String) : PhoneLookupState
    data class Error(val message: String) : PhoneLookupState
}

@OptIn(ExperimentalCoroutinesApi::class)
class ChatifyViewModel(
    private val repository: ChatifyRepository,
    private val preferencesManager: PreferencesManager,
    val currentUserId: String,
    val initialDisplayName: String,
    val initialEmail: String?,
    val initialPhotoUrl: String?
) : ViewModel() {

    val localPrefs: StateFlow<LocalAppPreferences> = preferencesManager.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LocalAppPreferences()
        )

    private val _selectedConversation = MutableStateFlow<DecryptedConversation?>(null)
    val selectedConversation: StateFlow<DecryptedConversation?> = _selectedConversation.asStateFlow()

    private val _pillBanner = MutableStateFlow<DynamicPillBanner?>(null)
    val pillBanner: StateFlow<DynamicPillBanner?> = _pillBanner.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCallSession?>(null)
    val activeCall: StateFlow<ActiveCallSession?> = _activeCall.asStateFlow()

    private val _callElapsedSeconds = MutableStateFlow(0L)
    val callElapsedSeconds: StateFlow<Long> = _callElapsedSeconds.asStateFlow()

    private val _isCallScreenExpanded = MutableStateFlow(false)
    val isCallScreenExpanded: StateFlow<Boolean> = _isCallScreenExpanded.asStateFlow()

    private val _isBackingUp = MutableStateFlow(false)
    val isBackingUp: StateFlow<Boolean> = _isBackingUp.asStateFlow()

    private val _isBootstrapped = MutableStateFlow(false)
    val isBootstrapped: StateFlow<Boolean> = _isBootstrapped.asStateFlow()

    private var pillDismissJob: Job? = null
    private var callTickerJob: Job? = null

    private val _safetyFingerprint = MutableStateFlow("Generating key...")
    val safetyFingerprint: StateFlow<String> = _safetyFingerprint.asStateFlow()

    private val _phoneLookupState = MutableStateFlow<PhoneLookupState>(PhoneLookupState.Idle)
    val phoneLookupState: StateFlow<PhoneLookupState> = _phoneLookupState.asStateFlow()

    private val _isSavingPhone = MutableStateFlow(false)
    val isSavingPhone: StateFlow<Boolean> = _isSavingPhone.asStateFlow()

    val pendingOutboxCount: StateFlow<Int> = repository.observePendingOutboxCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val userProfile: StateFlow<UiState<UserProfile?>> = _isBootstrapped
        .flatMapLatest { ready ->
            if (!ready) flowOf(UiState.Loading)
            else repository.observeUserProfile()
                .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
                .catch { error -> emit(unwrapToError(error, "Unable to load profile")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val conversations: StateFlow<UiState<List<DecryptedConversation>>> = _isBootstrapped
        .flatMapLatest { ready ->
            if (!ready) flowOf(UiState.Loading)
            else repository.observeConversations()
                .map<List<DecryptedConversation>, UiState<List<DecryptedConversation>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapToError(error, "Unable to load encrypted chats")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val directory: StateFlow<UiState<List<DirectoryEntry>>> = _isBootstrapped
        .flatMapLatest { ready ->
            if (!ready) flowOf(UiState.Loading)
            else repository.observeDirectory()
                .map<List<DirectoryEntry>, UiState<List<DirectoryEntry>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapToError(error, "Unable to load directory")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val statusUpdates: StateFlow<UiState<List<DecryptedStatus>>> = _isBootstrapped
        .flatMapLatest { ready ->
            if (!ready) flowOf(UiState.Loading)
            else repository.observeStatusUpdates()
                .map<List<DecryptedStatus>, UiState<List<DecryptedStatus>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapToError(error, "Unable to load status updates")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val callLogs: StateFlow<UiState<List<CallLog>>> = _isBootstrapped
        .flatMapLatest { ready ->
            if (!ready) flowOf(UiState.Loading)
            else repository.observeCallLogs()
                .map<List<CallLog>, UiState<List<CallLog>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapToError(error, "Unable to load call history")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val linkedDevices: StateFlow<UiState<List<LinkedDevice>>> = _isBootstrapped
        .flatMapLatest { ready ->
            if (!ready) flowOf(UiState.Loading)
            else repository.observeLinkedDevices()
                .map<List<LinkedDevice>, UiState<List<LinkedDevice>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapToError(error, "Unable to load devices")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val cloudBackups: StateFlow<UiState<List<CloudBackup>>> = _isBootstrapped
        .flatMapLatest { ready ->
            if (!ready) flowOf(UiState.Loading)
            else repository.observeCloudBackups()
                .map<List<CloudBackup>, UiState<List<CloudBackup>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapToError(error, "Unable to load backups")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeMessages: StateFlow<UiState<List<DecryptedMessage>>> = _selectedConversation
        .flatMapLatest { conv ->
            if (conv == null) flowOf(UiState.Success(emptyList()))
            else repository.observeMessages(conv)
                .map<List<DecryptedMessage>, UiState<List<DecryptedMessage>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapToError(error, "Unable to decrypt conversation")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    init {
        bootstrapAccount()
    }

    private fun bootstrapAccount() {
        viewModelScope.launch {
            val fp = withContext(Dispatchers.IO) {
                repository.getSafetyFingerprint()
            }
            _safetyFingerprint.value = fp
            val res = repository.ensureUserBootstrapped(
                displayName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl,
                selectedTheme = localPrefs.value.themePreset.id
            )
            _isBootstrapped.value = true
            if (res.isSuccess) {
                showPillBanner(
                    title = "Keys Verified",
                    subtitle = "AES-256-GCM active · ${fp.take(9)}",
                    kind = PillBannerKind.ENCRYPTED
                )
            } else {
                showPillBanner(
                    title = "Offline Cache Ready",
                    subtitle = "Will sync when connected",
                    kind = PillBannerKind.OFFLINE
                )
            }
        }
    }

    fun selectConversation(conversation: DecryptedConversation?) {
        _selectedConversation.value = conversation
    }

    fun getSafetyNumberFor(peerFingerprint: String): String =
        repository.combinedSafetyNumber(peerFingerprint)

    fun showPillBanner(title: String, subtitle: String, kind: PillBannerKind, durationMs: Long = 3200L) {
        pillDismissJob?.cancel()
        _pillBanner.value = DynamicPillBanner(title, subtitle, kind)
        pillDismissJob = viewModelScope.launch {
            delay(durationMs)
            _pillBanner.value = null
        }
    }

    fun dismissPillBanner() {
        pillDismissJob?.cancel()
        _pillBanner.value = null
    }

    fun sendMessage(
        plaintext: String,
        messageType: String = "TEXT",
        mediaBase64: String? = null,
        replyTo: DecryptedMessage? = null
    ) {
        val conv = _selectedConversation.value ?: return
        val senderName = (userProfile.value as? UiState.Success)?.data?.displayName ?: initialDisplayName
        val offlineMode = localPrefs.value.offlineQueueMode
        viewModelScope.launch {
            val res = repository.sendMessage(
                conversation = conv,
                senderName = senderName,
                plaintext = plaintext,
                messageType = messageType,
                mediaBase64 = mediaBase64,
                replyTo = replyTo,
                offlineMode = offlineMode
            )
            if (offlineMode || res.isFailure) {
                showPillBanner(
                    title = "Queued Offline",
                    subtitle = "Saved encrypted in outbox",
                    kind = PillBannerKind.OFFLINE
                )
            }
        }
    }

    fun flushOutboxNow() {
        val convList = (conversations.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            val res = repository.flushOfflineOutbox(convList)
            val count = res.getOrDefault(0)
            showPillBanner(
                title = if (count > 0) "Synced $count Messages" else "Outbox Up to Date",
                subtitle = "All local items encrypted & delivered",
                kind = PillBannerKind.ENCRYPTED
            )
        }
    }

    fun createConversation(
        title: String,
        groupChat: Boolean,
        avatarAccent: String,
        selectedPeers: List<DirectoryEntry>,
        peerPhoneNumber: String? = null,
        onCreated: (String) -> Unit = {}
    ) {
        val myName = (userProfile.value as? UiState.Success)?.data?.displayName ?: initialDisplayName
        viewModelScope.launch {
            val res = repository.createConversation(
                title = title,
                groupChat = groupChat,
                avatarAccent = avatarAccent,
                selectedPeers = selectedPeers,
                myDisplayName = myName,
                peerPhoneNumber = peerPhoneNumber
            )
            res.onSuccess { convId ->
                showPillBanner(
                    title = if (groupChat) "Group Encrypted" else "Chat Created",
                    subtitle = peerPhoneNumber?.let { PhoneUtils.formatPretty(it) } ?: "Session keys wrapped via RSA-OAEP",
                    kind = PillBannerKind.ENCRYPTED
                )
                onCreated(convId)
            }.onFailure {
                showPillBanner("Could not create chat", "Check connection and retry", PillBannerKind.OFFLINE)
            }
        }
    }

    fun lookupByPhone(e164Phone: String) {
        if (!PhoneUtils.isValidE164(e164Phone)) {
            _phoneLookupState.value = PhoneLookupState.Error("Enter a valid phone number with country code.")
            return
        }
        viewModelScope.launch {
            _phoneLookupState.value = PhoneLookupState.Searching
            val res = repository.lookupUserByPhone(e164Phone)
            res.onSuccess { entry ->
                _phoneLookupState.value = if (entry != null) {
                    PhoneLookupState.Found(entry, isSelf = entry.userId == currentUserId)
                } else {
                    PhoneLookupState.NotFound(e164Phone)
                }
            }.onFailure { err ->
                _phoneLookupState.value = PhoneLookupState.Error(
                    err.localizedMessage ?: "Could not search phone directory."
                )
            }
        }
    }

    fun resetPhoneLookup() {
        _phoneLookupState.value = PhoneLookupState.Idle
    }

    fun startChatWithPhoneEntry(entry: PhoneDirectoryEntry, onOpened: () -> Unit = {}) {
        val existingList = (conversations.value as? UiState.Success)?.data.orEmpty()
        val existing = existingList.firstOrNull { conv ->
            !conv.groupChat && conv.memberUids.contains(entry.userId) && (entry.userId != currentUserId || conv.memberUids.size == 1)
        }
        if (existing != null) {
            _selectedConversation.value = existing
            resetPhoneLookup()
            onOpened()
            return
        }
        val peerDir = DirectoryEntry(
            userId = entry.userId,
            displayName = entry.displayName,
            photoUrl = entry.photoUrl,
            phoneNumber = entry.phoneNumber,
            presenceIndicator = entry.presenceIndicator,
            publicKey = entry.publicKey,
            safetyFingerprint = entry.safetyFingerprint
        )
        createConversation(
            title = entry.displayName,
            groupChat = false,
            avatarAccent = "#25D366",
            selectedPeers = if (entry.userId == currentUserId) emptyList() else listOf(peerDir),
            peerPhoneNumber = entry.phoneNumber,
            onCreated = { convId ->
                val found = (conversations.value as? UiState.Success)?.data?.firstOrNull { it.id == convId }
                if (found != null) {
                    _selectedConversation.value = found
                }
                resetPhoneLookup()
                onOpened()
            }
        )
    }

    fun startPrivateThreadForUnregisteredPhone(e164Phone: String, nickname: String, onOpened: () -> Unit = {}) {
        val pretty = PhoneUtils.formatPretty(e164Phone)
        val title = nickname.trim().ifBlank { pretty }
        createConversation(
            title = title,
            groupChat = false,
            avatarAccent = "#007AFF",
            selectedPeers = emptyList(),
            peerPhoneNumber = e164Phone,
            onCreated = { convId ->
                val found = (conversations.value as? UiState.Success)?.data?.firstOrNull { it.id == convId }
                if (found != null) {
                    _selectedConversation.value = found
                }
                resetPhoneLookup()
                onOpened()
            }
        )
    }

    fun saveMyPhoneNumber(e164Phone: String, onResult: (Result<Unit>) -> Unit = {}) {
        if (_isSavingPhone.value) return
        val profile = (userProfile.value as? UiState.Success)?.data
        viewModelScope.launch {
            _isSavingPhone.value = true
            val res = repository.saveMyPhoneNumber(
                e164Phone = e164Phone,
                displayName = profile?.displayName ?: initialDisplayName,
                photoUrl = profile?.photoUrl ?: initialPhotoUrl,
                presenceIndicator = profile?.presenceIndicator ?: "ONLINE",
                previousPhone = profile?.phoneNumber
            )
            _isSavingPhone.value = false
            res.onSuccess {
                showPillBanner(
                    title = "Phone Number Saved",
                    subtitle = PhoneUtils.formatPretty(e164Phone),
                    kind = PillBannerKind.ENCRYPTED
                )
            }.onFailure { err ->
                showPillBanner(
                    title = "Could Not Save Number",
                    subtitle = err.localizedMessage ?: "Try another number",
                    kind = PillBannerKind.OFFLINE
                )
            }
            onResult(res)
        }
    }

    fun toggleReaction(message: DecryptedMessage, emoji: String) {
        viewModelScope.launch {
            repository.addReaction(message.conversationId, message.id, message.reactions, emoji)
        }
    }

    fun markMessageReadIfNeeded(message: DecryptedMessage) {
        if (message.isFromMe || message.isPendingLocal || message.deliveryState == "READ") return
        val receiptsEnabled = (userProfile.value as? UiState.Success)?.data?.readReceiptsEnabled ?: true
        if (!receiptsEnabled) return
        viewModelScope.launch {
            repository.markMessageRead(message.conversationId, message.id)
        }
    }

    fun postStatus(text: String, accentHex: String, mediaBase64: String? = null) {
        val profile = (userProfile.value as? UiState.Success)?.data
        val peers = (directory.value as? UiState.Success)?.data.orEmpty().map { it.userId }
        viewModelScope.launch {
            val res = repository.postStatusUpdate(
                authorName = profile?.displayName ?: initialDisplayName,
                authorPhotoUrl = profile?.photoUrl ?: initialPhotoUrl,
                text = text,
                accentHex = accentHex,
                viewerPeerUids = peers,
                mediaBase64 = mediaBase64
            )
            if (res.isSuccess) {
                showPillBanner("Status Posted", "Encrypted for ${peers.size + 1} viewers", PillBannerKind.ENCRYPTED)
            }
        }
    }

    fun markStatusViewed(statusId: String) {
        viewModelScope.launch {
            repository.markStatusViewed(statusId)
        }
    }

    fun startCall(peerName: String, participantUids: List<String>, callType: String) {
        val callerName = (userProfile.value as? UiState.Success)?.data?.displayName ?: initialDisplayName
        viewModelScope.launch {
            val res = repository.startCallLog(callerName, participantUids, peerName, callType)
            val (callId, keyHash) = res.getOrDefault("local_${System.currentTimeMillis()}" to _safetyFingerprint.value.take(19))
            _activeCall.value = ActiveCallSession(
                callId = callId,
                peerName = peerName,
                callType = callType,
                participantUids = participantUids,
                encryptionKeyHash = keyHash,
                callState = "ACTIVE",
                startedAtMs = System.currentTimeMillis(),
                cameraEnabled = callType == "VIDEO"
            )
            _callElapsedSeconds.value = 0L
            _isCallScreenExpanded.value = true
            startCallTicker()
        }
    }

    fun toggleCallExpanded(expanded: Boolean) {
        _isCallScreenExpanded.value = expanded
    }

    fun toggleCallMute() {
        _activeCall.value = _activeCall.value?.let { it.copy(muted = !it.muted) }
    }

    fun toggleCallSpeaker() {
        _activeCall.value = _activeCall.value?.let { it.copy(speakerOn = !it.speakerOn) }
    }

    fun toggleCallCamera() {
        _activeCall.value = _activeCall.value?.let { it.copy(cameraEnabled = !it.cameraEnabled) }
    }

    fun endActiveCall() {
        val session = _activeCall.value ?: return
        val elapsed = _callElapsedSeconds.value
        callTickerJob?.cancel()
        _activeCall.value = null
        _isCallScreenExpanded.value = false
        _callElapsedSeconds.value = 0L
        viewModelScope.launch {
            if (!session.callId.startsWith("local_")) {
                repository.endCallLog(session.callId, elapsed)
            }
            showPillBanner("Call Ended", "E2EE session cleared · ${com.example.util.MediaHelper.formatDuration(elapsed)}", PillBannerKind.CALL)
        }
    }

    private fun startCallTicker() {
        callTickerJob?.cancel()
        callTickerJob = viewModelScope.launch {
            while (_activeCall.value != null) {
                delay(1000L)
                _callElapsedSeconds.value += 1L
            }
        }
    }

    fun setTheme(preset: ChatifyThemePreset) {
        viewModelScope.launch {
            preferencesManager.setTheme(preset)
            repository.updateThemePreference(preset.id)
            showPillBanner(preset.displayName, "Theme updated across app", PillBannerKind.INFO)
        }
    }

    fun setPresence(indicator: PresenceIndicator, customNote: String) {
        val phone = (userProfile.value as? UiState.Success)?.data?.phoneNumber
        viewModelScope.launch {
            val res = repository.updatePresence(indicator.code, customNote, phone)
            if (res.isSuccess) {
                showPillBanner("Status · ${indicator.label}", customNote.ifBlank { indicator.description }, PillBannerKind.INFO)
            }
        }
    }

    fun setPrivacy(readReceipts: Boolean, lastSeenVisible: Boolean, backupEnabled: Boolean) {
        viewModelScope.launch {
            repository.updatePrivacyPreferences(readReceipts, lastSeenVisible, backupEnabled)
        }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setHapticsEnabled(enabled) }
    }

    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setNotificationsEnabled(enabled) }
    }

    fun setOfflineQueueMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setOfflineQueueMode(enabled)
            if (!enabled) {
                flushOutboxNow()
            } else {
                showPillBanner("Offline Mode On", "Outgoing messages queue locally", PillBannerKind.OFFLINE)
            }
        }
    }

    fun setWallpaperEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setShowWallpaper(enabled) }
    }

    fun runEncryptedBackup() {
        if (_isBackingUp.value) return
        viewModelScope.launch {
            _isBackingUp.value = true
            showPillBanner("Backing Up...", "Encrypting local vault with AES-256-GCM", PillBannerKind.BACKUP, 5000L)
            val res = repository.createEncryptedBackup()
            _isBackingUp.value = false
            res.onSuccess { bk ->
                showPillBanner(
                    "Backup Complete",
                    "${bk.messageCount} messages secured · AES-256-GCM",
                    PillBannerKind.ENCRYPTED
                )
            }.onFailure {
                showPillBanner("Backup Paused", "Could not reach cloud vault", PillBannerKind.OFFLINE)
            }
        }
    }

    fun revokeDevice(deviceId: String) {
        viewModelScope.launch {
            repository.revokeLinkedDevice(deviceId)
            showPillBanner("Device Unlinked", "Encryption keys rotated", PillBannerKind.ENCRYPTED)
        }
    }

    suspend fun clearBeforeSignOut() {
        callTickerJob?.cancel()
        pillDismissJob?.cancel()
        repository.clearLocalCache()
    }

    private fun <T> unwrapToError(error: Throwable, fallback: String): UiState<T> {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        return UiState.Error(rootError.localizedMessage ?: fallback)
    }

    override fun onCleared() {
        super.onCleared()
        callTickerJob?.cancel()
        pillDismissJob?.cancel()
    }
}
