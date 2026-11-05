package app.carchi.core.domain.model

import kotlinx.serialization.Serializable

/** نسخه فعلی فایل داده؛ با هر تغییر ناسازگار یکی بالا می‌رود. */
const val CURRENT_SCHEMA = 3

@Serializable
data class AppState(
    val schema: Int = CURRENT_SCHEMA,
    val car: Car? = null,
    val services: Map<String, Service> = emptyMap(),
    val events: List<Event> = emptyList(),
    val overrides: Map<String, IntervalOverride> = emptyMap(),
    val reminders: ReminderPrefs = ReminderPrefs(),
    val catalogVersion: Int = 0,
    val lastNotified: Map<String, Long> = emptyMap(),
)

/**
 * تبدیل خالص state قدیمی به نسخه فعلی:
 * - «فرض اول» یک جزئیات داخلی بود؛ در تاریخچه کاربر جایی ندارد.
 * - رکوردهای قدیمی شناسه نداشتند؛ شناسه پایدار می‌سازیم تا فهرست‌ها کلید داشته باشند.
 */
fun migratedState(old: AppState): AppState {
    val events = old.events
        .filterNot { it.type == "baseline" }
        .mapIndexed { index, event ->
            if (event.id.isNotBlank()) {
                event
            } else {
                event.copy(id = "e-${event.date}-${event.km}-${event.partId ?: "manual"}-$index")
            }
        }
    return old.copy(schema = CURRENT_SCHEMA, events = events)
}
