package com.sidequests.core.quest

import java.time.LocalDate

/** Completed modules of a certification; always within 0..total. */
data class ModuleProgress private constructor(val completed: Int, val total: Int) {
    val fraction: Float get() = completed.toFloat() / total.toFloat()

    fun step(delta: Int): ModuleProgress = of(completed + delta, total)

    companion object {
        /** [total] must be positive: a certification without modules has no ModuleProgress. */
        fun of(completed: Int, total: Int): ModuleProgress {
            require(total > 0) { "total must be positive, was $total" }
            return ModuleProgress(completed.coerceIn(0, total), total)
        }
    }
}

/** The flat columns a quest is stored in. Only some of them matter for each type. */
data class PlanColumns(
    val type: QuestType,
    val weeklyGoalMinutes: Int,
    val weeklyGoalDays: Int,
    val totalModules: Int,
    val completedModules: Int,
    val examDateEpochDay: Long?
)

/**
 * What a quest is aiming at. Each type carries only the fields that make sense for it,
 * so a habit cannot have modules and a project cannot have an exam date.
 */
sealed interface QuestPlan {
    val type: QuestType

    /** The goal number the user edits: minutes per week, or days per week for habits. */
    val goalValue: Int

    fun withGoal(raw: Int): QuestPlan

    data class Project(val weeklyGoalMinutes: WeeklyGoalMinutes) : QuestPlan {
        override val type get() = QuestType.PROJECT
        override val goalValue get() = weeklyGoalMinutes.value
        override fun withGoal(raw: Int) = copy(weeklyGoalMinutes = WeeklyGoalMinutes.of(raw))
    }

    data class Certification(
        val weeklyGoalMinutes: WeeklyGoalMinutes,
        val modules: ModuleProgress?,
        val examDate: LocalDate?
    ) : QuestPlan {
        override val type get() = QuestType.CERTIFICATION
        override val goalValue get() = weeklyGoalMinutes.value
        override fun withGoal(raw: Int) = copy(weeklyGoalMinutes = WeeklyGoalMinutes.of(raw))
    }

    data class Habit(val weeklyGoalDays: WeeklyGoalDays) : QuestPlan {
        override val type get() = QuestType.HABIT
        override val goalValue get() = weeklyGoalDays.value
        override fun withGoal(raw: Int) = copy(weeklyGoalDays = WeeklyGoalDays.of(raw))
    }

    fun toColumns(): PlanColumns = when (this) {
        is Project -> DEFAULT_COLUMNS.copy(type = type, weeklyGoalMinutes = weeklyGoalMinutes.value)
        is Habit -> DEFAULT_COLUMNS.copy(type = type, weeklyGoalDays = weeklyGoalDays.value)
        is Certification -> DEFAULT_COLUMNS.copy(
            type = type,
            weeklyGoalMinutes = weeklyGoalMinutes.value,
            totalModules = modules?.total ?: 0,
            completedModules = modules?.completed ?: 0,
            examDateEpochDay = examDate?.toEpochDay()
        )
    }

    companion object {
        const val DEFAULT_WEEKLY_GOAL_MINUTES = 60
        const val DEFAULT_WEEKLY_GOAL_DAYS = 3

        private val DEFAULT_COLUMNS = PlanColumns(
            type = QuestType.PROJECT,
            weeklyGoalMinutes = DEFAULT_WEEKLY_GOAL_MINUTES,
            weeklyGoalDays = DEFAULT_WEEKLY_GOAL_DAYS,
            totalModules = 0,
            completedModules = 0,
            examDateEpochDay = null
        )

        /** Reads stored columns; values out of range (old rows, backups) are normalized. */
        fun from(columns: PlanColumns): QuestPlan = when (columns.type) {
            QuestType.PROJECT -> Project(WeeklyGoalMinutes.of(columns.weeklyGoalMinutes))
            QuestType.HABIT -> Habit(WeeklyGoalDays.of(columns.weeklyGoalDays))
            QuestType.CERTIFICATION -> Certification(
                weeklyGoalMinutes = WeeklyGoalMinutes.of(columns.weeklyGoalMinutes),
                modules = columns.totalModules.takeIf { it > 0 }
                    ?.let { ModuleProgress.of(columns.completedModules, it) },
                examDate = columns.examDateEpochDay?.let(LocalDate::ofEpochDay)
            )
        }

        /** Builds the plan of a quest from the creation form. */
        @Suppress("LongParameterList")
        fun create(
            type: QuestType,
            weeklyGoalMinutes: Int,
            weeklyGoalDays: Int,
            totalModules: Int,
            examDaysFromNow: Int?,
            today: LocalDate
        ): QuestPlan = when (type) {
            QuestType.PROJECT -> Project(WeeklyGoalMinutes.of(weeklyGoalMinutes))
            QuestType.HABIT -> Habit(WeeklyGoalDays.of(weeklyGoalDays))
            QuestType.CERTIFICATION -> Certification(
                weeklyGoalMinutes = WeeklyGoalMinutes.of(weeklyGoalMinutes),
                modules = totalModules.takeIf { it > 0 }?.let { ModuleProgress.of(0, it) },
                examDate = examDaysFromNow?.let { today.plusDays(it.toLong()) }
            )
        }
    }
}
