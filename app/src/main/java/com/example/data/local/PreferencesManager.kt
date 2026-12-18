package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ChatifyThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.chatifyDataStore: DataStore<Preferences> by preferencesDataStore(name = "chatify_prefs")

data class LocalAppPreferences(
    val themePreset: ChatifyThemePreset = ChatifyThemePreset.IOS_LIGHT,
    val hapticsEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val offlineQueueMode: Boolean = false,
    val showWallpaper: Boolean = true,
    val screenSecurityBanner: Boolean = true
)

class PreferencesManager(context: Context) {
    private val dataStore = context.applicationContext.chatifyDataStore

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val OFFLINE_MODE = booleanPreferencesKey("offline_queue_mode")
        val WALLPAPER = booleanPreferencesKey("show_wallpaper")
        val SCREEN_SECURITY = booleanPreferencesKey("screen_security_banner")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = dataStore.data.map { prefs ->
        LocalAppPreferences(
            themePreset = ChatifyThemePreset.fromId(prefs[Keys.THEME_ID]),
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: false,
            offlineQueueMode = prefs[Keys.OFFLINE_MODE] ?: false,
            showWallpaper = prefs[Keys.WALLPAPER] ?: true,
            screenSecurityBanner = prefs[Keys.SCREEN_SECURITY] ?: true
        )
    }

    suspend fun setTheme(preset: ChatifyThemePreset) {
        dataStore.edit { it[Keys.THEME_ID] = preset.id }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setOfflineQueueMode(enabled: Boolean) {
        dataStore.edit { it[Keys.OFFLINE_MODE] = enabled }
    }

    suspend fun setShowWallpaper(enabled: Boolean) {
        dataStore.edit { it[Keys.WALLPAPER] = enabled }
    }
}
