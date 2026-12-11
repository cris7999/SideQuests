package com.sidequests.app.data.repository

import com.sidequests.app.data.backup.BackupPayload
import com.sidequests.app.data.local.QuestDao
import com.sidequests.app.data.model.EnergyLevel
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.QuestType
import com.sidequests.app.data.model.QuestWithStats
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.data.model.SubTaskEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

class QuestRepository(private val dao: QuestDao) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun observeQuestsWithStats(): Flow<List<QuestWithStats>> {
        return combine(
            dao.observeAllQuests(),
            dao.observeAllLogs(),
            dao.observeAllSubTasks()
        ) { quests, logs, subTasks ->
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekStartMillis = weekStart.atStartOfDay(zone).toInstant().toEpochMilli()
            val todayStartMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()

            val logsByQuest = logs.groupBy { it.questId }
            val subTasksByQuest = subTasks.groupBy { it.questId }

            quests.map { quest ->
                val qLogs = logsByQuest[quest.id].orEmpty()
                val totalMinutes = qLogs.sumOf { it.minutes }
                val weekLogs = qLogs.filter { it.timestampMillis >= weekStartMillis }
                val weekMinutes = weekLogs.sumOf { it.minutes }
                val weekDaysCount = weekLogs
                    .map { Instant.ofEpochMilli(it.timestampMillis).atZone(zone).toLocalDate() }
                    .distinct()
                    .size
                val todayMinutes = qLogs
                    .filter { it.timestampMillis >= todayStartMillis }
                    .sumOf { it.minutes }
                val ratedMotivations = qLogs.mapNotNull { it.motivation }
                val avgMotivation = if (ratedMotivations.isNotEmpty()) {
                    ratedMotivations.average().toFloat()
                } else {
                    null
                }

                QuestWithStats(
                    quest = quest,
                    totalMinutes = totalMinutes,
                    weekMinutes = weekMinutes,
                    weekDaysCount = weekDaysCount,
                    todayMinutes = todayMinutes,
                    isDoneToday = todayMinutes > 0,
                    averageMotivation = avgMotivation,
                    subTasks = subTasksByQuest[quest.id].orEmpty(),
                    recentLogs = qLogs.take(5)
                )
            }
        }
    }

    fun observeAllLogs(): Flow<List<SessionLogEntity>> = dao.observeAllLogs()

    suspend fun getActiveQuestsOnce(): List<QuestEntity> = dao.getActiveQuestsOnce()

    suspend fun getQuestById(id: Long): QuestEntity? = dao.getQuestById(id)

    suspend fun insertQuest(quest: QuestEntity): Long = dao.insertQuest(quest)

    suspend fun updateQuest(quest: QuestEntity) = dao.updateQuest(quest)

    suspend fun deleteQuest(quest: QuestEntity) = dao.deleteQuest(quest)

    suspend fun logSession(
        questId: Long,
        minutes: Int,
        note: String = "",
        motivation: Int? = null
    ): Long? {
        if (minutes <= 0) return null
        return dao.insertLog(
            SessionLogEntity(
                questId = questId,
                minutes = minutes,
                timestampMillis = System.currentTimeMillis(),
                note = note,
                motivation = motivation?.coerceIn(0, 10)
            )
        )
    }

    suspend fun updateLogMotivation(logId: Long, motivation: Int) {
        dao.updateLogMotivation(logId, motivation.coerceIn(0, 10))
    }

    suspend fun deleteLog(logId: Long) = dao.deleteLogById(logId)

    suspend fun addSubTask(questId: Long, title: String, orderIndex: Int = 0): Long {
        return dao.insertSubTask(
            SubTaskEntity(questId = questId, title = title.trim(), isDone = false, orderIndex = orderIndex)
        )
    }

    suspend fun toggleSubTask(subTask: SubTaskEntity) {
        dao.updateSubTask(subTask.copy(isDone = !subTask.isDone))
    }

    suspend fun deleteSubTask(subTask: SubTaskEntity) {
        dao.deleteSubTask(subTask)
    }

    suspend fun seedSampleQuests() {
        val samples = listOf(
            QuestEntity(
                title = "App SideQuests",
                type = QuestType.PROJECT,
                category = "Tech",
                nextStep = "Implementar pantalla de estadísticas",
                estimatedMinutes = 20,
                energyLevel = EnergyLevel.HIGH,
                weeklyGoalMinutes = 120,
                isPinned = true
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
                examDateEpochDay = LocalDate.now().plusDays(45).toEpochDay(),
                isPinned = true
            ),
            QuestEntity(
                title = "Leer 10 páginas técnicas",
                type = QuestType.HABIT,
                category = "Hábitos",
                estimatedMinutes = 10,
                energyLevel = EnergyLevel.LOW,
                weeklyGoalMinutes = 50,
                weeklyGoalDays = 4,
                isPinned = true
            )
        )
        samples.forEach { dao.insertQuest(it) }
    }

    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            quests = dao.getAllQuestsOnce(),
            logs = dao.getAllLogsOnce(),
            subTasks = dao.getAllSubTasksOnce()
        )
        return json.encodeToString(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> {
        return runCatching {
            val payload = json.decodeFromString<BackupPayload>(rawJson)
            dao.replaceAllData(payload.quests, payload.logs, payload.subTasks)
            payload.quests.size
        }
    }
}
