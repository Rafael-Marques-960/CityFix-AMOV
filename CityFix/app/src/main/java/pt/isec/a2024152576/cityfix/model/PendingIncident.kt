package pt.isec.a2024152576.cityfix.model

import kotlinx.serialization.Serializable

@Serializable
data class PendingIncident(
    val params: SubmitIncidentParams,
    val media: List<PickedMedia>,
    val incidentId: Long? = null
)
