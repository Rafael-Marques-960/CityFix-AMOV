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
import pt.isec.a2024152576.cityfix.model.PendingAction
import pt.isec.a2024152576.cityfix.ui.label
import pt.isec.a2024152576.cityfix.utils.NotificationHelper
import java.io.File

class OperatorActionWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as CityFixApp
        val incidentId = inputData.getLong("incidentId", -1)
        if (incidentId == -1L) return Result.failure()

        return try {
            app.supabase.auth.awaitInitialization()
            if (app.supabase.auth.currentUserOrNull() == null) {
                return Result.retry()
            }
            for (file in app.uploadQueue.actionFiles(incidentId)) {
                if (!process(app, file)) return Result.retry()
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private suspend fun process(app: CityFixApp, file: File): Boolean {
        var current = try {
            Json.decodeFromString<PendingAction>(file.readText())
        } catch (_: Exception) {
            file.delete()
            return true
        }

        for (item in current.media) {
            if (item.uploaded) continue
            app.mediaRepository.uploadOne(current.incidentId, item, proof = true).getOrElse {
                return failOrRetry(app, file, current, it)
            }
            current = current.copy(media = current.media.map { if (it.id == item.id) it.copy(uploaded = true) else it })
            file.writeText(Json.encodeToString(current))
        }

        val result = if (current.fromInfoRequest) app.incidentRepository.startWorkPending(current.incidentId)
        else app.incidentRepository.changeStatus(current.incidentId, current.status)
        result.getOrElse { return failOrRetry(app, file, current, it) }

        current.media.forEach { app.mediaRepository.delete(it) }
        file.delete()
        NotificationHelper.notify(
            app,
            NotificationHelper.CHANNEL_UPLOADS,
            current.incidentId.toInt() + NotificationHelper.UPLOAD_OFFSET,
            app.getString(R.string.sync_sent_title, current.incidentId),
            app.getString(current.status.label),
            NotificationHelper.incidentIntent(app, current.incidentId)
        )
        return true
    }

    private fun failOrRetry(app: CityFixApp, file: File, pending: PendingAction, error: Throwable): Boolean {
        if (!UploadQueue.isPermanent(error)) return false
        pending.media.forEach { app.mediaRepository.delete(it) }
        file.delete()
        NotificationHelper.notify(
            app,
            NotificationHelper.CHANNEL_UPLOADS,
            file.name.hashCode(),
            app.getString(R.string.sync_failed_title),
            app.getString(R.string.sync_failed_text),
            null
        )
        return true
    }
}
