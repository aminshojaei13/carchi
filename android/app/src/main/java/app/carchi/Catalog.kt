package app.carchi

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Part(
    val id: String,
    val name: String,
    val km: Int = 0,
    val months: Int = 12,
    val hint: String? = null,
    val safety: Boolean = false,
    val beltOnly: Boolean = false,
    /** estimated | custom | official */
    val confidence: String = "estimated",
    val source: String? = null,
)

/** مشخصات فنی پایه؛ همه فیلدها اختیاری‌اند چون برای هر تیپ کامل نیستند. */
@Serializable
data class Specs(
    val engineCc: Int? = null,
    val powerHp: Int? = null,
    val torqueNm: Int? = null,
    val transmission: String? = null,
    val fuel: String? = null,
    val body: String? = null,
    val weightKg: Int? = null,
    val source: String? = null,
)

/** بازه‌ای که از دفترچه رسمی سازنده خوانده شده است. */
@Serializable
data class OfficialInterval(
    val partId: String,
    val km: Int = 0,
    val months: Int = 0,
    val page: Int? = null,
    val quote: String? = null,
    val note: String? = null,
    val source: String? = null,
)

@Serializable
data class ModelSpec(
    val id: String,
    val brand: String,
    val name: String,
    /** true = زنجیر تایم دارد و تسمه تایم معنا ندارد. */
    val chain: Boolean = false,
    /** false = نوع تسمه تایم مشخص نیست؛ بازه تخمینی نمایش داده نمی‌شود. */
    val timingKnown: Boolean = true,
    val source: String? = null,
    /** لینک دفترچه راهنمای رسمی (PDF) */
    val manualUrl: String? = null,
    val manualTitle: String? = null,
    val specs: Specs? = null,
    val specsNote: String? = null,
    val officialParts: List<OfficialInterval> = emptyList(),
) {
    fun official(partId: String): OfficialInterval? =
        officialParts.firstOrNull { it.partId == partId }
}

@Serializable
data class Catalog(
    val version: Int = 1,
    val models: List<ModelSpec>,
    val parts: List<Part>,
) {
    fun model(id: String?): ModelSpec? = models.firstOrNull { it.id == id }

    fun part(id: String?): Part? = parts.firstOrNull { it.id == id }

    /**
     * بازه مؤثر به ترتیب اولویت:
     * 1) تنظیم شخصی کاربر
     * 2) بازه رسمی دفترچه سازنده
     * 3) بازه عمومی/تخمینی اپ
     */
    fun effectiveParts(
        modelId: String?,
        overrides: Map<String, IntervalOverride>,
    ): List<Part> {
        val official = model(modelId)?.officialParts.orEmpty().associateBy { it.partId }
        return parts.map { part ->
            val officialInterval = official[part.id]
            val base = if (officialInterval == null) {
                part
            } else {
                part.copy(
                    km = officialInterval.km,
                    months = officialInterval.months,
                    hint = officialInterval.note,
                    confidence = "official",
                    source = officialInterval.source,
                )
            }
            val o = overrides[key(modelId, part.id)]
            if (o == null) base
            else base.copy(km = o.km, months = o.months, confidence = "custom", source = null)
        }
    }

    companion object {
        fun key(modelId: String?, partId: String): String = "${modelId.orEmpty()}:$partId"

        private val json = Json { ignoreUnknownKeys = true }

        fun load(context: Context): Catalog {
            val text = context.assets.open("catalog.json").bufferedReader().use { it.readText() }
            return json.decodeFromString(Catalog.serializer(), text)
        }
    }
}

/**
 * اگر کاتالوگ نسخه جدید قطعه تازه‌ای اضافه کرده باشد، برای همان قطعه
 * یک نقطه شروع امروز می‌سازیم تا از روز اول «گذشته از موعد» نشان داده نشود.
 */
fun alignCatalog(
    state: AppState,
    catalog: Catalog,
    now: Long = System.currentTimeMillis(),
): AppState {
    val car = state.car ?: return state.copy(catalogVersion = catalog.version)
    if (state.catalogVersion >= catalog.version) return state

    val missing = catalog.parts.filter { it.id !in state.services }
    return state.copy(
        services = if (missing.isEmpty()) {
            state.services
        } else {
            state.services + missing.associate { it.id to Service(car.km, now) }
        },
        catalogVersion = catalog.version,
    )
}
