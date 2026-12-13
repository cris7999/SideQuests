package com.sidequests.core.quest

import kotlinx.serialization.Serializable

@Serializable
enum class QuestType(val label: String) {
    PROJECT("Proyecto"),
    CERTIFICATION("Certificación"),
    HABIT("Hábito")
}
