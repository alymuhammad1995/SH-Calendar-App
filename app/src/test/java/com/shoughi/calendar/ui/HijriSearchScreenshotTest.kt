package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.CalendarInfo
import com.shoughi.calendar.domain.EventRef
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.domain.HijriDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalDateTime

/** Searching the calendar by a Hijri month, which is a date as well as a word. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HijriSearchScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val firstOfRamadan: LocalDate = HijriConverter.toGregorian(HijriDate(1448, 9, 1))

    private val events = listOf(
        EventRef(1L, "إفطار مع العائلة", LocalDateTime.of(firstOfRamadan, java.time.LocalTime.of(18, 30)), 90),
        EventRef(2L, "أول رمضان", LocalDateTime.of(firstOfRamadan, java.time.LocalTime.MIDNIGHT), 1440, allDay = true),
        // Outside Ramadan, so the capture shows the search choosing rather than returning everything.
        EventRef(3L, "اجتماع الفريق", LocalDateTime.of(2027, 4, 10, 9, 0), 60),
        EventRef(4L, "دكتور", LocalDateTime.of(2027, 5, 2, 17, 0), 45)
    )

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w320dp-h640dp-xhdpi")
    fun searchingForRamadanFindsTheDaysInIt() {
        compose.setContent {
            AppRoot(dark = false) {
                SearchScreen(
                    events = events,
                    calendars = listOf(CalendarInfo(1, "التقويم", 0xFF0E7C74, visible = true)),
                    arabic = true,
                    hijriAdjustment = 0,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        compose.onNodeWithTag("search-field").performTextInput("رمضان")
        compose.waitForIdle()
        compose.onRoot().captureChecked("build/screenshots/search-hijri-320.png")
    }
}
