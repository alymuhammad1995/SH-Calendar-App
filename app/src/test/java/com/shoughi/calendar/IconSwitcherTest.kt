package com.shoughi.calendar

import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.LocalDate

/**
 * The daily launcher icon: which alias today belongs on, that a switch leaves exactly one enabled,
 * and the rule that makes this safe, which the published app had to learn the hard way. Disabling
 * the alias a running task came from makes Android finish that task, so the app drops to the
 * launcher. Nothing here switches while a screen is open.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class IconSwitcherTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val prefs by lazy { context.getSharedPreferences("sh-calendar-settings", Context.MODE_PRIVATE) }

    private val monday = LocalDate.of(2026, 12, 21)

    @Before
    fun reset() {
        IconSwitcher.resetForTest()
        prefs.edit().clear().apply()
        // Start from the state a fresh install is in: one alias on, the rest off.
        IconSwitcher.ALL.forEach { alias ->
            context.packageManager.setComponentEnabledSetting(
                android.content.ComponentName(context.packageName, "${context.packageName}.$alias"),
                if (alias == "Ic0_01") PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }

    @After
    fun tearDown() = IconSwitcher.resetForTest()

    private fun enabledAliases(): List<String> = IconSwitcher.ALL.filter { IconSwitcher.isEnabled(context, it) }

    @Test
    fun todayBelongsToTheAliasOfItsWeekdayAndDay() {
        // 21 December 2026 is a Monday, and the published app counts Sunday as 0.
        assertEquals("Ic1_21", IconSwitcher.aliasFor(monday))
        assertEquals("Ic2_01", IconSwitcher.aliasFor(LocalDate.of(2026, 12, 1)))
        assertEquals("Ic0_20", IconSwitcher.aliasFor(LocalDate.of(2026, 12, 20)))
        assertEquals("Ic6_31", IconSwitcher.aliasFor(LocalDate.of(2026, 1, 31)))
    }

    @Test
    fun thereIsOneAliasForEveryWeekdayAndDay() {
        assertEquals(218, IconSwitcher.ALL.size)
        assertEquals(218, IconSwitcher.ALL.toSet().size)
    }

    @Test
    fun aSwitchLeavesExactlyOneAliasEnabled() {
        IconSwitcher.sync(context, monday)
        assertEquals(listOf("Ic1_21"), enabledAliases())
        // And the next day moves it on, again leaving exactly one.
        IconSwitcher.sync(context, monday.plusDays(1))
        assertEquals(listOf("Ic2_22"), enabledAliases())
    }

    @Test
    fun aFixedIconStaysOnTheSameAliasWhateverTheDate() {
        IconSetting.set(context, IconMode.FIXED)
        IconSwitcher.sync(context, monday)
        assertEquals(listOf(IconSwitcher.FIXED_ALIAS), enabledAliases())
        // Tomorrow, and the day after: the icon does not move.
        IconSwitcher.sync(context, monday.plusDays(1))
        IconSwitcher.sync(context, monday.plusDays(9))
        assertEquals(listOf(IconSwitcher.FIXED_ALIAS), enabledAliases())
    }

    @Test
    fun choosingTheDateAgainPutsTheDateBack() {
        IconSetting.set(context, IconMode.FIXED)
        IconSwitcher.sync(context, monday)
        assertEquals(listOf(IconSwitcher.FIXED_ALIAS), enabledAliases())
        IconSetting.set(context, IconMode.DATE)
        IconSwitcher.sync(context, monday)
        assertEquals(listOf("Ic1_21"), enabledAliases())
    }

    @Test
    fun theChoiceIsRemembered() {
        assertEquals(IconMode.DATE, IconSetting.mode(context))
        IconSetting.set(context, IconMode.FIXED)
        assertEquals(IconMode.FIXED, IconSetting.mode(context))
        IconSetting.set(context, IconMode.DATE)
        assertEquals(IconMode.DATE, IconSetting.mode(context))
    }

    @Test
    fun nothingIsSwitchedWhileAScreenIsOpen() {
        IconSwitcher.sync(context, monday)
        assertEquals(listOf("Ic1_21"), enabledAliases())

        // He opens the app; the date is now the next day, but the icon must not move under him.
        IconSwitcher.screenStarted()
        IconSwitcher.sync(context, monday.plusDays(1))
        assertTrue("a screen is open, so nothing may switch", IconSwitcher.aScreenIsOpen())
        assertEquals(listOf("Ic1_21"), enabledAliases())
        assertFalse("the next day's alias must not be on yet", IconSwitcher.isEnabled(context, "Ic2_22"))

        // He leaves. Only then does the recorded switch happen.
        IconSwitcher.screenStopped(context)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1400))
        assertFalse(IconSwitcher.aScreenIsOpen())
        assertEquals(listOf("Ic2_22"), enabledAliases())
    }

    @Test
    fun theIconNeverGoesMissingWhileHeIsInTheApp() {
        // Whatever happens, there is always exactly one launcher entry, or the app would vanish
        // from his home screen.
        IconSwitcher.sync(context, monday)
        IconSwitcher.screenStarted()
        repeat(5) { IconSwitcher.sync(context, monday.plusDays(it.toLong())) }
        assertEquals(1, enabledAliases().size)
        IconSwitcher.screenStopped(context)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1400))
        assertEquals(1, enabledAliases().size)
    }
}
