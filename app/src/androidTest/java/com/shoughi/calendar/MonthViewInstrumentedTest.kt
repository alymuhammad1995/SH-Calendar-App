package com.shoughi.calendar

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.ui.MonthScreenContent
import com.shoughi.calendar.ui.theme.ShCalendarTheme
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
class MonthViewInstrumentedTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun monthScreenRendersOnTheDevice() {
        compose.setContent {
            ShCalendarTheme(darkTheme = false) {
                MonthScreenContent(
                    month = YearMonth.of(2026, 12),
                    selectedDate = LocalDate.of(2026, 12, 16),
                    firstDayOfWeek = DayOfWeek.SATURDAY,
                    eventsByDate = emptyMap(),
                    arabic = true
                )
            }
        }
        compose.onNodeWithTag("month-screen").assertIsDisplayed()
    }

    @Test
    fun mainActivityLaunches() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity -> assertNotNull(activity) }
        }
    }
}
