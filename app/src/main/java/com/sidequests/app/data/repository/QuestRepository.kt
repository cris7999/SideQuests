package com.sidequests.app.data.repository

import com.sidequests.app.data.local.QuestDao
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.QuestWithStats
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.data.model.SubTaskEntity
import com.sidequests.app.data.model.backupOf
import com.sidequests.app.data.model.toEntity
import com.sidequests.app.data.model.toLoggedSession
import com.sidequests.core.backup.BackupCodec
import com.sidequests.core.backup.BackupDocument
import com.sidequests.core.quest.Motivation
import com.sidequests.core.stats.QuestStats
import com.sidequests.core.stats.statsFor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Clock

class QuestRepository(
    private val dao: QuestDao,
    private val clock: Clock = Clock.systemDefaultZone()
) {

    fun observeQuestsWithStats(): Flow<List<QuestWithStats>> {
        return combine(
            dao.observeAllQuests(),
            dao.observeAllLogs(),
            dao.observeAllSubTasks()
        ) { quests, logs, subTasks ->
            val statsByQuest = QuestStats.byQuest(logs.map { it.toLoggedSession() }, clock)
            val logsByQuest = logs.groupBy { it.questId }
            val subTasksByQuest = subTasks.groupBy { it.questId }
            quests.map { quest ->
                QuestWithStats.of(
                    quest = quest,
                    stats = statsByQuest.statsFor(quest.id),
                    subTasks = subTasksByQuest[quest.id].orEmpty(),
                    recentLogs = logsByQuest[quest.id].orEmpty().take(RECENT_LOGS)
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
                timestampMillis = clock.millis(),
                note = note,
                motivation = motivation?.let { Motivation.clamped(it).value }
            )
        )
    }

    /**
     * Logs a session that ended at [timestampMillis], unless that exact session is already
     * stored. Running it twice, or again after a crash, leaves a single row.
     */
    suspend fun logSessionOnce(questId: Long, minutes: Int, timestampMillis: Long, note: String): Long {
        dao.findLogId(questId, timestampMillis, note)?.let { return it }
        return dao.insertLog(
            SessionLogEntity(questId = questId, minutes = minutes, timestampMillis = timestampMillis, note = note)
        )
    }

    suspend fun updateLogMotivation(logId: Long, motivation: Int) {
        dao.updateLogMotivation(logId, Motivation.clamped(motivation).value)
    }

    suspend fun deleteLog(logId: Long) = dao.deleteLogById(logId)

    suspend fun addSubTask(questId: Long, title: String, orderIndex: Int = 0): Long {
        return dao.insertSubTask(
            SubTaskEntity(questId = questId, title = title.trim(), isDone = false, orderIndex = orderIndex)
        )
    }

    /** Flips the sub task and advances the quest's next step, in one transaction. */
    suspend fun toggleSubTask(subTaskId: Long) = dao.toggleSubTask(subTaskId)

    suspend fun deleteSubTask(subTask: SubTaskEntity) {
        dao.deleteSubTask(subTask)
    }

    /** Adds the sample quests that are not there yet; pressing it twice adds nothing new. */
    suspend fun seedSampleQuests(): Int {
        val existingTitles = dao.getAllQuestsOnce().map { it.title }.toSet()
        val missing = SampleQuests.all(clock).filter { it.title !in existingTitles }
        missing.forEach { dao.insertQuest(it) }
        return missing.size
    }

    suspend fun exportBackupJson(): String = BackupCodec.encode(
        backupOf(
            quests = dao.getAllQuestsOnce(),
            logs = dao.getAllLogsOnce(),
            subTasks = dao.getAllSubTasksOnce(),
            exportedAtMillis = clock.millis()
        )
    )

    /** Replaces everything with a backup that [BackupCodec] already checked. */
    suspend fun restoreBackup(document: BackupDocument) {
        dao.replaceAllData(
            quests = document.quests.map { it.toEntity() },
            logs = document.logs.map { it.toEntity() },
            subTasks = document.subTasks.map { it.toEntity() }
        )
    }

    private companion object {
        const val RECENT_LOGS = 5
    }
}
