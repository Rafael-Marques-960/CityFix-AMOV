package pt.isec.a2024152576.cityfix.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NifAvailableParams(
    @SerialName("p_profile_type") val profileType: ProfileType,
    @SerialName("p_nif") val nif: String
)

@Serializable
data class SetCitizenStatusParams(
    @SerialName("p_profile") val profile: String,
    @SerialName("p_status") val status: ProfileStatus
)