package com.example.applicationproject.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.applicationproject.ArchiveStore
import com.example.applicationproject.ArchivedReceipt
import kotlinx.coroutines.flow.*
import java.io.OutputStreamWriter

class ArchiveViewModel(application: Application) : AndroidViewModel(application) {

    private val archiveStore = ArchiveStore(application)

    private val _allReceipts = archiveStore.archiveFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val providers: StateFlow<List<String>> = _allReceipts.map {
        listOf("All") + it.map { receipt -> receipt.provider }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.Lazily, listOf("All"))

    private val _selectedProvider = MutableStateFlow<String?>(null)
    val selectedProvider: StateFlow<String?> = _selectedProvider.asStateFlow()

    val archive: StateFlow<List<ArchivedReceipt>> = combine(_allReceipts, _selectedProvider) { receipts, provider ->
        if (provider == null || provider == "All") {
            receipts
        } else {
            receipts.filter { it.provider == provider }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val selectedReceipts = mutableStateOf<Set<Int>>(emptySet())
    val isSelectionModeActive = mutableStateOf(false)

    fun setProviderFilter(provider: String) {
        _selectedProvider.value = if (provider == "All") null else provider
    }

    fun enterSelectionMode() {
        isSelectionModeActive.value = true
    }

    fun exitSelectionMode() {
        isSelectionModeActive.value = false
        clearSelection()
    }

    fun toggleSelection(receiptId: Int) {
        val currentSelection = selectedReceipts.value.toMutableSet()
        if (currentSelection.contains(receiptId)) {
            currentSelection.remove(receiptId)
        } else {
            currentSelection.add(receiptId)
        }
        selectedReceipts.value = currentSelection
    }

    fun clearSelection() {
        selectedReceipts.value = emptySet()
    }

    fun generateCsv(receipts: List<ArchivedReceipt>): String {
        val header = "Receipt ID,Timestamp,Provider,Item Code,Item Name,Item Price,Item Quantity,Total Price"
        val stringBuilder = StringBuilder()
        stringBuilder.appendLine(header)
        receipts.forEach { receipt ->
            receipt.items.forEach { item ->
                stringBuilder.appendLine(
                    "${receipt.id},${receipt.timestamp},${receipt.provider},${item.code}, \"${item.name}\",${item.price},${item.quantity},${receipt.totalPrice}"
                )
            }
        }
        return stringBuilder.toString()
    }

    fun saveCsvToFile(uri: Uri, context: Context, csvData: String) {
        try {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                OutputStreamWriter(outputStream).use {
                    it.write(csvData)
                }
            }
        } catch (e: Exception) {
            // In a real app, handle this error more gracefully
        }
    }
}
