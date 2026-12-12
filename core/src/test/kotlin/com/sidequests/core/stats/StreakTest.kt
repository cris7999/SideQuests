package com.sidequests.core.stats

import org.junit.Assert.assertEquals
import org.junit.Test

class StreakTest {

    private val today = FRIDAY
    private val clock = clockAt(today)

    @Test
    fun `no sessions means no streak`() {
        assertEquals(0, Streak.days(emptyList(), clock))
    }

    @Test
    fun `consecutive days ending today count`() {
        val sessions = listOf(session(today), session(today.minusDays(1)), session(today.minusDays(2)))
        assertEquals(3, Streak.days(sessions, clock))
    }

    @Test
    fun `a streak ending yesterday is still alive`() {
        val sessions = listOf(session(today.minusDays(1)), session(today.minusDays(2)))
        assertEquals(2, Streak.days(sessions, clock))
    }

    @Test
    fun `a gap of two days breaks the streak`() {
        val sessions = listOf(session(today.minusDays(2)), session(today.minusDays(3)))
        assertEquals(0, Streak.days(sessions, clock))
    }

    @Test
    fun `a gap stops counting`() {
        val sessions = listOf(session(today), session(today.minusDays(1)), session(today.minusDays(3)))
        assertEquals(2, Streak.days(sessions, clock))
    }

    @Test
    fun `several sessions on the same day count once`() {
        val sessions = listOf(session(today), session(today, hour = 20), session(today.minusDays(1)))
        assertEquals(2, Streak.days(sessions, clock))
    }
}
