package com.shoughi.calendar

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shoughi.calendar.alarm.ReminderReceiver
import com.shoughi.calendar.alarm.ReminderScheduler
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The reminder path, on a real device: an alarm is armed and the receiver posts a notification. */
@RunWith(AndroidJUnit4::class)
class ReminderNotificationTest {

    @Before
    fun grantNotifications() = NotificationGrant.ensure()

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun schedulerArmsAnAlarmForTheEvent() {
        val scheduler = ReminderScheduler(context)
        val now = System.currentTimeMillis()
        scheduler.schedule(777L, 0, "دكتور", now + 120_000, now + 60_000)
        assertTrue("no alarm armed for event 777", scheduler.isArmed(777L, 0))
        scheduler.cancelAll(777L)
    }

    /**
     * Two reminders on one event are two alarms, not one that replaces the other: the second must
     * not cancel the first, which is what a shared request code would do.
     */
    @Test
    fun twoRemindersOnOneEventArmTwoAlarms() {
        val scheduler = ReminderScheduler(context)
        val now = System.currentTimeMillis()
        scheduler.schedule(778L, 0, "دكتور", now + 3_600_000, now + 3_000_000)
        scheduler.schedule(778L, 1, "دكتور", now + 3_600_000, now + 3_300_000)
        assertTrue("the ten minute reminder is not armed", scheduler.isArmed(778L, 0))
        assertTrue("the hour reminder is not armed", scheduler.isArmed(778L, 1))
        scheduler.cancelAll(778L)
        assertFalse("the first reminder survived a cancel", scheduler.isArmed(778L, 0))
        assertFalse("the second reminder survived a cancel", scheduler.isArmed(778L, 1))
    }

    @Test
    fun theReminderChannelAlertsInsteadOfWhispering() {
        org.junit.Assume.assumeTrue(android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O)
        ReminderReceiver.ensureChannel(context)
        val channel = context.getSystemService(NotificationManager::class.java)
            .getNotificationChannel(ReminderReceiver.CHANNEL_ID)
        assertNotNull("the reminder channel was never created", channel)
        // IMPORTANCE_HIGH is what keeps a reminder out of the silent section of the shade.
        assertTrue(
            "channel importance is ${channel!!.importance}, expected ${NotificationManager.IMPORTANCE_HIGH}",
            channel.importance == NotificationManager.IMPORTANCE_HIGH
        )
        assertTrue("the channel has no sound", channel.sound != null)
        assertTrue("the channel does not vibrate", channel.shouldVibrate())
    }

    @Test
    fun receiverPostsTheNotification() {
        ReminderReceiver.ensureChannel(context)
        ReminderReceiver().onReceive(
            context,
            Intent(context, ReminderReceiver::class.java).apply {
                putExtra(ReminderReceiver.EXTRA_EVENT_ID, 4242L)
                putExtra(ReminderReceiver.EXTRA_TITLE, "دكتور")
            }
        )
        val manager = context.getSystemService(NotificationManager::class.java)
        // Posting is asynchronous, so wait for it instead of racing it.
        val deadline = System.currentTimeMillis() + 10_000
        var posted = false
        while (System.currentTimeMillis() < deadline) {
            if (manager.activeNotifications.any { it.id == 4242 }) { posted = true; break }
            Thread.sleep(250)
        }
        assertTrue("the reminder notification was not posted", posted)

        // An English device must still get an Arabic reminder: no Latin letters in what it shows.
        val extras = manager.activeNotifications.first { it.id == 4242 }.notification.extras
        val shown = listOf(android.app.Notification.EXTRA_TITLE, android.app.Notification.EXTRA_TEXT)
            .mapNotNull { extras.getCharSequence(it)?.toString() }
            .joinToString(" | ")
        assertFalse("the reminder is not in Arabic: $shown", shown.any { it in 'a'..'z' || it in 'A'..'Z' })
    }

    /** The posted notification for this id, or (when [expectGone]) null once it has left the shade. */
    private fun await(
        manager: NotificationManager,
        id: Int,
        expectGone: Boolean = false,
        timeoutMs: Long = 10_000
    ): android.service.notification.StatusBarNotification? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val match = manager.activeNotifications.firstOrNull { it.id == id }
            if (expectGone && match == null) return null
            if (!expectGone && match != null) return match
            Thread.sleep(200)
        }
        return if (expectGone) manager.activeNotifications.firstOrNull { it.id == id } else null
    }

    @Test
    fun snoozingAReminderTakesItAwayAndBringsItBack() {
        ReminderReceiver.ensureChannel(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        val eventId = 4343L
        val startAt = System.currentTimeMillis() + 3_600_000

        ReminderReceiver().onReceive(
            context,
            Intent(context, ReminderReceiver::class.java).apply {
                putExtra(ReminderReceiver.EXTRA_EVENT_ID, eventId)
                putExtra(ReminderReceiver.EXTRA_TITLE, "مراجعة")
                putExtra(ReminderReceiver.EXTRA_START_AT, startAt)
            }
        )
        val first = await(manager, eventId.toInt())
        assertNotNull("the reminder was never posted", first)

        // One button, and it says what it does in Arabic, the way the reminder itself does.
        val actions = first!!.notification.actions ?: emptyArray()
        assertEquals("a reminder should offer exactly one action", 1, actions.size)
        assertEquals("تأجيل ١٠ دقايق", actions[0].title.toString())

        // Tapping it is sending its action, which is what the shade does.
        actions[0].actionIntent.send()
        assertNull(
            "the reminder stayed in the shade after being snoozed",
            await(manager, eventId.toInt(), expectGone = true)
        )

        // Ten minutes out, and it belongs to the same event so it carries the same title and time.
        val scheduler = ReminderScheduler(context)
        val armed = scheduler.armedSnooze(eventId)
        assertNotNull("snoozing did not arm an alarm for the event", armed)

        // When that alarm fires, the same reminder comes back.
        armed!!.send()
        assertNotNull("the snoozed reminder did not come back", await(manager, eventId.toInt()))

        scheduler.cancelAll(eventId)
        manager.cancel(eventId.toInt())
    }
}
