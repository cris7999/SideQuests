package com.sidequests.core.quest

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** What a quest did this week, as the card needs it. */
data class WeekActivity(val weekMinutes: Int, val weekDaysCount: Int, val totalMinutes: Int)

/** Text and progress shown on a quest card. */
object QuestSummary {

    fun subtitle(plan: QuestPlan, nextStep: String, week: WeekActivity, today: LocalDate): String = when (plan) {
        is QuestPlan.Project -> {
            val step = if (nextStep.isNotBlank()) "Siguiente: $nextStep · " else ""
            step + weeklyMinutes(week, plan.weeklyGoalMinutes)
        }
        is QuestPlan.Certification -> listOfNotNull(
            plan.modules?.let { "${it.completed}/${it.total} módulos" },
            plan.examDate?.let { examIn(it, today) },
            weeklyMinutes(week, plan.weeklyGoalMinutes)
        ).joinToString(" · ")
        is QuestPlan.Habit ->
            "Esta semana: ${week.weekDaysCount}/${plan.weeklyGoalDays.value} días · ${week.totalMinutes}m total"
    }

    fun progress(plan: QuestPlan, week: WeekActivity): Float {
        val raw = when (plan) {
            is QuestPlan.Habit -> week.weekDaysCount.toFloat() / plan.weeklyGoalDays.value
            is QuestPlan.Certification -> plan.modules?.fraction ?: minutesFraction(week, plan.weeklyGoalMinutes)
            is QuestPlan.Project -> minutesFraction(week, plan.weeklyGoalMinutes)
        }
        return raw.coerceIn(0f, 1f)
    }

    private fun weeklyMinutes(week: WeekActivity, goal: WeeklyGoalMinutes) = "${week.weekMinutes}m/${goal.value}m sem"

    private fun minutesFraction(week: WeekActivity, goal: WeeklyGoalMinutes) = week.weekMinutes.toFloat() / goal.value

    private fun examIn(exam: LocalDate, today: LocalDate): String? {
        val daysLeft = ChronoUnit.DAYS.between(today, exam)
        return if (daysLeft >= 0) "Examen en ${daysLeft}d" else null
    }
}
