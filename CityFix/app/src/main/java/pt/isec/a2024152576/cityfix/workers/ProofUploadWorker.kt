package pt.isec.a2024152576.cityfix.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import pt.isec.a2024152576.cityfix.CityFixApp
import pt.isec.a2024152576.cityfix.model.PickedMedia

class ProofUploadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as CityFixApp
        val incidentId = inputData.getLong("incidentId", -1)
        val json = inputData.getString("media") ?: return Result.failure()
        if (incidentId == -1L) return Result.failure()

        val media = try {
            Json.decodeFromString<PickedMedia>(json)
        } catch (_: Exception) {
            return Result.failure()
        }

        return try {
            app.supabase.auth.awaitInitialization()
            val result = app.mediaRepository.upload(incidentId, listOf(media), proof = true)
            if (result.isSuccess) {
                app.mediaRepository.delete(media)
                Result.success()
            } else {
                retryOrFail(app, media)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            retryOrFail(app, media)
        }
    }

    private fun retryOrFail(app: CityFixApp, media: PickedMedia): Result {
        return if (runAttemptCount >= 3) {
            app.mediaRepository.delete(media)
            Result.failure()
        } else {
            Result.retry()
        }
    }
}
