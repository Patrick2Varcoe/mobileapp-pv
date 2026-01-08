package com.example.applicationproject

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.applicationproject.ui.WatchListStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsStore(application)
    private val watchListStore = WatchListStore(application)
    private val archiveStore = ArchiveStore(application)

    val notificationsEnabled: StateFlow<Boolean> = settingsStore.notificationsEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val darkModeEnabled: StateFlow<Boolean> = settingsStore.darkModeEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val autoCaptureEnabled: StateFlow<Boolean> = settingsStore.autoCaptureEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val keywords: StateFlow<List<String>> = settingsStore.keywordsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleNotifications(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setNotificationsEnabled(enabled) }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDarkModeEnabled(enabled) }
    }

    fun toggleAutoCapture(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoCaptureEnabled(enabled) }
    }

    fun addKeyword(keyword: String) {
        val current = keywords.value.toMutableList()
        if (keyword.isNotBlank() && !current.contains(keyword)) {
            current.add(keyword)
            viewModelScope.launch { settingsStore.saveKeywords(current) }
        }
    }

    fun removeKeyword(keyword: String) {
        val current = keywords.value.toMutableList()
        if (current.remove(keyword)) {
            viewModelScope.launch { settingsStore.saveKeywords(current) }
        }
    }

    fun clearUserData() {
        viewModelScope.launch {
            // Clear all user data including the archive
            watchListStore.clearWatchList()
            archiveStore.clearArchive()
            settingsStore.resetToDefaults()
        }
    }
}
