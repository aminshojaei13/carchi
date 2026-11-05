package app.carchi.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Service(val km: Int, val date: Long)
