package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "cached_conversations")
data class CachedConversationEntity(
    @PrimaryKey val conversationId: String,
    val title: String,
    val groupChat: Boolean,
    val avatarAccent: String,
    val memberUidsCsv: String,
    val lastMessagePreview: String,
    val lastMessageSenderId: String,
    val lastMessageType: String,
    val lastMessageTimeMs: Long,
    val encrypted: Boolean = true
)

@Entity(
    tableName = "cached_messages",
    indices = [Index("conversationId")]
)
data class CachedMessageEntity(
    @PrimaryKey val messageId: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val messageType: String,
    val decryptedText: String,
    val mediaBase64: String? = null,
    val replyToId: String? = null,
    val replyPreviewText: String? = null,
    val deliveryState: String,
    val edited: Boolean,
    val createdAtMs: Long,
    val isPendingLocal: Boolean = false
)

@Entity(tableName = "pending_outbox")
data class PendingOutboxEntity(
    @PrimaryKey val clientMessageId: String,
    val conversationId: String,
    val memberUidsCsv: String,
    val senderId: String,
    val senderName: String,
    val messageType: String,
    val plaintext: String,
    val mediaBase64: String? = null,
    val replyToId: String? = null,
    val replyPreviewText: String? = null,
    val createdAtMs: Long
)
