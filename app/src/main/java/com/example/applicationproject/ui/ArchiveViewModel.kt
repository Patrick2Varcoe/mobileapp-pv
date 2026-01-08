package com.example.applicationproject.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.applicationproject.ArchiveStore
import com.example.applicationproject.ArchivedReceipt
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ArchiveViewModel(application: Application) : AndroidViewModel(application) {
    private val archiveStore = ArchiveStore(application)
    
    var archivedReceipts by mutableStateOf<List<ArchivedReceipt>>(emptyList())
        private set

    init {
        viewModelScope.launch {
            archiveStore.archiveFlow.collectLatest { list ->
                archivedReceipts = list
            }
        }
    }

    fun clearArchive() {
        viewModelScope.launch {
            archiveStore.clearArchive()
        }
    }
}
