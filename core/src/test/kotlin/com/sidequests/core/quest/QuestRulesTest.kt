package com.sidequests.core.quest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuestRulesTest {

    @Test
    fun `motivation keeps values inside 0 to 10`() {
        assertEquals(0, Motivation.clamped(0).value)
        assertEquals(7, Motivation.clamped(7).value)
        assertEquals(10, Motivation.clamped(10).value)
    }

    @Test
    fun `motivation clamps values outside the scale`() {
        assertEquals(0, Motivation.clamped(-3).value)
        assertEquals(10, Motivation.clamped(42).value)
    }

    @Test
    fun `motivation parse rejects values outside the scale`() {
        assertNull(Motivation.parse(-1))
        assertNull(Motivation.parse(11))
        assertEquals(10, Motivation.parse(10)?.value)
        assertEquals(0, Motivation.parse(0)?.value)
    }

    @Test
    fun `weekly goal minutes has a floor of 10`() {
        assertEquals(10, WeeklyGoalMinutes.of(0).value)
        assertEquals(10, WeeklyGoalMinutes.of(9).value)
        assertEquals(10, WeeklyGoalMinutes.of(10).value)
        assertEquals(240, WeeklyGoalMinutes.of(240).value)
    }

    @Test
    fun `weekly goal days stays within a week`() {
        assertEquals(1, WeeklyGoalDays.of(0).value)
        assertEquals(1, WeeklyGoalDays.of(1).value)
        assertEquals(4, WeeklyGoalDays.of(4).value)
        assertEquals(7, WeeklyGoalDays.of(7).value)
        assertEquals(7, WeeklyGoalDays.of(8).value)
    }

    @Test
    fun `daily goal stays between 10 minutes and 8 hours`() {
        assertEquals(10, DailyGoal.clamp(5))
        assertEquals(10, DailyGoal.clamp(10))
        assertEquals(45, DailyGoal.clamp(45))
        assertEquals(480, DailyGoal.clamp(480))
        assertEquals(480, DailyGoal.clamp(600))
        assertEquals(45, DailyGoal.DEFAULT_MINUTES)
    }

    @Test
    fun `habit quick log uses its estimate with a floor of 10 minutes`() {
        assertEquals(10, QuickLog.minutesFor(QuestType.HABIT, estimatedMinutes = 5))
        assertEquals(10, QuickLog.minutesFor(QuestType.HABIT, estimatedMinutes = 10))
        assertEquals(25, QuickLog.minutesFor(QuestType.HABIT, estimatedMinutes = 25))
    }

    @Test
    fun `project and certification quick log is always 15 minutes`() {
        assertEquals(15, QuickLog.minutesFor(QuestType.PROJECT, estimatedMinutes = 40))
        assertEquals(15, QuickLog.minutesFor(QuestType.CERTIFICATION, estimatedMinutes = 5))
    }

    @Test
    fun `labels shown to the user`() {
        assertEquals(listOf("Proyecto", "Certificación", "Hábito"), QuestType.entries.map { it.label })
        assertEquals(listOf("Ligero", "Medio", "Deep Work"), EnergyLevel.entries.map { it.label })
        assertEquals(listOf(15, 30, 45, 60, 90), DailyGoal.CHOICES)
    }

    @Test
    fun `only projects and certifications track a next step`() {
        assertEquals(true, QuestType.PROJECT.tracksNextStep)
        assertEquals(true, QuestType.CERTIFICATION.tracksNextStep)
        assertEquals(false, QuestType.HABIT.tracksNextStep)
    }
}
