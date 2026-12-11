package com.sidequests.app.fakes

import com.sidequests.app.data.local.QuestDao
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.data.model.SubTaskEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeQuestDao : QuestDao {
    private var nextQuestId = 1L
    private var nextLogId = 1L
    private var nextSubTaskId = 1L

    private val questsFlow = MutableStateFlow<List<QuestEntity>>(emptyList())
    private val logsFlow = MutableStateFlow<List<SessionLogEntity>>(emptyList())
    private val subTasksFlow = MutableStateFlow<List<SubTaskEntity>>(emptyList())

    override fun observeAllQuests(): Flow<List<QuestEntity>> =
        questsFlow.map { list ->
            list.sortedWith(
                compareByDescending<QuestEntity> { it.isPinned }
                    .thenByDescending { it.createdAtMillis }
            )
        }

    override suspend fun getActiveQuestsOnce(): List<QuestEntity> =
        questsFlow.value
            .filter { !it.isArchived }
            .sortedWith(
                compareByDescending<QuestEntity> { it.isPinned }
                    .thenByDescending { it.createdAtMillis }
            )

    override suspend fun getQuestById(id: Long): QuestEntity? =
        questsFlow.value.find { it.id == id }

    override fun observeAllLogs(): Flow<List<SessionLogEntity>> =
        logsFlow.map { list -> list.sortedByDescending { it.timestampMillis } }

    override fun observeAllSubTasks(): Flow<List<SubTaskEntity>> =
        subTasksFlow.map { list ->
            list.sortedWith(compareBy<SubTaskEntity> { it.orderIndex }.thenBy { it.id })
        }

    override suspend fun getAllQuestsOnce(): List<QuestEntity> = questsFlow.value

    override suspend fun getAllLogsOnce(): List<SessionLogEntity> = logsFlow.value

    override suspend fun getAllSubTasksOnce(): List<SubTaskEntity> = subTasksFlow.value

    override suspend fun insertQuest(quest: QuestEntity): Long {
        val assignedId = if (quest.id == 0L) nextQuestId++ else quest.id
        val entity = quest.copy(id = assignedId)
        questsFlow.value = questsFlow.value.filterNot { it.id == assignedId } + entity
        return assignedId
    }

    override suspend fun updateQuest(quest: QuestEntity) {
        questsFlow.value = questsFlow.value.map { if (it.id == quest.id) quest else it }
    }

    override suspend fun deleteQuest(quest: QuestEntity) {
        questsFlow.value = questsFlow.value.filterNot { it.id == quest.id }
        logsFlow.value = logsFlow.value.filterNot { it.questId == quest.id }
        subTasksFlow.value = subTasksFlow.value.filterNot { it.questId == quest.id }
    }

    override suspend fun insertLog(log: SessionLogEntity): Long {
        val assignedId = if (log.id == 0L) nextLogId++ else log.id
        val entity = log.copy(id = assignedId)
        logsFlow.value = logsFlow.value + entity
        return assignedId
    }

    override suspend fun updateLogMotivation(logId: Long, motivation: Int) {
        logsFlow.value = logsFlow.value.map {
            if (it.id == logId) it.copy(motivation = motivation) else it
        }
    }

    override suspend fun deleteLogById(logId: Long) {
        logsFlow.value = logsFlow.value.filterNot { it.id == logId }
    }

    override suspend fun insertSubTask(subTask: SubTaskEntity): Long {
        val assignedId = if (subTask.id == 0L) nextSubTaskId++ else subTask.id
        val entity = subTask.copy(id = assignedId)
        subTasksFlow.value = subTasksFlow.value.filterNot { it.id == assignedId } + entity
        return assignedId
    }

    override suspend fun updateSubTask(subTask: SubTaskEntity) {
        subTasksFlow.value = subTasksFlow.value.map { if (it.id == subTask.id) subTask else it }
    }

    override suspend fun deleteSubTask(subTask: SubTaskEntity) {
        subTasksFlow.value = subTasksFlow.value.filterNot { it.id == subTask.id }
    }

    override suspend fun clearAllSubTasks() {
        subTasksFlow.value = emptyList()
    }

    override suspend fun clearAllLogs() {
        logsFlow.value = emptyList()
    }

    override suspend fun clearAllQuests() {
        questsFlow.value = emptyList()
    }

    override suspend fun replaceAllData(
        quests: List<QuestEntity>,
        logs: List<SessionLogEntity>,
        subTasks: List<SubTaskEntity>
    ) {
        clearAllSubTasks()
        clearAllLogs()
        clearAllQuests()
        quests.forEach { insertQuest(it) }
        logs.forEach { insertLog(it) }
        subTasks.forEach { insertSubTask(it) }
    }
}
