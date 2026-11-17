package pt.isec.a2024152576.cityfix.data

import android.content.Context
import android.net.Uri
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.isec.a2024152576.cityfix.model.IncidentMediaInsert
import pt.isec.a2024152576.cityfix.model.MediaType
import pt.isec.a2024152576.cityfix.model.PickedMedia
import pt.isec.a2024152576.cityfix.utils.FileUtils
import pt.isec.a2024152576.cityfix.utils.ImageUtils
import java.io.File
import java.util.UUID

class MediaRepository(
    private val context: Context,
    private val supabase: SupabaseClient
) {

    suspend fun prepare(uri: Uri): PickedMedia? = withContext(Dispatchers.IO) {
        try {
            val id = UUID.randomUUID().toString().replace("-", "")
            val isVideo = context.contentResolver.getType(uri)?.startsWith("video") == true
            val type = if (isVideo) MediaType.VIDEO else MediaType.IMAGE
            val file = FileUtils.mediaFile(context, id, type)
            val thumb = FileUtils.thumbFile(context, id)

            if (isVideo) {
                FileUtils.copy(context, uri, file)
                if (file.length() > MAX_VIDEO_BYTES) {
                    file.delete()
                    return@withContext null
                }
                thumb.writeBytes(ImageUtils.videoThumbnail(file) ?: error("No video frame"))
            } else {
                file.writeBytes(ImageUtils.scaledJpeg(context, uri, ImageUtils.FULL_SIZE, 80))
                thumb.writeBytes(ImageUtils.scaledJpeg(context, uri, ImageUtils.THUMB_SIZE, 70))
            }
            PickedMedia(id, type, file.absolutePath, thumb.absolutePath)
        } catch (e: Exception) {
            null
        }
    }

    fun delete(media: PickedMedia) {
        File(media.path).delete()
        File(media.thumbPath).delete()
    }

    suspend fun uploadOne(incidentId: Long, item: PickedMedia, proof: Boolean = false): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
            val bucket = supabase.storage.from(BUCKET)
            val folder = "$uid/$incidentId"
            val name = File(item.path).name
            bucket.upload("$folder/$name", File(item.path).readBytes()) { upsert = true }
            bucket.upload("$folder/${item.id}_thumb.jpg", File(item.thumbPath).readBytes()) { upsert = true }
            val row = IncidentMediaInsert(
                incidentId = incidentId,
                uploaderId = uid,
                mediaType = item.type,
                url = bucket.publicUrl("$folder/$name"),
                thumbUrl = bucket.publicUrl("$folder/${item.id}_thumb.jpg"),
                proof = proof
            )
            supabase.postgrest.from("incident_media").insert(row)
            Unit
        }
    }

    suspend fun upload(incidentId: Long, media: List<PickedMedia>, proof: Boolean = false): Result<Unit> {
        media.forEach { item ->
            uploadOne(incidentId, item, proof).onFailure { return Result.failure(it) }
        }
        return Result.success(Unit)
    }

    companion object {
        const val BUCKET = "incidents"
        const val MAX_VIDEO_BYTES = 50L * 1024 * 1024
    }
}
