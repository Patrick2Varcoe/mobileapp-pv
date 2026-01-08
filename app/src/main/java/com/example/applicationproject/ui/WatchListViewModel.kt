package com.example.applicationproject.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.applicationproject.EasyOcrApi
import com.example.applicationproject.ProductSearchItem
import com.example.applicationproject.ProviderLookupRequest
import com.example.applicationproject.WatchListStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.Locale

class WatchListViewModel(application: Application) : AndroidViewModel(application) {

    private val watchListStore = WatchListStore(application)
    private val updateMutex = Mutex()

    var watchListItems by mutableStateOf<List<ReceiptItem>>(emptyList())
        private set

    var searchResults by mutableStateOf<List<ProductSearchItem>>(emptyList())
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
        // Use the centralized list from ReceiptExtractor and ensure "All" is at the top
        val list = ReceiptExtractor.ALL_PROVIDERS.toMutableList()
        if (!list.contains("All")) list.add(0, "All")
        emit(list)
    }.stateIn(viewModelScope, SharingStarted.Lazily, listOf("All"))

    init {
        viewModelScope.launch {
            combine(watchListStore.watchListFlow, _selectedProvider) { items, provider ->
                items to provider
            }
            .debounce(100) // Prevent rapid-fire updates when switching filters
            .collectLatest { (items, filterProvider) ->
                updateMutex.withLock {
                    fetchWatchlistDetails(items, filterProvider)
                }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchJob?.cancel()
        if (query.length < 3) {
            searchResults = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(300) // Debounce search
            try {
                val rawResults = api.searchProducts(query)
                
                // Enrich results with provider information
                val enrichedResults = coroutineScope {
                    rawResults.map { product ->
                        async {
                            try {
                                val guesses = api.lookupProvidersForCodes(ProviderLookupRequest(listOf(product.code)))
                                if (guesses.isNotEmpty()) {
                                    product.copy(provider = guesses.first().provider)
                                } else {
                                    product.copy(provider = "Unknown")
                                }
                            } catch (e: Exception) {
                                product.copy(provider = "Unknown")
                            }
                        }
                    }.awaitAll()
                }
                
                searchResults = enrichedResults
            } catch (e: Exception) {
                Log.e("WatchListViewModel", "Search error", e)
            }
        }
    }

    private suspend fun fetchWatchlistDetails(watchListEntries: Set<String>, filterProvider: String?) {
        if (watchListEntries.isEmpty()) {
            watchListItems = emptyList()
            return
        }

        // Strict Filtering
        val filteredEntries = if (filterProvider == null || filterProvider == "All") {
            watchListEntries
        } else {
            watchListEntries.filter { it.endsWith("|$filterProvider") }
        }

        val items = coroutineScope {
            filteredEntries.map { entry ->
                async {
                    val parts = entry.split("|")
                    val code = parts[0]
                    val itemProvider = if (parts.size > 1) parts[1] else "Unknown"
                    
                    try {
                        val lookupProvider = if (itemProvider == "Unknown") null else itemProvider
                        val response = api.lookupProduct(code, lookupProvider)
                        
                        if (response.isSuccessful && response.body() != null) {
                            val product = response.body()!!
                            ReceiptItem(
                                code = code, 
                                name = product.name, 
                                price = String.format(Locale.UK, "%.2f", product.price),
                                provider = itemProvider
                            )
                        } else {
                            ReceiptItem(
                                code = code,
                                name = "Unknown Product",
                                price = "0.00",
                                provider = itemProvider
                            )
                        }
                    } catch (e: Exception) {
                        Log.e("WatchListViewModel", "Lookup error for $code", e)
                        null
                    }
                }
            }.awaitAll().filterNotNull()
        }
        
        watchListItems = items.sortedBy { it.name }
    }

    fun addToWatchList(code: String, provider: String?) {
        viewModelScope.launch {
            val currentFilter = _selectedProvider.value
            
            // Priority:
            // 1. Specific store provided from search result
            // 2. Currently selected store filter (if not "All")
            // 3. Last resort lookup (already done in search enrichment, but safe fallback)
            val providerToSave = when {
                !provider.isNullOrBlank() && provider != "Unknown" -> provider
                currentFilter != null && currentFilter != "All" -> currentFilter
                else -> "Unknown"
            }
            
            watchListStore.saveToWatchList(code, providerToSave)
            searchResults = emptyList()
        }
    }

    fun removeFromWatchList(code: String, provider: String) {
        viewModelScope.launch {
            watchListStore.removeFromWatchList(code, provider)
        }
    }

    fun setProviderFilter(provider: String) {
        _selectedProvider.value = provider
    }
}
