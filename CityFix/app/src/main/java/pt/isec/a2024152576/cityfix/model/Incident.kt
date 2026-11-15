package pt.isec.a2024152576.cityfix.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Incident(
    val id: Long,
    val situation: Situation,
    val description: String,
    val visibility: Visibility,
    val latitude: Double,
    val longitude: Double,
    val status: IncidentStatus,
    @SerialName("created_at") val createdAt: String,
    @SerialName("resolved_at") val resolvedAt: String? = null,
    @SerialName("categories") val category: CategoryName,
    @SerialName("incident_media") val media: List<IncidentMedia> = emptyList()
) {
    val thumbUrl: String?
        get() = media.firstOrNull()?.thumbUrl
}

@Serializable
data class CategoryName(val name: String)

@Serializable
data class IncidentMedia(
    val id: Long,
    @SerialName("media_type") val type: MediaType,
    val url: String,
    @SerialName("thumb_url") val thumbUrl: String? = null,
    val proof: Boolean = false
)

enum class IncidentFilter(val statuses: Set<IncidentStatus>) {
    ALL(IncidentStatus.entries.toSet()),
    OPEN(setOf(IncidentStatus.OPEN, IncidentStatus.INFO_REQUEST)),
    IN_PROGRESS(setOf(IncidentStatus.IN_RESOLUTION)),
    RESOLVED(setOf(IncidentStatus.RESOLVED, IncidentStatus.CLOSED))
}
