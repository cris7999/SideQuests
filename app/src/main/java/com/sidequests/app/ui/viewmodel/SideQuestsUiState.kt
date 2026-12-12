package com.sidequests.app.ui.viewmodel

import com.sidequests.app.data.model.QuestWithStats
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.data.model.toLoggedSession
import com.sidequests.app.timer.ActiveTimerState
import com.sidequests.core.quest.DailyGoal
import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.HomeFilter
import com.sidequests.core.stats.CategoryXp
import com.sidequests.core.stats.DailyBarPoint
import com.sidequests.core.stats.Dashboard
import com.sidequests.core.stats.Streak
import java.time.Clock

data class SideQuestsUiState(
    val activeQuests: List<QuestWithStats> = emptyList(),
    val filteredHomeQuests: List<QuestWithStats> = emptyList(),
    val archivedQuests: List<QuestWithStats> = emptyList(),
    val selectedGapMinutes: Int? = null,
    val selectedEnergy: EnergyLevel? = null,
    val pickedQuestId: Long? = null,
    val weeklyRescuedMinutes: Int = 0,
    val todayRescuedMinutes: Int = 0,
    val dailyGoalMinutes: Int = DailyGoal.DEFAULT_MINUTES,
    val currentStreakDays: Int = 0,
    val overallAverageMotivation: Float? = null,
    val recentMotivations: List<Int> = emptyList(),
    val last7DaysChart: List<DailyBarPoint> = emptyList(),
    val categoryXp: List<CategoryXp> = emptyList(),
    val activeTimer: ActiveTimerState? = null
)

/** What the user chose on the home screen. */
data class HomeSelection(val filter: HomeFilter, val pickedQuestId: Long?, val dailyGoalMinutes: Int)

/** Pure: everything on screen derives from stored data, the user's choices and the clock. */
fun buildUiState(
    quests: List<QuestWithStats>,
    logs: List<SessionLogEntity>,
    selection: HomeSelection,
    timer: ActiveTimerState?,
    clock: Clock
): SideQuestsUiState {
    val (archived, active) = quests.partition { it.quest.isArchived }
    val sessions = logs.map { it.toLoggedSession() }
    val categoryById = quests.associate { it.quest.id to it.quest.category }
    val rescued = Dashboard.rescuedMinutes(sessions, clock)
    return SideQuestsUiState(
        activeQuests = active,
        filteredHomeQuests = active.filter { selection.filter.matches(it.quest.estimatedMinutes, it.quest.energyLevel) },
        archivedQuests = archived,
        selectedGapMinutes = selection.filter.gapMinutes,
        selectedEnergy = selection.filter.energy,
        pickedQuestId = selection.pickedQuestId,
        weeklyRescuedMinutes = rescued.week,
        todayRescuedMinutes = rescued.today,
        dailyGoalMinutes = selection.dailyGoalMinutes,
        currentStreakDays = Streak.days(sessions, clock),
        overallAverageMotivation = Dashboard.averageMotivation(sessions),
        recentMotivations = Dashboard.recentMotivations(sessions),
        last7DaysChart = Dashboard.lastSevenDays(sessions, clock),
        categoryXp = Dashboard.categoryXp(sessions) { categoryById[it] },
        activeTimer = timer
    )
}
