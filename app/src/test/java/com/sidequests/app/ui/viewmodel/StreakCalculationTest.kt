package com.sidequests.app.ui.viewmodel

import com.sidequests.app.data.model.SessionLogEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StreakCalculationTest {

    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 3)

    private fun logOn(date: LocalDate): SessionLogEntity =
        SessionLogEntity(
            questId = 1L,
            minutes = 15,
            timestampMillis = date.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        )

    @Test
    fun `empty logs give zero streak`() {
        assertEquals(0, SideQuestsViewModel.computeStreakDays(emptyList(), today, zone))
    }

    @Test
    fun `consecutive days ending today count full streak`() {
        val logs = listOf(
            logOn(today),
            logOn(today.minusDays(1)),
            logOn(today.minusDays(2)),
            logOn(today.minusDays(4)) // gap on day -3
        )
        assertEquals(3, SideQuestsViewModel.computeStreakDays(logs, today, zone))
    }

    @Test
    fun `streak stays alive if logged yesterday but not yet today`() {
        val logs = listOf(
            logOn(today.minusDays(1)),
            logOn(today.minusDays(2))
        )
        assertEquals(2, SideQuestsViewModel.computeStreakDays(logs, today, zone))
    }

    @Test
    fun `streak resets if neither today nor yesterday has logs`() {
        val logs = listOf(
            logOn(today.minusDays(2)),
            logOn(today.minusDays(3))
        )
        assertEquals(0, SideQuestsViewModel.computeStreakDays(logs, today, zone))
    }
}
