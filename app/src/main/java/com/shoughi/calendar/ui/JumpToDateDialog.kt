package com.shoughi.calendar.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.HijriConverter
import com.shoughi.calendar.domain.HijriDate
import java.time.YearMonth

/**
 * The fastest way to a month that is not next to this one: pick the year, then the month.
 *
 * It speaks whichever calendar the app is set to, because a person who set the app to Hijri thinks
 * in Hijri years and months, and a Gregorian grid of months would be a translation exercise. The
 * year moves with one minus and one plus, the way the clocks and the repeat counts do.
 */
@Composable
internal fun JumpToDateDialog(
    hijriPrimary: Boolean,
    hijriAdjustment: Int,
    arabic: Boolean,
    current: YearMonth,
    onPickGregorian: (YearMonth) -> Unit,
    onPickHijri: (year: Int, month: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val startHijri = remember(current) { HijriConverter.fromGregorian(current.atDay(1), hijriAdjustment) }
    var year by remember {
        mutableIntStateOf(if (hijriPrimary) startHijri.year else current.year)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("jump-cancel")) {
                Text(androidx.compose.ui.res.stringResource(R.string.close))
            }
        },
        title = { Text(androidx.compose.ui.res.stringResource(R.string.jump_to_date)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(
                        onClick = { year -= 1 },
                        modifier = Modifier.testTag("jump-year-down")
                    ) {
                        Text("−", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = DateNames.digits(year, arabic),
                        modifier = Modifier.padding(horizontal = 16.dp).testTag("jump-year"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { year += 1 },
                        modifier = Modifier.testTag("jump-year-up")
                    ) {
                        Text("+", style = MaterialTheme.typography.titleLarge)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..12).forEach { month ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                if (hijriPrimary) {
                                    onPickHijri(year, month)
                                } else {
                                    onPickGregorian(YearMonth.of(year, month))
                                }
                            },
                            label = {
                                Text(
                                    if (hijriPrimary) DateNames.hijriMonth(month, arabic)
                                    else DateNames.gregorianMonth(java.time.Month.of(month), arabic)
                                )
                            },
                            modifier = Modifier.testTag("jump-month-$month")
                        )
                    }
                }
            }
        }
    )
}
