package com.shoughi.calendar.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The search screen shows the last searches before anything is typed, so that list has to behave:
 * newest first, no duplicates, and short enough to read.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class SearchRecentsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun aFreshInstallHasSearchedNothing() {
        SearchRecents.clear(context)
        assertTrue(SearchRecents.get(context).isEmpty())
    }

    @Test
    fun theNewestSearchComesFirst() {
        SearchRecents.clear(context)
        SearchRecents.add(context, "team")
        SearchRecents.add(context, "dentist")
        assertEquals(listOf("dentist", "team"), SearchRecents.get(context))
    }

    @Test
    fun searchingTheSameThingAgainMovesItUpRatherThanRepeatingIt() {
        SearchRecents.clear(context)
        SearchRecents.add(context, "team")
        SearchRecents.add(context, "dentist")
        SearchRecents.add(context, "TEAM")
        assertEquals("a repeat should not appear twice", listOf("TEAM", "dentist"), SearchRecents.get(context))
    }

    @Test
    fun theListStopsAtFive() {
        SearchRecents.clear(context)
        (1..8).forEach { SearchRecents.add(context, "search $it") }
        val kept = SearchRecents.get(context)
        assertEquals(SearchRecents.LIMIT, kept.size)
        assertEquals("search 8", kept.first())
        assertEquals("search 4", kept.last())
    }

    @Test
    fun blankTextIsNotASearch() {
        SearchRecents.clear(context)
        SearchRecents.add(context, "   ")
        assertTrue(SearchRecents.get(context).isEmpty())
    }
}
