package pt.isec.a2024152576.cityfix.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pt.isec.a2024152576.cityfix.model.PendingIncident
import pt.isec.a2024152576.cityfix.model.PendingAction
import pt.isec.a2024152576.cityfix.workers.OperatorActionWorker
import pt.isec.a2024152576.cityfix.workers.UploadWorker
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

class UploadQueue(private val context: Context) {

    companion object {
        const val UPLOAD_TAG = "incident_upload"
        const val ACTION_TAG = "operator_action"

        fun isPermanent(error: Throwable?): Boolean {
            if (error == null) return false
            val message = error.message ?: ""
            if (message.contains("Only active citizens") ||
                message.contains("Category is not active") ||
                message.contains("row-level security")
            ) return true
            val status = (error as? RestException)?.statusCode ?: return false
            return status in 400..499 && status != 401 && status != 408 && status != 429
        }
    }

    fun isOnline(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork)
        return capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun enqueue(pending: PendingIncident) {
        val folder = File(context.filesDir, "pending").apply { mkdirs() }
        val file = File(folder, "${UUID.randomUUID()}.json")
        file.writeText(Json.encodeToString(pending))

        val request = OneTimeWorkRequestBuilder<UploadWorker>()
            .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setInputData(workDataOf("file" to file.absolutePath))
            .addTag(UPLOAD_TAG)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(file.name, ExistingWorkPolicy.KEEP, request)
    }

    fun enqueueAction(action: PendingAction) {
        val folder = actionFolder(action.incidentId).apply { mkdirs() }
        val file = File(folder, "${System.currentTimeMillis()}_${UUID.randomUUID()}.json")
        file.writeText(Json.encodeToString(action))

        val request = OneTimeWorkRequestBuilder<OperatorActionWorker>()
            .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setInputData(workDataOf("incidentId" to action.incidentId))
            .addTag(ACTION_TAG)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("operator_action_${action.incidentId}", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    fun actionFiles(incidentId: Long): List<File> =
        actionFolder(incidentId).listFiles()?.filter { it.extension == "json" }?.sortedBy { it.name } ?: emptyList()

    fun pendingActions(incidentId: Long): List<PendingAction> =
        actionFiles(incidentId).mapNotNull { runCatching { Json.decodeFromString<PendingAction>(it.readText()) }.getOrNull() }

    fun actionChanges(): Flow<Unit> =
        WorkManager.getInstance(context).getWorkInfosByTagFlow(ACTION_TAG).map { }

    private fun actionFolder(incidentId: Long) = File(context.filesDir, "pending_actions/$incidentId")

    fun uploadChanges(): Flow<Unit> =
        WorkManager.getInstance(context).getWorkInfosByTagFlow(UPLOAD_TAG).map { }
}
