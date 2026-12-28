package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.StreamQuality
import com.example.data.model.UserPlaybackPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pakistan_tv_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val STREAM_QUALITY = stringPreferencesKey("stream_quality")
        val DEFAULT_VOLUME = floatPreferencesKey("default_volume")
        val IS_MUTED = booleanPreferencesKey("is_muted")
        val AUTO_PLAY = booleanPreferencesKey("auto_play_on_open")
        val REMEMBER_LAST_CHANNEL = booleanPreferencesKey("remember_last_channel")
        val LAST_CHANNEL_ID = stringPreferencesKey("last_channel_id")
    }

    val preferences: Flow<UserPlaybackPreferences> = context.dataStore.data.map { prefs ->
        UserPlaybackPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            streamQuality = StreamQuality.fromKey(prefs[Keys.STREAM_QUALITY]),
            defaultVolume = (prefs[Keys.DEFAULT_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            isMuted = prefs[Keys.IS_MUTED] ?: false,
            autoPlayOnOpen = prefs[Keys.AUTO_PLAY] ?: true,
            rememberLastChannel = prefs[Keys.REMEMBER_LAST_CHANNEL] ?: true,
            lastChannelId = prefs[Keys.LAST_CHANNEL_ID] ?: ""
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setStreamQuality(quality: StreamQuality) {
        context.dataStore.edit { it[Keys.STREAM_QUALITY] = quality.key }
    }

    suspend fun setVolume(volume: Float) {
        context.dataStore.edit { it[Keys.DEFAULT_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setMuted(muted: Boolean) {
        context.dataStore.edit { it[Keys.IS_MUTED] = muted }
    }

    suspend fun setAutoPlay(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PLAY] = enabled }
    }

    suspend fun setRememberLastChannel(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMEMBER_LAST_CHANNEL] = enabled }
    }

    suspend fun setLastChannelId(channelId: String) {
        context.dataStore.edit { it[Keys.LAST_CHANNEL_ID] = channelId }
    }
}
