package com.sidequests.app.ui.viewmodel

import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.QuestWithStats
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.timer.ActiveTimerState
import com.sidequests.app.testing.MutableClock
import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.HomeFilter
import com.sidequests.core.quest.QuestType
import org.junit.Assert.assertEquals
import org.junit.Test

class BuildUiStateTest {

    private val clock = MutableClock()
    private val now = clock.millis()

    private fun item(id: Long, minutes: Int = 15, energy: EnergyLevel = EnergyLevel.MEDIUM, archived: Boolean = false, category: String = "Tech") =
        QuestWithStats(
            quest = QuestEntity(
                id = id, title = "Q$id", type = QuestType.PROJECT, estimatedMinutes = minutes,
                energyLevel = energy, isArchived = archived, category = category
            ),
            totalMinutes = 0, weekMinutes = 0, weekDaysCount = 0, todayMinutes = 0, isDoneToday = false
        )

    private fun log(questId: Long, minutes: Int, daysAgo: Long = 0, motivation: Int? = null) =
        SessionLogEntity(questId = questId, minutes = minutes, timestampMillis = now - daysAgo * 86_400_000, motivation = motivation)

    private val noSelection = HomeSelection(HomeFilter(), pickedQuestId = null, dailyGoalMinutes = 45)

    @Test
    fun `archived quests are kept apart`() {
        val state = buildUiState(listOf(item(1), item(2, archived = true)), emptyList(), noSelection, null, clock)
        assertEquals(listOf(1L), state.activeQuests.map { it.quest.id })
        assertEquals(listOf(2L), state.archivedQuests.map { it.quest.id })
    }

    @Test
    fun `home list applies the gap and energy filter to active quests only`() {
        val quests = listOf(item(1, 10, EnergyLevel.LOW), item(2, 30, EnergyLevel.LOW), item(3, 10, EnergyLevel.HIGH), item(4, 5, archived = true))
        val selection = noSelection.copy(filter = HomeFilter(gapMinutes = 15, energy = EnergyLevel.LOW))
        val state = buildUiState(quests, emptyList(), selection, null, clock)
        assertEquals(listOf(1L), state.filteredHomeQuests.map { it.quest.id })
        assertEquals(15, state.selectedGapMinutes)
        assertEquals(EnergyLevel.LOW, state.selectedEnergy)
    }

    @Test
    fun `rescued minutes include archived quests`() {
        val quests = listOf(item(1), item(2, archived = true))
        val logs = listOf(log(1, 10), log(2, 20), log(1, 5, daysAgo = 2))
        val state = buildUiState(quests, logs, noSelection, null, clock)
        assertEquals(30, state.todayRescuedMinutes)
        assertEquals(35, state.weeklyRescuedMinutes)
    }

    @Test
    fun `progress numbers come from all sessions`() {
        val quests = listOf(item(1, category = "Tech"), item(2, category = "Salud"))
        val logs = listOf(log(1, 50, motivation = 8), log(2, 10, daysAgo = 1, motivation = 6))
        val state = buildUiState(quests, logs, noSelection, null, clock)
        assertEquals(2, state.currentStreakDays)
        assertEquals(7f, state.overallAverageMotivation!!, 0.001f)
        assertEquals(listOf(8, 6), state.recentMotivations)
        assertEquals(listOf("Tech", "Salud"), state.categoryXp.map { it.category })
        assertEquals(7, state.last7DaysChart.size)
        assertEquals(50, state.last7DaysChart.last().minutes)
    }

    @Test
    fun `user choices and the timer pass through`() {
        val timer = ActiveTimerState(1, "Q1", 5, true)
        val state = buildUiState(emptyList(), emptyList(), noSelection.copy(pickedQuestId = 9, dailyGoalMinutes = 90), timer, clock)
        assertEquals(9L, state.pickedQuestId)
        assertEquals(90, state.dailyGoalMinutes)
        assertEquals(timer, state.activeTimer)
    }
}
