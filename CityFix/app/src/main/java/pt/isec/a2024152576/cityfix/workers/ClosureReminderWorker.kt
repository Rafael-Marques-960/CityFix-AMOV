package pt.isec.a2024152576.cityfix.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.model.IncidentStatus
import pt.isec.a2024152576.cityfix.model.IncidentView
import pt.isec.a2024152576.cityfix.utils.NotificationHelper

class ClosureReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val incidentId = inputData.getLong(KEY_INCIDENT_ID, -1L)
        val action = inputData.getString(KEY_ACTION) ?: return Result.failure()
        if (incidentId == -1L) return Result.failure()

        val app = applicationContext as CityFixApp
        val incident = app.incidentRepository.incident(incidentId, IncidentView.CITIZEN).getOrNull()
            ?: return if (runAttemptCount < 3) Result.retry() else Result.failure()

        if (incident.status != IncidentStatus.RESOLVED) {
            return Result.success()
        }

        return when (action) {
            ACTION_REMIND -> {
                NotificationHelper.showClosureReminder(applicationContext, incidentId, incident.categoryName)
                Result.success()
            }
            ACTION_CLOSE -> {
                val note = applicationContext.getString(R.string.closure_auto_note)
                val updateResult = app.incidentRepository.changeStatus(incidentId, IncidentStatus.CLOSED, note)
                if (updateResult.isSuccess) Result.success()
                else if (runAttemptCount < 3) Result.retry() else Result.failure()
            }
            else -> Result.failure()
        }
    }

    companion object {
        const val KEY_INCIDENT_ID = "incident_id"
        const val KEY_ACTION = "action"
        const val ACTION_REMIND = "action_remind"
        const val ACTION_CLOSE = "action_close"
    }
}