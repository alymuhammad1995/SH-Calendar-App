package com.shoughi.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shoughi.calendar.data.CalendarEvent
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.CalendarMath
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.domain.HijriDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * The sizes the year page draws at. They are named and public because they are the whole reason
 * this screen was rebuilt: at 7sp inside 11dp boxes on a 320dp phone the day numbers read as a
 * smudge rather than a date, and no amount of correct logic made that acceptable.
 * [YearMetricsTest] fails if any of them is shrunk again.
 */
object YearMetrics {
    const val COLUMNS = 3
    // Three months across a 320dp phone leaves about 13dp per day column: at 10.5sp two digits
    // filled it and the row read as one number ("10 11 12" as 101112). At 9.5sp with the side
    // padding given back to the columns, every number stands on its own.
    val digitSize = 10.sp
    val digitLineHeight = 11.5.sp
    val cellHeight = 30.dp
    val hijriDigitSize = 7.sp
    val hijriDigitLineHeight = 8.sp
    val todayCircleSize = 15.dp
    val weekdayLetterSize = 8.sp
    val weekdayLetterLineHeight = 10.sp
    val weekdayLetterRowHeight = 12.dp
    val eventDotSize = 3.dp
    val monthNameSize = 11.sp
}

/**
 * Twelve small months on one page. Each month carries its weekday letters so the seven columns
 * have something to sit under, a legible day number in dark ink, a dot under any day that has
 * something on it, and a filled circle on today.
 */
