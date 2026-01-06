package com.example.applicationproject.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.applicationproject.EasyOcrApi
import com.example.applicationproject.NotificationHelper
import com.example.applicationproject.ProductSearchItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.Locale

class WatchListViewModel(application: Application) : AndroidViewModel(application) {
    private val watchListStore = WatchListStore(application)
    
    var watchListItems by mutableStateOf<List<ReceiptItem>>(emptyList())
        private set

    var searchResults by mutableStateOf<List<ProductSearchItem>>(emptyList())
        private set

    private var searchJob: Job? = null

    private val BASE_URL = "https://melaniferous-macroscopically-desmond.ngrok-free.dev/"
    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    private val api = retrofit.create(EasyOcrApi::class.java)

    init {
        viewModelScope.launch {
            watchListStore.watchListFlow.collectLatest { codes ->
                fetchDetailsForCodes(codes)
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchJob?.cancel()
        if (query.length < 2) {
            searchResults = emptyList()
            return
        }

        searchJob = viewModelScope.launch {
            delay(300) // Debounce
            try {
                val results = api.searchProducts(query)
                searchResults = results
            } catch (e: Exception) {
                searchResults = emptyList()
            }
        }
    }

    fun addToWatchList(code: String) {
        viewModelScope.launch {
            watchListStore.saveToWatchList(code)
            searchResults = emptyList()
        }
    }

    private suspend fun fetchDetailsForCodes(codes: Set<String>) {
        val items = codes.map { code ->
            try {
                val response = api.lookupProduct(code)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val currentPrice = String.format(Locale.UK, "%.2f", body.price)
                    
                    val lastPrice = watchListStore.getLastKnownPrice(code)
                    if (lastPrice != null && lastPrice != currentPrice) {
                        NotificationHelper.showNotification(
                            getApplication(),
                            "Price Change!",
                            "${body.name} is now £$currentPrice (was £$lastPrice)"
                        )
                    }
                    watchListStore.updateLastKnownPrice(code, currentPrice)

                    ReceiptItem(
                        code = code,
                        name = body.name,
                        price = currentPrice,
                        isOnWatchList = true
                    )
                } else {
                    ReceiptItem(code = code, name = "Unknown", price = "0.00", isOnWatchList = true)
                }
            } catch (e: Exception) {
                ReceiptItem(code = code, name = "Offline", price = "--", isOnWatchList = true)
            }
        }
        watchListItems = items
    }

    fun removeFromWatchList(code: String) {
        viewModelScope.launch {
            watchListStore.removeFromWatchList(code)
        }
    }
}
