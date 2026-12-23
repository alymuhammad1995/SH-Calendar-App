package com.shoughi.calendar.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.shoughi.calendar.AppFont
import com.shoughi.calendar.FontSetting
import com.shoughi.calendar.LanguageSetting
import com.shoughi.calendar.MainActivity
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.ui.HijriAdjustmentSetting
import com.shoughi.calendar.ui.PrimaryCalendar
import java.time.LocalDate

/**
 * How the widget is drawn: the old app's three treatments, picked in settings.
 *
 * The clear one sits on the plain card, the light one on the softer card, and naskh is the heavy
 * face. Only the two sans treatments carry a bundled Arabic face, so naskh has one layout.
 */
enum class WidgetStyle(val index: Int) {
    CLEAR(0), LIGHT(1), NASKH(2);

    companion object {
        fun from(index: Int?): WidgetStyle = entries.firstOrNull { it.index == index } ?: CLEAR
    }
}

/** The widget treatment, kept in preferences like the other settings. */
object WidgetStyleSetting {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "widget-style"

    /** The old app's default: the clear card. */
    val DEFAULT = WidgetStyle.CLEAR

    fun get(context: Context): WidgetStyle =
        WidgetStyle.from(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, DEFAULT.index))

    fun set(context: Context, style: WidgetStyle) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, style.index).apply()
        OldWidgetSupport.refresh(context)
    }
}

/** Which shape a widget is, which decides the layout and what it can say. */
enum class WidgetShape { MONTH, SQUARE, STRIP }

/**
 * The old app's six widgets, drawn the way that app draws them.
 *
 * Six because each shape exists twice: one shows the Hijri date and one the Gregorian, and each is
 * a widget of its own so the home screen can carry both. Nothing here is redesigned: the layouts,
 * the sizes, the colours, the today circle, the style treatments and the midnight refresh are the
 * old app's, carried across from its source.
 */
object OldWidgetSupport {

    const val ACTION_REFRESH = "com.shoughi.calendar.REFRESH"

    private val INK_L = 0xFF17120F.toInt()
    private val INK_D = 0xFFFCFAF9.toInt()
    private val INK2_L = 0xFF4A4441.toInt()
    private val INK2_D = 0xFFCFC7C3.toInt()
    private val INK3_L = 0xFF635C59.toInt()
    private val INK3_D = 0xFFB0A7A3.toInt()

    /**
     * Layout ids indexed [face][style]: face 0 Plex, 1 Noto, 2 Almarai; style 0 clear, 1 light,
     * 2 naskh. The same three tables the old app kept.
     */
    private val MONTH_LAYOUTS = arrayOf(
        intArrayOf(R.layout.widget_month_s0, R.layout.widget_month_s1, R.layout.widget_month_s2),
        intArrayOf(R.layout.widget_month_s0_n, R.layout.widget_month_s1_n, R.layout.widget_month_s2),
        intArrayOf(R.layout.widget_month_s0_a, R.layout.widget_month_s1_a, R.layout.widget_month_s2)
    )
    private val STRIP_LAYOUTS = arrayOf(
        intArrayOf(R.layout.widget_strip_s0, R.layout.widget_strip_s1, R.layout.widget_strip_s2),
        intArrayOf(R.layout.widget_strip_s0_n, R.layout.widget_strip_s1_n, R.layout.widget_strip_s2),
        intArrayOf(R.layout.widget_strip_s0_a, R.layout.widget_strip_s1_a, R.layout.widget_strip_s2)
    )
    private val SQUARE_LAYOUTS = arrayOf(
        intArrayOf(R.layout.widget_square_s0, R.layout.widget_square_s1, R.layout.widget_square_s2),
        intArrayOf(R.layout.widget_square_s0_n, R.layout.widget_square_s1_n, R.layout.widget_square_s2),
        intArrayOf(R.layout.widget_square_s0_a, R.layout.widget_square_s1_a, R.layout.widget_square_s2)
    )

    /** Which Arabic face a font pairing draws in, exactly as the old app mapped its four pairings. */
    private fun faceFor(context: Context): Int = when (FontSetting.get(context)) {
        AppFont.PLEX -> 0
        AppFont.NOTO -> 1
        AppFont.ALMARAI, AppFont.PUBLIC -> 2
    }

    fun layoutFor(context: Context, shape: WidgetShape): Int {
        val style = WidgetStyleSetting.get(context).index
        val face = faceFor(context)
        val table = when (shape) {
            WidgetShape.MONTH -> MONTH_LAYOUTS
            WidgetShape.SQUARE -> SQUARE_LAYOUTS
            WidgetShape.STRIP -> STRIP_LAYOUTS
        }
        return table[face][style]
    }

    /** Every provider, in the order the old app refreshed them. */
    fun providers(): List<Class<out android.appwidget.AppWidgetProvider>> = listOf(
        SquareHijriWidget::class.java, SquareGregWidget::class.java,
        StripHijriWidget::class.java, StripGregWidget::class.java,
        MonthHijriWidget::class.java, MonthGregWidget::class.java
    )

    fun refresh(context: Context) {
        // A widget is drawn with the app closed, so it reads the digits setting itself.
        com.shoughi.calendar.DigitsSetting.apply(context)
        val manager = AppWidgetManager.getInstance(context)
        for (provider in providers()) {
            runCatching {
                manager.getAppWidgetIds(ComponentName(context, provider)).forEach { id ->
                    manager.updateAppWidget(id, buildFor(context, provider, id))
                }
            }
        }
        runCatching { scheduleNext(context) }
    }

