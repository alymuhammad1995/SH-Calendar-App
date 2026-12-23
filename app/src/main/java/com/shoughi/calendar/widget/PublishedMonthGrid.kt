package com.shoughi.calendar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.shoughi.calendar.MainActivity
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.CalendarMath
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.domain.HijriDate
import com.shoughi.calendar.ui.HijriAdjustmentSetting
import com.shoughi.calendar.ui.PrimaryCalendar
import com.shoughi.calendar.ui.PrimaryCalendarSetting
import com.shoughi.calendar.ui.WeekStartSetting
import com.shoughi.calendar.ui.theme.ThemeMode
import com.shoughi.calendar.ui.theme.ThemeSettings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * The month grid widget of the published app, carried over so the home screen looks the way he
 * already knows it: a card with the month in red, one letter over each column, the day numbers in
 * ink, and today in a filled red circle.
 *
 * The drawing is the published app's, including the things that are easy to lose in a rewrite: the
 * header letters are single letters, the title sits at the leading edge, the columns flip when the
 * launcher's direction disagrees with the app's, and the today circle is a fixed square so a tall
 * row cannot stretch it into an oval.
 */
data class MonthGridContent(
    val title: String,
    /** One letter per column, in reading order from the first day of the week. */
    val headers: List<String>,
    /** 42 cells, row by row; blank where the month does not reach. */
    val cells: List<String>,
    /** Where today sits in [cells], or -1 when today is not in this month. */
    val todayIndex: Int,
    val rows: Int
)

object PublishedMonthGrid {


    private val MONTH_RED_LIGHT = 0xFFD32F2F.toInt()
    private val MONTH_RED_DARK = 0xFFFF8A80.toInt()
    private const val ON_TODAY_RED = 0xFFFFFFFF.toInt()
    private val INK_LIGHT = 0xFF17120F.toInt()
    private val INK_DARK = 0xFFFCFAF9.toInt()

    private val ROW_IDS = intArrayOf(R.id.row0, R.id.row1, R.id.row2, R.id.row3, R.id.row4, R.id.row5)
    private val HEADER_IDS = intArrayOf(R.id.wd0, R.id.wd1, R.id.wd2, R.id.wd3, R.id.wd4, R.id.wd5, R.id.wd6)
    private val CELL_IDS = intArrayOf(
        R.id.c0, R.id.c1, R.id.c2, R.id.c3, R.id.c4, R.id.c5, R.id.c6,
        R.id.c7, R.id.c8, R.id.c9, R.id.c10, R.id.c11, R.id.c12, R.id.c13,
        R.id.c14, R.id.c15, R.id.c16, R.id.c17, R.id.c18, R.id.c19, R.id.c20,
        R.id.c21, R.id.c22, R.id.c23, R.id.c24, R.id.c25, R.id.c26, R.id.c27,
        R.id.c28, R.id.c29, R.id.c30, R.id.c31, R.id.c32, R.id.c33, R.id.c34,
        R.id.c35, R.id.c36, R.id.c37, R.id.c38, R.id.c39, R.id.c40, R.id.c41
    )

    /** Sizes of the fixed today circle; each has its own centred drawable. */
    private val TODAY_SIZES = intArrayOf(13, 16, 18, 21, 24, 28, 32)
    private val TODAY_DRAWABLES = intArrayOf(
        R.drawable.widget_today_round_13, R.drawable.widget_today_round_16,
        R.drawable.widget_today_round_18, R.drawable.widget_today_round_21,
        R.drawable.widget_today_round_24, R.drawable.widget_today_round_28,
        R.drawable.widget_today_round_32
    )
    private val TODAY_DEFAULT = R.drawable.widget_today_round_18

