package app.carchi.core.ui

import app.carchi.core.ui.jalali.JalaliDate
import app.carchi.core.ui.jalali.daysInJalaliMonth
import app.carchi.core.ui.jalali.jalali
import app.carchi.core.ui.jalali.jalaliToMillis
import app.carchi.core.ui.jalali.todayJalali
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class JalaliTest {

    @Test
    fun conversionRoundTripsForRecentYears() {
        for (year in 1395..1406) {
            for (month in 1..12) {
                for (day in listOf(1, 15, 29)) {
                    val ms = jalaliToMillis(year, month, day)
                    assertNotNull("$year/$month/$day", ms)
                    assertEquals(JalaliDate(year, month, day), jalali(ms!!))
                }
            }
        }
    }

    @Test
    fun invalidDayReturnsNull() {
        assertNull(jalaliToMillis(1405, 7, 31))
        assertNull(jalaliToMillis(1405, 12, 31))
        assertNull(jalaliToMillis(1405, 13, 1))
        assertNull(jalaliToMillis(1405, 0, 1))
    }

    @Test
    fun monthLengthsFollowJalaliCalendar() {
        assertEquals(31, daysInJalaliMonth(1405, 1))
        assertEquals(30, daysInJalaliMonth(1405, 7))
        assertEquals(29, daysInJalaliMonth(1405, 12))
        assertEquals(30, daysInJalaliMonth(1403, 12))
    }

    @Test
    fun todayJalaliMatchesCurrentTimestamp() {
        assertEquals(jalali(System.currentTimeMillis()), todayJalali())
    }
}
