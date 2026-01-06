package com.example.applicationproject.ui

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "watchlist_prefs")

class WatchListStore(private val context: Context) {
    companion object {
        val WATCHLIST_KEYS = stringSetPreferencesKey("watchlist_codes")
    }

    val watchListFlow: Flow<Set<String>> = context.dataStore.data
        .map { preferences ->
            preferences[WATCHLIST_KEYS] ?: emptySet()
        }

    suspend fun saveToWatchList(code: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[WATCHLIST_KEYS] ?: emptySet()
            preferences[WATCHLIST_KEYS] = current + code
        }
    }

    suspend fun removeFromWatchList(code: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[WATCHLIST_KEYS] ?: emptySet()
            preferences[WATCHLIST_KEYS] = current - code
        }
    }
}
