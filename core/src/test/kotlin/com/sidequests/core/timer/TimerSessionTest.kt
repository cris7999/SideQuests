package com.sidequests.core.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerSessionTest {

    private val t0 = 1_000_000L

    @Test
    fun `a started session runs from zero`() {
        val session = TimerSession.start(questId = 7, questTitle = "AWS", nowMillis = t0)
        assertTrue(session.isRunning)
        assertEquals(0L, session.elapsedSeconds(t0))
        assertEquals(42L, session.elapsedSeconds(t0 + 42_000))
    }

    @Test
    fun `elapsed time comes from the wall clock, so late ticks never drift`() {
        val session = TimerSession.start(7, "AWS", t0)
        assertEquals(3600L, session.elapsedSeconds(t0 + 3_600_999))
    }

    @Test
    fun `pausing freezes the elapsed time`() {
        val paused = TimerSession.start(7, "AWS", t0).pause(t0 + 30_000)
        assertFalse(paused.isRunning)
        assertEquals(30L, paused.elapsedSeconds(t0 + 90_000))
    }

    @Test
    fun `resuming continues from the frozen time`() {
        val resumed = TimerSession.start(7, "AWS", t0)
            .pause(t0 + 30_000)
            .resume(t0 + 90_000)
        assertTrue(resumed.isRunning)
        assertEquals(40L, resumed.elapsedSeconds(t0 + 100_000))
    }

    @Test
    fun `toggle switches between running and paused`() {
        val session = TimerSession.start(7, "AWS", t0)
        val paused = session.togglePause(t0 + 5_000)
        assertFalse(paused.isRunning)
        assertTrue(paused.togglePause(t0 + 6_000).isRunning)
    }

    @Test
    fun `pausing twice or resuming a running session changes nothing`() {
        val paused = TimerSession.start(7, "AWS", t0).pause(t0 + 10_000)
        assertEquals(paused, paused.pause(t0 + 50_000))
        val running = TimerSession.start(7, "AWS", t0)
        assertEquals(running, running.resume(t0 + 50_000))
    }

    @Test
    fun `a clock that goes backwards never gives negative time`() {
        val session = TimerSession.start(7, "AWS", t0)
        assertEquals(0L, session.elapsedSeconds(t0 - 10_000))
    }

    @Test
    fun `minutes to log round to the nearest minute with a minimum of one`() {
        assertEquals(1, TimerSession.minutesFor(0))
        assertEquals(1, TimerSession.minutesFor(29))
        assertEquals(1, TimerSession.minutesFor(89))
        assertEquals(2, TimerSession.minutesFor(90))
        assertEquals(2, TimerSession.minutesFor(125))
        val session = TimerSession.start(7, "AWS", t0)
        assertEquals(2, session.minutesToLog(t0 + 125_000))
    }

    @Test
    fun `a session remembers what it is timing`() {
        val session = TimerSession.start(7, "AWS", t0)
        assertEquals(7L, session.questId)
        assertEquals("AWS", session.questTitle)
        assertEquals(0L, session.accumulatedSeconds)
        assertEquals(t0, session.resumedAtMillis)
    }
}
