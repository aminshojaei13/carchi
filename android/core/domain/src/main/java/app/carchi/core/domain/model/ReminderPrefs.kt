package app.carchi.core.domain.model

import kotlinx.serialization.Serializable

/** تنظیمات یادآوری؛ کاملاً در اختیار کاربر. */
@Serializable
data class ReminderPrefs(
    val enabled: Boolean = false,
    val hour: Int = 10,
    val minute: Int = 0,
    val onlyOverdue: Boolean = false,
    val mutedParts: Set<String> = emptySet(),
)
