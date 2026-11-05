package app.carchi.core.data

import app.carchi.core.domain.model.AppState
import app.carchi.core.domain.model.Car
import app.carchi.core.domain.model.Catalog
import app.carchi.core.domain.model.CURRENT_SCHEMA
import app.carchi.core.domain.model.CUSTOM_MODEL_ID
import app.carchi.core.domain.model.Event
import app.carchi.core.domain.model.ModelSpec
import app.carchi.core.domain.model.Part
import app.carchi.core.domain.model.displayName
import app.carchi.core.domain.model.displayTitle
import app.carchi.core.domain.model.migratedState
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val catalog = Catalog(
        models = emptyList(),
        parts = listOf(Part("oil", "روغن موتور", km = 8000, months = 6)),
    )

    @Test
    fun migrationDropsBaselineAndAssignsIds() {
        val old = AppState(
            schema = 2,
            car = Car(modelId = "test", year = 1399, km = 1000, startedAt = 0L),
            events = listOf(
                Event(partId = "oil", km = 900, date = 10, type = "done"),
                Event(partId = "oil", km = 1000, date = 20, type = "baseline"),
            ),
        )

        val next = migratedState(old)

        assertEquals(CURRENT_SCHEMA, next.schema)
        assertEquals(1, next.events.size)
        assertTrue(next.events.single().id.isNotBlank())
    }

    @Test
    fun migrationKeepsExistingIdsAndIsIdempotent() {
        val old = AppState(
            schema = 1,
            events = listOf(
                Event(partId = "oil", km = 1, date = 2, id = "ev-keep"),
                Event(km = 3, date = 4, type = "manual", title = "تنظیم موتور"),
            ),
        )

        val once = migratedState(old)
        val twice = migratedState(once)

        assertEquals("ev-keep", once.events[0].id)
        assertTrue(once.events[1].id.isNotBlank())
        assertEquals(once, twice)
    }

    @Test
    fun manualEventRoundTripsWithOptionalPart() {
        val state = AppState(
            car = Car(
                modelId = CUSTOM_MODEL_ID,
                year = 1400,
                km = 5000,
                startedAt = 0L,
                customBrand = "تویوتا",
                customModel = "راوفور",
            ),
            events = listOf(
                Event(
                    km = 4000,
                    date = 123,
                    partId = null,
                    cost = 100,
                    type = "manual",
                    id = "ev-1",
                    title = "تنظیم موتور",
                    note = "یادداشت",
                ),
            ),
        )

        val text = json.encodeToString(AppState.serializer(), state)
        val back = json.decodeFromString(AppState.serializer(), text)

        assertEquals(state, back)
        assertEquals("تنظیم موتور", back.events.single().displayTitle(catalog))
    }

    @Test
    fun eventTitleFallsBackToCatalogPartThenGenericLabel() {
        assertEquals("روغن موتور", Event(km = 1, date = 2, partId = "oil").displayTitle(catalog))
        assertEquals("سرویس", Event(km = 1, date = 2).displayTitle(catalog))
    }

    @Test
    fun customCarUsesEnteredBrandAndModel() {
        val car = Car(
            modelId = CUSTOM_MODEL_ID,
            year = 1399,
            km = 1000,
            startedAt = 0L,
            customBrand = "تویوتا",
            customModel = "راوفور",
        )

        assertTrue(car.isCustom)
        assertEquals("تویوتا راوفور", car.displayName(null))
        assertNull(catalog.model(car.modelId))
    }

    @Test
    fun catalogCarIgnoresCustomFields() {
        val car = Car(
            modelId = "test",
            year = 1399,
            km = 1000,
            startedAt = 0L,
            customBrand = "نباید",
            customModel = "دیده شود",
        )
        val model = ModelSpec(id = "test", brand = "ایران خودرو", name = "تارا")

        assertEquals(false, car.isCustom)
        assertEquals("ایران خودرو تارا", car.displayName(model))
    }
}
