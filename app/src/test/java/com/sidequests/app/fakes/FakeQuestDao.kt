package com.sidequests.app.fakes

import com.sidequests.app.data.local.QuestDao
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.SessionLogEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeQuestDao : QuestDao {
    private var nextQuestId = 1L
    private var nextLogId = 1L

    private val questsFlow = MutableStateFlow<List<QuestEntity>>(emptyList())
    private val logsFlow = MutableStateFlow<List<SessionLogEntity>>(emptyList())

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

    override suspend fun getAllQuestsOnce(): List<QuestEntity> = questsFlow.value

    override suspend fun getAllLogsOnce(): List<SessionLogEntity> = logsFlow.value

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
    }

    override suspend fun insertLog(log: SessionLogEntity): Long {
        val assignedId = if (log.id == 0L) nextLogId++ else log.id
        val entity = log.copy(id = assignedId)
        logsFlow.value = logsFlow.value + entity
        return assignedId
    }

    override suspend fun clearAllLogs() {
        logsFlow.value = emptyList()
    }

    override suspend fun clearAllQuests() {
        questsFlow.value = emptyList()
    }

    override suspend fun replaceAllData(quests: List<QuestEntity>, logs: List<SessionLogEntity>) {
        clearAllLogs()
        clearAllQuests()
        quests.forEach { insertQuest(it) }
        logs.forEach { insertLog(it) }
    }
}
