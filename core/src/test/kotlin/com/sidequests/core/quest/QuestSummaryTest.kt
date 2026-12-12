package com.sidequests.core.quest

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class QuestSummaryTest {

    private val today = LocalDate.of(2026, 12, 12)
    private val week = WeekActivity(weekMinutes = 30, weekDaysCount = 2, totalMinutes = 95)

    @Test
    fun `project subtitle shows next step and weekly minutes`() {
        val plan = QuestPlan.Project(WeeklyGoalMinutes.of(120))
        assertEquals(
            "Siguiente: Escribir tests · 30m/120m sem",
            QuestSummary.subtitle(plan, "Escribir tests", week, today)
        )
        assertEquals("30m/120m sem", QuestSummary.subtitle(plan, "  ", week, today))
    }

    @Test
    fun `certification subtitle shows modules exam and minutes`() {
        val plan = QuestPlan.Certification(WeeklyGoalMinutes.of(180), ModuleProgress.of(4, 12), today.plusDays(45))
        assertEquals(
            "4/12 módulos · Examen en 45d · 30m/180m sem",
            QuestSummary.subtitle(plan, "", week, today)
        )
    }

    @Test
    fun `certification subtitle hides a past exam and missing modules`() {
        val plan = QuestPlan.Certification(WeeklyGoalMinutes.of(60), null, today.minusDays(1))
        assertEquals("30m/60m sem", QuestSummary.subtitle(plan, "", week, today))
        val examToday = QuestPlan.Certification(WeeklyGoalMinutes.of(60), null, today)
        assertEquals("Examen en 0d · 30m/60m sem", QuestSummary.subtitle(examToday, "", week, today))
    }

    @Test
    fun `habit subtitle shows days this week and total minutes`() {
        val plan = QuestPlan.Habit(WeeklyGoalDays.of(4))
        assertEquals("Esta semana: 2/4 días · 95m total", QuestSummary.subtitle(plan, "x", week, today))
    }

    @Test
    fun `habit progress is days done over days goal`() {
        assertEquals(0.5f, QuestSummary.progress(QuestPlan.Habit(WeeklyGoalDays.of(4)), week), 0.0001f)
    }

    @Test
    fun `project progress is week minutes over goal and caps at 1`() {
        assertEquals(0.25f, QuestSummary.progress(QuestPlan.Project(WeeklyGoalMinutes.of(120)), week), 0.0001f)
        assertEquals(1f, QuestSummary.progress(QuestPlan.Project(WeeklyGoalMinutes.of(10)), week), 0.0001f)
    }

    @Test
    fun `certification progress uses modules when it has them`() {
        val withModules = QuestPlan.Certification(WeeklyGoalMinutes.of(60), ModuleProgress.of(3, 12), null)
        assertEquals(0.25f, QuestSummary.progress(withModules, week), 0.0001f)
        val withoutModules = QuestPlan.Certification(WeeklyGoalMinutes.of(60), null, null)
        assertEquals(0.5f, QuestSummary.progress(withoutModules, week), 0.0001f)
    }

    @Test
    fun `habit progress caps at 1`() {
        val busy = WeekActivity(weekMinutes = 0, weekDaysCount = 9, totalMinutes = 0)
        assertEquals(1f, QuestSummary.progress(QuestPlan.Habit(WeeklyGoalDays.of(3)), busy), 0.0001f)
    }
}
