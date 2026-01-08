package com.example.applicationproject

import android.content.Context
import androidx.work.*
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
        val watchListEntries = watchListStore.watchListFlow.first()
        if (watchListEntries.isEmpty()) return Result.success()

        for (entry in watchListEntries) {
            try {
                val parts = entry.split("|")
                val code = parts[0]
                val provider = if (parts.size > 1) parts[1] else "Unknown"

                val lookupProvider = if (provider == "Unknown") null else provider
                val response = api.lookupProduct(code, lookupProvider)
                
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val currentPrice = String.format(Locale.UK, "%.2f", body.price)
                    val lastPrice = watchListStore.getLastKnownPrice(code, provider)

                    if (lastPrice != null && lastPrice != currentPrice) {
                        NotificationHelper.showNotification(
                            applicationContext,
                            "Price Change Alert!",
                            "${body.name} at $provider is now £$currentPrice (was £$lastPrice)"
                        )
                    }
                    watchListStore.updateLastKnownPrice(code, provider, currentPrice)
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
