package pt.isec.a2024152576.cityfix.utils

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import pt.isec.a2024152576.cityfix.workers.ClosureReminderWorker
import java.util.concurrent.TimeUnit

object ClosureScheduler {

    private const val FOUR_DAYS_MS = 4 * TimeUtils.DAY_MS
    private const val PREFS_NAME = "closure_reminders"
    private const val REMIND_TAG = "closure_remind"

    fun schedule(context: Context, incidentId: Long, resolvedAtIso: String) {
        val resolvedMillis = TimeUtils.millis(resolvedAtIso)
        if (resolvedMillis <= 0L) return
        val now = System.currentTimeMillis()
        if (now >= resolvedMillis + TimeUtils.REOPEN_WINDOW_MS) return

        val remindDelayMs = (resolvedMillis + FOUR_DAYS_MS) - now
        if (remindDelayMs > 0) {
            val remindRequest = OneTimeWorkRequestBuilder<ClosureReminderWorker>()
                .setInputData(
                    workDataOf(
                        ClosureReminderWorker.KEY_INCIDENT_ID to incidentId,
                        ClosureReminderWorker.KEY_ACTION to ClosureReminderWorker.ACTION_REMIND
                    )
                )
                .setInitialDelay(remindDelayMs, TimeUnit.MILLISECONDS)
                .addTag(REMIND_TAG)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "closure_remind_$incidentId",
                ExistingWorkPolicy.REPLACE,
                remindRequest
            )
        } else {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val key = "reminded_${incidentId}_$resolvedAtIso"
            if (!prefs.getBoolean(key, false)) {
                prefs.edit().putBoolean(key, true).apply()
                val remindRequest = OneTimeWorkRequestBuilder<ClosureReminderWorker>()
                    .setInputData(
                        workDataOf(
                            ClosureReminderWorker.KEY_INCIDENT_ID to incidentId,
                            ClosureReminderWorker.KEY_ACTION to ClosureReminderWorker.ACTION_REMIND
                        )
                    )
                    .addTag(REMIND_TAG)
                    .build()

                WorkManager.getInstance(context).enqueueUniqueWork(
                    "closure_remind_$incidentId",
                    ExistingWorkPolicy.KEEP,
                    remindRequest
                )
            }
        }
    }

    fun cancel(context: Context, incidentId: Long) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork("closure_remind_$incidentId")
        workManager.cancelUniqueWork("closure_auto_close_$incidentId")
    }

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelAllWorkByTag(REMIND_TAG)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
