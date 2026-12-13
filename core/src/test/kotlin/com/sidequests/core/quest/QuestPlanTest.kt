package com.sidequests.core.quest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class QuestPlanTest {

    private fun columns(
        type: QuestType,
        weeklyGoalMinutes: Int = 60,
        weeklyGoalDays: Int = 3,
        totalModules: Int = 0,
        completedModules: Int = 0,
        examDateEpochDay: Long? = null
    ) = PlanColumns(type, weeklyGoalMinutes, weeklyGoalDays, totalModules, completedModules, examDateEpochDay)

    @Test
    fun `project keeps only its weekly minutes goal`() {
        val plan = QuestPlan.from(columns(QuestType.PROJECT, weeklyGoalMinutes = 120))
        assertEquals(QuestPlan.Project(WeeklyGoalMinutes.of(120)), plan)
    }

    @Test
    fun `habit keeps only its weekly days goal`() {
        val plan = QuestPlan.from(columns(QuestType.HABIT, weeklyGoalDays = 4))
        assertEquals(QuestPlan.Habit(WeeklyGoalDays.of(4)), plan)
    }

    @Test
    fun `certification without modules has no module progress`() {
        val plan = QuestPlan.from(columns(QuestType.CERTIFICATION, totalModules = 0)) as QuestPlan.Certification
        assertNull(plan.modules)
        assertNull(plan.examDate)
    }

    @Test
    fun `certification keeps modules and exam date`() {
        val exam = LocalDate.of(2027, 1, 15)
        val plan = QuestPlan.from(
            columns(
                QuestType.CERTIFICATION,
                weeklyGoalMinutes = 180,
                totalModules = 12,
                completedModules = 4,
                examDateEpochDay = exam.toEpochDay()
            )
        )
        assertEquals(
            QuestPlan.Certification(WeeklyGoalMinutes.of(180), ModuleProgress.of(4, 12), exam),
            plan
        )
    }

    @Test
    fun `legacy rows with out of range values are normalized`() {
        val plan = QuestPlan.from(
            columns(QuestType.CERTIFICATION, weeklyGoalMinutes = 0, totalModules = 5, completedModules = 9)
        ) as QuestPlan.Certification
        assertEquals(10, plan.weeklyGoalMinutes.value)
        assertEquals(5, plan.modules!!.completed)
    }

    @Test
    fun `module progress cannot go below zero or above the total`() {
        assertEquals(0, ModuleProgress.of(-2, 5).completed)
        assertEquals(5, ModuleProgress.of(7, 5).completed)
        assertEquals(3, ModuleProgress.of(2, 5).step(1).completed)
        assertEquals(5, ModuleProgress.of(5, 5).step(1).completed)
        assertEquals(0, ModuleProgress.of(0, 5).step(-1).completed)
    }

    @Test
    fun `module progress fraction`() {
        assertEquals(0.4f, ModuleProgress.of(2, 5).fraction, 0.0001f)
    }

    @Test
    fun `columns round trip keeps defaults for fields that do not apply`() {
        val project = QuestPlan.Project(WeeklyGoalMinutes.of(90)).toColumns()
        assertEquals(columns(QuestType.PROJECT, weeklyGoalMinutes = 90), project)

        val habit = QuestPlan.Habit(WeeklyGoalDays.of(5)).toColumns()
        assertEquals(columns(QuestType.HABIT, weeklyGoalDays = 5), habit)

        val exam = LocalDate.of(2027, 3, 1)
        val cert = QuestPlan.Certification(WeeklyGoalMinutes.of(30), ModuleProgress.of(1, 3), exam).toColumns()
        assertEquals(
            columns(QuestType.CERTIFICATION, 30, 3, 3, 1, exam.toEpochDay()),
            cert
        )
    }

    @Test
    fun `plan type matches the quest type`() {
        assertEquals(QuestType.PROJECT, QuestPlan.Project(WeeklyGoalMinutes.of(60)).type)
        assertEquals(QuestType.CERTIFICATION, QuestPlan.Certification(WeeklyGoalMinutes.of(60), null, null).type)
        assertEquals(QuestType.HABIT, QuestPlan.Habit(WeeklyGoalDays.of(3)).type)
    }

    @Test
    fun `withGoal replaces the goal that applies to each type`() {
        assertEquals(120, (QuestPlan.Project(WeeklyGoalMinutes.of(60)).withGoal(120) as QuestPlan.Project).weeklyGoalMinutes.value)
        assertEquals(10, (QuestPlan.Project(WeeklyGoalMinutes.of(60)).withGoal(1) as QuestPlan.Project).weeklyGoalMinutes.value)
        assertEquals(6, (QuestPlan.Habit(WeeklyGoalDays.of(3)).withGoal(6) as QuestPlan.Habit).weeklyGoalDays.value)
        val cert = QuestPlan.Certification(WeeklyGoalMinutes.of(60), ModuleProgress.of(1, 3), null).withGoal(200)
        assertEquals(QuestPlan.Certification(WeeklyGoalMinutes.of(200), ModuleProgress.of(1, 3), null), cert)
    }

    @Test
    fun `goal value exposes the number the user edits`() {
        assertEquals(90, QuestPlan.Project(WeeklyGoalMinutes.of(90)).goalValue)
        assertEquals(4, QuestPlan.Habit(WeeklyGoalDays.of(4)).goalValue)
    }

    @Test
    fun `new plan from the creation form`() {
        val today = LocalDate.of(2026, 12, 12)
        assertEquals(
            QuestPlan.Habit(WeeklyGoalDays.of(7)),
            QuestPlan.create(QuestType.HABIT, weeklyGoalMinutes = 60, weeklyGoalDays = 9, totalModules = 4, examDaysFromNow = 3, today = today)
        )
        assertEquals(
            QuestPlan.Project(WeeklyGoalMinutes.of(10)),
            QuestPlan.create(QuestType.PROJECT, weeklyGoalMinutes = 0, weeklyGoalDays = 3, totalModules = 4, examDaysFromNow = 3, today = today)
        )
        assertEquals(
            QuestPlan.Certification(WeeklyGoalMinutes.of(90), ModuleProgress.of(0, 4), today.plusDays(30)),
            QuestPlan.create(QuestType.CERTIFICATION, weeklyGoalMinutes = 90, weeklyGoalDays = 3, totalModules = 4, examDaysFromNow = 30, today = today)
        )
        assertEquals(
            QuestPlan.Certification(WeeklyGoalMinutes.of(90), null, null),
            QuestPlan.create(QuestType.CERTIFICATION, weeklyGoalMinutes = 90, weeklyGoalDays = 3, totalModules = 0, examDaysFromNow = null, today = today)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `module progress needs at least one module`() {
        ModuleProgress.of(0, 0)
    }

    @Test
    fun `certification goal value is its weekly minutes`() {
        assertEquals(150, QuestPlan.Certification(WeeklyGoalMinutes.of(150), null, null).goalValue)
    }

    @Test
    fun `module progress exposes completed and total`() {
        val progress = ModuleProgress.of(2, 6)
        assertEquals(2, progress.completed)
        assertEquals(6, progress.total)
    }
}
