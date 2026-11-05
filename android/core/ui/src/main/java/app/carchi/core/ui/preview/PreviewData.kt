package app.carchi.core.ui.preview

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.app.ActivityOptionsCompat
import app.carchi.core.domain.model.AppState
import app.carchi.core.domain.model.Car
import app.carchi.core.domain.model.Catalog
import app.carchi.core.domain.model.CUSTOM_MODEL_ID
import app.carchi.core.domain.model.Event
import app.carchi.core.domain.model.ModelSpec
import app.carchi.core.domain.model.OfficialInterval
import app.carchi.core.domain.model.Part
import app.carchi.core.domain.model.ReminderPrefs
import app.carchi.core.domain.model.Service
import app.carchi.core.domain.model.Specs
import app.carchi.core.domain.model.rowsFor
import app.carchi.core.ui.theme.Bg
import app.carchi.core.ui.theme.CarchiTheme

/** ثبت‌نام‌های ActivityResult در Preview واقعی نیستند؛ این جایگزین بی‌اثر جلوی کرش را می‌گیرد. */
private object PreviewResultRegistry : ActivityResultRegistry() {
    override fun <I, O> onLaunch(
        requestCode: Int,
        contract: ActivityResultContract<I, O>,
        input: I,
        options: ActivityOptionsCompat?,
    ) = Unit
}

private object PreviewRegistryOwner : ActivityResultRegistryOwner {
    override val activityResultRegistry: ActivityResultRegistry = PreviewResultRegistry
}

@Composable
fun PreviewShell(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalActivityResultRegistryOwner provides PreviewRegistryOwner,
    ) {
        CarchiTheme {
            Surface(Modifier.fillMaxSize(), color = Bg) { content() }
        }
    }
}

val previewCatalog = Catalog(
    version = 4,
    models = listOf(
        ModelSpec(
            id = "tara",
            brand = "ایران خودرو",
            name = "تارا اتوماتیک",
            manualUrl = "https://example.com/tara.pdf",
            manualTitle = "دفترچه رسمی ایران خودرو تارا — دی ۱۴۰۰",
            specs = Specs(
                engineCc = 1587,
                powerHp = 113,
                torqueNm = 144,
                transmission = "اتوماتیک",
                fuel = "بنزین",
                body = "سدان",
                weightKg = 1234,
            ),
            specsNote = "مشخصات فنی: مطابق تارا اتوماتیک",
            officialParts = listOf(
                OfficialInterval(
                    partId = "oil",
                    km = 10000,
                    months = 12,
                    page = 167,
                    quote = "تعویض روغن موتور با فیلتر — هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
                    source = "دفترچه رسمی ایران خودرو تارا — دی ۱۴۰۰، ص ۱۶۷",
                ),
                OfficialInterval(
                    partId = "timing",
                    km = 80000,
                    months = 36,
                    page = 167,
                    quote = "تعویض تسمه تایمینگ و تسمه آلترناتور — هر ۸۰٬۰۰۰ کیلومتر یا ۳ سال",
                    source = "دفترچه رسمی ایران خودرو تارا — دی ۱۴۰۰، ص ۱۶۷",
                ),
            ),
        ),
        ModelSpec(id = "s5", brand = "هایما", name = "S5", chain = true),
        ModelSpec(id = "quick", brand = "سایپا", name = "کوییک R"),
    ),
    parts = listOf(
        Part("oil", "روغن موتور", 8000, 6, hint = "روغن سینتتیک"),
        Part("oilfilter", "فیلتر روغن", 8000, 6),
        Part("airfilter", "فیلتر هوا", 15000, 12),
        Part("brakefluid", "روغن ترمز", 40000, 24, safety = true, hint = "DOT4"),
        Part("brakeF", "لنت جلو", 40000, 24, safety = true),
        Part("battery", "باتری", 0, 36),
    ),
)

private const val DAY = 86_400_000L

val previewState = AppState(
    car = Car(
        modelId = "tara",
        year = 1402,
        km = 30000,
        startedAt = System.currentTimeMillis() - 120 * DAY,
    ),
    services = mapOf(
        "oil" to Service(24000, System.currentTimeMillis() - 30 * DAY),
        "brakeF" to Service(1000, System.currentTimeMillis() - 400 * DAY),
    ),
    events = listOf(
        Event(
            partId = "oil",
            km = 24000,
            date = System.currentTimeMillis() - 30 * DAY,
            cost = 1_800_000,
            id = "ev-oil",
        ),
        Event(
            partId = "brakeF",
            km = 1000,
            date = System.currentTimeMillis() - 400 * DAY,
            cost = 4_500_000,
            id = "ev-brake",
        ),
        Event(
            km = 29000,
            date = System.currentTimeMillis() - 3 * DAY,
            cost = 350_000,
            type = "manual",
            id = "ev-manual",
            title = "تنظیم موتور",
            note = "تعمیرگاه ولیعصر",
        ),
    ),
    reminders = ReminderPrefs(enabled = true, hour = 9, minute = 30),
    catalogVersion = 4,
)

val previewCustomState = previewState.copy(
    car = Car(
        modelId = CUSTOM_MODEL_ID,
        year = 1399,
        km = 80000,
        startedAt = System.currentTimeMillis() - 200 * DAY,
        customBrand = "تویوتا",
        customModel = "راوفور",
    ),
)

fun previewRows() = rowsFor(previewState, previewCatalog)
