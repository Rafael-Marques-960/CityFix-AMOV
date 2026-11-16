package pt.isec.a2024152576.cityfix.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.jan.supabase.auth.auth
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.model.PendingIncident
import java.io.File

class UploadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as CityFixApp
        val file = File(inputData.getString("file") ?: return Result.failure())
        if (!file.exists()) return Result.failure()

        return try {
            app.supabase.auth.awaitInitialization()
            if (app.supabase.auth.currentUserOrNull() == null) return retry()

            var pending = Json.decodeFromString<PendingIncident>(file.readText())
            if (pending.incidentId == null) {
                val id = app.incidentRepository.submit(pending.params).getOrElse { return retry() }
                pending = pending.copy(incidentId = id)
                file.writeText(Json.encodeToString(pending))
            }
            app.mediaRepository.upload(pending.incidentId!!, pending.media).getOrElse { return retry() }

            pending.media.forEach { app.mediaRepository.delete(it) }
            file.delete()
            Result.success()
        } catch (e: Exception) {
            retry()
        }
    }

    private fun retry(): Result = Result.retry()
}