@Composable
fun YearScreenContent(
    year: Int,
    firstDayOfWeek: DayOfWeek,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    today: LocalDate,
    arabic: Boolean = true,
    hijriAdjustment: Int = 0,
    primaryCalendar: PrimaryCalendar = PrimaryCalendar.GREGORIAN,
    /** The Hijri year the page draws when Hijri is primary. Null means derive it from [year]. */
    hijriYearAnchor: Int? = null,
    onPreviousYear: () -> Unit = {},
    onNextYear: () -> Unit = {},
    onSelectMonth: (YearMonth) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val hijriFirst = runCatching { HijriConverter.fromGregorian(LocalDate.of(year, 1, 1), hijriAdjustment) }.getOrNull()
    val hijriLast = runCatching { HijriConverter.fromGregorian(LocalDate.of(year, 12, 31), hijriAdjustment) }.getOrNull()
    val hijriRange = if (hijriFirst != null && hijriLast != null) {
        if (hijriFirst.year == hijriLast.year) {
            DateNames.digits(hijriFirst.year, arabic)
        } else {
            DateNames.digits(hijriFirst.year, arabic) + " – " + DateNames.digits(hijriLast.year, arabic)
        }
    } else ""

    // Every Hijri day the page can draw, worked out once: three hundred and seventy conversions on
    // every recomposition would be felt as a hitch when the page opens, and this page is the one he
    // said must not hitch.
    val hijriDays: Map<LocalDate, Int> = androidx.compose.runtime.remember(year, hijriAdjustment) {
        val first = LocalDate.of(year, 1, 1).minusDays(7)
        val last = LocalDate.of(year, 12, 31).plusDays(7)
        buildMap {
            var day = first
            while (!day.isAfter(last)) {
                runCatching { HijriConverter.fromGregorian(day, hijriAdjustment).day }
                    .getOrNull()?.let { put(day, it) }
                day = day.plusDays(1)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize().testTag("year-screen")) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPreviousYear, modifier = Modifier.testTag("year-previous")) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.year_previous))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val hijriPrimary = primaryCalendar == PrimaryCalendar.HIJRI
                val hijriYearForTitle = hijriYearAnchor
                    ?: runCatching { HijriConverter.fromGregorian(LocalDate.of(year, 6, 15), hijriAdjustment).year }
                        .getOrDefault(1448)
                Text(
                    text = if (hijriPrimary) DateNames.digits(hijriYearForTitle, arabic) else DateNames.digits(year, arabic),
                    modifier = Modifier.testTag("year-title").periodAnchor("$year-01-01"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (hijriPrimary) DateNames.digits(year, arabic) else hijriRange,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onNextYear, modifier = Modifier.testTag("year-next")) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.year_next))
            }
        }
        // The four rows share the page instead of stacking at their natural height and leaving a
        // band under December. Each row takes a quarter and centres its own cards, so a five-week
        // month stays the height it was drawn at and the extra space goes between the rows.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp)
        ) {
            val hijriPrimary = primaryCalendar == PrimaryCalendar.HIJRI
            val hijriYear = hijriYearAnchor
                ?: runCatching { HijriConverter.fromGregorian(LocalDate.of(year, 6, 15), hijriAdjustment).year }
                    .getOrDefault(1448)
            // Built once per year, not once per recomposition: twelve month grids and their
            // cells were being rebuilt every time the page redrew, including while a sheet was
            // sliding over it.
            val months: List<MiniMonthSpec> = remember(
                year, hijriPrimary, hijriYear, firstDayOfWeek, arabic, hijriAdjustment
            ) {
    if (hijriPrimary) {
                    (1..12).map { hijriMonth ->
                        val first = HijriConverter.toGregorian(HijriDate(hijriYear, hijriMonth, 1), hijriAdjustment)
                        val length = CalendarMath.hijriMonthLength(hijriYear, hijriMonth)
                        val lastMonth = HijriConverter.toGregorian(HijriDate(hijriYear, hijriMonth, length), hijriAdjustment).month
                        MiniMonthSpec(
                            label = DateNames.hijriMonth(hijriMonth, arabic),
                            cells = CalendarMath.hijriMonthGrid(hijriYear, hijriMonth, firstDayOfWeek, hijriAdjustment),
                            inMonth = { date ->
                                HijriConverter.fromGregorian(date, hijriAdjustment).let {
                                    it.year == hijriYear && it.month == hijriMonth
                                }
                            },
                            number = { date -> HijriConverter.fromGregorian(date, hijriAdjustment).day },
                            tag = "year-month-hijri-$hijriMonth",
                            onSelect = { onSelectMonth(YearMonth.from(first)) },
                            gregorianSpan = DateNames.gregorianMonth(first.month, arabic) + " – " +
                                DateNames.gregorianMonth(lastMonth, arabic)
                        )
                    }
                } else {
                    (1..12).map { monthNumber ->
                        val month = YearMonth.of(year, monthNumber)
                        MiniMonthSpec(
                            label = DateNames.gregorianMonth(month.month, arabic),
                            cells = CalendarMath.monthGrid(month, firstDayOfWeek),
                            inMonth = { date -> YearMonth.from(date) == month },
                            number = { date -> date.dayOfMonth },
                            tag = "year-month-$monthNumber",
                            onSelect = { onSelectMonth(month) },
                            gregorianSpan = null
                        )
                    }
                }
            }

            months.chunked(YearMetrics.COLUMNS).forEach { row ->
                // Each block is exactly as tall as its own weeks. Stretching a five-week month to a
                // six-week neighbour left a band of ruled but empty cells under its last row, which
                // read as a table that had been cut off.
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    row.forEach { spec ->
                        MiniMonth(
                            spec = spec,
                            firstDayOfWeek = firstDayOfWeek,
                            eventsByDate = eventsByDate,
                            today = today,
                            arabic = arabic,
                            hijriDays = hijriDays,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // The last row holds twelve months, so this never fires today; it keeps a
                    // shorter row aligned with the columns above if the month count ever changes.
                    repeat(YearMetrics.COLUMNS - row.size) { Box(Modifier.weight(1f)) }
                }
            }
            // The rows share the page, so 96dp of clearance here was not protecting the last month
            // from anything: it was the band of empty page under December that he asked about. A
            // small margin is all the grid needs to not touch the navigation bar.
            Box(Modifier.height(12.dp))
        }
    }
}

/** One small month on the year page, decided before it is drawn so either calendar can fill it. */
private data class MiniMonthSpec(
    val label: String,
    val cells: List<LocalDate>,
    val inMonth: (LocalDate) -> Boolean,
    val number: (LocalDate) -> Int,
    val tag: String,
    val onSelect: () -> Unit,
    /** For a Hijri month: which Gregorian months it covers, written under its name. */
    val gregorianSpan: String?
)

