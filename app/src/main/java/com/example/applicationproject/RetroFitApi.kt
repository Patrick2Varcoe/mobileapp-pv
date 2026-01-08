package com.example.applicationproject

import com.example.applicationproject.ui.ReceiptItem
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class ReceiptSubmission(
    val timestamp: Long = System.currentTimeMillis(),
    val items: List<ReceiptItem>,
    val provider: String = "Unknown"
)

data class ServerResponse(
    val success: Boolean,
    val message: String
)

data class ProductLookupResponse(
    val name: String,
    val name_confidence: Double,
    val price: Double,
    val price_confidence: Double
)

data class ProductSearchItem(
    val code: String,
    val name: String,
    val provider: String? = null
)

data class PriceHistoryPoint(
    val timestamp: Long,
    val price: Double
)

data class ArchivedReceipt(
    val id: Int,
    val timestamp: String,
    val provider: String = "Unknown",
    val items: List<ReceiptItem>,
    val totalPrice: Double
)

data class ProviderGuess(
    val provider: String,
    val count: Int
)

data class ProviderLookupRequest(
    val codes: List<String>
)

interface EasyOcrApi {
    @POST("submit-receipt")
    suspend fun submitReceipt(
        @Body submission: ReceiptSubmission
    ): Response<ServerResponse>

    @GET("lookup-product/{code}")
    suspend fun lookupProduct(
        @Path("code") code: String,
        @Query("provider") provider: String? = null
    ): Response<ProductLookupResponse>

    @POST("lookup-providers")
    suspend fun lookupProvidersForCodes(@Body codes: ProviderLookupRequest): List<ProviderGuess>

    @GET("search-products")
    suspend fun searchProducts(
        @Query("query") query: String
    ): List<ProductSearchItem>

    @GET("price_history/{code}")
    suspend fun getPriceHistory(
        @Path("code") code: String,
        @Query("provider") provider: String? = null
    ): List<PriceHistoryPoint>

    @GET("receipt-archive")
    suspend fun getReceiptArchive(): List<ArchivedReceipt>
}
