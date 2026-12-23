package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/** A world clock is only worth having if the hour it shows is the hour the phone's own data says. */
class WorldClockTest {

    private val phone = ZoneId.of("Africa/Cairo")

    @Test
    fun cairoIsThePhoneItself() {
        val now = Instant.parse("2026-12-24T07:30:00Z")
        val reading = WorldClock.reading(WorldCities.byId("cairo")!!, now, phone, arabic = true)
        assertEquals("٩:٣٠ ص", reading.time)
        assertEquals(0, reading.dayOffset)
    }

    @Test
    fun londonIsTwoHoursBehindCairoInWinter() {
        val now = Instant.parse("2026-12-24T07:30:00Z")
        val reading = WorldClock.reading(WorldCities.byId("london")!!, now, phone, arabic = false)
        assertEquals("7:30 AM", reading.time)
        assertEquals(0, reading.dayOffset)
    }

    @Test
    fun tokyoIsAlreadyTomorrow() {
        val now = Instant.parse("2026-12-24T20:30:00Z")
        val reading = WorldClock.reading(WorldCities.byId("tokyo")!!, now, phone, arabic = false)
        assertEquals(1, reading.dayOffset)
    }

    @Test
    fun everyCityHasAZoneThePhoneKnowsAndBothNames() {
        WorldCities.all.forEach { city ->
            assertTrue("a zone the phone can read: " + city.zone, runCatching { ZoneId.of(city.zone) }.isSuccess)
            assertTrue(city.arabic.isNotBlank() && city.english.isNotBlank())
        }
    }

    @Test
    fun theReadingsKeepTheOrderTheyWereAddedIn() {
        val now = Instant.parse("2026-12-24T07:30:00Z")
        val readings = WorldClock.readings(
            listOf("tokyo", "london", "newyork"), now, phone, arabic = false
        )
        assertEquals(listOf("Tokyo", "London", "New York"), readings.map { it.city.english })
    }
}
