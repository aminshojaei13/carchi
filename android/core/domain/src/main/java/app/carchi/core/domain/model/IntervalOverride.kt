package app.carchi.core.domain.model

import kotlinx.serialization.Serializable

/** بازه‌ای که خود کاربر برای مدل خودروی خودش تنظیم کرده است. */
@Serializable
data class IntervalOverride(
    val km: Int,
    val months: Int,
    val updatedAt: Long = 0L,
)
