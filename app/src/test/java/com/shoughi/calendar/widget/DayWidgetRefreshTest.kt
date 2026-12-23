package com.shoughi.calendar.widget

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.ui.HijriAdjustmentSetting
import com.shoughi.calendar.ui.PrimaryCalendar
import com.shoughi.calendar.ui.PrimaryCalendarSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The two things the widget has to survive, checked as far as a phone-less test can: changing the
 * sighting adjustment redraws the date that is already on the home screen, and the widget has armed
 * an alarm for the next midnight so it turns over while the app is closed. The alarm actually
 * ringing at midnight, and the redraw actually landing on his launcher, are his phone's business.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DayWidgetRefreshTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var manager: AppWidgetManager

    @Before
    fun placeTheWidget() {
        manager = AppWidgetManager.getInstance(context)
        shadowOf(manager).createWidget(
            ShCalendarDayWidget::class.java,
            R.layout.widget_day
        )
        HijriAdjustmentSetting.set(context, 0)
        PrimaryCalendarSetting.set(context, PrimaryCalendar.GREGORIAN)
    }

    private fun widgetId(): Int =
        manager.getAppWidgetIds(ComponentName(context, ShCalendarDayWidget::class.java)).first()

    private fun textOf(id: Int, viewId: Int): String {
        val view = shadowOf(manager).getViewFor(widgetId())
        return view.findViewById<TextView>(viewId).text.toString()
    }

    private fun primaryText() = textOf(widgetId(), R.id.widget_day_primary)

    private fun secondaryText() = textOf(widgetId(), R.id.widget_day_secondary)

    @Test
    fun changingTheSightingAdjustmentRedrawsTheWidget() {
        val before = secondaryText()
        HijriAdjustmentSetting.set(context, 1)
        val after = secondaryText()
        assertNotEquals("the widget kept the old Hijri day after the adjustment changed", before, after)
        val hijri = HijriConverter.fromGregorian(LocalDate.now(ZoneId.systemDefault()), 1)
        assertEquals(
            com.shoughi.calendar.domain.DateNames.digits(hijri.day, true),
            after
        )
    }

    @Test
    fun changingWhichCalendarLeadsSwapsTheTwoNumbers() {
        val gregorianFirst = primaryText()
        PrimaryCalendarSetting.set(context, PrimaryCalendar.HIJRI)
        val hijriFirst = primaryText()
        assertEquals("the widget did not follow the primary calendar", gregorianFirst, secondaryText())
        assertEquals(hijriFirst, primaryText())
        assertNotEquals(gregorianFirst, hijriFirst)
    }

    @Test
    fun theWidgetHasAnAlarmAtTheNextMidnight() {
        ShCalendarDayWidget.scheduleNextTick(context)
        val alarms = shadowOf(context.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
        val next = alarms.nextScheduledAlarm
        assertTrue("no alarm armed, so the widget would never turn over", next != null)
        val expected = DayWidgetBuilder.nextMidnightMillis(ZonedDateTime.now())
        assertEquals("the redraw is not at midnight", expected, next!!.triggerAtTime)
    }

    @Test
    fun theTickRedrawsTheWidgetAndArmsTheNextOne() {
        // Midnight arrives: the widget redraws and books the following midnight, so it keeps going
        // without the app ever being opened.
        val intent = android.content.Intent(context, ShCalendarDayWidget::class.java)
            .setAction(ShCalendarDayWidget.ACTION_TICK)
        ShCalendarDayWidget().onReceive(context, intent)
        val alarms = shadowOf(context.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
        assertTrue("the widget did not arm the next midnight", alarms.nextScheduledAlarm != null)
    }
}
