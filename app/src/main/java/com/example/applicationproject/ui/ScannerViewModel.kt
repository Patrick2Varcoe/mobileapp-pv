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
    private var watchListCodes by mutableStateOf(setOf<String>())
    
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
            watchListStore.watchListFlow.collectLatest { codes ->
                watchListCodes = codes
            }
        }
        viewModelScope.launch {
            settingsStore.autoCaptureEnabledFlow.collectLatest { enabled ->
                isAutoCaptureEnabled = enabled
            }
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
        
        extractedItems = rawItems.map { it.copy(isOnWatchList = watchListCodes.contains(it.code)) }
        
        isResolvingProvider = true
        if (provider == "Unknown" && rawItems.isNotEmpty()) {
            guessProviderFromItems(rawItems)
        } else {
            detectedProvider = provider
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
                    enrichItemsFromServer(bestGuess)
                } else {
                    enrichItemsFromServer("Unknown")
                }
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.string()
                Log.e("ScannerViewModel", "HTTP error guessing provider: ${e.code()} - $errorBody")
                enrichItemsFromServer("Unknown") // Fallback
            } catch (e: Exception) {
                Log.e("ScannerViewModel", "Error guessing provider: ", e)
                enrichItemsFromServer("Unknown") // Fallback
            }
        }
    }

    fun selectProvider(provider: String) {
        if (provider != detectedProvider) {
            detectedProvider = provider
            isResolvingProvider = true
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
                                val totalLinePrice = unitPrice * updatedItem.quantity
                                
                                updatedItem = updatedItem.copy(
                                    unitPrice = String.format(Locale.UK, "%.2f", unitPrice),
                                    price = String.format(Locale.UK, "%.2f", totalLinePrice)
                                )
                            }
                            
                            updatedList[i] = updatedItem
                        }
                    } catch (e: Exception) {
                        // Ignore enrichment errors
                    }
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
                if (newState) watchListStore.saveToWatchList(item.code) else watchListStore.removeFromWatchList(item.code)
            }
            extractedItems = newList
        }
    }

    fun submitReceipt(onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (extractedItems.isEmpty()) return
        viewModelScope.launch {
            isSubmitting = true
            try {
                // Use the final detectedProvider state, not a new detection
                archiveStore.saveReceipt(extractedItems, detectedProvider)
                
                val submissionItems = extractedItems.map { item ->
                    item.copy(price = item.unitPrice)
                }
                
                val response = api.submitReceipt(ReceiptSubmission(
                    items = submissionItems,
                    provider = detectedProvider // Use the correct state value
                ))
                if (response.isSuccessful) {
                    onSuccess()
                    resumeScanning()
                } else {
                    onError("Server error: ${response.code()}")
                }
            } catch (e: Exception) {
                onError("Network error: Check tunnel and server.")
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
            
            val finalItem = updatedItem.copy(
                unitPrice = String.format(Locale.UK, "%.2f", newUnitPrice),
                isOnWatchList = if (updatedItem.code != extractedItems[index].code) 
                    watchListCodes.contains(updatedItem.code) 
                else updatedItem.isOnWatchList
            )
            
            newList[index] = finalItem
            extractedItems = newList
        }
    }

    private fun reconstructLines(segments: List<OcrSegment>): List<String> {
        if (segments.isEmpty()) return emptyList()
        val tolerance = 15f 
        val lines = mutableListOf<MutableList<OcrSegment>>()
        val sortedSegments = segments.sortedBy { it.yCenter }
        for (segment in sortedSegments) {
            val matchingLine = lines.find { line -> abs(line[0].yCenter - segment.yCenter) < tolerance }
            if (matchingLine != null) matchingLine.add(segment) else lines.add(mutableListOf(segment))
        }
        return lines.map { lineSegments ->
            lineSegments.sortBy { it.xLeft }
            lineSegments.joinToString(" ") { it.text }
        }
    }

    private fun calculateConsensus(frameCount: Int = 10): String {
        val history = if (frameHistory.size > frameCount) frameHistory.takeLast(frameCount) else frameHistory
        if (history.isEmpty()) return ""
        
        val lineCounts = mutableMapOf<String, Int>()
        history.forEach { frame ->
            frame.forEach { line -> lineCounts[line] = lineCounts.getOrDefault(line, 0) + 1 }
        }
        
        val threshold = history.size / 2
        val consensusLines = lineCounts.filter { it.value > threshold }.keys.toList()
        val referenceFrame = history.lastOrNull() ?: emptyList()
        return referenceFrame.filter { consensusLines.contains(it) }.joinToString("\n")
    }

    fun onDetectedSegments(segments: List<OcrSegment>) {
        if (capturedImage != null) return
        
        currentSegments = segments

        if (segments.isEmpty()) {
            frameHistory.clear()
            captureProgress = 0f
            ocrResult = null
            return
        }

        val currentFrameLines = reconstructLines(segments)
        frameHistory.add(currentFrameLines)
        if (frameHistory.size > MAX_FRAME_HISTORY) frameHistory.removeAt(0)
        
        ocrResult = calculateConsensus(10)

        if (isAutoCaptureEnabled) {
            val currentHistorySize = frameHistory.size.toFloat()
            val fillProgress = currentHistorySize / MAX_FRAME_HISTORY
            
            if (frameHistory.size >= MAX_FRAME_HISTORY) {
                val avgChars = frameHistory.map { it.joinToString("").length }.average()
                
                if (avgChars > 50) {
                    val minChars = frameHistory.minOf { it.joinToString("").length }
                    val maxChars = frameHistory.maxOf { it.joinToString("").length }
                    val diff = maxChars - minChars
                    
                    if (diff > avgChars * 0.3) { 
                         frameHistory.clear()
                         captureProgress = 0f
                         return
                    }

                    val stabilityFactor = (1f - (diff / (avgChars * 0.1f)).toFloat()).coerceIn(0f, 1f)
                    captureProgress = 0.9f + (stabilityFactor * 0.1f)
                    
                    if (diff < avgChars * 0.1 && !shouldCaptureNextFrame) {
                        shouldCaptureNextFrame = true
                    }
                } else {
                    captureProgress = 0.9f 
                }
            } else {
                captureProgress = fillProgress * 0.9f
            }
        } else {
            captureProgress = 0f
        }
    }

    fun resumeScanning() {
        capturedImage = null
        ocrResult = null
        extractedItems = emptyList()
        frameHistory.clear()
        shouldCaptureNextFrame = false
        captureProgress = 0f
        currentSegments = emptyList()
        detectedProvider = "Unknown"
    }

    override fun onCleared() {
        super.onCleared()
        recognizer.close()
        analysisExecutor.shutdown()
    }
}
