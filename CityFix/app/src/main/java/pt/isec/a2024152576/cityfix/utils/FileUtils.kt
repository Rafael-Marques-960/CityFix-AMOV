package pt.isec.a2024152576.cityfix.utils

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import pt.isec.a2024152576.cityfix.model.MediaType
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object FileUtils {
    private fun mediaDir(context: Context) = File(context.filesDir, "media").apply { mkdirs() }

    fun mediaFile(context: Context, id: String, type: MediaType) =
        File(mediaDir(context), if (type == MediaType.VIDEO) "$id.mp4" else "$id.jpg")

    fun thumbFile(context: Context, id: String) = File(mediaDir(context), "${id}_thumb.jpg")

    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun captureUri(context: Context, extension: String): Uri {
        val dir = File(context.cacheDir, "capture").apply { mkdirs() }
        return uriFor(context, File(dir, "${UUID.randomUUID()}.$extension"))
    }

    fun copy(context: Context, source: Uri, destination: File) {
        context.contentResolver.openInputStream(source)?.use { input ->
            FileOutputStream(destination).use { output -> input.copyTo(output) }
        }
    }
}
