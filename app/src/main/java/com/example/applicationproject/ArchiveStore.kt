package com.example.applicationproject

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.applicationproject.ui.ReceiptItem
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.archiveDataStore: DataStore<Preferences> by preferencesDataStore(name = "receipt_archive")

class ArchiveStore(context: Context) {
    private val dataStore = context.archiveDataStore
    private val gson = Gson()

    companion object {
        val ARCHIVE_KEY = stringPreferencesKey("archived_receipts")
    }

    val archiveFlow: Flow<List<ArchivedReceipt>> = dataStore.data
        .map { preferences ->
            val json = preferences[ARCHIVE_KEY] ?: "[]"
            val type = object : TypeToken<List<ArchivedReceipt>>() {}.type
            gson.fromJson(json, type)
        }

    suspend fun saveReceipt(items: List<ReceiptItem>, provider: String) {
        val totalPrice = items.sumOf { it.price.toDoubleOrNull() ?: 0.0 }
        val newReceipt = ArchivedReceipt(
            id = System.currentTimeMillis().toInt(),
            timestamp = java.text.DateFormat.getDateTimeInstance().format(java.util.Date()),
            provider = provider,
            items = items,
            totalPrice = totalPrice
        )

        dataStore.edit { preferences ->
            val currentJson = preferences[ARCHIVE_KEY] ?: "[]"
            val type = object : TypeToken<MutableList<ArchivedReceipt>>() {}.type
            val currentList: MutableList<ArchivedReceipt> = gson.fromJson(currentJson, type)
            currentList.add(0, newReceipt) // Add to top
            preferences[ARCHIVE_KEY] = gson.toJson(currentList)
        }
    }

    suspend fun clearArchive() {
        dataStore.edit { it.clear() }
    }
}
