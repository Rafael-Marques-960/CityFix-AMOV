package pt.isec.a2024152576.cityfix.utils

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import pt.isec.a2024152576.cityfix.workers.ClosureReminderWorker
import java.util.concurrent.TimeUnit

object ClosureScheduler {

    private const val FOUR_DAYS_MS = 4 * TimeUtils.DAY_MS
    private const val FIVE_DAYS_MS = 5 * TimeUtils.DAY_MS

    fun schedule(context: Context, incidentId: Long, resolvedAtIso: String) {
        val resolvedMillis = TimeUtils.millis(resolvedAtIso)
        val now = System.currentTimeMillis()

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
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "closure_remind_$incidentId",
                ExistingWorkPolicy.REPLACE,
                remindRequest
            )
        }

        val closeDelayMs = (resolvedMillis + FIVE_DAYS_MS) - now
        if (closeDelayMs > 0) {
            val closeConstraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val closeRequest = OneTimeWorkRequestBuilder<ClosureReminderWorker>()
                .setInputData(
                    workDataOf(
                        ClosureReminderWorker.KEY_INCIDENT_ID to incidentId,
                        ClosureReminderWorker.KEY_ACTION to ClosureReminderWorker.ACTION_CLOSE
                    )
                )
                .setInitialDelay(closeDelayMs, TimeUnit.MILLISECONDS)
                .setConstraints(closeConstraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "closure_auto_close_$incidentId",
                ExistingWorkPolicy.REPLACE,
                closeRequest
            )
        }
    }

    fun cancel(context: Context, incidentId: Long) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork("closure_remind_$incidentId")
        workManager.cancelUniqueWork("closure_auto_close_$incidentId")
    }
}