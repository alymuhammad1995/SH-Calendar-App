package com.shoughi.calendar.domain

import android.content.Context

/**
 * The last few things searched for, kept so the search screen has something to show before anything
 * is typed. The iPhone's Calendar does this, and an empty screen with a cursor in it is the one state
 * that gives a reader nothing to act on.
 *
 * Newest first, no duplicates (a repeat moves the old one to the top), and five at most: a list
 * longer than the screen is a list nobody reads.
 */
object SearchRecents {

    private const val PREFS = "sh-calendar-settings"
    private const val KEY = "search-recents"
    const val LIMIT = 5

    fun get(context: Context): List<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null)
            .orEmpty()
            .split("\n")
            .filter { it.isNotBlank() }

    fun add(context: Context, query: String): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return get(context)
        val next = (listOf(trimmed) + get(context).filterNot { it.equals(trimmed, ignoreCase = true) })
            .take(LIMIT)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, next.joinToString("\n"))
            .apply()
        return next
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
