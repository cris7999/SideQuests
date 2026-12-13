package com.sidequests.core.quest

/** The "how much time / how much energy do I have" filter on the home screen. */
data class HomeFilter(val gapMinutes: Int? = null, val energy: EnergyLevel? = null) {

    fun matches(estimatedMinutes: Int, energy: EnergyLevel): Boolean =
        (gapMinutes == null || estimatedMinutes <= gapMinutes) &&
            (this.energy == null || this.energy == energy)

    /** Selecting the chip that is already selected clears it. */
    fun toggleGap(minutes: Int?): HomeFilter = copy(gapMinutes = if (gapMinutes == minutes) null else minutes)

    fun toggleEnergy(level: EnergyLevel?): HomeFilter = copy(energy = if (energy == level) null else level)
}
