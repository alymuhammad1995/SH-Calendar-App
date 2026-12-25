package com.shoughi.calendar.domain

/**
 * What to do with the invitations he has said no to.
 *
 * A declined meeting is still a meeting he was asked to, and some people want to see it crossed out
 * rather than gone. It is a setting, not a decision the app makes for him, and the default is to
 * show them: an event that quietly disappears is one he cannot tell apart from one he never had.
 */
object DeclinedEvents {

    /** The events to draw, given whether declined ones should be shown. */
    fun visible(declined: List<Boolean>, shown: Boolean): List<Int> =
        declined.indices.filter { shown || !declined[it] }

    fun <T> visible(items: List<T>, declined: (T) -> Boolean, shown: Boolean): List<T> =
        if (shown) items else items.filterNot(declined)
}
