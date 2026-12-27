package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeMode
import com.example.data.model.AspectMode
import com.example.data.model.BufferProfile
import com.example.data.model.ChannelViewMode
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "devzoft_tv_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BUFFER_PROFILE = stringPreferencesKey("buffer_profile")
        val ASPECT_MODE = stringPreferencesKey("aspect_mode")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val ACTIVE_PLAYLIST_ID = longPreferencesKey("active_playlist_id")
    }

    val userPreferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.DARK,
            bufferProfile = prefs[Keys.BUFFER_PROFILE]?.let { runCatching { BufferProfile.valueOf(it) }.getOrNull() }
                ?: BufferProfile.BALANCED,
            defaultAspectMode = prefs[Keys.ASPECT_MODE]?.let { runCatching { AspectMode.valueOf(it) }.getOrNull() }
                ?: AspectMode.FIT,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            channelViewMode = prefs[Keys.VIEW_MODE]?.let { runCatching { ChannelViewMode.valueOf(it) }.getOrNull() }
                ?: ChannelViewMode.LIST,
            activePlaylistId = prefs[Keys.ACTIVE_PLAYLIST_ID] ?: 1L,
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setBufferProfile(profile: BufferProfile) {
        context.dataStore.edit { it[Keys.BUFFER_PROFILE] = profile.name }
    }

    suspend fun setDefaultAspectMode(mode: AspectMode) {
        context.dataStore.edit { it[Keys.ASPECT_MODE] = mode.name }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setChannelViewMode(mode: ChannelViewMode) {
        context.dataStore.edit { it[Keys.VIEW_MODE] = mode.name }
    }

    suspend fun setActivePlaylistId(playlistId: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_PLAYLIST_ID] = playlistId }
    }
}
