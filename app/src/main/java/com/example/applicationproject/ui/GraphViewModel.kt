package com.example.applicationproject.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.applicationproject.WatchListStore
import com.example.applicationproject.EasyOcrApi
import com.example.applicationproject.PriceHistoryPoint
import com.example.applicationproject.ProductSearchItem
import com.example.applicationproject.ProviderLookupRequest
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.Locale

class GraphViewModel(application: Application) : AndroidViewModel(application) {

    private val watchListStore = WatchListStore(application)

    var searchResults by mutableStateOf<List<ProductSearchItem>>(emptyList())
        private set
    var priceHistory by mutableStateOf<List<PriceHistoryPoint>>(emptyList())
        private set
    var selectedProduct by mutableStateOf<ProductSearchItem?>(null)
        private set
    
    var watchListItems by mutableStateOf<List<ProductSearchItem>>(emptyList())
        private set

    private val _selectedProvider = MutableStateFlow<String?>("All")
    val selectedProvider: StateFlow<String?> = _selectedProvider.asStateFlow()

    private var searchJob: Job? = null

    private val BASE_URL = "https://melaniferous-macroscopically-desmond.ngrok-free.dev/"

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val api = retrofit.create(EasyOcrApi::class.java)

    val providers = flow {
        val list = ReceiptExtractor.ALL_PROVIDERS.toMutableList()
        if (!list.contains("All")) list.add(0, "All")
        emit(list)
    }.stateIn(viewModelScope, SharingStarted.Lazily, listOf("All"))

    init {
        viewModelScope.launch {
            watchListStore.watchListFlow.collectLatest { entries ->
                fetchWatchlistDetails(entries)
            }
        }

        viewModelScope.launch {
            combine(snapshotFlow { selectedProduct }, _selectedProvider) { product, provider ->
                product to provider
            }.collectLatest { (product, provider) ->
                if (product != null) {
                    fetchPriceHistory(product.code, provider)
                }
            }
        }
    }

    private suspend fun fetchWatchlistDetails(entries: Set<String>) {
        if (entries.isEmpty()) {
            watchListItems = emptyList()
            return
        }
        
        val items = coroutineScope {
            entries.map { entry ->
                async {
                    val parts = entry.split("|")
                    val code = parts[0]
                    val provider = if (parts.size > 1) parts[1] else null
                    
                    try {
                        val response = api.lookupProduct(code, provider)
                        if (response.isSuccessful && response.body() != null) {
                            ProductSearchItem(code = code, name = response.body()!!.name, provider = provider)
                        } else {
                            ProductSearchItem(code = code, name = "Product $code", provider = provider)
                        }
                    } catch (e: Exception) {
                        null
                    }
                }
            }.awaitAll().filterNotNull()
        }
        
        // Use provider info to make watchlist selection more descriptive
        watchListItems = items.sortedBy { it.name }
    }

    fun onSearchQueryChanged(query: String) {
        searchJob?.cancel()
        if (query.length < 3) {
            searchResults = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            try {
                val rawResults = api.searchProducts(query)
                // Enrich search results with provider info
                val enriched = coroutineScope {
                    rawResults.map { product ->
                        async {
                            try {
                                val guesses = api.lookupProvidersForCodes(ProviderLookupRequest(listOf(product.code)))
                                product.copy(provider = if (guesses.isNotEmpty()) guesses.first().provider else "Unknown")
                            } catch (e: Exception) {
                                product
                            }
                        }
                    }.awaitAll()
                }
                searchResults = enriched
            } catch (e: Exception) {
                Log.e("GraphViewModel", "Search error", e)
            }
        }
    }

    fun onProductSelected(product: ProductSearchItem) {
        selectedProduct = product
        searchResults = emptyList()
        // If the item has a specific provider, switch the filter to it
        if (!product.provider.isNullOrBlank() && product.provider != "Unknown") {
            _selectedProvider.value = product.provider
        }
    }

    private suspend fun fetchPriceHistory(code: String, provider: String?) {
        try {
            val finalProvider = if (provider == "All") null else provider
            priceHistory = api.getPriceHistory(code, finalProvider)
        } catch (e: Exception) {
            Log.e("GraphViewModel", "History fetch error", e)
            priceHistory = emptyList()
        }
    }

    fun setProviderFilter(provider: String) {
        _selectedProvider.value = provider
    }
}
