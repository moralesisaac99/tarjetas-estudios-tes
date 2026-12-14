package com.tes.app.feature.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.tes.app.core.di.AppContainerProvider
import com.tes.app.core.domain.scheduler.ReviewOutcome
import com.tes.app.core.domain.scheduler.ReviewPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val conceptId = intent.getStringExtra(MicroDefNotificationWorker.EXTRA_CONCEPT_ID) ?: return
        val outcome = when (intent.action) {
            MicroDefNotificationWorker.ACTION_MARK_MASTERED -> ReviewOutcome.MASTERED
            MicroDefNotificationWorker.ACTION_REPEAT_SOON -> ReviewOutcome.REPEAT_SOON
            else -> return
        }

        val provider = context.applicationContext as? AppContainerProvider ?: return
        val dao = provider.container.dao
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val concept = dao.getConceptById(conceptId) ?: return@launch
                val now = System.currentTimeMillis()
                val next = ReviewPolicy.computeNextState(
                    currentWeight = concept.masteryWeight,
                    difficulty = concept.difficulty,
                    outcome = outcome,
                    nowMillis = now
                )
                dao.recordReview(
                    conceptId = concept.id,
                    newWeight = next.masteryWeight,
                    nowMillis = now,
                    nextDueAt = next.nextDueAt
                )
                NotificationManagerCompat.from(context).cancel(concept.id.hashCode())
            } finally {
                pendingResult.finish()
            }
        }
    }
}
