package com.sidequests.core.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DashboardTest {

    private val clock = clockAt(FRIDAY)

    @Test
    fun `last seven days end today with weekday initials`() {
        val days = Dashboard.lastSevenDays(
            listOf(session(FRIDAY, 20), session(FRIDAY, 5), session(FRIDAY.minusDays(6), 30), session(FRIDAY.minusDays(7), 99)),
            clock
        )
        assertEquals(listOf("S", "D", "L", "M", "X", "J", "V"), days.map { it.label })
        assertEquals(listOf(30, 0, 0, 0, 0, 0, 25), days.map { it.minutes })
    }

    @Test
    fun `category xp adds ten bonus per session and levels every 120`() {
        val sessions = listOf(
            session(FRIDAY, 50, questId = 1),
            session(FRIDAY, 50, questId = 1),
            session(FRIDAY, 20, questId = 2)
        )
        val xp = Dashboard.categoryXp(sessions) { id -> if (id == 1L) "Tech" else "Hábitos" }
        assertEquals(listOf("Tech", "Hábitos"), xp.map { it.category })
        val tech = xp.first()
        assertEquals(120, tech.xp)
        assertEquals(2, tech.level)
        assertEquals(0f, tech.progressToNext, 0.0001f)
        val habits = xp.last()
        assertEquals(30, habits.xp)
        assertEquals(1, habits.level)
        assertEquals(0.25f, habits.progressToNext, 0.0001f)
    }

    @Test
    fun `sessions of unknown quests go to General`() {
        val xp = Dashboard.categoryXp(listOf(session(FRIDAY, 10, questId = 9))) { null }
        assertEquals("General", xp.single().category)
    }

    @Test
    fun `overall motivation average and the latest eight ratings`() {
        val sessions = (1..10).map { day -> session(FRIDAY.minusDays(day.toLong()), motivation = day) } +
            session(FRIDAY, motivation = null)
        assertEquals(5.5f, Dashboard.averageMotivation(sessions)!!, 0.001f)
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7, 8), Dashboard.recentMotivations(sessions))
        assertNull(Dashboard.averageMotivation(listOf(session(FRIDAY))))
    }

    @Test
    fun `rescued minutes sum today and this week across all quests`() {
        val sessions = listOf(session(FRIDAY, 10, questId = 1), session(FRIDAY.minusDays(2), 20, questId = 2), session(FRIDAY.minusDays(9), 40))
        val rescued = Dashboard.rescuedMinutes(sessions, clock)
        assertEquals(10, rescued.today)
        assertEquals(30, rescued.week)
    }

    @Test
    fun `categories are sorted by xp whatever the input order`() {
        val sessions = listOf(session(FRIDAY, 5, questId = 2), session(FRIDAY, 50, questId = 1))
        val xp = Dashboard.categoryXp(sessions) { id -> "C$id" }
        assertEquals(listOf("C1", "C2"), xp.map { it.category })
    }

    @Test
    fun `recent motivations are newest first whatever the input order`() {
        val sessions = listOf(
            session(FRIDAY.minusDays(3), motivation = 3),
            session(FRIDAY, motivation = 9),
            session(FRIDAY.minusDays(1), motivation = 5)
        )
        assertEquals(listOf(9, 5, 3), Dashboard.recentMotivations(sessions))
    }

    @Test
    fun `sessions late at night count for that day in the clock zone`() {
        val days = Dashboard.lastSevenDays(listOf(session(FRIDAY.minusDays(1), 12, hour = 23)), clock)
        assertEquals(12, days[5].minutes)
    }
}
