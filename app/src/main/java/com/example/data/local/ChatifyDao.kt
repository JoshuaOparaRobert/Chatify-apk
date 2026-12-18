package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatifyDao {
    @Query("SELECT * FROM cached_conversations ORDER BY lastMessageTimeMs DESC")
    fun observeConversations(): Flow<List<CachedConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversations(items: List<CachedConversationEntity>)

    @Query("SELECT * FROM cached_messages WHERE conversationId = :conversationId ORDER BY createdAtMs ASC")
    fun observeMessages(conversationId: String): Flow<List<CachedMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(items: List<CachedMessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(item: CachedMessageEntity)

    @Query("DELETE FROM cached_messages WHERE messageId = :messageId")
    suspend fun deleteMessageById(messageId: String)

    @Query("SELECT * FROM pending_outbox ORDER BY createdAtMs ASC")
    fun observePendingOutbox(): Flow<List<PendingOutboxEntity>>

    @Query("SELECT * FROM pending_outbox ORDER BY createdAtMs ASC")
    suspend fun getPendingOutboxSnapshot(): List<PendingOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueOutbox(item: PendingOutboxEntity)

    @Query("DELETE FROM pending_outbox WHERE clientMessageId = :clientMessageId")
    suspend fun removeOutbox(clientMessageId: String)

    @Query("SELECT COUNT(*) FROM cached_messages")
    suspend fun countCachedMessages(): Int

    @Query("SELECT COUNT(*) FROM cached_conversations")
    suspend fun countCachedConversations(): Int

    @Query("DELETE FROM cached_conversations")
    suspend fun clearConversations()

    @Query("DELETE FROM cached_messages")
    suspend fun clearMessages()

    @Query("DELETE FROM pending_outbox")
    suspend fun clearOutbox()
}
