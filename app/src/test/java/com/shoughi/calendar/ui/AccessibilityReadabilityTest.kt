package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.CompositionLocalProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.domain.EventRef
import org.junit.Assert.assertTrue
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
 * Two of the three accessibility promises, the two that can be measured: text that grows with the
 * phone's font size without the screen falling apart, and colours in the dark that stay readable.
 *
 * The third, a name for every control, is held by [AccessibilityAuditTest].
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class AccessibilityReadabilityTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 25)

    /** Renders at a phone font size larger than the default, the way a person with poor sight would. */
    private fun atFontScale(scale: Float, content: @Composable () -> Unit) {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(base.density, fontScale = scale)
            ) {
                AppRoot(dark = false) { content() }
            }
        }
    }

    @Test
    fun theMonthSurvivesTheLargestFontSizeAndroidOffers() {
        atFontScale(2.0f) {
            CalendarScreenContent(
                mode = 0,
                month = YearMonth.of(2026, 12),
                selectedDate = today,
                firstDayOfWeek = DayOfWeek.SATURDAY,
                eventsByDate = mapOf(
                    today to listOf(
                        com.shoughi.calendar.data.CalendarEvent(
                            1,
                            "مراجعة",
                            LocalDateTime.of(2026, 12, 25, 9, 0),
                            60
                        )
                    )
                ),
                flatEvents = listOf(EventRef(1, "مراجعة", LocalDateTime.of(2026, 12, 25, 9, 0), 60)),
                today = today,
                modifier = Modifier.fillMaxSize()
            )
        }
        // The month's own name is the thing a large font pushes off a narrow screen first.
        compose.onNodeWithTag("month-title").assertIsDisplayed()
        compose.onNodeWithTag("month-subtitle").assertIsDisplayed()
    }

    @Test
    fun theDayAndTheAgendaSurviveItToo() {
        atFontScale(1.6f) {
            CalendarScreenContent(
                mode = 2,
                month = YearMonth.of(2026, 12),
                selectedDate = today,
                firstDayOfWeek = DayOfWeek.SATURDAY,
                eventsByDate = emptyMap(),
                flatEvents = listOf(EventRef(1, "مراجعة", LocalDateTime.of(2026, 12, 25, 9, 0), 60)),
                today = today,
                modifier = Modifier.fillMaxSize()
            )
        }
        compose.onNodeWithTag("day-date").assertIsDisplayed()
    }

    /**
     * Contrast in the dark, measured the way the accessibility guidelines measure it: 4.5 to 1 for
     * body text, 3 to 1 for anything larger or secondary. The dark theme is where a palette goes
     * wrong without anyone noticing, because it still looks calm.
     */
    @Test
    fun theDarkThemeIsReadable() {
        val pairs = mutableListOf<Triple<String, Color, Color>>()
        compose.setContent {
            AppRoot(dark = true) {
                val scheme = MaterialTheme.colorScheme
                pairs += Triple("text on background", scheme.onBackground, scheme.background)
                pairs += Triple("text on surface", scheme.onSurface, scheme.surface)
                pairs += Triple("secondary text", scheme.onSurfaceVariant, scheme.surfaceVariant)
                pairs += Triple("accent on background", scheme.primary, scheme.background)
            }
        }
        assertTrue("the theme did not render", pairs.isNotEmpty())
        pairs.forEach { (name, ink, paper) ->
            val ratio = contrast(ink, paper)
            assertTrue("$name in the dark measures $ratio to 1", ratio >= 4.5)
        }
    }

    @Test
    fun thePureBlackThemeIsReadable() {
        val pairs = mutableListOf<Triple<String, Color, Color>>()
        compose.setContent {
            AppRoot(dark = true, black = true) {
                val scheme = MaterialTheme.colorScheme
                pairs += Triple("text on background", scheme.onBackground, scheme.background)
                pairs += Triple("secondary text", scheme.onSurfaceVariant, scheme.surfaceVariant)
                pairs += Triple("accent on background", scheme.primary, scheme.background)
            }
        }
        pairs.forEach { (name, ink, paper) ->
            val ratio = contrast(ink, paper)
            assertTrue("$name on pure black measures $ratio to 1", ratio >= 4.5)
        }
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        val hi = maxOf(la, lb)
        val lo = minOf(la, lb)
        return (hi + 0.05) / (lo + 0.05)
    }
}
