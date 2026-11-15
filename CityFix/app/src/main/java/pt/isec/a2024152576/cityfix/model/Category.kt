package pt.isec.a2024152576.cityfix.model

import kotlinx.serialization.Serializable

@Serializable
data class Category(
    val id: Long,
    val name: String,
    val active: Boolean = true
)
