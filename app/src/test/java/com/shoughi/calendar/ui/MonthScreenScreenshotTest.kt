package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.EventRef
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/**
 * Renders the real month screen on the JVM and writes PNGs. No emulator, so it runs on every push.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class MonthScreenScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val month = YearMonth.of(2026, 12)
    private val today = LocalDate.of(2026, 12, 16)
    private val events = mapOf(
        today to listOf(
            CalendarEvent(2, "قهوة مع سارة", LocalDateTime.of(2026, 12, 16, 11, 0), 30),
            CalendarEvent(1, "دكتور", LocalDateTime.of(2026, 12, 16, 17, 0), 45)
        ),
        LocalDate.of(2026, 12, 21) to listOf(CalendarEvent(3, "اجتماع الفريق", LocalDateTime.of(2026, 12, 21, 9, 0), 60))
    )

    private fun render(dark: Boolean, black: Boolean = false, mode: Int = 0) {
        compose.setContent {
            AppRoot(dark = dark, black = black) {
                CalendarScreenContent(
                    mode = mode,
                    month = month,
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = events,
                    flatEvents = events.entries.flatMap { (_, list) -> list.map { EventRef(it.id, it.title, it.start, it.durationMinutes) } },
                    today = today,
                    arabic = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun monthAtEmulatorWidth() {
        render(dark = false)
        compose.onRoot().captureChecked("build/screenshots/month-320-light.png")
    }

    @Test
    fun weekViewWithARepeatingEvent() {
        compose.setContent {
            AppRoot(dark = false) {
                CalendarScreenContent(
                    mode = 1,
                    month = month,
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = events,
                    flatEvents = listOf(
                        EventRef(9L, "رياضة", LocalDateTime.of(2026, 12, 12, 9, 0)),
                        EventRef(9L, "رياضة", LocalDateTime.of(2026, 12, 13, 9, 0)),
                        EventRef(9L, "رياضة", LocalDateTime.of(2026, 12, 14, 9, 0)),
                        EventRef(9L, "رياضة", LocalDateTime.of(2026, 12, 15, 9, 0)),
                        EventRef(9L, "رياضة", LocalDateTime.of(2026, 12, 16, 9, 0)),
                        EventRef(9L, "رياضة", LocalDateTime.of(2026, 12, 17, 9, 0)),
                        EventRef(9L, "رياضة", LocalDateTime.of(2026, 12, 18, 9, 0))
                    ),
                    today = today,
                    arabic = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onRoot().captureChecked("build/screenshots/week-recurring.png")
    }

    @Test
    fun weekViewLight() {
        render(dark = false, mode = 1)
        compose.onRoot().captureChecked("build/screenshots/week-light.png")
    }

    @Test
    fun dayViewLight() {
        render(dark = false, mode = 2)
        compose.onRoot().captureChecked("build/screenshots/day-light.png")
    }

    @Test
    fun monthViewLight() {
        render(dark = false)
        compose.onRoot().captureChecked("build/screenshots/month-light.png")
    }

    @Test
    fun monthViewDark() {
        render(dark = true)
        compose.onRoot().captureChecked("build/screenshots/month-dark.png")
    }

    @Test
    fun monthViewBlack() {
        render(dark = true, black = true)
        compose.onRoot().captureChecked("build/screenshots/month-black.png")
    }
}
