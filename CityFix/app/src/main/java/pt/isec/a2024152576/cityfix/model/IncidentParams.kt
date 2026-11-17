package pt.isec.a2024152576.cityfix.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SubmitIncidentParams(
    @SerialName("p_category") val categoryId: Long,
    @SerialName("p_situation") val situation: Situation,
    @SerialName("p_description") val description: String,
    @SerialName("p_visibility") val visibility: Visibility,
    @SerialName("p_lat") val latitude: Double,
    @SerialName("p_lng") val longitude: Double
)

@Serializable
data class FindDuplicateParams(
    @SerialName("p_category") val categoryId: Long,
    @SerialName("p_situation") val situation: Situation,
    @SerialName("p_lat") val latitude: Double,
    @SerialName("p_lng") val longitude: Double
)
