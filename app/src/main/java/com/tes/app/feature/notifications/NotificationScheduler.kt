package com.tes.app.feature.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object NotificationScheduler {

    private const val UNIQUE_PERIODIC_NOTIF = "tes_periodic_notification"
    private const val UNIQUE_TEST_NOTIF = "tes_test_notification"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            MicroDefNotificationWorker.CHANNEL_ID,
            "Tarjetas de estudios (TES)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Micro-definiciones aleatorias ponderadas para repaso diario."
        }
        manager.createNotificationChannel(channel)
    }

    fun schedulePeriodic(
        context: Context,
        intervalMinutes: Long,
        courseFilter: String?,
        replaceExisting: Boolean = false
    ) {
        val input = Data.Builder()
            .putString(MicroDefNotificationWorker.KEY_COURSE_FILTER, courseFilter)
            .build()

        val request = PeriodicWorkRequestBuilder<MicroDefNotificationWorker>(
            intervalMinutes.coerceAtLeast(15L),
            TimeUnit.MINUTES
        )
            .setInputData(input)
            .build()

        val policy = if (replaceExisting) {
            ExistingPeriodicWorkPolicy.UPDATE
        } else {
            ExistingPeriodicWorkPolicy.KEEP
        }

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_NOTIF,
            policy,
            request
        )
    }

    fun sendImmediateTest(context: Context, courseFilter: String?) {
        val input = Data.Builder()
            .putString(MicroDefNotificationWorker.KEY_COURSE_FILTER, courseFilter)
            .build()

        val request = OneTimeWorkRequestBuilder<MicroDefNotificationWorker>()
            .setInputData(input)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_TEST_NOTIF,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
