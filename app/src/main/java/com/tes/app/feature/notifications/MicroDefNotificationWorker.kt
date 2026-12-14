package com.tes.app.feature.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tes.app.R
import com.tes.app.core.data.database.TesDao
import com.tes.app.core.domain.scheduler.ReviewPolicy
import com.tes.app.core.domain.scheduler.WeightedCandidate

class MicroDefNotificationWorker(
    private val appContext: Context,
    params: WorkerParameters,
    private val dao: TesDao,
    private val detailActivityClass: Class<*>,
    private val actionReceiverClass: Class<*>
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!canPostNotifications()) return Result.success()

        val now = System.currentTimeMillis()
        val activeCourseFilter = inputData.getString(KEY_COURSE_FILTER)
        val duePool = dao.getDueCandidatePool(
            nowMillis = now,
            courseFilter = activeCourseFilter,
            poolSize = 10
        )
        val candidates = if (duePool.isNotEmpty()) {
            duePool
        } else {
            dao.getFallbackCandidatePool(courseFilter = activeCourseFilter, poolSize = 6)
        }
        if (candidates.isEmpty()) return Result.success()

        val chosen = ReviewPolicy.selectWeighted(
            candidates.map { concept ->
                WeightedCandidate(
                    value = concept,
                    weight = concept.masteryWeight * concept.difficulty
                )
            }
        ) ?: return Result.success()

        val openDetailIntent = Intent(appContext, detailActivityClass).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_CONCEPT_ID, chosen.id)
        }
        val openDetailPending = PendingIntent.getActivity(
            appContext,
            chosen.id.hashCode(),
            openDetailIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val masteredPending = buildActionPendingIntent(chosen.id, ACTION_MARK_MASTERED, 1)
        val repeatSoonPending = buildActionPendingIntent(chosen.id, ACTION_REPEAT_SOON, 2)

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_tes)
            .setContentTitle("${chosen.term} · ${chosen.course}")
            .setContentText(chosen.microDefinition)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(chosen.microDefinition)
                    .setSummaryText("TES · ${chosen.topic}")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openDetailPending)
            .addAction(0, "Ya lo domino", masteredPending)
            .addAction(0, "Repetir pronto", repeatSoonPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(chosen.id.hashCode(), notification)
            dao.markAsShown(chosen.id, now)
        }
        return Result.success()
    }

    private fun canPostNotifications(): Boolean {
        if (!NotificationManagerCompat.from(appContext).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return true
    }

    private fun buildActionPendingIntent(
        conceptId: String,
        action: String,
        salt: Int
    ): PendingIntent {
        val intent = Intent(appContext, actionReceiverClass).apply {
            this.action = action
            putExtra(EXTRA_CONCEPT_ID, conceptId)
        }
        return PendingIntent.getBroadcast(
            appContext,
            conceptId.hashCode() + salt,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_ID = "tes_concept_alerts"
        const val KEY_COURSE_FILTER = "course_filter"
        const val EXTRA_CONCEPT_ID = "extra_concept_id"
        const val ACTION_MARK_MASTERED = "com.tes.app.ACTION_MARK_MASTERED"
        const val ACTION_REPEAT_SOON = "com.tes.app.ACTION_REPEAT_SOON"
    }
}
