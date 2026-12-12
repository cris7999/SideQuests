package com.sidequests.core.quest

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFilterTest {

    @Test
    fun `empty filter matches everything`() {
        assertTrue(HomeFilter().matches(estimatedMinutes = 90, energy = EnergyLevel.HIGH))
    }

    @Test
    fun `gap filter keeps quests that fit in the gap`() {
        val filter = HomeFilter(gapMinutes = 15)
        assertTrue(filter.matches(15, EnergyLevel.LOW))
        assertTrue(filter.matches(10, EnergyLevel.LOW))
        assertFalse(filter.matches(16, EnergyLevel.LOW))
    }

    @Test
    fun `energy filter keeps only that energy`() {
        val filter = HomeFilter(energy = EnergyLevel.LOW)
        assertTrue(filter.matches(60, EnergyLevel.LOW))
        assertFalse(filter.matches(60, EnergyLevel.HIGH))
    }

    @Test
    fun `both filters must match`() {
        val filter = HomeFilter(gapMinutes = 15, energy = EnergyLevel.MEDIUM)
        assertTrue(filter.matches(10, EnergyLevel.MEDIUM))
        assertFalse(filter.matches(10, EnergyLevel.HIGH))
        assertFalse(filter.matches(20, EnergyLevel.MEDIUM))
    }

    @Test
    fun `selecting the same chip again clears it`() {
        val filter = HomeFilter().toggleGap(15)
        assertTrue(filter.gapMinutes == 15)
        assertTrue(filter.toggleGap(15).gapMinutes == null)
        assertTrue(filter.toggleGap(30).gapMinutes == 30)
        val energy = HomeFilter().toggleEnergy(EnergyLevel.LOW)
        assertTrue(energy.energy == EnergyLevel.LOW)
        assertTrue(energy.toggleEnergy(EnergyLevel.LOW).energy == null)
        assertTrue(energy.toggleEnergy(EnergyLevel.HIGH).energy == EnergyLevel.HIGH)
    }
}
