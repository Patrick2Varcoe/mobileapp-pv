package com.example.applicationproject.ui

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "watchlist_prefs")

class WatchListStore(private val context: Context) {
    companion object {
        val WATCHLIST_CODES = stringSetPreferencesKey("watchlist_codes")
        // We'll store prices using dynamic keys based on the code: "price_CODE"
        fun priceKey(code: String) = stringPreferencesKey("last_price_$code")
    }

    val watchListFlow: Flow<Set<String>> = context.dataStore.data
        .map { preferences ->
            preferences[WATCHLIST_CODES] ?: emptySet()
        }

    fun getPriceFlow(code: String): Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[priceKey(code)]
        }

    suspend fun saveToWatchList(code: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[WATCHLIST_CODES] ?: emptySet()
            preferences[WATCHLIST_CODES] = current + code
        }
    }

    suspend fun removeFromWatchList(code: String) {
        context.dataStore.edit { preferences ->
            val current = preferences[WATCHLIST_CODES] ?: emptySet()
            preferences[WATCHLIST_CODES] = current - code
            preferences.remove(priceKey(code))
        }
    }

    suspend fun updateLastKnownPrice(code: String, price: String) {
        context.dataStore.edit { preferences ->
            preferences[priceKey(code)] = price
        }
    }
    
    suspend fun getLastKnownPrice(code: String): String? {
        // Simple helper to get the current value once
        var price: String? = null
        context.dataStore.edit { preferences ->
            price = preferences[priceKey(code)]
        }
        return price
    }

    suspend fun clearWatchList() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
