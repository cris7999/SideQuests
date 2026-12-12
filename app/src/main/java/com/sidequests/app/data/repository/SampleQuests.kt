package com.sidequests.app.data.repository

import com.sidequests.app.data.model.QuestEntity
import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.QuestType
import java.time.Clock
import java.time.LocalDate

/** Example quests offered on an empty home screen. */
object SampleQuests {
    private const val EXAM_IN_DAYS = 45L

    fun all(clock: Clock): List<QuestEntity> = listOf(
        QuestEntity(
            title = "App SideQuests",
            type = QuestType.PROJECT,
            category = "Tech",
            nextStep = "Implementar pantalla de estadísticas",
            estimatedMinutes = 20,
            energyLevel = EnergyLevel.HIGH,
            weeklyGoalMinutes = 120,
            isPinned = true,
            createdAtMillis = clock.millis()
        ),
        QuestEntity(
            title = "AWS Solutions Architect",
            type = QuestType.CERTIFICATION,
            category = "Certificaciones",
            nextStep = "Repasar VPC y Subnets",
            estimatedMinutes = 15,
            energyLevel = EnergyLevel.MEDIUM,
            weeklyGoalMinutes = 180,
            totalModules = 12,
            completedModules = 4,
            examDateEpochDay = LocalDate.now(clock).plusDays(EXAM_IN_DAYS).toEpochDay(),
            isPinned = true,
            createdAtMillis = clock.millis()
        ),
        QuestEntity(
            title = "Leer 10 páginas técnicas",
            type = QuestType.HABIT,
            category = "Hábitos",
            estimatedMinutes = 10,
            energyLevel = EnergyLevel.LOW,
            weeklyGoalMinutes = 50,
            weeklyGoalDays = 4,
            isPinned = true,
            createdAtMillis = clock.millis()
        )
    )
}
