package com.shoughi.calendar.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Horizontal swipe between periods, mirroring Google and Apple Calendar.
 *
 * In an Arabic (RTL) layout the calendar runs right to left, so a finger moving right brings the
 * next period in and a finger moving left brings the previous one back. The arrows above stay as
 * the fallback for anyone who does not discover the gesture.
 */
@Composable
fun SwipeablePeriod(
    periodKey: Any,
    onForward: () -> Unit,
    onBackward: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    // One animatable for the life of the screen, not one per period: a new period would otherwise
    // arrive with a fresh one at rest, which is why the next month used to appear already in place
    // instead of sliding in behind the finger.
    val offset = remember { Animatable(0f) }
    val threshold = with(density) { 64.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { translationX = offset.value }
            .testTag("swipe-area")
            .pointerInput(periodKey, layoutDirection) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val travelled = offset.value
                        if (abs(travelled) > threshold) {
                            val toRight = travelled > 0f
                            val forward = if (layoutDirection == LayoutDirection.Rtl) toRight else !toRight
                            val exit = if (toRight) size.width.toFloat() else -size.width.toFloat()
                            scope.launch {
                                // Out the way the finger went, then the new period comes in from the
                                // other side and settles: the two halves are one movement rather
                                // than a card that vanishes and another that is simply there.
                                offset.animateTo(exit, tween(durationMillis = 130))
                                if (forward) onForward() else onBackward()
                                offset.snapTo(-exit)
                                offset.animateTo(0f, tween(durationMillis = 190))
                            }
                        } else {
                            scope.launch { offset.animateTo(0f, spring()) }
                        }
                    },
                    onDragCancel = { scope.launch { offset.animateTo(0f, spring()) } },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch { offset.snapTo(offset.value + dragAmount) }
                    }
                )
            }
    ) {
        content()
    }
}
