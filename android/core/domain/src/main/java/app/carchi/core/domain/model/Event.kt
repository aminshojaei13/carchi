package app.carchi.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Event(
    val km: Int,
    val date: Long,
    /** برای رکورد دستی می‌تواند خالی باشد و [title] جای آن را بگیرد. */
    val partId: String? = null,
    val cost: Int = 0,
    /** done | fix | manual */
    val type: String = "done",
    val id: String = "",
    val title: String? = null,
    val note: String? = null,
)

/** عنوان قابل‌نمایش رکورد؛ رکورد دستی ممکن است فقط عنوان آزاد داشته باشد. */
fun Event.displayTitle(catalog: Catalog): String =
    title?.takeIf { it.isNotBlank() }
        ?: partId?.let { catalog.part(it)?.name }
        ?: "سرویس"

fun newEventId(): String = "ev-${java.util.UUID.randomUUID()}"
