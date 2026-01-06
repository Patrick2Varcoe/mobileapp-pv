package com.example.applicationproject.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.applicationproject.EasyOcrApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.Locale

class WatchListViewModel(application: Application) : AndroidViewModel(application) {
    private val watchListStore = WatchListStore(application)
    
    var watchListItems by mutableStateOf<List<ReceiptItem>>(emptyList())
        private set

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

    private suspend fun fetchDetailsForCodes(codes: Set<String>) {
        val items = codes.map { code ->
            try {
                val response = api.lookupProduct(code)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    ReceiptItem(
                        code = code,
                        name = body.name,
                        price = String.format(Locale.UK, "%.2f", body.price),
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
