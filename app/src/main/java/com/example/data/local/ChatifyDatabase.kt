package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CachedConversationEntity::class,
        CachedMessageEntity::class,
        PendingOutboxEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ChatifyDatabase : RoomDatabase() {
    abstract fun chatifyDao(): ChatifyDao

    companion object {
        @Volatile
        private var INSTANCE: ChatifyDatabase? = null

        fun getInstance(context: Context): ChatifyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChatifyDatabase::class.java,
                    "chatify_offline_cache.db"
                ).fallbackToDestructiveMigration(true).build().also {
                    INSTANCE = it
                }
            }
        }
    }
}
