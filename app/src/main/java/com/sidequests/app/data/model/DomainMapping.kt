package com.sidequests.app.data.model

import com.sidequests.core.backup.BackupDocument
import com.sidequests.core.backup.BackupLog
import com.sidequests.core.backup.BackupQuest
import com.sidequests.core.backup.BackupSubTask
import com.sidequests.core.quest.PlanColumns
import com.sidequests.core.quest.QuestPlan
import com.sidequests.core.quest.Step
import com.sidequests.core.stats.LoggedSession

/** The quest's goals as the domain sees them. Legacy values out of range are normalized. */
val QuestEntity.plan: QuestPlan
    get() = QuestPlan.from(
        PlanColumns(type, weeklyGoalMinutes, weeklyGoalDays, totalModules, completedModules, examDateEpochDay)
    )

/** Stores [plan]; the columns that do not apply to its type go back to their defaults. */
fun QuestEntity.withPlan(plan: QuestPlan): QuestEntity {
    val columns = plan.toColumns()
    return copy(
        type = columns.type,
        weeklyGoalMinutes = columns.weeklyGoalMinutes,
        weeklyGoalDays = columns.weeklyGoalDays,
        totalModules = columns.totalModules,
        completedModules = columns.completedModules,
        examDateEpochDay = columns.examDateEpochDay
    )
}

fun SessionLogEntity.toLoggedSession() = LoggedSession(questId, minutes, timestampMillis, motivation)

fun SubTaskEntity.toStep() = Step(id, title, isDone)

fun QuestEntity.toBackup() = BackupQuest(
    id = id, title = title, type = type, category = category, nextStep = nextStep,
    estimatedMinutes = estimatedMinutes, energyLevel = energyLevel,
    weeklyGoalMinutes = weeklyGoalMinutes, weeklyGoalDays = weeklyGoalDays,
    totalModules = totalModules, completedModules = completedModules,
    examDateEpochDay = examDateEpochDay, isPinned = isPinned, isArchived = isArchived,
    createdAtMillis = createdAtMillis
)

fun BackupQuest.toEntity() = QuestEntity(
    id = id, title = title, type = type, category = category, nextStep = nextStep,
    estimatedMinutes = estimatedMinutes, energyLevel = energyLevel,
    weeklyGoalMinutes = weeklyGoalMinutes, weeklyGoalDays = weeklyGoalDays,
    totalModules = totalModules, completedModules = completedModules,
    examDateEpochDay = examDateEpochDay, isPinned = isPinned, isArchived = isArchived,
    createdAtMillis = createdAtMillis
)

fun SessionLogEntity.toBackup() = BackupLog(id, questId, minutes, timestampMillis, note, motivation)

fun BackupLog.toEntity() = SessionLogEntity(id, questId, minutes, timestampMillis, note, motivation)

fun SubTaskEntity.toBackup() = BackupSubTask(id, questId, title, isDone, orderIndex)

fun BackupSubTask.toEntity() = SubTaskEntity(id, questId, title, isDone, orderIndex)

fun backupOf(
    quests: List<QuestEntity>,
    logs: List<SessionLogEntity>,
    subTasks: List<SubTaskEntity>,
    exportedAtMillis: Long
) = BackupDocument(
    exportedAtMillis = exportedAtMillis,
    quests = quests.map { it.toBackup() },
    logs = logs.map { it.toBackup() },
    subTasks = subTasks.map { it.toBackup() }
)
