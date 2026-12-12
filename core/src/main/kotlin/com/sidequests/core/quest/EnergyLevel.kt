package com.sidequests.core.quest

import kotlinx.serialization.Serializable

@Serializable
enum class EnergyLevel(val label: String) {
    LOW("Ligero"),
    MEDIUM("Medio"),
    HIGH("Deep Work")
}
