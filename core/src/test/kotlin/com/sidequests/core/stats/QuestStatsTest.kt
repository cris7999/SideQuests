package com.sidequests.core.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestStatsTest {

    private val clock = clockAt(FRIDAY)

    @Test
    fun `a quest without sessions has empty stats`() {
        val stats = QuestStats.of(emptyList(), clock)
        assertEquals(QuestStats.EMPTY, stats)
        assertFalse(stats.isDoneToday)
        assertNull(stats.averageMotivation)
    }

    @Test
    fun `sessions today count for today week and total`() {
        val stats = QuestStats.of(listOf(session(FRIDAY, 15), session(FRIDAY, 30)), clock)
        assertEquals(45, stats.totalMinutes)
        assertEquals(45, stats.weekMinutes)
        assertEquals(45, stats.todayMinutes)
        assertEquals(1, stats.weekDaysCount)
        assertTrue(stats.isDoneToday)
    }

    @Test
    fun `the week starts on monday at midnight`() {
        val monday = FRIDAY.minusDays(4)
        val sunday = FRIDAY.minusDays(5)
        val stats = QuestStats.of(
            listOf(session(monday, 20, hour = 0), session(sunday, 50, hour = 23)),
            clock
        )
        assertEquals(70, stats.totalMinutes)
        assertEquals(20, stats.weekMinutes)
        assertEquals(0, stats.todayMinutes)
        assertEquals(1, stats.weekDaysCount)
    }

    @Test
    fun `week days count distinct days`() {
        val stats = QuestStats.of(
            listOf(session(FRIDAY), session(FRIDAY, hour = 8), session(FRIDAY.minusDays(1)), session(FRIDAY.minusDays(3))),
            clock
        )
        assertEquals(3, stats.weekDaysCount)
    }

    @Test
    fun `average motivation ignores unrated sessions`() {
        val stats = QuestStats.of(
            listOf(session(FRIDAY, motivation = 6), session(FRIDAY, motivation = null), session(FRIDAY, motivation = 9)),
            clock
        )
        assertEquals(7.5f, stats.averageMotivation!!, 0.001f)
    }

    @Test
    fun `stats are grouped per quest`() {
        val byQuest = QuestStats.byQuest(
            listOf(session(FRIDAY, 10, questId = 1), session(FRIDAY, 20, questId = 2), session(FRIDAY, 5, questId = 1)),
            clock
        )
        assertEquals(15, byQuest.getValue(1).totalMinutes)
        assertEquals(20, byQuest.getValue(2).totalMinutes)
        assertEquals(QuestStats.EMPTY, byQuest.statsFor(3))
    }

    @Test
    fun `day boundaries follow the clock zone`() {
        val madrid = java.time.ZoneId.of("Europe/Madrid")
        // 23:30 UTC on Thursday is already Friday 00:30 in Madrid.
        val lateThursdayUtc = FRIDAY.minusDays(1).atTime(23, 30).atZone(UTC).toInstant().toEpochMilli()
        val stats = QuestStats.of(
            listOf(LoggedSession(1, 10, lateThursdayUtc, null)),
            clockAt(FRIDAY, hour = 12, zone = madrid)
        )
        assertEquals(10, stats.todayMinutes)
    }

    @Test
    fun `a session exactly at midnight belongs to the new day and week`() {
        val monday = FRIDAY.minusDays(4)
        val stats = QuestStats.of(listOf(session(FRIDAY, 5, hour = 0), session(monday, 7, hour = 0)), clock)
        assertEquals(5, stats.todayMinutes)
        assertEquals(12, stats.weekMinutes)
        val justBefore = millisAt(FRIDAY, hour = 0) - 1
        val late = QuestStats.of(listOf(LoggedSession(1, 3, justBefore, null)), clock)
        assertEquals(0, late.todayMinutes)
        assertEquals(3, late.weekMinutes)
    }
}
