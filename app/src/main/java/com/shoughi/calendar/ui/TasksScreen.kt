package com.shoughi.calendar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shoughi.calendar.R
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.Task
import com.shoughi.calendar.domain.TaskList
import java.time.LocalDate

/**
 * What is still to do, soonest first, with what is finished at the bottom where it stops taking
 * attention. A task can be ticked, deleted, or added from the field at the top.
 */
@Composable
fun TasksScreen(
    tasks: List<Task>,
    today: LocalDate = LocalDate.now(),
    arabic: Boolean = true,
    onAdd: (String) -> Unit = {},
    onToggle: (Long, Boolean) -> Unit = { _, _ -> },
    onDelete: (Long) -> Unit = {},
    /** Tapping the bar beside a task walks it: ordinary, important, urgent. */
    onCyclePriority: (Long, Int) -> Unit = { _, _ -> },
    /** Tapping the repeat word walks it: once, daily, weekly, monthly. */
    onCycleRepeat: (Long, com.shoughi.calendar.domain.Recurrence) -> Unit = { _, _ -> },
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    val ordered = remember(tasks) { TaskList.ordered(tasks) }
    val openCount = ordered.count { !it.done }

    Column(modifier = modifier.fillMaxSize().testTag("tasks-screen")) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("tasks-back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.tasks_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (openCount == 0) stringResource(R.string.tasks_none_open)
                    else stringResource(R.string.tasks_open_count, DateNames.digits(openCount, arabic)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f).testTag("task-field"),
                placeholder = { Text(stringResource(R.string.task_new_placeholder)) },
                singleLine = true
            )
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onAdd(draft)
                        draft = ""
                    }
                },
                modifier = Modifier.testTag("add-task")
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.task_add), tint = MaterialTheme.colorScheme.primary)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("tasks-list"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(ordered, key = { it.id }) { task ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .testTag("task-row-${task.id}"),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.done,
                            onCheckedChange = { onToggle(task.id, it) },
                            modifier = Modifier.testTag("task-check-${task.title}")
                        )
                        // What matters, in one tap: ordinary, important, urgent, round again. A
                        // short bar beside the title rather than a word, so a list of tasks stays a
                        // list of tasks and not a column of labels.
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .width(4.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    when (task.priority) {
                                        2 -> MaterialTheme.colorScheme.error
                                        1 -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                                    }
                                )
                                .clickable { onCyclePriority(task.id, task.priority) }
                                .testTag("task-priority-${task.title}")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                textDecoration = if (task.done) TextDecoration.LineThrough else null,
                                color = if (task.done) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            task.dueDate?.let { due ->
                                Text(
                                    text = dueLabel(due, today, arabic),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!task.done && due.isBefore(today)) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                        // Once, daily, weekly, monthly: one tap walks it, and the word only shows
                        // when there is something to say.
                        TextButton(
                            onClick = { onCycleRepeat(task.id, task.repeat) },
                            modifier = Modifier.testTag("task-repeat-${task.title}")
                        ) {
                            Text(
                                text = when (task.repeat) {
                                    com.shoughi.calendar.domain.Recurrence.DAILY ->
                                        stringResource(R.string.task_repeat_daily)
                                    com.shoughi.calendar.domain.Recurrence.WEEKLY ->
                                        stringResource(R.string.task_repeat_weekly)
                                    com.shoughi.calendar.domain.Recurrence.MONTHLY ->
                                        stringResource(R.string.task_repeat_monthly)
                                    else -> stringResource(R.string.task_repeat_once)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onDelete(task.id) },
                            modifier = Modifier.testTag("task-delete-${task.title}")
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.task_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A due date in words: اليوم، غداً، or the day and month. Late dates are said plainly. */
@Composable
internal fun dueLabel(due: LocalDate, today: LocalDate, arabic: Boolean): String = when {
    due == today -> stringResource(R.string.date_today)
    due == today.plusDays(1) -> stringResource(R.string.date_tomorrow)
    due.isBefore(today) -> stringResource(R.string.task_late) + DateNames.digits(due.dayOfMonth, arabic) + " " +
        DateNames.gregorianMonth(due.month, arabic)
    else -> DateNames.weekday(due.dayOfWeek, arabic) + " " + DateNames.digits(due.dayOfMonth, arabic) + " " +
        DateNames.gregorianMonth(due.month, arabic)
}
