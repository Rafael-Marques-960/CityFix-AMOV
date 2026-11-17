package pt.isec.a2024152576.cityfix.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.jan.supabase.auth.auth
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.model.IncidentStatus
import pt.isec.a2024152576.cityfix.model.IncidentView
import pt.isec.a2024152576.cityfix.utils.NotificationHelper

class ClosureReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val incidentId = inputData.getLong(KEY_INCIDENT_ID, -1L)
        if (incidentId == -1L) return Result.failure()

        val action = inputData.getString(KEY_ACTION) ?: ACTION_REMIND
        if (action != ACTION_REMIND) return Result.success()

        val app = applicationContext as CityFixApp
        app.supabase.auth.awaitInitialization()
        val incident = app.incidentRepository.incident(incidentId, IncidentView.CITIZEN).getOrNull()
            ?: return if (runAttemptCount < 3) Result.retry() else Result.failure()

        if (incident.status != IncidentStatus.RESOLVED) {
            return Result.success()
        }

        NotificationHelper.showClosureReminder(applicationContext, incidentId, incident.categoryName)
        return Result.success()
    }

    companion object {
        const val KEY_INCIDENT_ID = "incident_id"
        const val KEY_ACTION = "action"
        const val ACTION_REMIND = "action_remind"
    }
}