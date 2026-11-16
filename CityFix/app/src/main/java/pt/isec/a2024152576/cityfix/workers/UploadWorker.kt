package pt.isec.a2024152576.cityfix.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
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

        var current = try {
            Json.decodeFromString<PendingIncident>(file.readText())
        } catch (_: Exception) {
            file.delete()
            return Result.failure()
        }

        return try {
            app.supabase.auth.awaitInitialization()
            if (app.supabase.auth.currentUserOrNull() == null) {
                return retryOrFail(app, file, current)
            }

            if (current.incidentId == null) {
                val id = app.incidentRepository.submit(current.params).getOrElse {
                    return retryOrFail(app, file, current, it)
                }
                current = current.copy(incidentId = id)
                file.writeText(Json.encodeToString(current))
            }
            app.mediaRepository.upload(current.incidentId!!, current.media).getOrElse {
                return retryOrFail(app, file, current, it)
            }

            current.media.forEach { app.mediaRepository.delete(it) }
            file.delete()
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
        return Result.failure()
    }

    private fun retryOrFail(
        app: CityFixApp,
        file: File,
        pending: PendingIncident?,
        error: Throwable? = null
    ): Result {
        val permanent = error?.message?.let {
            it.contains("Only active citizens") || it.contains("Category is not active")
        } == true
        return if (permanent || runAttemptCount >= 3) {
            fail(app, file, pending)
        } else {
            Result.retry()
        }
    }
}
