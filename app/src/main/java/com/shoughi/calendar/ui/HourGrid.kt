package com.shoughi.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shoughi.calendar.domain.DateNames
import com.shoughi.calendar.domain.EventDrag
import com.shoughi.calendar.domain.LaidOutEvent
import java.time.Duration

val HourRowHeight: Dp = 52.dp



/** The width the hour labels take. The week header and the week grid both use it, so one number
 *  decides where the seven day columns start and end in both rows. */
val HourGutterWidth: Dp = 44.dp

/** How much room the add button needs at the bottom of a scrolling grid or list. */
val FabClearance: Dp = 88.dp

/** The hour labels on their own, outside the day columns, so they never eat a day's width. */
@Composable
fun HourGutter(arabic: Boolean, modifier: Modifier = Modifier) {
    val scroll = rememberScrollState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    LaunchedEffect(Unit) {
        scroll.scrollTo(with(density) { (HourRowHeight * 8).roundToPx() })
    }
    Column(
        modifier = modifier
            .width(HourGutterWidth)
            .fillMaxHeight()
            .verticalScroll(scroll)
    ) {
        repeat(24) { hour ->
            Box(modifier = Modifier.height(HourRowHeight), contentAlignment = Alignment.TopEnd) {
                Text(
                    text = DateNames.hourLabel(hour, arabic),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
        }
        // Room at the end of the day, so the last hours can be scrolled clear of the add button
        // instead of living under it. The grid below carries the same room, so the labels stay
        // beside their own hours when both are scrolled to the bottom.
        Spacer(Modifier.height(FabClearance))
    }
}

/** Which half of a drag an event is in: moving the whole block, or pulling its bottom edge. */
private enum class DragMode { MOVE, RESIZE }

private data class EventDragState(val id: Long, val mode: DragMode, val dragPx: Float)


/**
 * Hold, then drag. The hold is measured from the pointer events' own timestamps rather than a
 * coroutine timeout, so the gesture behaves the same for a finger and for a synthetic touch in a
 * test, and a finger that moves before the hold completes is handed to the scroll instead.
 */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectHoldThenDrag(
    onStart: (androidx.compose.ui.geometry.Offset) -> Unit,
    onDrag: (Float) -> Unit,
    onEnd: () -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val holdMillis = viewConfiguration.longPressTimeoutMillis
        var dragging = false
        var accumulated = 0f
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            if (!dragging) {
                val heldFor = change.uptimeMillis - down.uptimeMillis
                if (heldFor >= holdMillis) {
                    dragging = true
                    onStart(down.position)
                } else if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    return@awaitEachGesture
                }
            }
            if (dragging) {
                accumulated += change.position.y - change.previousPosition.y
                change.consume()
                onDrag(accumulated)
            }
        }
        if (dragging) onEnd()
    }
}

/**
 * Hold, then drag from one point to another. The same hold as [detectHoldThenDrag], but the two ends
 * of the gesture are reported rather than the distance moved, because an empty-space drag is a
 * range: where it began is the start of the event and where it ended is the end of it.
 */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectHoldThenSpan(
    onSpan: (fromY: Float, toY: Float) -> Unit,
    onEnd: () -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val holdMillis = viewConfiguration.longPressTimeoutMillis
        var dragging = false
        var toY = down.position.y
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            if (!dragging) {
                val heldFor = change.uptimeMillis - down.uptimeMillis
                if (heldFor >= holdMillis) {
                    dragging = true
                    onSpan(down.position.y, down.position.y)
                } else if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    return@awaitEachGesture
                }
            }
            if (dragging) {
                toY = change.position.y
                change.consume()
                onSpan(down.position.y, toY)
            }
        }
        if (dragging) onEnd()
    }
}

/**
 * A day column with an hour grid and its events placed by time, side by side when they overlap.
 *
 * An event can be dragged to a new time and pulled longer from its bottom edge. Both gestures wait
 * for a long press first, because the column scrolls and a plain drag belongs to the scroll.
 */