    private fun buildFor(context: Context, provider: Class<*>, widgetId: Int): RemoteViews = when (provider) {
        MonthHijriWidget::class.java -> month(context, PrimaryCalendar.HIJRI, widgetId)
        MonthGregWidget::class.java -> month(context, PrimaryCalendar.GREGORIAN, widgetId)
        StripHijriWidget::class.java -> strip(context, PrimaryCalendar.HIJRI)
        StripGregWidget::class.java -> strip(context, PrimaryCalendar.GREGORIAN)
        SquareHijriWidget::class.java -> square(context, PrimaryCalendar.HIJRI)
        else -> square(context, PrimaryCalendar.GREGORIAN)
    }

    /** Never let a bad widget take the launcher down: fall back to a plain label. */
    fun build(context: Context, provider: Class<*>, widgetId: Int): RemoteViews = runCatching {
        buildFor(context, provider, widgetId)
    }.getOrElse {
        RemoteViews(context.packageName, R.layout.widget_strip_s0).apply {
            setTextViewText(R.id.w_line, "SH-Calendar")
        }
    }

    private fun month(context: Context, calendar: PrimaryCalendar, widgetId: Int): RemoteViews {
        val today = LocalDate.now()
        val content = PublishedMonthGrid.build(
            today = today,
            firstDayOfWeek = com.shoughi.calendar.ui.WeekStartSetting.get(context),
            hijriAdjustment = HijriAdjustmentSetting.get(context),
            primaryCalendar = calendar,
            arabic = LanguageSetting.isArabic(context)
        )
        return PublishedMonthGrid.render(
            context, content, widgetId, 0, 0, layoutFor(context, WidgetShape.MONTH)
        )
    }

    private fun strip(context: Context, calendar: PrimaryCalendar): RemoteViews = PublishedStrip.render(
        context,
        PublishedStrip.text(
            today = LocalDate.now(),
            hijriAdjustment = HijriAdjustmentSetting.get(context),
            primaryCalendar = calendar,
            arabic = LanguageSetting.isArabic(context)
        ),
        layoutFor(context, WidgetShape.STRIP)
    )

    /**
     * The square: the weekday above, the day in the largest type on the card, the month and year
     * under it, in whichever calendar this widget shows.
     */
    private fun square(context: Context, calendar: PrimaryCalendar): RemoteViews {
        val views = RemoteViews(context.packageName, layoutFor(context, WidgetShape.SQUARE))
        val today = LocalDate.now()
        val arabic = LanguageSetting.isArabic(context)
        val adjustment = HijriAdjustmentSetting.get(context)
        val dark = PublishedMonthGrid.isDarkFor(context)
        val black = PublishedMonthGrid.isPureBlackFor(context)
        views.setInt(R.id.w_root, "setBackgroundResource", PublishedMonthGrid.backgroundFor(dark, black))
        views.setTextViewText(R.id.w_week, DateNames.weekday(today.dayOfWeek, arabic))
        views.setTextColor(R.id.w_week, if (dark) INK3_D else INK3_L)
        if (calendar == PrimaryCalendar.HIJRI) {
            val hijri = HijriConverter.fromGregorian(today, adjustment)
            views.setTextViewText(R.id.w_day, DateNames.digits(hijri.day, arabic))
            views.setTextViewText(
                R.id.w_month,
                DateNames.hijriMonth(hijri.month, arabic) + " " + DateNames.digits(hijri.year, arabic) +
                    (if (arabic) " ه" else " AH")
            )
        } else {
            views.setTextViewText(R.id.w_day, DateNames.digits(today.dayOfMonth, arabic))
            views.setTextViewText(
                R.id.w_month,
                DateNames.gregorianMonth(today.month, arabic) + " " + DateNames.digits(today.year, arabic)
            )
        }
        views.setTextColor(R.id.w_day, if (dark) INK_D else INK_L)
        views.setTextColor(R.id.w_month, if (dark) INK2_D else INK2_L)
        val open = Intent(context, MainActivity::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        views.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(context, 0, open, flags))
        return views
    }

    /** One inexact alarm just after midnight, re-armed on every refresh, as the old app did. */
    fun scheduleNext(context: Context) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val next = java.util.Calendar.getInstance()
        next.add(java.util.Calendar.DAY_OF_YEAR, 1)
        next.set(java.util.Calendar.HOUR_OF_DAY, 0)
        next.set(java.util.Calendar.MINUTE, 0)
        next.set(java.util.Calendar.SECOND, 5)
        next.set(java.util.Calendar.MILLISECOND, 0)
        val intent = Intent(context, SquareHijriWidget::class.java).setAction(ACTION_REFRESH)
        val pending = PendingIntent.getBroadcast(
            context, 1, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canBeExact = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()
        if (Build.VERSION.SDK_INT >= 23 && canBeExact) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending)
        } else {
            alarms.set(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending)
        }
    }
}

/** The six providers are the same widget with a different shape and calendar, so one base does it. */
abstract class OldWidget : android.appwidget.AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, OldWidgetSupport.build(context, javaClass, it)) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == OldWidgetSupport.ACTION_REFRESH) OldWidgetSupport.refresh(context)
    }
}

class MonthHijriWidget : OldWidget()
class MonthGregWidget : OldWidget()
class SquareHijriWidget : OldWidget()
class SquareGregWidget : OldWidget()
class StripHijriWidget : OldWidget()
class StripGregWidget : OldWidget()
