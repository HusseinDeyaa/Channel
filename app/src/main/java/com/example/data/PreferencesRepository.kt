package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.channelsDataStore: DataStore<Preferences> by preferencesDataStore(name = "channels_prefs")

class PreferencesRepository(private val context: Context) {

    val favoriteIds: Flow<Set<String>> = context.channelsDataStore.data.map { prefs ->
        prefs[KEY_FAVORITES] ?: emptySet()
    }

    val isDarkTheme: Flow<Boolean> = context.channelsDataStore.data.map { prefs ->
        prefs[KEY_DARK_THEME] ?: true
    }

    val showChannelLogos: Flow<Boolean> = context.channelsDataStore.data.map { prefs ->
        prefs[KEY_SHOW_LOGOS] ?: true
    }

    val vlcHardwareDecoding: Flow<Boolean> = context.channelsDataStore.data.map { prefs ->
        prefs[KEY_VLC_HW_DECODE] ?: true
    }

    val defaultPlayerEngine: Flow<DefaultPlayerEngine> = context.channelsDataStore.data.map { prefs ->
        val raw = prefs[KEY_DEFAULT_ENGINE]
        DefaultPlayerEngine.entries.firstOrNull { it.name == raw } ?: DefaultPlayerEngine.LIBVLC
    }

    val networkCacheLevel: Flow<NetworkCacheLevel> = context.channelsDataStore.data.map { prefs ->
        val raw = prefs[KEY_CACHE_LEVEL]
        NetworkCacheLevel.entries.firstOrNull { it.name == raw } ?: NetworkCacheLevel.BALANCED
    }

    val lastSyncTimeMillis: Flow<Long> = context.channelsDataStore.data.map { prefs ->
        prefs[KEY_LAST_SYNC] ?: 0L
    }

    suspend fun toggleFavorite(channelId: String) {
        context.channelsDataStore.edit { prefs ->
            val current = prefs[KEY_FAVORITES] ?: emptySet()
            prefs[KEY_FAVORITES] = if (channelId in current) {
                current - channelId
            } else {
                current + channelId
            }
        }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.channelsDataStore.edit { prefs ->
            prefs[KEY_DARK_THEME] = isDark
        }
    }

    suspend fun setShowChannelLogos(show: Boolean) {
        context.channelsDataStore.edit { prefs ->
            prefs[KEY_SHOW_LOGOS] = show
        }
    }

    suspend fun setVlcHardwareDecoding(enabled: Boolean) {
        context.channelsDataStore.edit { prefs ->
            prefs[KEY_VLC_HW_DECODE] = enabled
        }
    }

    suspend fun setDefaultPlayerEngine(engine: DefaultPlayerEngine) {
        context.channelsDataStore.edit { prefs ->
            prefs[KEY_DEFAULT_ENGINE] = engine.name
        }
    }

    suspend fun setNetworkCacheLevel(level: NetworkCacheLevel) {
        context.channelsDataStore.edit { prefs ->
            prefs[KEY_CACHE_LEVEL] = level.name
        }
    }

    suspend fun setLastSyncTimeMillis(timestamp: Long) {
        context.channelsDataStore.edit { prefs ->
            prefs[KEY_LAST_SYNC] = timestamp
        }
    }

    private companion object {
        val KEY_FAVORITES = stringSetPreferencesKey("favorite_channel_ids")
        val KEY_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val KEY_SHOW_LOGOS = booleanPreferencesKey("show_channel_logos")
        val KEY_VLC_HW_DECODE = booleanPreferencesKey("vlc_hw_decoding")
        val KEY_DEFAULT_ENGINE = stringPreferencesKey("default_player_engine")
        val KEY_CACHE_LEVEL = stringPreferencesKey("network_cache_level")
        val KEY_LAST_SYNC = longPreferencesKey("last_sync_time_millis")
    }
}