    fun build(
        today: LocalDate,
        firstDayOfWeek: DayOfWeek,
        hijriAdjustment: Int = 0,
        primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN,
        arabic: Boolean = true
    ): MonthGridContent {
        // The letters come from the app's own names, the same call the month screen makes, so the
        // widget and the screen can never disagree about which glyph is Monday. The published app
        // used ن for Monday; he told us on 18 December that Monday is ت.
        val headers = CalendarMath.weekdayOrder(firstDayOfWeek).map {
            DateNames.weekday(it, arabic, short = true)
        }
        val hijriPrimary = primaryCalendar == PrimaryCalendar.HIJRI
        val title: String
        val first: LocalDate
        val length: Int
        val todayDay: Int
        if (hijriPrimary) {
            val h = HijriConverter.fromGregorian(today, hijriAdjustment)
            first = HijriConverter.toGregorian(HijriDate(h.year, h.month, 1), hijriAdjustment)
            length = HijriConverter.monthLength(h.year, h.month)
            title = DateNames.hijriMonth(h.month, arabic) + " " +
                DateNames.digits(h.year, arabic) + (if (arabic) " ه" else " AH")
            todayDay = h.day
        } else {
            val month = YearMonth.from(today)
            first = month.atDay(1)
            length = month.lengthOfMonth()
            title = DateNames.gregorianMonth(month.month, arabic) + " " + DateNames.digits(month.year, arabic)
            todayDay = today.dayOfMonth
        }
        val offset = (first.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        val rows = (offset + length + 6) / 7
        val cells = MutableList(42) { "" }
        for (index in 0 until length) {
            cells[offset + index] = DateNames.digits(index + 1, arabic)
        }
        return MonthGridContent(
            title = title,
            headers = headers,
            cells = cells,
            todayIndex = offset + todayDay - 1,
            rows = rows
        )
    }

    internal fun isDarkFor(context: Context): Boolean = isDark(context)

    internal fun isPureBlackFor(context: Context): Boolean = isPureBlack(context)

    internal fun backgroundFor(dark: Boolean, black: Boolean): Int = background(dark, black)

    private fun isDark(context: Context): Boolean {
        ThemeSettings.load(context)
        val systemDark = (context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        return ThemeSettings.mode.isDark(systemDark)
    }

    private fun isPureBlack(context: Context): Boolean {
        ThemeSettings.load(context)
        return ThemeSettings.mode.isPureBlack()
    }

    private fun background(dark: Boolean, black: Boolean): Int = when {
        black -> R.drawable.widget_bg_black
        dark -> R.drawable.widget_bg_dark
        else -> R.drawable.widget_bg
    }

    /** The largest fixed circle that still fits the cell it sits in, so it never becomes an oval. */
    private fun todayMarker(context: Context, widgetId: Int, rows: Int, widthDp: Int = 0, heightDp: Int = 0): Int {
        if (widgetId <= 0 && widthDp <= 0) return TODAY_DEFAULT
        return try {
            val options = if (widgetId > 0) AppWidgetManager.getInstance(context).getAppWidgetOptions(widgetId) else null
            val width = if (widthDp > 0) widthDp else options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
            val height = if (heightDp > 0) heightDp else options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
            if (width <= 0) return TODAY_DEFAULT
            val cellWidth = (width - 14f) / 7f
            val cellHeight = if (height > 0) (height - 54f) / maxOf(1, rows) else cellWidth
            val fits = minOf(cellWidth, cellHeight)
            var best = 0
            TODAY_SIZES.forEachIndexed { index, size -> if (size <= fits + 0.5f) best = index }
            TODAY_DRAWABLES[best]
        } catch (error: Throwable) {
            TODAY_DEFAULT
        }
    }

    fun render(context: Context, content: MonthGridContent, widgetId: Int = 0): RemoteViews =
        render(context, content, widgetId, 0, 0)

    fun render(
        context: Context,
        content: MonthGridContent,
        widgetId: Int,
        widthDp: Int,
        heightDp: Int
    ): RemoteViews = render(context, content, widgetId, widthDp, heightDp, R.layout.widget_month_s0)

    /**
     * [widthDp] and [heightDp] are the cell the widget has been given. The launcher reports them on
     * a real widget; a capture passes them directly so it draws the marker the phone would draw.
     */
    fun render(
        context: Context,
        content: MonthGridContent,
        widgetId: Int,
        widthDp: Int,
        heightDp: Int,
        layoutId: Int
    ): RemoteViews {
        val views = RemoteViews(context.packageName, layoutId)
        val dark = isDark(context)
        val black = isPureBlack(context)
        val titleColor = if (dark) MONTH_RED_DARK else MONTH_RED_LIGHT
        val ink = if (dark) INK_DARK else INK_LIGHT

        views.setInt(R.id.w_root, "setBackgroundResource", background(dark, black))
        views.setTextViewText(R.id.w_title, content.title)
        views.setTextColor(R.id.w_title, titleColor)
        // setGravity from RemoteViews only exists from Android 12; older launchers keep the
        // centred title rather than failing to load the widget.
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            views.setInt(R.id.w_title, "setGravity", Gravity.RIGHT or Gravity.CENTER_VERTICAL)
        }

        // The letters and the days are written into the same slots, so a letter cannot end up over
        // another column's day. The launcher lays the row out in the phone's own direction, and the
        // app is Arabic, so on an Arabic phone the first column of the week lands on the right, the
        // way the app's own month page reads.
        HEADER_IDS.forEachIndexed { index, id ->
            views.setTextViewText(id, content.headers.getOrElse(index) { "" })
            views.setTextColor(id, ink)
        }
        for (row in ROW_IDS.indices) {
            views.setViewVisibility(ROW_IDS[row], if (row < content.rows) View.VISIBLE else View.GONE)
        }
        CELL_IDS.forEach { views.setTextViewText(it, "") }
        for (index in 0 until content.rows * 7) {
            val reading = index
            val row = reading / 7
            val id = CELL_IDS[reading]
            val text = content.cells[reading]
            if (text.isBlank()) continue
            views.setTextViewText(id, text)
            if (reading == content.todayIndex) {
                views.setTextColor(id, ON_TODAY_RED)
                views.setInt(
                    id,
                    "setBackgroundResource",
                    todayMarker(context, widgetId, content.rows, widthDp, heightDp)
                )
            } else {
                views.setTextColor(id, ink)
                views.setInt(id, "setBackgroundResource", 0)
            }
        }

        val open = Intent(context, MainActivity::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        views.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(context, 0, open, flags))
        return views
    }

    /** Today, read from the phone's own clock and the app's own settings. */
    fun contentFor(context: Context): MonthGridContent = build(
        today = LocalDate.now(),
        firstDayOfWeek = WeekStartSetting.get(context),
        hijriAdjustment = HijriAdjustmentSetting.get(context),
        primaryCalendar = PrimaryCalendarSetting.get(context)
    )
}
