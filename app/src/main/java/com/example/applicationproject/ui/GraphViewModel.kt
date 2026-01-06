package com.example.applicationproject.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.applicationproject.EasyOcrApi
import com.example.applicationproject.PriceHistoryPoint
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class GraphViewModel(application: Application) : AndroidViewModel(application) {
    private val BASE_URL = "https://melaniferous-macroscopically-desmond.ngrok-free.dev/"
    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    private val api = retrofit.create(EasyOcrApi::class.java)

    var historyPoints by mutableStateOf<List<PriceHistoryPoint>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun fetchHistory(code: String) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val history = api.getPriceHistory(code)
                historyPoints = history.sortedBy { it.timestamp }
            } catch (e: Exception) {
                errorMessage = "Failed to load history: ${e.message}"
                historyPoints = emptyList()
            } finally {
                isLoading = false
            }
        }
    }
}
