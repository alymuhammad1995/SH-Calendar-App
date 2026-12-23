package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.domain.CalendarMath
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.domain.HijriDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * The month page with the Hijri calendar as the primary one: a 29 day month whose first day lands
 * mid-week, which is the case a Gregorian grid never has to draw.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HijriPrimaryMonthScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    /** The real today, so every capture in the set tells the same story. */
    private val today: LocalDate = LocalDate.of(2026, 12, 19)
    private val anchor: HijriDate = HijriConverter.fromGregorian(today).let { HijriDate(it.year, it.month, 1) }

    private val firstGregorian: LocalDate = HijriConverter.toGregorian(anchor)

    private val events = listOf(
        CalendarEvent(1, "اجتماع الفريق", firstGregorian.plusDays(3).atTime(10, 0), 60),
        CalendarEvent(2, "دكتور", firstGregorian.plusDays(9).atTime(17, 0), 45),
        CalendarEvent(3, "تمرين", firstGregorian.plusDays(9).atTime(19, 0), 90)
    )

    private fun draw(primary: PrimaryCalendar, anchorMonth: HijriDate = anchor, dark: Boolean = false) {
        compose.setContent {
            AppRoot(dark = dark) {
                MonthScreenContent(
                    month = YearMonth.from(HijriConverter.toGregorian(anchorMonth)),
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = events.groupBy { it.start.toLocalDate() },
                    arabic = true,
                    primaryCalendar = primary,
                    hijriMonthAnchor = anchorMonth,
                    today = today,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theMonthWithHijriAsThePrimaryCalendar() {
        draw(PrimaryCalendar.HIJRI)
        compose.onRoot().captureChecked("build/screenshots/month-hijri-primary-320.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theSameMonthWithGregorianAsThePrimaryCalendar() {
        draw(PrimaryCalendar.GREGORIAN)
        compose.onRoot().captureChecked("build/screenshots/month-gregorian-primary-320.png")
    }

    /** True when the month really has 29 days: a thirtieth day cannot be made in it. */
    private fun hasTwentyNineDays(year: Int, month: Int): Boolean =
        runCatching { HijriConverter.toGregorian(HijriDate(year, month, 30)) }.isFailure

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun aTwentyNineDayHijriMonth() {
        var year = anchor.year
        var month = anchor.month
        while (!hasTwentyNineDays(year, month)) {
            month++
            if (month > 12) { month = 1; year++ }
        }
        val anchorMonth = HijriDate(year, month, 1)
        val first = HijriConverter.toGregorian(anchorMonth)
        val monthEvents = listOf(
            CalendarEvent(11, "بداية الشهر", first.atTime(9, 0), 60),
            CalendarEvent(12, "آخر الشهر", first.plusDays(28).atTime(20, 0), 60)
        )
        compose.setContent {
            AppRoot(dark = false) {
                MonthScreenContent(
                    month = YearMonth.from(first),
                    selectedDate = today,
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = monthEvents.groupBy { it.start.toLocalDate() },
                    arabic = true,
                    primaryCalendar = PrimaryCalendar.HIJRI,
                    hijriMonthAnchor = anchorMonth,
                    today = today,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onRoot().captureChecked("build/screenshots/month-hijri-29-days-320.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun theMonthInTheDarkTheme() {
        draw(PrimaryCalendar.HIJRI, dark = true)
        compose.onRoot().captureChecked("build/screenshots/month-hijri-primary-320-dark.png")
    }
}
