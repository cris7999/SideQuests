package com.sidequests.app.data.model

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
)
