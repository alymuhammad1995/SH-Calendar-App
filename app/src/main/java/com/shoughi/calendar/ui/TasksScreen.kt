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
import androidx.compose.material.icons.outlined.Checklist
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    /** The lists he has made, so the chips can offer them. */
    lists: List<String> = emptyList(),
    /** The list being looked at, or null for all of them. */
    selectedList: String? = null,
    onSelectList: (String?) -> Unit = {},
    onAddList: (String) -> Unit = {},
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
    var newListOpen by remember { mutableStateOf(false) }
    // Only what belongs to the list he is looking at, or everything when he is looking at all.
    val shown = remember(tasks, selectedList) { TaskList.inList(tasks, selectedList) }
    val ordered = remember(shown) { TaskList.ordered(shown) }
    val openCount = ordered.count { !it.done }
    val counts = remember(tasks) { TaskList.openCounts(tasks) }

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
        androidx.compose.foundation.layout.FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            androidx.compose.material3.FilterChip(
                selected = selectedList == null,
                onClick = { onSelectList(null) },
                label = { Text(stringResource(R.string.tasks_all)) },
                modifier = Modifier.testTag("task-list-all")
            )
            lists.forEach { list ->
                androidx.compose.material3.FilterChip(
                    selected = selectedList == list,
                    onClick = { onSelectList(list) },
                    label = {
                        val open = counts[list] ?: 0
                        Text(
                            if (open > 0) list + " · " + DateNames.digits(open, arabic) else list
                        )
                    },
                    modifier = Modifier.testTag("task-list-$list")
                )
            }
            androidx.compose.material3.FilterChip(
                selected = false,
                onClick = { newListOpen = true },
                label = { Text("+") },
                modifier = Modifier.testTag("task-list-add")
            )
        }
        if (newListOpen) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { newListOpen = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onAddList(draft.ifBlank { "" })
                            newListOpen = false
                        },
                        modifier = Modifier.testTag("new-list-confirm")
                    ) { Text(stringResource(R.string.editor_save)) }
                },
                dismissButton = {
                    TextButton(onClick = { newListOpen = false }) {
                        Text(stringResource(R.string.close))
                    }
                },
                title = { Text(stringResource(R.string.tasks_new_list)) },
                text = {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.testTag("new-list-field"),
                        singleLine = true
                    )
                }
            )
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
        if (ordered.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Checklist,
                title = stringResource(R.string.tasks_empty),
                hint = stringResource(R.string.tasks_empty_hint),
                tag = "tasks-empty"
            )
            return@Column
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
                    val priorityLabel = when (task.priority) {
                        2 -> stringResource(R.string.task_priority_urgent)
                        1 -> stringResource(R.string.task_priority_important)
                        else -> stringResource(R.string.task_priority_ordinary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.done,
                            onCheckedChange = { onToggle(task.id, it) },
                            modifier = Modifier
                                .testTag("task-check-${task.title}")
                                // Ticking a task is a button, and a button has to say which task.
                                .semantics { contentDescription = task.title }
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
                                // A four-pixel bar means nothing to a reader; the level is said.
                                .semantics {
                                    contentDescription = priorityLabel + " " + task.title
                                }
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