@Composable
private fun MiniMonth(
    spec: MiniMonthSpec,
    firstDayOfWeek: DayOfWeek,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    today: LocalDate,
    arabic: Boolean,
    hijriDays: Map<LocalDate, Int>,
    modifier: Modifier = Modifier
) {
    val cells = spec.cells
    // The same seven days the grid starts on, so every letter sits over its own column.
    val weekdays = (0..6).map { firstDayOfWeek.plus(it.toLong()) }
    // Each month sits in its own square block: a white card on the page with a hairline round it,
    // a few points apart from the one beside it, so twelve months read as twelve things rather than
    // as numbers loose on the background.
    val blockShape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .padding(horizontal = 1.dp)
            .clip(blockShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), blockShape)
            .clickable { spec.onSelect() }
            .padding(horizontal = 2.dp, vertical = 6.dp)
            .testTag(spec.tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = spec.label,
            fontSize = YearMetrics.monthNameSize,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(bottom = 3.dp)
        )
        val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
        val gridStroke = 0.7.dp
        Row(
            modifier = Modifier.fillMaxWidth().drawBehind {
                // The rule under the weekday letters, so the letters read as a header row.
                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(0f, size.height),
                    end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                    strokeWidth = gridStroke.toPx()
                )
            }
        ) {
            weekdays.forEach { dayOfWeek ->
                Box(
                    modifier = Modifier.weight(1f).height(YearMetrics.weekdayLetterRowHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = DateNames.weekdayInitial(dayOfWeek, arabic),
                        fontSize = YearMetrics.weekdayLetterSize,
                        lineHeight = YearMetrics.weekdayLetterLineHeight,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
        val weeks = cells.chunked(7)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // A table, not numbers loose on a card: a hairline between every two columns and
                    // every two weeks, drawn thin and faint so it organises the days without
                    // competing with them. Every month draws the same geometry because it comes from
                    // the same two numbers, the cell height and the seven columns.
                    val columnWidth = size.width / 7f
                    val rowHeight = YearMetrics.cellHeight.toPx()
                    val stroke = gridStroke.toPx()
                    for (column in 1..6) {
                        val x = columnWidth * column
                        drawLine(gridColor, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), stroke)
                    }
                    for (row in 1 until weeks.size) {
                        val y = rowHeight * row
                        drawLine(gridColor, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), stroke)
                    }
                }
        ) {
            weeks.forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        DayCell(
                            date = date,
                            inMonth = spec.inMonth(date),
                            number = spec.number(date),
                            hijriDay = hijriDays[date],
                            eventCount = eventsByDate[date]?.size ?: 0,
                            isToday = date == today,
                            arabic = arabic
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(
    date: LocalDate,
    inMonth: Boolean,
    number: Int,
    hijriDay: Int?,
    eventCount: Int,
    isToday: Boolean,
    arabic: Boolean
) {
    val hasEvents = eventCount > 0
    Box(
        modifier = Modifier.weight(1f).height(YearMetrics.cellHeight),
        contentAlignment = Alignment.Center
    ) {
        if (inMonth) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(YearMetrics.todayCircleSize)
                        .clip(CircleShape)
                        // Apple's year view marks a day with a dot and nothing else: no tint behind
                        // the number, and the solid disc is today's alone.
                        .background(if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = DateNames.digits(number, arabic),
                        fontSize = YearMetrics.digitSize,
                        lineHeight = YearMetrics.digitLineHeight,
                        fontWeight = if (isToday || hasEvents) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isToday) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1
                    )
                }
                // The Hijri day under the Gregorian one, the way the month page reads, so the year
                // page is not the one screen where the Hijri date is missing.
                if (hijriDay != null) {
                    Text(
                        text = DateNames.digits(hijriDay, arabic),
                        fontSize = YearMetrics.hijriDigitSize,
                        lineHeight = YearMetrics.hijriDigitLineHeight,
                        color = if (isToday) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(YearMetrics.eventDotSize)
                        .clip(CircleShape)
                        .background(if (hasEvents) MaterialTheme.colorScheme.primary else Color.Transparent)
                )
            }
        }
    }
}
