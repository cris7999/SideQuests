package com.sidequests.app.data.model

import com.sidequests.core.quest.WeekActivity
import com.sidequests.core.stats.QuestStats

data class QuestWithStats(
    val quest: QuestEntity,
    val totalMinutes: Int,
    val weekMinutes: Int,
    val weekDaysCount: Int,
    val todayMinutes: Int,
    val isDoneToday: Boolean,
    val averageMotivation: Float? = null,
    val subTasks: List<SubTaskEntity> = emptyList(),
    val recentLogs: List<SessionLogEntity> = emptyList()
) {
    val week: WeekActivity get() = WeekActivity(weekMinutes, weekDaysCount, totalMinutes)

    companion object {
        fun of(
            quest: QuestEntity,
            stats: QuestStats,
            subTasks: List<SubTaskEntity>,
            recentLogs: List<SessionLogEntity>
        ) = QuestWithStats(
            quest = quest,
            totalMinutes = stats.totalMinutes,
            weekMinutes = stats.weekMinutes,
            weekDaysCount = stats.weekDaysCount,
            todayMinutes = stats.todayMinutes,
            isDoneToday = stats.isDoneToday,
            averageMotivation = stats.averageMotivation,
            subTasks = subTasks,
            recentLogs = recentLogs
        )
    }
}
