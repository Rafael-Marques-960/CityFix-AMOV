package pt.isec.a2024152576.cityfix.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.data.UploadQueue
import pt.isec.a2024152576.cityfix.model.IncidentView
import pt.isec.a2024152576.cityfix.model.PendingIncident
import pt.isec.a2024152576.cityfix.utils.NotificationHelper
import java.io.File

class UploadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as CityFixApp
        val file = File(inputData.getString("file") ?: return Result.failure())
        if (!file.exists()) return Result.failure()

        var current = try {
            Json.decodeFromString<PendingIncident>(file.readText())
        } catch (_: Exception) {
            file.delete()
            return Result.failure()
        }

        return try {
            app.supabase.auth.awaitInitialization()
            if (app.supabase.auth.currentUserOrNull() == null) {
                return Result.retry()
            }

            if (current.incidentId == null) {
                val id = app.incidentRepository.submit(current.params).getOrElse {
                    return retryOrFail(app, file, current, it)
                }
                current = current.copy(incidentId = id)
                file.writeText(Json.encodeToString(current))
            }
            for (item in current.media) {
                if (item.uploaded) continue
                app.mediaRepository.uploadOne(current.incidentId!!, item).getOrElse {
                    return retryOrFail(app, file, current, it)
                }
                current = current.copy(media = current.media.map { if (it.id == item.id) it.copy(uploaded = true) else it })
                file.writeText(Json.encodeToString(current))
            }

            current.media.forEach { app.mediaRepository.delete(it) }
            file.delete()
            val id = current.incidentId!!
            val authors = app.incidentRepository.incident(id, IncidentView.CITIZEN).getOrNull()?.authorCount ?: 1
            NotificationHelper.notify(
                app,
                NotificationHelper.CHANNEL_UPLOADS,
                id.toInt() + NotificationHelper.UPLOAD_OFFSET,
                app.getString(R.string.sync_sent_title, id),
                app.getString(if (authors > 1) R.string.incident_joined_group else R.string.sync_sent_text),
                NotificationHelper.incidentIntent(app, id)
            )
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            retryOrFail(app, file, current, e)
        }
    }

    private fun fail(app: CityFixApp, file: File, pending: PendingIncident?): Result {
        pending?.media?.forEach { app.mediaRepository.delete(it) }
        file.delete()
        NotificationHelper.notify(
            app,
            NotificationHelper.CHANNEL_UPLOADS,
            file.name.hashCode(),
            app.getString(R.string.sync_failed_title),
            app.getString(R.string.sync_failed_text),
            null
        )
        return Result.failure()
    }

    private fun retryOrFail(
        app: CityFixApp,
        file: File,
        pending: PendingIncident?,
        error: Throwable? = null
    ): Result {
        return if (UploadQueue.isPermanent(error)) {
            fail(app, file, pending)
        } else {
            Result.retry()
        }
    }
}
