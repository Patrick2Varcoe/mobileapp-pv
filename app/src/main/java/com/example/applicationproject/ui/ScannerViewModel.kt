package com.example.applicationproject.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.applicationproject.EasyOcrApi
import com.example.applicationproject.ReceiptSubmission
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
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

    private val watchListStore = WatchListStore(application)
    private var watchListCodes by mutableStateOf(setOf<String>())

    init {
        viewModelScope.launch {
            watchListStore.watchListFlow.collectLatest { codes ->
                watchListCodes = codes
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
    private val MAX_FRAME_HISTORY = 5

    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    fun onImageCaptured(bitmap: Bitmap) {
        capturedImage = bitmap
        val consensusText = calculateConsensus()
        val rawItems = ReceiptExtractor.extractItems(consensusText)
        
        extractedItems = rawItems.map { it.copy(isOnWatchList = watchListCodes.contains(it.code)) }
        enrichItemsFromServer()
    }

    private fun enrichItemsFromServer() {
        viewModelScope.launch {
            val updatedList = extractedItems.toMutableList()
            for (i in updatedList.indices) {
                try {
                    val response = api.lookupProduct(updatedList[i].code)
                    if (response.isSuccessful && response.body() != null) {
                        val serverProduct = response.body()!!
                        
                        var updatedItem = updatedList[i]
                        
                        // Confidence threshold (e.g., 0.8 for high confidence)
                        if (updatedItem.name == "Unknown Item" || serverProduct.name_confidence > 0.8) {
                            updatedItem = updatedItem.copy(name = serverProduct.name)
                        }
                        
                        if (serverProduct.price_confidence > 0.8) {
                            val formattedPrice = String.format(Locale.UK, "%.2f", serverProduct.price)
                            updatedItem = updatedItem.copy(price = formattedPrice)
                        }
                        
                        updatedList[i] = updatedItem
                    }
                } catch (e: Exception) {
                    // Ignore enrichment errors
                }
            }
            extractedItems = updatedList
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
                val response = api.submitReceipt(ReceiptSubmission(items = extractedItems))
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
            val finalItem = if (updatedItem.code != extractedItems[index].code) {
                updatedItem.copy(isOnWatchList = watchListCodes.contains(updatedItem.code))
            } else {
                updatedItem
            }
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

    private fun calculateConsensus(): String {
        if (frameHistory.isEmpty()) return ""
        val lineCounts = mutableMapOf<String, Int>()
        frameHistory.forEach { frame ->
            frame.forEach { line -> lineCounts[line] = lineCounts.getOrDefault(line, 0) + 1 }
        }
        val threshold = frameHistory.size / 2
        val consensusLines = lineCounts.filter { it.value > threshold }.keys.toList()
        val referenceFrame = frameHistory.lastOrNull() ?: emptyList()
        return referenceFrame.filter { consensusLines.contains(it) }.joinToString("\n")
    }

    fun onDetectedSegments(segments: List<OcrSegment>) {
        val currentFrameLines = reconstructLines(segments)
        frameHistory.add(currentFrameLines)
        if (frameHistory.size > MAX_FRAME_HISTORY) frameHistory.removeAt(0)
        ocrResult = calculateConsensus()
    }

    fun resumeScanning() {
        capturedImage = null
        ocrResult = null
        extractedItems = emptyList()
        frameHistory.clear()
    }

    override fun onCleared() {
        super.onCleared()
        recognizer.close()
        analysisExecutor.shutdown()
    }
}
