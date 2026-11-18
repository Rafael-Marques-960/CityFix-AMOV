package pt.isec.a2024152576.cityfix.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PickedMedia(
    val id: String,
    val type: MediaType,
    val path: String,
    val thumbPath: String,
    val uploaded: Boolean = false
)

@Serializable
data class IncidentMediaInsert(
    @SerialName("incident_id") val incidentId: Long,
    @SerialName("uploader_id") val uploaderId: String,
    @SerialName("media_type") val mediaType: MediaType,
    val url: String,
    @SerialName("thumb_url") val thumbUrl: String,
    val proof: Boolean = false
)

@Serializable
data class PendingAction(
    val incidentId: Long,
    val status: IncidentStatus,
    val fromInfoRequest: Boolean = false,
    val media: List<PickedMedia> = emptyList()
)
