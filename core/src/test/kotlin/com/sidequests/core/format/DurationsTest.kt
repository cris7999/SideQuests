package com.sidequests.core.format

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationsTest {

    @Test
    fun `minutes under an hour`() {
        assertEquals("0m", Durations.minutes(0))
        assertEquals("45m", Durations.minutes(45))
    }

    @Test
    fun `whole hours drop the minutes`() {
        assertEquals("1h", Durations.minutes(60))
        assertEquals("2h", Durations.minutes(120))
    }

    @Test
    fun `hours and minutes`() {
        assertEquals("1h 30m", Durations.minutes(90))
        assertEquals("2h 5m", Durations.minutes(125))
    }

    @Test
    fun `clock format pads minutes and seconds`() {
        assertEquals("00:00", Durations.clock(0))
        assertEquals("01:05", Durations.clock(65))
        assertEquals("75:00", Durations.clock(4500))
    }

    @Test
    fun `clock shows seconds within the minute`() {
        assertEquals("00:59", Durations.clock(59))
        assertEquals("02:00", Durations.clock(120))
    }
}
