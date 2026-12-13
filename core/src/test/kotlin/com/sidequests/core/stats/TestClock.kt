package com.sidequests.core.stats

import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

val UTC: ZoneId = ZoneId.of("UTC")

/** Friday 2026-12-11 at 18:00 UTC. The week started on Monday 2026-12-07. */
val FRIDAY: LocalDate = LocalDate.of(2026, 12, 11)

fun clockAt(date: LocalDate, hour: Int = 18, zone: ZoneId = UTC): Clock =
    Clock.fixed(date.atTime(hour, 0).atZone(zone).toInstant(), zone)

fun millisAt(date: LocalDate, hour: Int = 10, zone: ZoneId = UTC): Long =
    LocalDateTime.of(date, java.time.LocalTime.of(hour, 0)).atZone(zone).toInstant().toEpochMilli()

fun session(
    date: LocalDate,
    minutes: Int = 15,
    questId: Long = 1L,
    motivation: Int? = null,
    hour: Int = 10
) = LoggedSession(questId = questId, minutes = minutes, timestampMillis = millisAt(date, hour), motivation = motivation)
