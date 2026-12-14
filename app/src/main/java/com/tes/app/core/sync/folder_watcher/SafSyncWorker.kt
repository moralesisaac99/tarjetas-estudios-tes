package com.tes.app.core.sync.folder_watcher

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tes.app.core.di.AppContainerProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class SafSyncWorker(
    private val appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val provider = appContext.applicationContext as? AppContainerProvider
            ?: return Result.failure()
        val container = provider.container
        val treeUri = container.preferences.getSafUri() ?: return Result.success()

        val report = container.folderScanner.scanRootFolder(treeUri)
        val timestamp = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
        val summary = buildString {
            append("$timestamp · ")
            append("${report.importedPacks} paquetes (${report.importedConcepts} conceptos), ")
            append("${report.syncedMediaFiles} medios")
            if (report.quarantinedPacks > 0) {
                append(" · ${report.quarantinedPacks} en cuarentena")
            }
        }
        container.preferences.setLastSyncSummary(summary)
        return Result.success()
    }

    companion object {
        private const val UNIQUE_PERIODIC_WORK = "tes_saf_periodic_sync"
        private const val UNIQUE_IMMEDIATE_WORK = "tes_saf_manual_sync"

        fun schedulePeriodic(
            context: Context,
            intervalHours: Long,
            replaceExisting: Boolean = false
        ) {
            val request = PeriodicWorkRequestBuilder<SafSyncWorker>(
                intervalHours.coerceAtLeast(1L),
                TimeUnit.HOURS
            ).build()

            val policy = if (replaceExisting) {
                ExistingPeriodicWorkPolicy.UPDATE
            } else {
                ExistingPeriodicWorkPolicy.KEEP
            }

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK,
                policy,
                request
            )
        }

        fun enqueueImmediate(context: Context) {
            val request = OneTimeWorkRequestBuilder<SafSyncWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_IMMEDIATE_WORK,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
