package pt.isec.a2024152576.cityfix.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pt.isec.a2024152576.cityfix.model.PendingIncident
import pt.isec.a2024152576.cityfix.workers.UploadWorker
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

class UploadQueue(private val context: Context) {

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
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(file.name, ExistingWorkPolicy.KEEP, request)
    }
}
