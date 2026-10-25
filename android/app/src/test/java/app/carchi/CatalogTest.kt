package app.carchi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {

    private val baseParts = listOf(
        Part("oil", "روغن موتور", km = 8000, months = 6),
        Part("timing", "تسمه تایم", km = 70000, months = 60, beltOnly = true),
    )

    private fun catalog(
        chain: Boolean = false,
        timingKnown: Boolean = true,
        official: List<OfficialInterval> = emptyList(),
    ) = Catalog(
        version = 4,
        models = listOf(
            ModelSpec(
                id = "test",
                brand = "تست",
                name = "مدل",
                chain = chain,
                timingKnown = timingKnown,
                officialParts = official,
            ),
        ),
        parts = baseParts,
    )

    private fun state(km: Int = 30000, services: Map<String, Service> = emptyMap()) = AppState(
        car = Car(modelId = "test", year = 1400, km = km, startedAt = 0L),
        services = services,
    )

    @Test
    fun officialIntervalOverridesEstimatedDefault() {
        val official = OfficialInterval(
            partId = "oil",
            km = 10000,
            months = 12,
            page = 167,
            quote = "هر ۱۰٬۰۰۰ کیلومتر یا ۱ سال",
            source = "دفترچه رسمی، ص ۱۶۷",
        )
        val oil = catalog(official = listOf(official))
            .effectiveParts("test", emptyMap())
            .first { it.id == "oil" }

        assertEquals(10000, oil.km)
        assertEquals(12, oil.months)
        assertEquals("official", oil.confidence)
        assertEquals("دفترچه رسمی، ص ۱۶۷", oil.source)
    }

    @Test
    fun customOverrideBeatsOfficialInterval() {
        val official = OfficialInterval(partId = "oil", km = 10000, months = 12)
        val override = IntervalOverride(km = 7500, months = 6)
        val oil = catalog(official = listOf(official))
            .effectiveParts("test", mapOf(Catalog.key("test", "oil") to override))
            .first { it.id == "oil" }

        assertEquals(7500, oil.km)
        assertEquals(6, oil.months)
        assertEquals("custom", oil.confidence)
        assertNull(oil.source)
    }

    @Test
    fun zeroMonthsMeansNoTimeDeadline() {
        val row = rowsFor(
            state(km = 1000),
            catalog(official = listOf(OfficialInterval(partId = "oil", km = 0, months = 0))),
        ).first { it.part.id == "oil" }

        assertNull(row.dueMs)
        assertNull(row.remDays)
        assertEquals(Level.OK, row.level)
    }

    @Test
    fun zeroMonthsStillChecksMileage() {
        val row = rowsFor(
            state(
                km = 12000,
                services = mapOf("oil" to Service(km = 0, date = 0L)),
            ),
            catalog(official = listOf(OfficialInterval(partId = "oil", km = 10000, months = 0))),
        ).first { it.part.id == "oil" }

        assertEquals(-2000, row.remKm)
        assertNull(row.remDays)
        assertEquals(Level.OVER, row.level)
    }

    @Test
    fun chainEngineHidesTimingBelt() {
        val ids = rowsFor(state(), catalog(chain = true)).map { it.part.id }
        assertTrue("timing" !in ids)
    }

    @Test
    fun unknownTimingTypeHidesEstimatedBelt() {
        val ids = rowsFor(state(), catalog(timingKnown = false)).map { it.part.id }
        assertTrue("timing" !in ids)
    }

    @Test
    fun beltEngineShowsTimingPart() {
        val ids = rowsFor(state(), catalog(timingKnown = true)).map { it.part.id }
        assertTrue("timing" in ids)
    }

    @Test
    fun unknownModelHidesTimingBelt() {
        val state = AppState(
            car = Car(
                modelId = CUSTOM_MODEL_ID,
                year = 1399,
                km = 1000,
                startedAt = 0L,
                customBrand = "تویوتا",
                customModel = "راوفور",
            ),
        )
        val ids = rowsFor(state, catalog()).map { it.part.id }
        assertTrue("timing" !in ids)
    }

    @Test
    fun bundledCatalogParsesAndHasOfficialIntervals() {
        val text = java.io.File("src/main/assets/catalog.json").readText()
        val bundled = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            .decodeFromString(Catalog.serializer(), text)

        assertEquals(4, bundled.version)
        assertTrue(bundled.models.size >= 450)

        val tara = bundled.model("tara")
        assertTrue(tara != null)
        assertTrue(tara!!.manualUrl?.startsWith("https://") == true)

        val parts = bundled.effectiveParts("tara", emptyMap()).associateBy { it.id }
        assertEquals("official", parts.getValue("oil").confidence)
        assertEquals(10000, parts.getValue("oil").km)
        assertEquals(12, parts.getValue("oil").months)
        assertEquals(80000, parts.getValue("timing").km)
    }

    @Test
    fun bundledCatalogIncludesKhodro45ModelsWithoutDuplicates() {
        val text = java.io.File("src/main/assets/catalog.json").readText()
        val bundled = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            .decodeFromString(Catalog.serializer(), text)

        val keys = bundled.models.map { it.brand to it.name }
        assertEquals(keys.size, keys.toSet().size)

        val haima = bundled.model("k45-haima-x7")
        assertTrue(haima != null)
        assertEquals("هایما", haima!!.brand)
        assertEquals("7X", haima.name)
        assertTrue(!haima.timingKnown)
        assertTrue(haima.specs?.engineCc != null)
    }

    @Test
    fun bundledPrideTimingHasNoTimeDeadline() {
        val text = java.io.File("src/main/assets/catalog.json").readText()
        val bundled = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            .decodeFromString(Catalog.serializer(), text)
        val state = AppState(
            car = Car(modelId = "pride131", year = 1398, km = 10000, startedAt = 0L),
        )
        val timing = rowsFor(state, bundled).first { it.part.id == "timing" }

        assertEquals(60000, timing.part.km)
        assertEquals(0, timing.part.months)
        assertNull(timing.dueMs)
        assertNull(timing.remDays)
    }
}
