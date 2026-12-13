package com.sidequests.app.data.model

import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.QuestPlan
import com.sidequests.core.quest.QuestType
import java.time.LocalDate

/** What the edit sheet lets the user change. [goalText] is the raw text of the goal field. */
data class QuestEditForm(
    val title: String,
    val nextStep: String,
    val estimatedMinutes: Int,
    val energyLevel: EnergyLevel,
    val goalText: String,
    val isPinned: Boolean
)

/** What the creation sheet collects. */
data class NewQuestForm(
    val title: String,
    val type: QuestType,
    val category: String,
    val nextStep: String,
    val estimatedMinutes: Int,
    val energyLevel: EnergyLevel,
    val weeklyGoalMinutes: Int,
    val weeklyGoalDays: Int,
    val totalModules: Int,
    val examDaysFromNow: Int?
)

/** A blank title keeps the old one; an unreadable goal keeps the old goal. */
fun QuestEntity.edited(form: QuestEditForm): QuestEntity {
    val currentPlan = plan
    val newGoal = form.goalText.trim().toIntOrNull() ?: currentPlan.goalValue
    return withPlan(currentPlan.withGoal(newGoal)).copy(
        title = form.title.trim().ifBlank { title },
        nextStep = form.nextStep.trim(),
        estimatedMinutes = form.estimatedMinutes,
        energyLevel = form.energyLevel,
        isPinned = form.isPinned
    )
}

/** Null when the title is blank: a quest needs a name. */
fun NewQuestForm.toQuest(today: LocalDate, nowMillis: Long): QuestEntity? {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) return null
    val plan = QuestPlan.create(type, weeklyGoalMinutes, weeklyGoalDays, totalModules, examDaysFromNow, today)
    return QuestEntity(
        title = cleanTitle,
        type = type,
        category = category.trim().ifBlank { type.label },
        nextStep = nextStep.trim(),
        estimatedMinutes = estimatedMinutes,
        energyLevel = energyLevel,
        createdAtMillis = nowMillis
    ).withPlan(plan)
}
