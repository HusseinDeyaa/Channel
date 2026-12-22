package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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

    private companion object {
        val KEY_FAVORITES = stringSetPreferencesKey("favorite_channel_ids")
        val KEY_DARK_THEME = booleanPreferencesKey("is_dark_theme")
    }
}
