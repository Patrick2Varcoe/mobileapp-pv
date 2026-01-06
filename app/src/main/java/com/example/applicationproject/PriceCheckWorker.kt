package com.example.applicationproject

import android.content.Context
import androidx.work.*
import com.example.applicationproject.ui.WatchListStore
import kotlinx.coroutines.flow.first
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.*
import java.util.concurrent.TimeUnit

class PriceCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    private val watchListStore = WatchListStore(context)
    private val BASE_URL = "https://melaniferous-macroscopically-desmond.ngrok-free.dev/"
    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    private val api = retrofit.create(EasyOcrApi::class.java)

    override suspend fun doWork(): Result {
        val codes = watchListStore.watchListFlow.first()
        if (codes.isEmpty()) return Result.success()

        for (code in codes) {
            try {
                val response = api.lookupProduct(code)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val currentPrice = String.format(Locale.UK, "%.2f", body.price)
                    val lastPrice = watchListStore.getLastKnownPrice(code)

                    if (lastPrice != null && lastPrice != currentPrice) {
                        NotificationHelper.showNotification(
                            applicationContext,
                            "Background Update: Price Change!",
                            "${body.name} is now £$currentPrice (was £$lastPrice)"
                        )
                    }
                    watchListStore.updateLastKnownPrice(code, currentPrice)
                }
            } catch (e: Exception) {
                // Skip if network fails
            }
        }

        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<PriceCheckWorker>(1, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "price_check_work",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun runOnce(context: Context) {
            val request = OneTimeWorkRequestBuilder<PriceCheckWorker>()
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
