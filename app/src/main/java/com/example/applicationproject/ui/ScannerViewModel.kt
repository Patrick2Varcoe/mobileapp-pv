package com.example.applicationproject.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.applicationproject.ArchiveStore
import com.example.applicationproject.EasyOcrApi
import com.example.applicationproject.ProviderLookupRequest
import com.example.applicationproject.ReceiptSubmission
import com.example.applicationproject.SettingsStore
import com.example.applicationproject.WatchListStore
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs

class ScannerViewModel(application: Application) : AndroidViewModel(application) {
    var capturedImage by mutableStateOf<Bitmap?>(null)
        private set
    
    var ocrResult by mutableStateOf<String?>(null)
        private set

    var extractedItems by mutableStateOf<List<ReceiptItem>>(emptyList())
        private set

    var isSubmitting by mutableStateOf(false)
        private set

    var isResolvingProvider by mutableStateOf(false)
        private set

    private val watchListStore = WatchListStore(application)
    private var watchListItems by mutableStateOf(setOf<String>())
    
    private val settingsStore = SettingsStore(application)
    private val archiveStore = ArchiveStore(application)
    private var isAutoCaptureEnabled = true

    // State for UI
    var detectedProvider by mutableStateOf("Unknown")
        private set
    var shouldCaptureNextFrame by mutableStateOf(false)
        private set
    var captureProgress by mutableStateOf(0f)
        private set
    var currentSegments by mutableStateOf<List<OcrSegment>>(emptyList())
        private set

    init {
        viewModelScope.launch {
            watchListStore.watchListFlow.collectLatest { items ->
                watchListItems = items
                updateExtractedItemsWatchListState()
            }
        }
        viewModelScope.launch {
            settingsStore.autoCaptureEnabledFlow.collectLatest { enabled ->
                isAutoCaptureEnabled = enabled
            }
        }
    }

    private fun updateExtractedItemsWatchListState() {
        if (extractedItems.isEmpty()) return
        extractedItems = extractedItems.map { item ->
            val isMatch = watchListItems.contains("${item.code}|$detectedProvider")
            item.copy(isOnWatchList = isMatch)
        }
    }

    private val BASE_URL = "https://melaniferous-macroscopically-desmond.ngrok-free.dev/"

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    private val api = retrofit.create(EasyOcrApi::class.java)

    private val frameHistory = mutableListOf<List<String>>()
    private val MAX_FRAME_HISTORY = 30 

    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    fun onImageCaptured(bitmap: Bitmap) {
        capturedImage = bitmap
        shouldCaptureNextFrame = false
        captureProgress = 0f
        
        val consensusText = calculateConsensus(10)
        val provider = ReceiptExtractor.detectProvider(consensusText)
        val rawItems = ReceiptExtractor.extractItems(consensusText)
        
        detectedProvider = provider
        extractedItems = rawItems.map { it.copy(isOnWatchList = watchListItems.contains("${it.code}|$provider")) }
        
        isResolvingProvider = true
        if (provider == "Unknown" && rawItems.isNotEmpty()) {
            guessProviderFromItems(rawItems)
        } else {
            enrichItemsFromServer(provider)
        }
    }

    private fun guessProviderFromItems(items: List<ReceiptItem>) {
        viewModelScope.launch {
            try {
                val codes = items.map { it.code }.filter { it.isNotBlank() }
                if (codes.isEmpty()) {
                    enrichItemsFromServer("Unknown")
                    return@launch
                }

                val response = api.lookupProvidersForCodes(ProviderLookupRequest(codes))
                if (response.isNotEmpty()) {
                    val bestGuess = response.first().provider
                    detectedProvider = bestGuess
                    updateExtractedItemsWatchListState()
                    enrichItemsFromServer(bestGuess)
                } else {
                    enrichItemsFromServer("Unknown")
                }
            } catch (e: Exception) {
                Log.e("ScannerViewModel", "Error guessing provider", e)
                enrichItemsFromServer("Unknown")
            }
        }
    }

    fun selectProvider(provider: String) {
        if (provider != detectedProvider) {
            detectedProvider = provider
            isResolvingProvider = true
            updateExtractedItemsWatchListState()
            enrichItemsFromServer(provider)
        }
    }

    private fun enrichItemsFromServer(provider: String) {
        viewModelScope.launch {
            try {
                val updatedList = extractedItems.toMutableList()
                for (i in updatedList.indices) {
                    try {
                        val response = api.lookupProduct(updatedList[i].code, provider)
                        if (response.isSuccessful && response.body() != null) {
                            val serverProduct = response.body()!!
                            var updatedItem = updatedList[i]
                            if (updatedItem.name == "Unknown Item" || serverProduct.name_confidence > 0.8) {
                                updatedItem = updatedItem.copy(name = serverProduct.name)
                            }
                            if (serverProduct.price_confidence > 0.8) {
                                val unitPrice = serverProduct.price
                                updatedItem = updatedItem.copy(
                                    unitPrice = String.format(Locale.UK, "%.2f", unitPrice),
                                    price = String.format(Locale.UK, "%.2f", unitPrice * updatedItem.quantity)
                                )
                            }
                            updatedList[i] = updatedItem
                        }
                    } catch (e: Exception) {}
                }
                extractedItems = updatedList
            } finally {
                isResolvingProvider = false
            }
        }
    }

