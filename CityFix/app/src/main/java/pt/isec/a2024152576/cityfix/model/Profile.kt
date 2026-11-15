package pt.isec.a2024152576.cityfix.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val id: String,
    @SerialName("profile_type") val profileType: ProfileType,
    val status: ProfileStatus,
    val name: String,
    val email: String,
    val phone: String,
    val nif: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("impact_detection") val impactDetection: Boolean = false,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class ProfileUpdate(
    val phone: String,
    @SerialName("photo_url") val photoUrl: String?,
    @SerialName("impact_detection") val impactDetection: Boolean
)