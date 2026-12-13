package com.sidequests.core.stats

import java.time.Clock

object Streak {
    /**
     * Consecutive days with at least one session, ending today, or yesterday
     * when nothing was logged yet today.
     */
    fun days(sessions: List<LoggedSession>, clock: Clock): Int {
        val calendar = Calendar(clock)
        val activeDates = sessions.map(calendar::dateOf).toSet()
        var cursor = calendar.today
        if (cursor !in activeDates) cursor = cursor.minusDays(1)
        var streak = 0
        while (cursor in activeDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }
}
