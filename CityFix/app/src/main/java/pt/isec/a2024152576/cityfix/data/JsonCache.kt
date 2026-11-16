package pt.isec.a2024152576.cityfix.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File

class JsonCache(context: Context) {
    private val folder = File(context.filesDir, "cache").apply { mkdirs() }
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun <T> write(key: String, serializer: KSerializer<T>, value: T) = withContext(Dispatchers.IO) {
        runCatching {
            File(folder, "$key.json").writeText(json.encodeToString(serializer, value))
        }
    }

    suspend fun <T> read(key: String, serializer: KSerializer<T>): T? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(folder, "$key.json")
            if (file.exists()) json.decodeFromString(serializer, file.readText()) else null
        }.getOrNull()
    }
}
