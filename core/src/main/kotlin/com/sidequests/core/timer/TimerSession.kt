package com.sidequests.core.timer

import kotlin.math.roundToInt

/**
 * A timer running for one quest. Elapsed time is always derived from the wall clock,
 * so it survives process death and never drifts. A paused session has no [resumedAtMillis].
 */
data class TimerSession(
    val questId: Long,
    val questTitle: String,
    val accumulatedSeconds: Long,
    val resumedAtMillis: Long?
) {
    val isRunning: Boolean get() = resumedAtMillis != null

    fun elapsedSeconds(nowMillis: Long): Long {
        val running = resumedAtMillis?.let { ((nowMillis - it) / MILLIS_PER_SECOND).coerceAtLeast(0L) } ?: 0L
        return accumulatedSeconds + running
    }

    fun pause(nowMillis: Long): TimerSession =
        if (isRunning) copy(accumulatedSeconds = elapsedSeconds(nowMillis), resumedAtMillis = null) else this

    fun resume(nowMillis: Long): TimerSession = if (isRunning) this else copy(resumedAtMillis = nowMillis)

    fun togglePause(nowMillis: Long): TimerSession = if (isRunning) pause(nowMillis) else resume(nowMillis)

    fun minutesToLog(nowMillis: Long): Int = minutesFor(elapsedSeconds(nowMillis))

    companion object {
        private const val MILLIS_PER_SECOND = 1000L
        private const val SECONDS_PER_MINUTE = 60.0

        fun start(questId: Long, questTitle: String, nowMillis: Long) =
            TimerSession(questId, questTitle, accumulatedSeconds = 0L, resumedAtMillis = nowMillis)

        /** Rounded to the nearest minute; a stopped timer always logs at least one minute. */
        fun minutesFor(elapsedSeconds: Long): Int = (elapsedSeconds / SECONDS_PER_MINUTE).roundToInt().coerceAtLeast(1)
    }
}
