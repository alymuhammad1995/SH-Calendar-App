package com.shoughi.calendar

import com.shoughi.calendar.domain.AttendeeStatus
import com.shoughi.calendar.domain.Attendees
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The guest list on an event: the names, the answers, and the trip through the database column.
 *
 * A name that does not survive the round trip is a guest who silently disappears from the event he
 * was invited to, which is worse than not having the list at all.
 */
class AttendeesTest {

    @Test
    fun anEmptyListIsAnEmptyColumn() {
        assertEquals("", Attendees.encode(emptyList()))
        assertTrue(Attendees.parse("").isEmpty())
    }

    @Test
    fun namesAndAnswersSurviveTheRoundTrip() {
        val people = listOf(
            Attendees.Person("سارة", AttendeeStatus.ACCEPTED),
            Attendees.Person("أحمد", AttendeeStatus.DECLINED),
            Attendees.Person("منى", AttendeeStatus.MAYBE),
            Attendees.Person("خالد", AttendeeStatus.INVITED)
        )
        val back = Attendees.parse(Attendees.encode(people))
        assertEquals(people, back)
    }

    @Test
    fun aNameWithACommaOrAQuoteIsStillOneName() {
        val people = listOf(Attendees.Person("سارة, أحمد \"أبو خالد\"", AttendeeStatus.INVITED))
        assertEquals(people, Attendees.parse(Attendees.encode(people)))
    }

    @Test
    fun aBrokenColumnGivesAnEmptyListRatherThanACrash() {
        assertTrue(Attendees.parse("not json at all").isEmpty())
        assertTrue(Attendees.parse("[{\"name\":\"\"}]").isEmpty())
    }

    @Test
    fun theAnswersWalkInARing() {
        assertEquals(AttendeeStatus.ACCEPTED, AttendeeStatus.INVITED.next())
        assertEquals(AttendeeStatus.MAYBE, AttendeeStatus.ACCEPTED.next())
        assertEquals(AttendeeStatus.DECLINED, AttendeeStatus.MAYBE.next())
        assertEquals("after not coming it goes back to invited", AttendeeStatus.INVITED, AttendeeStatus.DECLINED.next())
    }

    @Test
    fun anUnknownStatusIsTreatedAsInvited() {
        assertEquals(AttendeeStatus.INVITED, AttendeeStatus.from("something else"))
        assertEquals(AttendeeStatus.INVITED, AttendeeStatus.from(null))
    }
}
