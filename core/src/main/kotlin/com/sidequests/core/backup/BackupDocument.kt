package com.sidequests.core.backup

import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.QuestType
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/**
 * The backup file format. Field names and defaults match what earlier releases
 * wrote, so their backups still load.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class BackupDocument(
    @EncodeDefault val version: Int = CURRENT_VERSION,
    val exportedAtMillis: Long = 0L,
    val quests: List<BackupQuest>,
    val logs: List<BackupLog>,
    val subTasks: List<BackupSubTask> = emptyList()
) {
    val summary: BackupSummary get() = BackupSummary(quests.size, logs.size, subTasks.size)

    companion object {
        const val CURRENT_VERSION = 2
    }
}

/** How much a restore will replace; shown before the user confirms. */
data class BackupSummary(val quests: Int, val sessions: Int, val subTasks: Int)

@Serializable
data class BackupQuest(
    val id: Long,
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
    val createdAtMillis: Long = 0L
)

@Serializable
data class BackupLog(
    val id: Long = 0,
    val questId: Long,
    val minutes: Int,
    val timestampMillis: Long,
    val note: String = "",
    val motivation: Int? = null
)

@Serializable
data class BackupSubTask(
    val id: Long = 0,
    val questId: Long,
    val title: String,
    val isDone: Boolean = false,
    val orderIndex: Int = 0
)