    fun toggleWatchList(index: Int) {
        val newList = extractedItems.toMutableList()
        if (index in newList.indices) {
            val item = newList[index]
            val newState = !item.isOnWatchList
            newList[index] = item.copy(isOnWatchList = newState)
            
            viewModelScope.launch {
                if (newState) {
                    watchListStore.saveToWatchList(item.code, detectedProvider)
                } else {
                    watchListStore.removeFromWatchList(item.code, detectedProvider)
                }
            }
            extractedItems = newList
        }
    }

    fun submitReceipt(onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (extractedItems.isEmpty()) return
        viewModelScope.launch {
            isSubmitting = true
            try {
                archiveStore.saveReceipt(extractedItems, detectedProvider)
                val response = api.submitReceipt(ReceiptSubmission(
                    items = extractedItems.map { it.copy(price = it.unitPrice) },
                    provider = detectedProvider
                ))
                if (response.isSuccessful) {
                    onSuccess()
                    resumeScanning()
                } else {
                    onError("Server error: ${response.code()}")
                }
            } catch (e: Exception) {
                onError("Network error")
            } finally {
                isSubmitting = false
            }
        }
    }

    fun updateItem(index: Int, updatedItem: ReceiptItem) {
        val newList = extractedItems.toMutableList()
        if (index in newList.indices) {
            val priceValue = updatedItem.price.toDoubleOrNull() ?: 0.0
            val newUnitPrice = priceValue / updatedItem.quantity
            newList[index] = updatedItem.copy(
                unitPrice = String.format(Locale.UK, "%.2f", newUnitPrice),
                isOnWatchList = watchListItems.contains("${updatedItem.code}|$detectedProvider")
            )
            extractedItems = newList
        }
    }

    private fun reconstructLines(segments: List<OcrSegment>): List<String> {
        if (segments.isEmpty()) return emptyList()
        val lines = mutableListOf<MutableList<OcrSegment>>()
        segments.sortedBy { it.yCenter }.forEach { segment ->
            val matchingLine = lines.find { abs(it[0].yCenter - segment.yCenter) < 15f }
            if (matchingLine != null) matchingLine.add(segment) else lines.add(mutableListOf(segment))
        }
        return lines.map { it.sortBy { s -> s.xLeft }; it.joinToString(" ") { s -> s.text } }
    }

    private fun calculateConsensus(frameCount: Int = 10): String {
        val history = if (frameHistory.size > frameCount) frameHistory.takeLast(frameCount) else frameHistory
        if (history.isEmpty()) return ""
        val counts = mutableMapOf<String, Int>()
        history.forEach { f -> f.forEach { l -> counts[l] = counts.getOrDefault(l, 0) + 1 } }
        val threshold = history.size / 2
        val consensus = counts.filter { it.value > threshold }.keys.toList()
        return (history.lastOrNull() ?: emptyList()).filter { consensus.contains(it) }.joinToString("\n")
    }

    fun onDetectedSegments(segments: List<OcrSegment>) {
        if (capturedImage != null) return
        currentSegments = segments
        if (segments.isEmpty()) { frameHistory.clear(); captureProgress = 0f; return }
        frameHistory.add(reconstructLines(segments))
        if (frameHistory.size > MAX_FRAME_HISTORY) frameHistory.removeAt(0)
        if (isAutoCaptureEnabled && frameHistory.size >= MAX_FRAME_HISTORY) {
            val avg = frameHistory.map { it.joinToString("").length }.average()
            val diff = frameHistory.maxOf { it.joinToString("").length } - frameHistory.minOf { it.joinToString("").length }
            if (diff < avg * 0.1) shouldCaptureNextFrame = true
            captureProgress = 0.9f + ((1f - (diff / (avg * 0.1f)).toFloat()).coerceIn(0f, 1f) * 0.1f)
        } else {
            captureProgress = (frameHistory.size.toFloat() / MAX_FRAME_HISTORY) * 0.9f
        }
    }

    fun resumeScanning() {
        capturedImage = null; extractedItems = emptyList(); frameHistory.clear()
        shouldCaptureNextFrame = false; captureProgress = 0f; detectedProvider = "Unknown"
    }

    override fun onCleared() { super.onCleared(); recognizer.close(); analysisExecutor.shutdown() }
}
