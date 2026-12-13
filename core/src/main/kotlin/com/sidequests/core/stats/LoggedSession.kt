package com.sidequests.core.stats

import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** A logged session, as the statistics see it. */
data class LoggedSession(
    val questId: Long,
    val minutes: Int,
    val timestampMillis: Long,
    val motivation: Int?
)

/** Day boundaries for "today" and "this week" (weeks start on Monday) in the clock's zone. */
internal class Calendar(private val clock: Clock) {
    val today: LocalDate = LocalDate.now(clock)
    val todayStartMillis: Long = startOf(today)
    val weekStartMillis: Long = startOf(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))

    fun dateOf(session: LoggedSession): LocalDate =
        Instant.ofEpochMilli(session.timestampMillis).atZone(clock.zone).toLocalDate()

    fun isToday(session: LoggedSession) = session.timestampMillis >= todayStartMillis
    fun isThisWeek(session: LoggedSession) = session.timestampMillis >= weekStartMillis

    private fun startOf(date: LocalDate) = date.atStartOfDay(clock.zone).toInstant().toEpochMilli()
}

internal fun List<LoggedSession>.averageMotivation(): Float? =
    mapNotNull { it.motivation }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
