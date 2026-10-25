package app.carchi

import java.time.Instant
import java.time.ZoneId

enum class Level { OVER, NEAR, OK }

data class Row(
    val part: Part,
    val remKm: Int?,
    val remDays: Long?,
    val level: Level,
    val baseKm: Int,
    val baseMs: Long,
    val dueKm: Int?,
    val dueMs: Long?,
    val overridden: Boolean = false,
)

private const val DAY_MS = 86_400_000L

fun rowsFor(state: AppState, catalog: Catalog): List<Row> {
    val car = state.car ?: return emptyList()
    val model = catalog.model(car.modelId)
    val chain = model?.chain == true
    // مدل ناشناخته (خودروی دستی) یعنی نوع تسمه معلوم نیست؛ بازه حدسی نشان نده.
    val timingKnown = model != null && model.timingKnown
    val now = System.currentTimeMillis()

    return catalog.effectiveParts(car.modelId, state.overrides)
        // تسمه تایم فقط وقتی نمایش داده می‌شود که بدانیم خودرو تسمه دارد.
        .filter { !(it.beltOnly && (chain || !timingKnown)) }
        .map { part ->
            val service = state.services[part.id]
            val baseKm = service?.km ?: car.km
            val baseMs = service?.date ?: car.startedAt

            // months = 0 یعنی سازنده سقف زمانی تعیین نکرده است.
            val dueMs = if (part.months > 0) {
                Instant.ofEpochMilli(baseMs)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                    .plusMonths(part.months.toLong())
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            } else {
                null
            }

            val remKm = if (part.km > 0) baseKm + part.km - car.km else null
            val remDays = dueMs?.let { (it - now) / DAY_MS }

            val over = (remKm != null && remKm <= 0) || (remDays != null && remDays <= 0)
            val near = !over && (
                (remKm != null && remKm <= 1000) ||
                    (remDays != null && remDays <= 30)
                )

            Row(
                part = part,
                remKm = remKm,
                remDays = remDays,
                level = if (over) Level.OVER else if (near) Level.NEAR else Level.OK,
                baseKm = baseKm,
                baseMs = baseMs,
                dueKm = if (part.km > 0) baseKm + part.km else null,
                dueMs = dueMs,
                overridden = state.overrides.containsKey(Catalog.key(car.modelId, part.id)),
            )
        }
        .sortedWith(compareBy<Row>({ it.level.ordinal }, { it.remKm ?: Int.MAX_VALUE }))
}

fun Row.remainingText(): String = when {
    remKm != null && remKm > 0 && remDays != null && remDays > 0 ->
        "${remKm.fa()} کیلومتر یا ${remDays.fa()} روز مانده"
    remKm != null && remKm <= 0 && (remDays == null || remDays > 0) ->
        "${(-remKm).fa()} کیلومتر گذشته"
    remDays != null && remDays <= 0 -> "${(-remDays).fa()} روز گذشته"
    remKm != null && remKm > 0 -> "${remKm.fa()} کیلومتر مانده"
    remDays != null && remDays > 0 -> "${remDays.fa()} روز مانده"
    else -> "بدون بازه"
}

/** متن کوتاه برای اعلان. */
fun Row.shortText(): String = when {
    remKm != null && remKm <= 0 -> "${(-remKm).fa()} کیلومتر گذشته"
    remDays != null && remDays <= 0 -> "${(-remDays).fa()} روز گذشته"
    remKm != null -> "${remKm.fa()} کیلومتر مانده"
    remDays != null -> "${remDays.fa()} روز مانده"
    else -> "بدون بازه"
}

/** نمایش خوانا برای بازه؛ months = 0 یعنی بدون سقف زمانی. */
fun intervalText(km: Int, months: Int): String = when {
    km > 0 && months > 0 -> "${km.fa()} کیلومتر یا ${months.fa()} ماه"
    km > 0 -> "${km.fa()} کیلومتر (بدون محدودیت زمانی)"
    months > 0 -> "هر ${months.fa()} ماه"
    else -> "بدون بازه مشخص"
}
