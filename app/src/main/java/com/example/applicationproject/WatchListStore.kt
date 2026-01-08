package com.example.applicationproject

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "watchlist_prefs")

class WatchListStore(private val context: Context) {
    companion object {
        val WATCHLIST_ITEMS = stringSetPreferencesKey("watchlist_items_v2")
        private val WATCHLIST_CODES_LEGACY = stringSetPreferencesKey("watchlist_codes")
        
        fun priceKey(code: String, provider: String) = stringPreferencesKey("last_price_${code}_${provider}")
    }

    val watchListFlow: Flow<Set<String>> = context.dataStore.data
        .map { preferences ->
            val items = preferences[WATCHLIST_ITEMS]
            if (items == null) {
                val legacy = preferences[WATCHLIST_CODES_LEGACY] ?: emptySet()
                if (legacy.isNotEmpty()) {
                    legacy.map { "$it|Unknown" }.toSet()
                } else {
                    emptySet()
                }
            } else {
                items
            }
        }

    suspend fun saveToWatchList(code: String, provider: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[WATCHLIST_ITEMS] ?: (preferences[WATCHLIST_CODES_LEGACY]?.map { "$it|Unknown" }?.toSet() ?: emptySet())
            val newItem = "$code|$provider"
            preferences[WATCHLIST_ITEMS] = current + newItem
            preferences.remove(WATCHLIST_CODES_LEGACY)
        }
    }

    suspend fun removeFromWatchList(code: String, provider: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[WATCHLIST_ITEMS] ?: emptySet()
            preferences[WATCHLIST_ITEMS] = current.filter { it != "$code|$provider" }.toSet()
        }
    }

    suspend fun updateLastKnownPrice(code: String, provider: String, price: String) {
        context.dataStore.edit { preferences ->
            preferences[priceKey(code, provider)] = price
        }
    }
    
    suspend fun getLastKnownPrice(code: String, provider: String): String? {
        val preferences = context.dataStore.data.first()
        return preferences[priceKey(code, provider)]
    }

    suspend fun clearWatchList() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
