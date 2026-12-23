package com.shoughi.calendar.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics

/**
 * The date a view is anchored on, exposed to instrumentation only. It lets a test say "the swipe
 * went forward seven days" instead of "some text changed", and it has no effect on what is drawn.
 */
val PeriodAnchorKey = SemanticsPropertyKey<String>("PeriodAnchor")

private var SemanticsPropertyReceiver.periodAnchorValue by PeriodAnchorKey

fun Modifier.periodAnchor(isoDate: String): Modifier = semantics {
    periodAnchorValue = isoDate
}
