package com.sidequests.app.data.model

import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.ModuleProgress
import com.sidequests.core.quest.QuestPlan
import com.sidequests.core.quest.QuestType
import com.sidequests.core.quest.WeeklyGoalDays
import com.sidequests.core.quest.WeeklyGoalMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class QuestEditsTest {

    private val project = QuestEntity(
        id = 1, title = "App", type = QuestType.PROJECT, nextStep = "Paso", estimatedMinutes = 20,
        weeklyGoalMinutes = 120
    )
    private val habit = QuestEntity(id = 2, title = "Leer", type = QuestType.HABIT, weeklyGoalDays = 4)

    private fun form(
        title: String = "App",
        nextStep: String = "Paso",
        goalText: String = "120",
        isPinned: Boolean = false
    ) = QuestEditForm(title, nextStep, estimatedMinutes = 30, energyLevel = EnergyLevel.HIGH, goalText = goalText, isPinned = isPinned)

    @Test
    fun `editing a project changes its weekly minutes`() {
        val edited = project.edited(form(title = " Nueva app ", nextStep = " Deploy ", goalText = "200", isPinned = true))
        assertEquals("Nueva app", edited.title)
        assertEquals("Deploy", edited.nextStep)
        assertEquals(200, edited.weeklyGoalMinutes)
        assertEquals(30, edited.estimatedMinutes)
        assertEquals(EnergyLevel.HIGH, edited.energyLevel)
        assertEquals(true, edited.isPinned)
        assertEquals(1L, edited.id)
    }

    @Test
    fun `editing a habit changes its weekly days, never above seven`() {
        assertEquals(5, habit.edited(form(title = "Leer", goalText = "5")).weeklyGoalDays)
        assertEquals(7, habit.edited(form(title = "Leer", goalText = "12")).weeklyGoalDays)
    }

    @Test
    fun `a blank title keeps the old one and an unreadable goal keeps the old goal`() {
        val edited = project.edited(form(title = "   ", goalText = "abc"))
        assertEquals("App", edited.title)
        assertEquals(120, edited.weeklyGoalMinutes)
    }

    @Test
    fun `a weekly minutes goal below the floor is raised`() {
        assertEquals(10, project.edited(form(goalText = "3")).weeklyGoalMinutes)
    }

    @Test
    fun `a new quest needs a title`() {
        assertNull(newForm(title = "  ").toQuest(TODAY, NOW))
    }

    @Test
    fun `a new certification gets its modules and exam date`() {
        val quest = newForm(type = QuestType.CERTIFICATION, totalModules = 8, examDaysFromNow = 30).toQuest(TODAY, NOW)!!
        assertEquals(
            QuestPlan.Certification(WeeklyGoalMinutes.of(90), ModuleProgress.of(0, 8), TODAY.plusDays(30)),
            quest.plan
        )
        assertEquals(NOW, quest.createdAtMillis)
    }

    @Test
    fun `a new habit keeps only its days goal and a blank category uses the type label`() {
        val quest = newForm(type = QuestType.HABIT, weeklyGoalDays = 9, totalModules = 3, category = " ").toQuest(TODAY, NOW)!!
        assertEquals(QuestPlan.Habit(WeeklyGoalDays.of(7)), quest.plan)
        assertEquals(0, quest.totalModules)
        assertEquals("Hábito", quest.category)
    }

    @Test
    fun `plan and columns map both ways`() {
        val cert = QuestEntity(
            title = "AWS", type = QuestType.CERTIFICATION, weeklyGoalMinutes = 180,
            totalModules = 12, completedModules = 4, examDateEpochDay = TODAY.toEpochDay()
        )
        assertEquals(cert, cert.withPlan(cert.plan))
    }

    @Test
    fun `backup mapping keeps every field`() {
        val quest = QuestEntity(
            id = 3, title = "AWS", type = QuestType.CERTIFICATION, category = "Cert", nextStep = "VPC",
            estimatedMinutes = 25, energyLevel = EnergyLevel.LOW, weeklyGoalMinutes = 90, weeklyGoalDays = 2,
            totalModules = 5, completedModules = 1, examDateEpochDay = 20_000, isPinned = true, isArchived = true,
            createdAtMillis = 77
        )
        val log = SessionLogEntity(id = 4, questId = 3, minutes = 10, timestampMillis = 99, note = "n", motivation = 6)
        val subTask = SubTaskEntity(id = 5, questId = 3, title = "s", isDone = true, orderIndex = 2)

        assertEquals(quest, quest.toBackup().toEntity())
        assertEquals(log, log.toBackup().toEntity())
        assertEquals(subTask, subTask.toBackup().toEntity())
    }

    private fun newForm(
        title: String = "Nueva",
        type: QuestType = QuestType.PROJECT,
        category: String = "Tech",
        weeklyGoalDays: Int = 3,
        totalModules: Int = 0,
        examDaysFromNow: Int? = null
    ) = NewQuestForm(
        title = title, type = type, category = category, nextStep = "", estimatedMinutes = 15,
        energyLevel = EnergyLevel.MEDIUM, weeklyGoalMinutes = 90, weeklyGoalDays = weeklyGoalDays,
        totalModules = totalModules, examDaysFromNow = examDaysFromNow
    )

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 12, 11)
        const val NOW = 1_765_000_000_000L
    }
}
