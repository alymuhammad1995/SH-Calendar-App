package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.domain.HijriDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate

/** The year page drawing twelve Hijri months instead of twelve Gregorian ones. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HijriYearScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val hijriYear = 1448
    /** The real today, so the year page and the month page agree on which day is highlighted. */
    private val today: LocalDate = LocalDate.of(2026, 12, 19)

    private val events = listOf(
        CalendarEvent(1, "اجتماع", HijriConverter.toGregorian(HijriDate(hijriYear, 1, 12)).atTime(10, 0), 60),
        CalendarEvent(2, "دكتور", HijriConverter.toGregorian(HijriDate(hijriYear, 3, 5)).atTime(17, 0), 45),
        CalendarEvent(3, "تمرين", HijriConverter.toGregorian(HijriDate(hijriYear, 9, 2)).atTime(19, 0), 90)
    )

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theYearOfTwelveHijriMonths() {
        compose.setContent {
            AppRoot(dark = false) {
                YearScreenContent(
                    year = today.year,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = events.groupBy { it.start.toLocalDate() },
                    today = today,
                    arabic = true,
                    primaryCalendar = PrimaryCalendar.HIJRI,
                    hijriYearAnchor = hijriYear,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onRoot().captureChecked("build/screenshots/year-hijri-320.png")
    }
}