@Composable
fun DayColumn(
    events: List<LaidOutEvent>,
    arabic: Boolean,
    modifier: Modifier = Modifier,
    showHourLabels: Boolean = false,
    /** The day this column stands for, so the current time can be drawn only on today. */
    date: java.time.LocalDate? = null,
    /** The current time, or null in a preview where the clock must not move. */
    clock: (() -> java.time.LocalTime)? = { java.time.LocalTime.now() },
    onEventClick: (Long) -> Unit = {},
    onEventTimeChanged: (id: Long, start: java.time.LocalDateTime, durationMinutes: Int) -> Unit = { _, _, _ -> },
    /**
     * A hold and drag on empty space: where it started and how long it ran. Null in a preview, where
     * there is nothing to create an event in.
     */
    onCreateRange: ((start: java.time.LocalDateTime, durationMinutes: Int) -> Unit)? = null
) {
    val scroll = rememberScrollState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    LaunchedEffect(Unit) {
        // Start the grid at 08:00, converted from dp to pixels so it lands on the right hour.
        scroll.scrollTo(with(density) { (HourRowHeight * 8).roundToPx() })
    }
    val hourRowPx = with(density) { HourRowHeight.toPx() }
    var drag by remember { mutableStateOf<EventDragState?>(null) }
    // The empty-space drag in flight, in minutes from midnight: from where it began to where the
    // finger is now. Nothing is written until the finger lifts.
    var createFrom by remember { mutableStateOf<Float?>(null) }
    var createTo by remember { mutableStateOf<Float?>(null) }
    // Where the current time sits on today's column, refreshed every half minute. Both Google and
    // Apple draw this line, and it is the first thing a person looks for when they open today.
    val isToday = date != null && clock != null && date == java.time.LocalDate.now()
    var nowMinutes by remember { mutableStateOf(clock?.invoke()?.let { it.hour * 60f + it.minute } ?: 0f) }
    LaunchedEffect(isToday) {
        while (isToday) {
            val now = clock?.invoke() ?: break
            nowMinutes = now.hour * 60f + now.minute + now.second / 60f
            kotlinx.coroutines.delay(30_000)
        }
    }

    Row(modifier = modifier.fillMaxHeight()) {
        if (showHourLabels) {
            Column(modifier = Modifier.width(54.dp).verticalScroll(scroll)) {
                repeat(24) { hour ->
                    Box(modifier = Modifier.height(HourRowHeight), contentAlignment = Alignment.TopEnd) {
                        Text(
                            text = DateNames.hourLabel(hour, arabic),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(scroll)
        ) {
            val gridWidth = maxWidth
            // A week column is about fifty dp on a phone. Splitting that into lanes gives a sliver
            // with room for "..", which is worse than showing one event wide and saying how many
            // share the hour, so below a usable lane width the blocks take the whole column and step
            // back a few dp each.
            val stacked = events.any { gridWidth / it.columnCount.coerceAtLeast(1) < 44.dp }
            // Stacked blocks have collapsed the lanes onto each other, so two events that share an
            // hour print their titles in the same place and the two read as one garbled word. Only
            // the first of a group keeps its title, and it is drawn last so the blocks behind it
            // cannot dim it. The blocks behind are still drawn: their step back is what says there
            // is more than one thing in that hour.
            val covered = if (stacked) {
                events.filterIndexed { index, event ->
                    events.take(index).any { earlier ->
                        earlier.start < event.end && event.start < earlier.end
                    }
                }.map { it.id }.toSet()
            } else emptySet()
            // Behind first, so the one carrying the title is painted on top of them.
            val drawing = if (covered.isEmpty()) events else events.filter { it.id in covered } + events.filter { it.id !in covered }
            Column(
                modifier = Modifier.pointerInput(date, onCreateRange) {
                    if (date == null || onCreateRange == null) return@pointerInput
                    detectHoldThenSpan(
                        onSpan = { fromY, toY ->
                            createFrom = fromY / hourRowPx * 60f
                            createTo = toY / hourRowPx * 60f
                        },
                        onEnd = {
                            val from = createFrom
                            val to = createTo
                            createFrom = null
                            createTo = null
                            if (from != null && to != null) {
                                val (start, length) = EventDrag.createdRange(from, to)
                                onCreateRange(
                                    java.time.LocalDateTime.of(date, java.time.LocalTime.MIDNIGHT)
                                        .plusMinutes(start.toLong()),
                                    length
                                )
                            }
                        }
                    )
                }
            ) {
                repeat(24) { hour ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(HourRowHeight)
                            .testTag("hour-row-$hour")
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        )
                    }
                }
                // The same room as the gutter, so a block late in the day clears the add button.
                Spacer(Modifier.height(FabClearance))
            }
            // The stretch he is drawing on empty space, before it becomes anything.
            val from = createFrom
            val to = createTo
            if (from != null && to != null) {
                val (top, length) = EventDrag.createdRange(from, to)
                Box(
                    modifier = Modifier
                        .offset(y = HourRowHeight * (top / 60f))
                        .fillMaxWidth()
                        .height((HourRowHeight * (length / 60f)).coerceAtLeast(20.dp))
                        .padding(end = 1.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
                        .testTag("create-preview")
                )
            }
            if (isToday) {
                Box(
                    modifier = Modifier
                        .offset(y = HourRowHeight * (nowMinutes / 60f))
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(MaterialTheme.colorScheme.error)
                        .testTag("now-line")
                )
            }
            drawing.forEach { event ->
                val startMinutes = event.start.hour * 60 + event.start.minute
                val minutes = Duration.between(event.start, event.end).toMinutes().coerceAtLeast(15)
                val lanes = event.columnCount.coerceAtLeast(1)
                val byLane = gridWidth / lanes
                // Stepping back 4dp each still has to leave every block inside its own column: a
                // block that runs past the edge paints over the day beside it and the grid stops
                // reading as a grid.
                val stackStep = 4.dp
                val slot = if (stacked) (gridWidth - stackStep * (lanes - 1)).coerceAtLeast(8.dp) else byLane
                val shiftX = if (stacked) stackStep * event.column else byLane * event.column
                // A week column on a small phone is about forty dp wide: there is room for a couple of
                // words, and printing a time under them only pushes the words out of the block.
                val narrow = slot < 64.dp
                val dragging = drag?.takeIf { it.id == event.id }
                // While a drag is in flight the block follows the finger; the event itself is only
                // written when the finger lifts.
                val shift = if (dragging?.mode == DragMode.MOVE) with(density) { dragging.dragPx.toDp() } else 0.dp
                val taller = if (dragging?.mode == DragMode.RESIZE) with(density) { dragging.dragPx.toDp() } else 0.dp
                Box(
                    modifier = Modifier
                        .offset(x = shiftX, y = HourRowHeight * (startMinutes / 60f) + shift)
                        .width(slot)
                        .height((HourRowHeight * (minutes / 60f)).coerceAtLeast(28.dp) + taller)
                        .padding(end = 1.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                        .testTag("event-block")
                        .pointerInput(event.id, event.start, event.end) {
                            // One gesture, and the press decides what it is: a hold in the bottom
                            // band pulls the event's end, a hold anywhere else moves the event. Two
                            // separate detectors both claimed the same touch and the resize won.
                            val handleBand = with(density) { 18.dp.toPx() }
                            detectHoldThenDrag(
                                onStart = { down ->
                                    val mode = if (down.y >= size.height - handleBand) DragMode.RESIZE else DragMode.MOVE
                                    drag = EventDragState(event.id, mode, 0f)
                                },
                                onDrag = { moved ->
                                    val state = drag ?: return@detectHoldThenDrag
                                    drag = state.copy(dragPx = moved)
                                },
                                onEnd = {
                                    val state = drag
                                    drag = null
                                    if (state != null && state.id == event.id) {
                                        val delta = EventDrag.minutesFor(state.dragPx, hourRowPx)
                                        if (delta != 0) {
                                            when (state.mode) {
                                                DragMode.MOVE -> onEventTimeChanged(
                                                    event.id,
                                                    EventDrag.movedStart(event.start, delta),
                                                    minutes.toInt()
                                                )
                                                DragMode.RESIZE -> onEventTimeChanged(
                                                    event.id,
                                                    event.start,
                                                    EventDrag.resizedDuration(event.start, minutes.toInt(), delta)
                                                )
                                            }
                                        }
                                    }
                                }
                            )
                        }
                        .clickable { onEventClick(event.id) }
                        .padding(horizontal = 3.dp, vertical = 2.dp)
                ) {
                    if (event.id !in covered) {
                    Column {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            // A narrow column is a third of a phone wide: two lines there broke the
                            // title inside the word ("Tea" then "m …"). One line, cut at the end.
                            maxLines = if (!narrow && minutes >= 45) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!narrow && minutes >= 45) {
                            Text(
                                text = DateNames.clockCompact(event.start.hour, event.start.minute, arabic),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    // The bottom edge is the resize grip: a short bar to aim at, drawn where the
                    // gesture above reads a press as a resize.
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .width(22.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                            .testTag("resize-grip")
                    )
                    }
                }
            }
        }
    }
}
