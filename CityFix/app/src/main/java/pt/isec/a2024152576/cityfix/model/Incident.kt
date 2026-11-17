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
    @SerialName("previous_status") val previousStatus: IncidentStatus? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("resolved_at") val resolvedAt: String? = null,
    @SerialName("author_count") val authorCount: Int = 1,
    @SerialName("categories") val category: CategoryName,
    @SerialName("incident_media") val media: List<IncidentMedia> = emptyList(),
    @SerialName("status_history") val history: List<StatusChange> = emptyList(),
    @SerialName("incident_reports") val reports: List<IncidentReport> = emptyList(),
    val author: Contact? = null
)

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

@Serializable
data class StatusChange(
    @SerialName("to_status") val status: IncidentStatus,
    val note: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("changed_by") val changedBy: String? = null
)

@Serializable
data class Message(
    val id: Long,
    @SerialName("sender_id") val senderId: String,
    val body: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class MessageInsert(
    @SerialName("incident_id") val incidentId: Long,
    @SerialName("sender_id") val senderId: String,
    val body: String
)

@Serializable
data class StatusUpdate(
    val status: IncidentStatus,
    @SerialName("status_note") val note: String?
)

@Serializable
data class Contact(
    val name: String = "",
    val phone: String = "",
    val email: String = ""
)

@Serializable
data class IncidentReport(
    @SerialName("profiles") val contact: Contact
)

@Serializable
data class PublicIncident(
    val id: Long,
    @SerialName("category_name") val categoryName: String,
    val situation: Situation,
    val description: String,
    val status: IncidentStatus,
    @SerialName("approx_latitude") val latitude: Double,
    @SerialName("approx_longitude") val longitude: Double,
    @SerialName("created_at") val createdAt: String,
    @SerialName("thumb_url") val thumbUrl: String? = null
)

enum class IncidentView { CITIZEN, OPERATOR, PUBLIC }

@Serializable
data class IncidentSummary(
    val id: Long,
    val categoryName: String,
    val situation: Situation,
    val status: IncidentStatus,
    val createdAt: String,
    val thumbUrl: String?,
    val isPrivate: Boolean,
    val authorCount: Int = 1,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val authorPhone: String? = null,
    val street: String? = null,
    val isPending: Boolean = false
)

@Serializable
data class IncidentDetail(
    val id: Long,
    val view: IncidentView,
    val categoryName: String,
    val situation: Situation,
    val status: IncidentStatus,
    val previousStatus: IncidentStatus? = null,
    val createdAt: String,
    val resolvedAt: String?,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val media: List<IncidentMedia>,
    val isPrivate: Boolean,
    val authorCount: Int = 1,
    val history: List<StatusChange> = emptyList(),
    val contacts: List<Contact> = emptyList()
)

fun Incident.toSummary() = IncidentSummary(
    id = id,
    categoryName = category.name,
    situation = situation,
    status = status,
    createdAt = createdAt,
    thumbUrl = media.firstOrNull()?.thumbUrl,
    isPrivate = visibility == Visibility.PRIVATE,
    authorCount = authorCount,
    latitude = latitude,
    longitude = longitude,
    authorPhone = author?.phone
)

fun PublicIncident.toSummary() = IncidentSummary(
    id = id,
    categoryName = categoryName,
    situation = situation,
    status = status,
    createdAt = createdAt,
    thumbUrl = thumbUrl,
    isPrivate = false,
    latitude = latitude,
    longitude = longitude
)

private fun List<StatusChange>.withoutRepeatedStatus(): List<StatusChange> {
    val result = mutableListOf<StatusChange>()
    forEach { change ->
        val last = result.lastOrNull()
        if (last == null || last.status != change.status) {
            result.add(change)
        } else if (last.note.isNullOrBlank() && !change.note.isNullOrBlank()) {
            result[result.lastIndex] = last.copy(note = change.note)
        }
    }
    return result
}

fun Incident.toDetail(view: IncidentView) = IncidentDetail(
    id = id,
    view = view,
    categoryName = category.name,
    situation = situation,
    status = status,
    previousStatus = previousStatus,
    createdAt = createdAt,
    resolvedAt = resolvedAt,
    description = description,
    latitude = latitude,
    longitude = longitude,
    media = media,
    isPrivate = visibility == Visibility.PRIVATE,
    authorCount = authorCount,
    history = history.sortedBy { it.createdAt }.withoutRepeatedStatus(),
    contacts = reports.map { it.contact }
)

fun PublicIncident.toDetail(media: List<IncidentMedia>) = IncidentDetail(
    id = id,
    view = IncidentView.PUBLIC,
    categoryName = categoryName,
    situation = situation,
    status = status,
    createdAt = createdAt,
    resolvedAt = null,
    description = description,
    latitude = latitude,
    longitude = longitude,
    media = media,
    isPrivate = false
)

enum class IncidentFilter(val statuses: Set<IncidentStatus>) {
    ALL(IncidentStatus.entries.toSet()),
    OPEN(setOf(IncidentStatus.OPEN)),
    INFO_REQUEST(setOf(IncidentStatus.INFO_REQUEST)),
    IN_PROGRESS(setOf(IncidentStatus.IN_RESOLUTION)),
    RESOLVED(setOf(IncidentStatus.RESOLVED, IncidentStatus.CLOSED));

    companion object {
        val citizen = listOf(ALL, OPEN, INFO_REQUEST, IN_PROGRESS, RESOLVED)
        val public = listOf(ALL, OPEN, IN_PROGRESS, INFO_REQUEST)
        val operator = listOf(ALL, OPEN, INFO_REQUEST, IN_PROGRESS, RESOLVED)
    }
}

@Serializable
data class IncidentRow(
    val id: Long,
    val status: IncidentStatus,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @SerialName("operator_near_at") val operatorNearAt: String? = null
)

@Serializable
data class MessageRecord(
    val id: Long,
    @SerialName("incident_id") val incidentId: Long,
    @SerialName("sender_id") val senderId: String,
    val body: String
)
