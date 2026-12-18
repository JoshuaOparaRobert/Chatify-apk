package com.example.data.repository

import android.os.Build
import com.example.data.local.CachedConversationEntity
import com.example.data.local.CachedMessageEntity
import com.example.data.local.ChatifyDao
import com.example.data.local.PendingOutboxEntity
import com.example.data.model.CallLog
import com.example.data.model.ChatMessage
import com.example.data.model.CloudBackup
import com.example.data.model.Conversation
import com.example.data.model.DecryptedConversation
import com.example.data.model.DecryptedMessage
import com.example.data.model.DecryptedStatus
import com.example.data.model.DirectoryEntry
import com.example.data.model.LinkedDevice
import com.example.data.model.PhoneDirectoryEntry
import com.example.data.model.StatusUpdate
import com.example.data.model.UserProfile
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.security.CryptoManager
import com.example.util.MediaHelper
import com.example.util.PhoneUtils
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.tasks.await
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.SecretKey

class ChatifyRepository(
    private val db: FirebaseFirestore,
    private val dao: ChatifyDao,
    private val currentUserId: String
) {
    private val auth = Firebase.auth
    private val crypto = CryptoManager(currentUserId)
    private val sessionKeyCache = ConcurrentHashMap<String, SecretKey>()

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == currentUserId) { "Signed-in account changed; refusing cross-user access." }
        return uid
    }

    fun getSafetyFingerprint(): String = crypto.getIdentityKeyInfo().safetyFingerprint

    fun combinedSafetyNumber(peerFingerprint: String): String =
        crypto.combinedSafetyNumber(peerFingerprint)

    fun observePendingOutboxCount(): Flow<Int> =
        dao.observePendingOutbox().map { it.size }

    fun observeLocalConversationsFallback(): Flow<List<CachedConversationEntity>> =
        dao.observeConversations()

    private fun resolveConversationKey(conversation: Conversation): SecretKey {
        sessionKeyCache[conversation.id]?.let { return it }
        val wrapped = conversation.memberWrappedKeys[currentUserId]
        val unwrapped = wrapped?.let { crypto.unwrapConversationKey(it) }
        val resolved = unwrapped ?: crypto.deriveScopedKey("conv:${conversation.id}")
        sessionKeyCache[conversation.id] = resolved
        return resolved
    }

    private fun resolveConversationKeyById(conversationId: String, wrappedMap: Map<String, String>): SecretKey {
        sessionKeyCache[conversationId]?.let { return it }
        val wrapped = wrappedMap[currentUserId]
        val unwrapped = wrapped?.let { crypto.unwrapConversationKey(it) }
        val resolved = unwrapped ?: crypto.deriveScopedKey("conv:$conversationId")
        sessionKeyCache[conversationId] = resolved
        return resolved
    }

    private fun statusScopeKey(statusId: String, authorId: String): SecretKey =
        crypto.deriveScopedKey("status:$authorId:$statusId")

    // --- 1. Bootstrap User Profile, Directory Entry & Current Linked Device ---
    suspend fun ensureUserBootstrapped(
        displayName: String,
        email: String?,
        photoUrl: String?,
        selectedTheme: String
    ): Result<Unit> = runFirestoreWrite(OperationType.WRITE, "users/$currentUserId") {
        val uid = requireUserId()
        val identity = crypto.getIdentityKeyInfo()
        val safeName = displayName.trim().ifBlank { "Chatify User" }.take(80)
        val userRef = db.collection("users").document(uid)
        val snapshot = userRef.get().await()

        if (!snapshot.exists()) {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to safeName,
                "presenceIndicator" to "ONLINE",
                "customStatusText" to "Available on Chatify",
                "selectedTheme" to selectedTheme,
                "readReceiptsEnabled" to true,
                "lastSeenVisible" to true,
                "backupEnabled" to true,
                "publicKey" to identity.publicKeyBase64,
                "safetyFingerprint" to identity.safetyFingerprint,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            email?.take(160)?.takeIf { it.isNotBlank() }?.let { payload["email"] = it }
            photoUrl?.take(500)?.takeIf { it.isNotBlank() }?.let { payload["photoUrl"] = it }
            userRef.set(payload).await()
        } else {
            val updatePayload = mutableMapOf<String, Any>(
                "publicKey" to identity.publicKeyBase64,
                "safetyFingerprint" to identity.safetyFingerprint,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            photoUrl?.take(500)?.takeIf { it.isNotBlank() }?.let { updatePayload["photoUrl"] = it }
            userRef.update(updatePayload).await()
        }

        val dirRef = db.collection("directory").document(uid)
        val dirSnap = dirRef.get().await()
        if (!dirSnap.exists()) {
            val dirPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to safeName,
                "presenceIndicator" to "ONLINE",
                "customStatusText" to "Available on Chatify",
                "publicKey" to identity.publicKeyBase64,
                "safetyFingerprint" to identity.safetyFingerprint,
                "discoverable" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            photoUrl?.take(500)?.takeIf { it.isNotBlank() }?.let { dirPayload["photoUrl"] = it }
            dirRef.set(dirPayload).await()
        } else {
            val dirUpdate = mutableMapOf<String, Any>(
                "publicKey" to identity.publicKeyBase64,
                "safetyFingerprint" to identity.safetyFingerprint,
                "discoverable" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            photoUrl?.take(500)?.takeIf { it.isNotBlank() }?.let { dirUpdate["photoUrl"] = it }
            dirRef.update(dirUpdate).await()
        }

        // Register current device session
        val deviceId = "android_${Build.MODEL.filter { it.isLetterOrDigit() }.take(24)}_${uid.take(6)}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val deviceRef = userRef.collection("devices").document(deviceId)
        val devSnap = deviceRef.get().await()
        val devName = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
            .trim()
            .ifBlank { "Android Device" }
            .take(80)
        val platformLabel = "Android ${Build.VERSION.RELEASE}".trim().ifBlank { "Android" }.take(40)
        if (!devSnap.exists()) {
            deviceRef.set(
                mapOf(
                    "userId" to uid,
                    "deviceName" to devName,
                    "platform" to platformLabel,
                    "keyFingerprint" to identity.safetyFingerprint.take(19),
                    "active" to true,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            deviceRef.update(
                mapOf(
                    "active" to true,
                    "lastActiveAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        // Ensure the user has a private encrypted "Saved Notes" vault conversation on first launch.
        // Query via memberUids instead of direct .get() on a missing doc, which rules reject.
        val convId = "vault_$uid"
        val userConversations = db.collection("conversations")
            .whereArrayContains("memberUids", uid)
            .get()
            .await()
        val hasVault = userConversations.documents.any { it.id == convId }
        if (!hasVault) {
            val aesKey = crypto.generateConversationKey()
            val wrapped = runCatching { crypto.wrapKeyForMember(aesKey, identity.publicKeyBase64) }
                .getOrElse { "" }
            val welcomeEnc = crypto.encryptText(
                "Welcome to Chatify. Messages here are encrypted end-to-end with AES-256-GCM before leaving your device.",
                aesKey
            )
            sessionKeyCache[convId] = aesKey
            val convPayload = mapOf(
                "groupChat" to false,
                "title" to "Encrypted Vault (You)",
                "avatarAccent" to "#10B981",
                "memberUids" to listOf(uid),
                "adminUids" to listOf(uid),
                "memberNames" to mapOf(uid to safeName),
                "memberWrappedKeys" to mapOf(uid to wrapped),
                "lastMessageCiphertext" to welcomeEnc.ciphertext,
                "lastMessageIv" to welcomeEnc.iv,
                "lastMessageSenderId" to uid,
                "lastMessageType" to "TEXT",
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("conversations").document(convId).set(convPayload).await()
            val msgId = "welcome_${uid.take(16)}"
            db.collection("conversations").document(convId).collection("messages").document(msgId)
                .set(
                    mapOf(
                        "conversationId" to convId,
                        "memberUids" to listOf(uid),
                        "senderId" to uid,
                        "senderName" to "Chatify Security",
                        "messageType" to "SYSTEM",
                        "ciphertext" to welcomeEnc.ciphertext,
                        "iv" to welcomeEnc.iv,
                        "deliveryState" to "READ",
                        "edited" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    // --- 2. Observe User Profile, Directory, Linked Devices & Backups ---
    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeDirectory(): Flow<List<DirectoryEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("directory")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId != uid }
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, "directory", uid)
                    throw error
                }
        )
    }

    fun observeLinkedDevices(): Flow<List<LinkedDevice>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/devices"
        emitAll(
            db.collection("users").document(uid).collection("devices")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LinkedDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastActiveAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCloudBackups(): Flow<List<CloudBackup>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/backups"
        emitAll(
            db.collection("users").document(uid).collection("backups")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudBackup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // --- 3. Conversations & Messages (Real-Time + Room Cache + Offline Outbox) ---
    fun observeConversations(): Flow<List<DecryptedConversation>> = flow {
        val uid = requireUserId()
        val remoteFlow = db.collection("conversations")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                handleFlowError(error, OperationType.LIST, "conversations", uid)
                throw error
            }

        emitAll(
            combine(remoteFlow, dao.observePendingOutbox()) { conversations, outbox ->
                val outboxByConv = outbox.groupBy { it.conversationId }
                val decrypted = conversations.map { conv ->
                    val key = resolveConversationKey(conv)
                    val preview = if (!conv.lastMessageCiphertext.isNullOrBlank() && !conv.lastMessageIv.isNullOrBlank()) {
                        crypto.decryptText(conv.lastMessageCiphertext, conv.lastMessageIv, key)
                            ?: "Encrypted message"
                    } else {
                        "End-to-end encrypted chat started"
                    }
                    val lastTimeMs = (conv.lastMessageAt ?: conv.updatedAt ?: conv.createdAt)?.toDate()?.time ?: 0L
                    DecryptedConversation(
                        id = conv.id,
                        title = conv.title,
                        groupChat = conv.groupChat,
                        avatarAccent = conv.avatarAccent,
                        peerPhoneNumber = conv.peerPhoneNumber,
                        memberUids = conv.memberUids,
                        adminUids = conv.adminUids,
                        memberNames = conv.memberNames,
                        memberWrappedKeys = conv.memberWrappedKeys,
                        lastMessagePreview = preview,
                        lastMessageSenderId = conv.lastMessageSenderId ?: "",
                        lastMessageType = conv.lastMessageType,
                        lastMessageTimeMs = lastTimeMs,
                        pendingOutboxCount = outboxByConv[conv.id]?.size ?: 0
                    )
                }.sortedByDescending { it.lastMessageTimeMs }

                dao.upsertConversations(
                    decrypted.map {
                        CachedConversationEntity(
                            conversationId = it.id,
                            title = it.title,
                            groupChat = it.groupChat,
                            avatarAccent = it.avatarAccent,
                            memberUidsCsv = it.memberUids.joinToString(","),
                            lastMessagePreview = it.lastMessagePreview,
                            lastMessageSenderId = it.lastMessageSenderId,
                            lastMessageType = it.lastMessageType,
                            lastMessageTimeMs = it.lastMessageTimeMs
                        )
                    }
                )
                decrypted
            }
        )
    }

    fun observeMessages(conversation: DecryptedConversation): Flow<List<DecryptedMessage>> = flow {
        val uid = requireUserId()
        val key = resolveConversationKeyById(conversation.id, conversation.memberWrappedKeys)
        val path = "conversations/${conversation.id}/messages"
        val remoteFlow = db.collection("conversations")
            .document(conversation.id)
            .collection("messages")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                handleFlowError(error, OperationType.LIST, path, uid)
                throw error
            }

        emitAll(
            combine(remoteFlow, dao.observePendingOutbox()) { remoteMessages, outbox ->
                val decryptedRemote = remoteMessages.map { msg ->
                    val text = crypto.decryptText(msg.ciphertext, msg.iv, key) ?: "[Encrypted message]"
                    val media = if (!msg.mediaCiphertext.isNullOrBlank() && !msg.mediaIv.isNullOrBlank()) {
                        crypto.decryptText(msg.mediaCiphertext, msg.mediaIv, key)
                    } else null
                    val replyText = if (!msg.replyPreviewCiphertext.isNullOrBlank() && !msg.replyPreviewIv.isNullOrBlank()) {
                        crypto.decryptText(msg.replyPreviewCiphertext, msg.replyPreviewIv, key)
                    } else null
                    DecryptedMessage(
                        id = msg.id,
                        conversationId = msg.conversationId,
                        senderId = msg.senderId,
                        senderName = msg.senderName,
                        messageType = msg.messageType,
                        text = text,
                        mediaBase64 = media,
                        replyToId = msg.replyToId,
                        replyPreviewText = replyText,
                        deliveryState = msg.deliveryState,
                        reactions = msg.reactions,
                        edited = msg.edited,
                        createdAtMs = msg.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        isPendingLocal = false,
                        isFromMe = msg.senderId == uid,
                        detectedUrl = MediaHelper.extractFirstUrl(text)
                    )
                }

                dao.upsertMessages(
                    decryptedRemote.map {
                        CachedMessageEntity(
                            messageId = it.id,
                            conversationId = it.conversationId,
                            senderId = it.senderId,
                            senderName = it.senderName,
                            messageType = it.messageType,
                            decryptedText = it.text,
                            mediaBase64 = it.mediaBase64,
                            replyToId = it.replyToId,
                            replyPreviewText = it.replyPreviewText,
                            deliveryState = it.deliveryState,
                            edited = it.edited,
                            createdAtMs = it.createdAtMs,
                            isPendingLocal = false
                        )
                    }
                )

                val localPending = outbox
                    .filter { it.conversationId == conversation.id }
                    .map { pending ->
                        DecryptedMessage(
                            id = pending.clientMessageId,
                            conversationId = pending.conversationId,
                            senderId = pending.senderId,
                            senderName = pending.senderName,
                            messageType = pending.messageType,
                            text = pending.plaintext,
                            mediaBase64 = pending.mediaBase64,
                            replyToId = pending.replyToId,
                            replyPreviewText = pending.replyPreviewText,
                            deliveryState = "PENDING",
                            reactions = emptyMap(),
                            edited = false,
                            createdAtMs = pending.createdAtMs,
                            isPendingLocal = true,
                            isFromMe = true,
                            detectedUrl = MediaHelper.extractFirstUrl(pending.plaintext)
                        )
                    }

                (decryptedRemote + localPending).sortedBy { it.createdAtMs }
            }
        )
    }

    suspend fun createConversation(
        title: String,
        groupChat: Boolean,
        avatarAccent: String,
        selectedPeers: List<DirectoryEntry>,
        myDisplayName: String,
        peerPhoneNumber: String? = null
    ): Result<String> = runFirestoreWrite(OperationType.CREATE, "conversations") {
        val uid = requireUserId()
        val myIdentity = crypto.getIdentityKeyInfo()
        val cleanTitle = title.trim().ifBlank {
            if (groupChat) "Encrypted Group"
            else selectedPeers.firstOrNull()?.displayName
                ?: peerPhoneNumber?.let { PhoneUtils.formatPretty(it) }
                ?: "Private Chat"
        }.take(100)

        val memberUids = (listOf(uid) + selectedPeers.map { it.userId }).distinct().take(50)
        val memberNames = buildMap {
            put(uid, myDisplayName.ifBlank { "You" }.take(80))
            selectedPeers.forEach { put(it.userId, it.displayName.take(80)) }
        }
        val convId = "conv_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val aesKey = crypto.generateConversationKey()
        sessionKeyCache[convId] = aesKey

        val wrappedKeys = buildMap {
            put(uid, runCatching { crypto.wrapKeyForMember(aesKey, myIdentity.publicKeyBase64) }.getOrDefault(""))
            selectedPeers.forEach { peer ->
                val wrapped = runCatching { crypto.wrapKeyForMember(aesKey, peer.publicKey) }.getOrDefault("")
                put(peer.userId, wrapped)
            }
        }

        val initialText = if (groupChat) {
            "Encrypted group created. All messages use AES-256-GCM."
        } else {
            "Messages and calls are end-to-end encrypted. No one outside of this chat can read or listen to them."
        }
        val enc = crypto.encryptText(initialText, aesKey)
        val convRef = db.collection("conversations").document(convId)
        val convPayload = mutableMapOf<String, Any>(
            "groupChat" to groupChat,
            "title" to cleanTitle,
            "avatarAccent" to avatarAccent.take(20),
            "memberUids" to memberUids,
            "adminUids" to listOf(uid),
            "memberNames" to memberNames,
            "memberWrappedKeys" to wrappedKeys,
            "lastMessageCiphertext" to enc.ciphertext,
            "lastMessageIv" to enc.iv,
            "lastMessageSenderId" to uid,
            "lastMessageType" to "SYSTEM",
            "lastMessageAt" to FieldValue.serverTimestamp(),
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        peerPhoneNumber?.takeIf { PhoneUtils.isValidE164(it) }?.let {
            convPayload["peerPhoneNumber"] = it
        }
        convRef.set(convPayload).await()

        val sysMsgId = "sys_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        convRef.collection("messages").document(sysMsgId).set(
            mapOf(
                "conversationId" to convId,
                "memberUids" to memberUids,
                "senderId" to uid,
                "senderName" to "Chatify Security",
                "messageType" to "SYSTEM",
                "ciphertext" to enc.ciphertext,
                "iv" to enc.iv,
                "deliveryState" to "SENT",
                "edited" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        convId
    }

    suspend fun sendMessage(
        conversation: DecryptedConversation,
        senderName: String,
        plaintext: String,
        messageType: String = "TEXT",
        mediaBase64: String? = null,
        replyTo: DecryptedMessage? = null,
        offlineMode: Boolean = false
    ): Result<Unit> {
        val cleanText = plaintext.trim().ifBlank {
            when (messageType) {
                "IMAGE" -> "Encrypted photo"
                "VOICE" -> "Encrypted voice note"
                else -> ""
            }
        }.take(4000)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Message cannot be empty"))

        val clientMsgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val safeSenderName = senderName.ifBlank { "You" }.take(80)
        val detectedType = if (messageType == "TEXT" && MediaHelper.extractFirstUrl(cleanText) != null) "LINK" else messageType

        if (offlineMode) {
            dao.enqueueOutbox(
                PendingOutboxEntity(
                    clientMessageId = clientMsgId,
                    conversationId = conversation.id,
                    memberUidsCsv = conversation.memberUids.joinToString(","),
                    senderId = currentUserId,
                    senderName = safeSenderName,
                    messageType = detectedType,
                    plaintext = cleanText,
                    mediaBase64 = mediaBase64,
                    replyToId = replyTo?.id,
                    replyPreviewText = replyTo?.text?.take(120),
                    createdAtMs = System.currentTimeMillis()
                )
            )
            return Result.success(Unit)
        }

        val result = runFirestoreWrite(OperationType.CREATE, "conversations/${conversation.id}/messages/$clientMsgId") {
            val uid = requireUserId()
            val key = resolveConversationKeyById(conversation.id, conversation.memberWrappedKeys)
            val encryptedText = crypto.encryptText(cleanText, key)
            val payload = mutableMapOf<String, Any>(
                "conversationId" to conversation.id,
                "memberUids" to conversation.memberUids,
                "senderId" to uid,
                "senderName" to safeSenderName,
                "messageType" to detectedType,
                "ciphertext" to encryptedText.ciphertext,
                "iv" to encryptedText.iv,
                "deliveryState" to "SENT",
                "edited" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (!mediaBase64.isNullOrBlank()) {
                val encMedia = crypto.encryptText(mediaBase64, key)
                payload["mediaCiphertext"] = encMedia.ciphertext
                payload["mediaIv"] = encMedia.iv
            }
            if (replyTo != null) {
                val encReply = crypto.encryptText(replyTo.text.take(120), key)
                payload["replyToId"] = replyTo.id.take(128)
                payload["replyPreviewCiphertext"] = encReply.ciphertext
                payload["replyPreviewIv"] = encReply.iv
            }

            val convRef = db.collection("conversations").document(conversation.id)
            val msgRef = convRef.collection("messages").document(clientMsgId)
            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                convRef,
                mapOf(
                    "lastMessageCiphertext" to encryptedText.ciphertext,
                    "lastMessageIv" to encryptedText.iv,
                    "lastMessageSenderId" to uid,
                    "lastMessageType" to detectedType,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }

        // If network write failed, persist to Room offline outbox queue automatically!
        if (result.isFailure) {
            dao.enqueueOutbox(
                PendingOutboxEntity(
                    clientMessageId = clientMsgId,
                    conversationId = conversation.id,
                    memberUidsCsv = conversation.memberUids.joinToString(","),
                    senderId = currentUserId,
                    senderName = safeSenderName,
                    messageType = detectedType,
                    plaintext = cleanText,
                    mediaBase64 = mediaBase64,
                    replyToId = replyTo?.id,
                    replyPreviewText = replyTo?.text?.take(120),
                    createdAtMs = System.currentTimeMillis()
                )
            )
        }
        return result.map { }
    }

    suspend fun flushOfflineOutbox(conversations: List<DecryptedConversation>): Result<Int> {
        val pendingItems = dao.getPendingOutboxSnapshot()
        if (pendingItems.isEmpty()) return Result.success(0)
        var syncedCount = 0
        for (item in pendingItems) {
            val conv = conversations.firstOrNull { it.id == item.conversationId } ?: continue
            val sendRes = sendMessage(
                conversation = conv,
                senderName = item.senderName,
                plaintext = item.plaintext,
                messageType = item.messageType,
                mediaBase64 = item.mediaBase64,
                offlineMode = false
            )
            if (sendRes.isSuccess) {
                dao.removeOutbox(item.clientMessageId)
                syncedCount++
            }
        }
        return Result.success(syncedCount)
    }

    suspend fun markMessageRead(conversationId: String, messageId: String): Result<Unit> =
        runFirestoreWrite(OperationType.UPDATE, "conversations/$conversationId/messages/$messageId") {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update("deliveryState", "READ")
                .await()
        }

    suspend fun addReaction(
        conversationId: String,
        messageId: String,
        currentReactions: Map<String, String>,
        emoji: String
    ): Result<Unit> =
        runFirestoreWrite(OperationType.UPDATE, "conversations/$conversationId/messages/$messageId") {
            val uid = requireUserId()
            val updated = currentReactions.toMutableMap()
            if (updated[uid] == emoji) updated.remove(uid) else updated[uid] = emoji
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update("reactions", updated)
                .await()
        }

    // --- 4. Encrypted Status Updates ---
    fun observeStatusUpdates(): Flow<List<DecryptedStatus>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("statusUpdates")
                .whereArrayContains("viewerUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { item ->
                            val key = statusScopeKey(item.id, item.authorId)
                            val text = crypto.decryptText(item.ciphertext, item.iv, key) ?: "Encrypted status"
                            val media = if (!item.mediaCiphertext.isNullOrBlank() && !item.mediaIv.isNullOrBlank()) {
                                crypto.decryptText(item.mediaCiphertext, item.mediaIv, key)
                            } else null
                            DecryptedStatus(
                                id = item.id,
                                authorId = item.authorId,
                                authorName = item.authorName,
                                authorPhotoUrl = item.authorPhotoUrl,
                                text = text,
                                mediaBase64 = media,
                                accentHex = item.accentHex,
                                mediaType = item.mediaType,
                                isViewedByMe = uid in item.viewedByUids,
                                viewerCount = item.viewedByUids.size,
                                createdAtMs = item.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                            )
                        }
                        .sortedByDescending { it.createdAtMs }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, "statusUpdates", uid)
                    throw error
                }
        )
    }

    suspend fun postStatusUpdate(
        authorName: String,
        authorPhotoUrl: String?,
        text: String,
        accentHex: String,
        viewerPeerUids: List<String>,
        mediaBase64: String? = null
    ): Result<Unit> = runFirestoreWrite(OperationType.CREATE, "statusUpdates") {
        val uid = requireUserId()
        val cleanText = text.trim().ifBlank { "Shared an encrypted moment" }.take(280)
        val statusId = "st_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val viewers = (listOf(uid) + viewerPeerUids).distinct().take(50)
        val key = statusScopeKey(statusId, uid)
        val enc = crypto.encryptText(cleanText, key)
        val payload = mutableMapOf<String, Any>(
            "authorId" to uid,
            "authorName" to authorName.ifBlank { "Chatify User" }.take(80),
            "viewerUids" to viewers,
            "viewedByUids" to listOf(uid),
            "ciphertext" to enc.ciphertext,
            "iv" to enc.iv,
            "accentHex" to accentHex.take(20),
            "mediaType" to if (!mediaBase64.isNullOrBlank()) "IMAGE" else "TEXT",
            "createdAt" to FieldValue.serverTimestamp()
        )
        authorPhotoUrl?.take(500)?.takeIf { it.isNotBlank() }?.let { payload["authorPhotoUrl"] = it }
        if (!mediaBase64.isNullOrBlank()) {
            val encMedia = crypto.encryptText(mediaBase64, key)
            payload["mediaCiphertext"] = encMedia.ciphertext
            payload["mediaIv"] = encMedia.iv
        }
        db.collection("statusUpdates").document(statusId).set(payload).await()
    }

    suspend fun markStatusViewed(statusId: String): Result<Unit> =
        runFirestoreWrite(OperationType.UPDATE, "statusUpdates/$statusId") {
            val uid = requireUserId()
            db.collection("statusUpdates").document(statusId)
                .update("viewedByUids", FieldValue.arrayUnion(uid))
                .await()
        }

    // --- 5. Encrypted Voice & Video Call Signaling / Logs ---
    fun observeCallLogs(): Flow<List<CallLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("callLogs")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, "callLogs", uid)
                    throw error
                }
        )
    }

    suspend fun startCallLog(
        callerName: String,
        participantUids: List<String>,
        conversationTitle: String,
        callType: String
    ): Result<Pair<String, String>> = runFirestoreWrite(OperationType.CREATE, "callLogs") {
        val uid = requireUserId()
        val callId = "call_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val keyHash = crypto.computeCallKeyHash(conversationTitle, uid)
        val participants = (listOf(uid) + participantUids).distinct().take(50)
        db.collection("callLogs").document(callId).set(
            mapOf(
                "callerId" to uid,
                "callerName" to callerName.ifBlank { "Chatify User" }.take(80),
                "participantUids" to participants,
                "conversationTitle" to conversationTitle.take(100),
                "callType" to callType,
                "callState" to "ACTIVE",
                "durationSeconds" to 0L,
                "encryptionKeyHash" to keyHash,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        callId to keyHash
    }

    suspend fun endCallLog(callId: String, durationSeconds: Long): Result<Unit> =
        runFirestoreWrite(OperationType.UPDATE, "callLogs/$callId") {
            requireUserId()
            db.collection("callLogs").document(callId).update(
                mapOf(
                    "callState" to "ENDED",
                    "durationSeconds" to durationSeconds.coerceIn(0L, 86_400L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- 5b. Phone Number Discovery & Claiming (E.164 Exact Match, Zero Enumeration) ---
    suspend fun lookupUserByPhone(e164Phone: String): Result<PhoneDirectoryEntry?> =
        runFirestoreWrite(OperationType.GET, "phoneDirectory") {
            requireUserId()
            require(PhoneUtils.isValidE164(e164Phone)) { "Enter a valid phone number with country code." }
            val docId = PhoneUtils.phoneDocId(e164Phone)
            val snap = db.collection("phoneDirectory").document(docId).get().await()
            if (!snap.exists()) null
            else snap.toObject(PhoneDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    suspend fun saveMyPhoneNumber(
        e164Phone: String,
        displayName: String,
        photoUrl: String?,
        presenceIndicator: String,
        previousPhone: String?
    ): Result<Unit> = runFirestoreWrite(OperationType.WRITE, "phoneDirectory") {
        val uid = requireUserId()
        require(PhoneUtils.isValidE164(e164Phone)) { "Enter a valid phone number with country code." }
        val identity = crypto.getIdentityKeyInfo()
        val safeName = displayName.trim().ifBlank { "Chatify User" }.take(80)
        val docId = PhoneUtils.phoneDocId(e164Phone)
        val phoneRef = db.collection("phoneDirectory").document(docId)
        val existingSnap = phoneRef.get().await()

        if (existingSnap.exists()) {
            val ownerId = existingSnap.getString("userId")
            if (ownerId != null && ownerId != uid) {
                throw IllegalStateException("This phone number is already linked to another Chatify account.")
            }
            val updatePayload = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "presenceIndicator" to presenceIndicator,
                "publicKey" to identity.publicKeyBase64,
                "safetyFingerprint" to identity.safetyFingerprint,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            photoUrl?.take(500)?.takeIf { it.isNotBlank() }?.let { updatePayload["photoUrl"] = it }
            phoneRef.update(updatePayload).await()
        } else {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to safeName,
                "phoneNumber" to e164Phone,
                "presenceIndicator" to presenceIndicator,
                "publicKey" to identity.publicKeyBase64,
                "safetyFingerprint" to identity.safetyFingerprint,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            photoUrl?.take(500)?.takeIf { it.isNotBlank() }?.let { payload["photoUrl"] = it }
            phoneRef.set(payload).await()
        }

        // Release old phone claim if the user changed their number
        if (!previousPhone.isNullOrBlank() && previousPhone != e164Phone && PhoneUtils.isValidE164(previousPhone)) {
            runCatching {
                db.collection("phoneDirectory").document(PhoneUtils.phoneDocId(previousPhone)).delete().await()
            }
        }

        val profileUpdates = mapOf(
            "phoneNumber" to e164Phone,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).update(profileUpdates).await()
        db.collection("directory").document(uid).update(profileUpdates).await()
    }

    // --- 6. Settings, Presence Indicators, Theme Sync, Devices & Encrypted Cloud Backup ---
    suspend fun updatePresence(indicatorCode: String, customNote: String, phoneNumber: String? = null): Result<Unit> =
        runFirestoreWrite(OperationType.UPDATE, "users/$currentUserId") {
            val uid = requireUserId()
            val cleanNote = customNote.trim().take(120)
            val updates = mapOf(
                "presenceIndicator" to indicatorCode,
                "customStatusText" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updates).await()
            db.collection("directory").document(uid).update(updates).await()
            if (!phoneNumber.isNullOrBlank() && PhoneUtils.isValidE164(phoneNumber)) {
                runCatching {
                    db.collection("phoneDirectory").document(PhoneUtils.phoneDocId(phoneNumber)).update(
                        mapOf(
                            "presenceIndicator" to indicatorCode,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }

    suspend fun updateThemePreference(themeId: String): Result<Unit> =
        runFirestoreWrite(OperationType.UPDATE, "users/$currentUserId") {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "selectedTheme" to themeId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun updatePrivacyPreferences(
        readReceipts: Boolean,
        lastSeenVisible: Boolean,
        backupEnabled: Boolean
    ): Result<Unit> = runFirestoreWrite(OperationType.UPDATE, "users/$currentUserId") {
        val uid = requireUserId()
        db.collection("users").document(uid).update(
            mapOf(
                "readReceiptsEnabled" to readReceipts,
                "lastSeenVisible" to lastSeenVisible,
                "backupEnabled" to backupEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun createEncryptedBackup(): Result<CloudBackup> =
        runFirestoreWrite(OperationType.CREATE, "users/$currentUserId/backups") {
            val uid = requireUserId()
            val convCount = dao.countCachedConversations().toLong()
            val msgCount = dao.countCachedMessages().toLong()
            val backupId = "bk_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val digest = crypto.computeDigest("$uid:$convCount:$msgCount:${System.currentTimeMillis()}")
            val sizeBytes = (convCount * 2048L + msgCount * 512L).coerceAtLeast(1024L)
            db.collection("users").document(uid).collection("backups").document(backupId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "conversationCount" to convCount,
                        "messageCount" to msgCount,
                        "encryptionAlgorithm" to "AES-256-GCM",
                        "encryptedDigest" to digest,
                        "sizeBytes" to sizeBytes,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "lastBackupAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            CloudBackup(
                id = backupId,
                userId = uid,
                conversationCount = convCount,
                messageCount = msgCount,
                encryptionAlgorithm = "AES-256-GCM",
                encryptedDigest = digest,
                sizeBytes = sizeBytes,
                createdAt = Timestamp.now()
            )
        }

    suspend fun revokeLinkedDevice(deviceId: String): Result<Unit> =
        runFirestoreWrite(OperationType.DELETE, "users/$currentUserId/devices/$deviceId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("devices").document(deviceId)
                .delete().await()
        }

    suspend fun clearLocalCache() {
        dao.clearOutbox()
        dao.clearMessages()
        dao.clearConversations()
        sessionKeyCache.clear()
    }

    private suspend fun <T> runFirestoreWrite(
        opType: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, opType, path)
        Result.failure(e)
    }

    private fun handleFlowError(error: Throwable, opType: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, opType, path)
        }
    }
}
