package com.sidequests.core.stats

import java.time.Clock

data class DailyBarPoint(val label: String, val minutes: Int)

data class CategoryXp(val category: String, val xp: Int, val level: Int, val progressToNext: Float)

data class RescuedMinutes(val today: Int, val week: Int)

/** Numbers for the progress screen, computed over every session of every quest. */
object Dashboard {
    const val DEFAULT_CATEGORY = "General"
    const val XP_BONUS_PER_SESSION = 10
    const val XP_PER_LEVEL = 120
    const val RECENT_MOTIVATIONS = 8

    private val DAY_INITIALS = listOf("L", "M", "X", "J", "V", "S", "D")
    private const val DAYS_SHOWN = 7L

    /** Minutes per day for the last seven days, oldest first, ending today. */
    fun lastSevenDays(sessions: List<LoggedSession>, clock: Clock): List<DailyBarPoint> {
        val calendar = Calendar(clock)
        val minutesByDate = sessions.groupBy(calendar::dateOf).mapValues { (_, day) -> day.sumOf { it.minutes } }
        return (DAYS_SHOWN - 1 downTo 0L).map { offset ->
            val date = calendar.today.minusDays(offset)
            DailyBarPoint(DAY_INITIALS[date.dayOfWeek.value - 1], minutesByDate[date] ?: 0)
        }
    }

    /** XP per category: minutes plus a bonus per session; a level every [XP_PER_LEVEL] XP. */
    fun categoryXp(sessions: List<LoggedSession>, categoryOf: (questId: Long) -> String?): List<CategoryXp> =
        sessions.groupBy { categoryOf(it.questId) ?: DEFAULT_CATEGORY }
            .map { (category, own) ->
                val xp = own.sumOf { it.minutes + XP_BONUS_PER_SESSION }
                CategoryXp(
                    category = category,
                    xp = xp,
                    level = xp / XP_PER_LEVEL + 1,
                    progressToNext = (xp % XP_PER_LEVEL) / XP_PER_LEVEL.toFloat()
                )
            }
            .sortedByDescending { it.xp }

    fun averageMotivation(sessions: List<LoggedSession>): Float? = sessions.averageMotivation()

    /** The latest ratings, newest first. */
    fun recentMotivations(sessions: List<LoggedSession>): List<Int> =
        sessions.sortedByDescending { it.timestampMillis }.mapNotNull { it.motivation }.take(RECENT_MOTIVATIONS)

    fun rescuedMinutes(sessions: List<LoggedSession>, clock: Clock): RescuedMinutes {
        val calendar = Calendar(clock)
        return RescuedMinutes(
            today = sessions.filter(calendar::isToday).sumOf { it.minutes },
            week = sessions.filter(calendar::isThisWeek).sumOf { it.minutes }
        )
    }
}
