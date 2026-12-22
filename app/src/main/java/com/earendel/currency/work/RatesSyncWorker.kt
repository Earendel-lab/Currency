package com.earendel.currency.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.earendel.currency.CurrencyApp

class RatesSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as CurrencyApp
        val success = app.container.ratesRepository.refresh(force = true)
        return if (success) Result.success() else Result.retry()
    }
}
