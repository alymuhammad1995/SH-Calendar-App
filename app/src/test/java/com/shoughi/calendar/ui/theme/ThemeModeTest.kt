package com.shoughi.calendar.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The app's own theme choice, which has to work whatever the phone is set to. */
class ThemeModeTest {

    @Test
    fun anUnsetOrUnknownValueFallsBackToFollowingThePhone() {
        assertEquals(ThemeMode.AUTO, ThemeMode.fromStorage(null))
        assertEquals(ThemeMode.AUTO, ThemeMode.fromStorage(""))
        assertEquals(ThemeMode.AUTO, ThemeMode.fromStorage("SEPIA"))
    }

    @Test
    fun everyModeSurvivesBeingStored() {
        ThemeMode.entries.forEach { mode ->
            assertEquals(mode, ThemeMode.fromStorage(mode.name))
        }
    }

    @Test
    fun automaticFollowsThePhoneBothWays() {
        assertTrue(ThemeMode.AUTO.isDark(systemDark = true))
        assertFalse(ThemeMode.AUTO.isDark(systemDark = false))
    }

    @Test
    fun theExplicitModesOverruleThePhone() {
        assertFalse(ThemeMode.LIGHT.isDark(systemDark = true))
        assertTrue(ThemeMode.DARK.isDark(systemDark = false))
        assertTrue(ThemeMode.BLACK.isDark(systemDark = false))
    }

    @Test
    fun onlyBlackAsksForThePureBlackSurface() {
        assertTrue(ThemeMode.BLACK.isPureBlack())
        assertFalse(ThemeMode.DARK.isPureBlack())
        assertFalse(ThemeMode.AUTO.isPureBlack())
        assertFalse(ThemeMode.LIGHT.isPureBlack())
    }
}
