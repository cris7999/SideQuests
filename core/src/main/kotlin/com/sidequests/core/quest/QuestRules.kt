package com.sidequests.core.quest

/** Motivation rating of a session, on a 0..10 scale. */
@JvmInline
value class Motivation private constructor(val value: Int) {
    companion object {
        val RANGE = 0..10

        /** For values the user picks in the UI: out of range values are pulled back in. */
        fun clamped(raw: Int): Motivation = Motivation(raw.coerceIn(RANGE))

        /** For values read from outside (backups): out of range values are refused. */
        fun parse(raw: Int): Motivation? = if (raw in RANGE) Motivation(raw) else null
    }
}

/** Weekly minutes goal of a project or certification. Never below [MIN]. */
@JvmInline
value class WeeklyGoalMinutes private constructor(val value: Int) {
    companion object {
        const val MIN = 10
        fun of(raw: Int): WeeklyGoalMinutes = WeeklyGoalMinutes(raw.coerceAtLeast(MIN))
    }
}

/** Weekly days goal of a habit: 1..7. */
@JvmInline
value class WeeklyGoalDays private constructor(val value: Int) {
    companion object {
        val RANGE = 1..7
        fun of(raw: Int): WeeklyGoalDays = WeeklyGoalDays(raw.coerceIn(RANGE))
    }
}

/** Daily goal of rescued minutes, across all quests. */
object DailyGoal {
    const val DEFAULT_MINUTES = 45
    val RANGE = 10..480
    val CHOICES = listOf(15, 30, 45, 60, 90)
    fun clamp(minutes: Int): Int = minutes.coerceIn(RANGE)
}

/** How many minutes a one-tap log adds, from a card or from the widget. */
object QuickLog {
    const val DEFAULT_MINUTES = 15
    const val HABIT_MIN_MINUTES = 10

    fun minutesFor(type: QuestType, estimatedMinutes: Int): Int =
        if (type == QuestType.HABIT) estimatedMinutes.coerceAtLeast(HABIT_MIN_MINUTES) else DEFAULT_MINUTES
}

/** Habits repeat the same action, so only projects and certifications keep a "next step". */
val QuestType.tracksNextStep: Boolean get() = this != QuestType.HABIT
