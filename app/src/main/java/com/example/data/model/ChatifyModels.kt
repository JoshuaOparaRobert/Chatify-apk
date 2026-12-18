package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val phoneNumber: String? = null,
    val photoUrl: String? = null,
    val presenceIndicator: String = "ONLINE",
    val customStatusText: String? = null,
    val selectedTheme: String = "obsidian_emerald",
    val readReceiptsEnabled: Boolean = true,
    val lastSeenVisible: Boolean = true,
    val backupEnabled: Boolean = true,
    val publicKey: String = "",
    val safetyFingerprint: String = "",
    val lastBackupAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val phoneNumber: String? = null,
    val presenceIndicator: String = "ONLINE",
    val customStatusText: String? = null,
    val publicKey: String = "",
    val safetyFingerprint: String = "",
    val discoverable: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PhoneDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val phoneNumber: String = "",
    val presenceIndicator: String = "ONLINE",
    val publicKey: String = "",
    val safetyFingerprint: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LinkedDevice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "",
    val platform: String = "Android",
    val keyFingerprint: String = "",
    val active: Boolean = true,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBackup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationCount: Long = 0L,
    val messageCount: Long = 0L,
    val encryptionAlgorithm: String = "AES-256-GCM",
    val encryptedDigest: String = "",
    val sizeBytes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val groupChat: Boolean = false,
    val title: String = "",
    val avatarAccent: String = "#10B981",
    val peerPhoneNumber: String? = null,
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val memberWrappedKeys: Map<String, String> = emptyMap(),
    val lastMessageCiphertext: String? = null,
    val lastMessageIv: String? = null,
    val lastMessageSenderId: String? = null,
    val lastMessageType: String = "TEXT",
    val lastMessageAt: Timestamp? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val messageType: String = "TEXT",
    val ciphertext: String = "",
    val iv: String = "",
    val mediaCiphertext: String? = null,
    val mediaIv: String? = null,
    val replyToId: String? = null,
    val replyPreviewCiphertext: String? = null,
    val replyPreviewIv: String? = null,
    val deliveryState: String = "SENT",
    val reactions: Map<String, String> = emptyMap(),
    val edited: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StatusUpdate(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String? = null,
    val viewerUids: List<String> = emptyList(),
    val viewedByUids: List<String> = emptyList(),
    val ciphertext: String = "",
    val iv: String = "",
    val mediaCiphertext: String? = null,
    val mediaIv: String? = null,
    val accentHex: String = "#10B981",
    val mediaType: String = "TEXT",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallLog(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val participantUids: List<String> = emptyList(),
    val conversationTitle: String = "",
    val callType: String = "VOICE",
    val callState: String = "RINGING",
    val durationSeconds: Long = 0L,
    val encryptionKeyHash: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Decrypted UI domain projections
data class DecryptedConversation(
    val id: String,
    val title: String,
    val groupChat: Boolean,
    val avatarAccent: String,
    val peerPhoneNumber: String? = null,
    val memberUids: List<String>,
    val adminUids: List<String>,
    val memberNames: Map<String, String>,
    val memberWrappedKeys: Map<String, String>,
    val lastMessagePreview: String,
    val lastMessageSenderId: String,
    val lastMessageType: String,
    val lastMessageTimeMs: Long,
    val pendingOutboxCount: Int = 0
)

data class DecryptedMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val messageType: String,
    val text: String,
    val mediaBase64: String? = null,
    val replyToId: String? = null,
    val replyPreviewText: String? = null,
    val deliveryState: String,
    val reactions: Map<String, String> = emptyMap(),
    val edited: Boolean = false,
    val createdAtMs: Long,
    val isPendingLocal: Boolean = false,
    val isFromMe: Boolean = false,
    val detectedUrl: String? = null
)

data class DecryptedStatus(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorPhotoUrl: String?,
    val text: String,
    val mediaBase64: String?,
    val accentHex: String,
    val mediaType: String,
    val isViewedByMe: Boolean,
    val viewerCount: Int,
    val createdAtMs: Long
)

data class ActiveCallSession(
    val callId: String,
    val peerName: String,
    val callType: String,
    val participantUids: List<String>,
    val encryptionKeyHash: String,
    val callState: String,
    val startedAtMs: Long,
    val muted: Boolean = false,
    val speakerOn: Boolean = true,
    val cameraEnabled: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
