package com.shoughi.calendar.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * The channel is the sound. Two calendars must not share one, and a calendar given a new tone must
 * not keep the old one, because Android fixes a channel's sound when the channel is made.
 */
class ReminderChannelsTest {

    @Test
    fun eachCalendarHasItsOwnChannel() {
        assertNotEquals(
            ReminderChannels.idFor(1, null),
            ReminderChannels.idFor(2, null)
        )
    }

    @Test
    fun aDifferentToneIsADifferentChannel() {
        val work = ReminderChannels.idFor(1, "content://settings/system/notification_sound")
        val family = ReminderChannels.idFor(1, "content://media/internal/audio/media/27")
        assertNotEquals(work, family)
    }

    @Test
    fun silenceIsItsOwnChannel() {
        assertNotEquals(ReminderChannels.idFor(1, null), ReminderChannels.idFor(1, ReminderChannels.SILENT))
    }

    /**
     * The same calendar and tone must land on the same channel every time, or every reminder would
     * create a new one and the old one would keep ringing for nobody.
     */
    @Test
    fun theSameChoiceIsTheSameChannel() {
        assertEquals(
            ReminderChannels.idFor(7, "content://tone/one"),
            ReminderChannels.idFor(7, "content://tone/one")
        )
    }
}
