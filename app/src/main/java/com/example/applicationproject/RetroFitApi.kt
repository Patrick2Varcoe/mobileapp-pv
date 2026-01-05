package com.example.applicationproject

import okhttp3.MultipartBody
import retrofit2.Call
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface EasyOcrApi {
    @Multipart
    @POST("ocr")
    fun uploadImage(
        @Part image: MultipartBody.Part
    ): Call<OcrResponse>
}

data class OcrResponse(
    val status: String,
    val text: String?,
    val error: String?
)
