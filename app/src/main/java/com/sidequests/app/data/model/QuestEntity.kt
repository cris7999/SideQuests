package com.sidequests.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.QuestType
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "quests")
data class QuestEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val type: QuestType,
    val category: String = "General",
    val nextStep: String = "",
    val estimatedMinutes: Int = 15,
    val energyLevel: EnergyLevel = EnergyLevel.MEDIUM,
    val weeklyGoalMinutes: Int = 60,
    val weeklyGoalDays: Int = 3,
    val totalModules: Int = 0,
    val completedModules: Int = 0,
    val examDateEpochDay: Long? = null,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
