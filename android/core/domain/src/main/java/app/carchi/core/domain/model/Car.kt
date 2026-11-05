package app.carchi.core.domain.model

import kotlinx.serialization.Serializable

const val CUSTOM_MODEL_ID = "custom"

@Serializable
data class Car(
    val id: String = "car1",
    val modelId: String,
    val year: Int,
    val km: Int,
    val startedAt: Long,
    /** فقط وقتی [modelId] برابر [CUSTOM_MODEL_ID] است پر می‌شود. */
    val customBrand: String = "",
    val customModel: String = "",
) {
    val isCustom: Boolean get() = modelId == CUSTOM_MODEL_ID
}

/** عنوان خودرو برای مدل کاتالوگی یا خودروی دستی. */
fun Car.displayName(model: ModelSpec?): String {
    if (model != null) {
        return listOf(model.brand, model.name)
            .filter { it.isNotBlank() }
            .joinToString(" ")
    }
    return listOf(customBrand, customModel)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { "خودروی من" }
}
