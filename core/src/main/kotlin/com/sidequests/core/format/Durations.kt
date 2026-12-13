package com.sidequests.core.format

object Durations {
    private const val MINUTES_PER_HOUR = 60
    private const val SECONDS_PER_MINUTE = 60

    /** 45 -> "45m", 60 -> "1h", 90 -> "1h 30m". */
    fun minutes(total: Int): String {
        val hours = total / MINUTES_PER_HOUR
        val minutes = total % MINUTES_PER_HOUR
        return when {
            hours == 0 -> "${minutes}m"
            minutes == 0 -> "${hours}h"
            else -> "${hours}h ${minutes}m"
        }
    }

    /** 65 -> "01:05". Minutes are not wrapped into hours. */
    fun clock(totalSeconds: Long): String =
        "%02d:%02d".format(totalSeconds / SECONDS_PER_MINUTE, totalSeconds % SECONDS_PER_MINUTE)
}
