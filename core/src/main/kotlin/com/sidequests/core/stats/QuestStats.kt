package com.sidequests.core.stats

import java.time.Clock

/** Time a single quest got: in total, this week and today. */
data class QuestStats(
    val totalMinutes: Int,
    val weekMinutes: Int,
    val weekDaysCount: Int,
    val todayMinutes: Int,
    val averageMotivation: Float?
) {
    val isDoneToday: Boolean get() = todayMinutes > 0

    companion object {
        val EMPTY = QuestStats(0, 0, 0, 0, null)

        /** Stats of one quest from its own sessions. */
        fun of(sessions: List<LoggedSession>, clock: Clock): QuestStats = of(sessions, Calendar(clock))

        /** Stats of every quest that has sessions, keyed by quest id. */
        fun byQuest(sessions: List<LoggedSession>, clock: Clock): Map<Long, QuestStats> {
            val calendar = Calendar(clock)
            return sessions.groupBy { it.questId }.mapValues { (_, own) -> of(own, calendar) }
        }

        private fun of(sessions: List<LoggedSession>, calendar: Calendar): QuestStats {
            if (sessions.isEmpty()) return EMPTY
            val week = sessions.filter(calendar::isThisWeek)
            return QuestStats(
                totalMinutes = sessions.sumOf { it.minutes },
                weekMinutes = week.sumOf { it.minutes },
                weekDaysCount = week.map(calendar::dateOf).distinct().size,
                todayMinutes = sessions.filter(calendar::isToday).sumOf { it.minutes },
                averageMotivation = sessions.averageMotivation()
            )
        }
    }
}

fun Map<Long, QuestStats>.statsFor(questId: Long): QuestStats = this[questId] ?: QuestStats.EMPTY
