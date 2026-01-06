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
    val items: List<ReceiptItem>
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
    val name: String
)

data class PriceHistoryPoint(
    val timestamp: Long,
    val price: Double
)

interface EasyOcrApi {
    @POST("submit-receipt")
    suspend fun submitReceipt(
        @Body submission: ReceiptSubmission
    ): Response<ServerResponse>

    @GET("lookup-product/{code}")
    suspend fun lookupProduct(
        @Path("code") code: String
    ): Response<ProductLookupResponse>

    @GET("search-products")
    suspend fun searchProducts(
        @Query("query") query: String
    ): List<ProductSearchItem>

    @GET("price_history/{code}")
    suspend fun getPriceHistory(
        @Path("code") code: String
    ): List<PriceHistoryPoint>
}
