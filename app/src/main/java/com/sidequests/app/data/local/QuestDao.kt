package com.sidequests.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.data.model.SubTaskEntity
import com.sidequests.app.data.model.toStep
import com.sidequests.core.quest.SubTaskSteps
import com.sidequests.core.quest.tracksNextStep
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestDao {
    @Query("SELECT * FROM quests ORDER BY isPinned DESC, createdAtMillis DESC")
    fun observeAllQuests(): Flow<List<QuestEntity>>

    @Query("SELECT * FROM quests WHERE isArchived = 0 ORDER BY isPinned DESC, createdAtMillis DESC")
    suspend fun getActiveQuestsOnce(): List<QuestEntity>

    @Query("SELECT * FROM quests WHERE id = :id LIMIT 1")
    suspend fun getQuestById(id: Long): QuestEntity?

    @Query("SELECT * FROM session_logs ORDER BY timestampMillis DESC")
    fun observeAllLogs(): Flow<List<SessionLogEntity>>

    @Query("SELECT * FROM sub_tasks ORDER BY orderIndex ASC, id ASC")
    fun observeAllSubTasks(): Flow<List<SubTaskEntity>>

    @Query("SELECT * FROM quests")
    suspend fun getAllQuestsOnce(): List<QuestEntity>

    @Query("SELECT * FROM session_logs")
    suspend fun getAllLogsOnce(): List<SessionLogEntity>

    @Query("SELECT * FROM sub_tasks")
    suspend fun getAllSubTasksOnce(): List<SubTaskEntity>

    @Query("SELECT * FROM sub_tasks WHERE id = :id LIMIT 1")
    suspend fun getSubTaskById(id: Long): SubTaskEntity?

    @Query("SELECT * FROM sub_tasks WHERE questId = :questId ORDER BY orderIndex ASC, id ASC")
    suspend fun getSubTasksForQuest(questId: Long): List<SubTaskEntity>

    @Query(
        "SELECT id FROM session_logs WHERE questId = :questId AND timestampMillis = :timestampMillis " +
            "AND note = :note LIMIT 1"
    )
    suspend fun findLogId(questId: Long, timestampMillis: Long, note: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuest(quest: QuestEntity): Long

    @Update
    suspend fun updateQuest(quest: QuestEntity)

    @Delete
    suspend fun deleteQuest(quest: QuestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SessionLogEntity): Long

    @Query("UPDATE session_logs SET motivation = :motivation WHERE id = :logId")
    suspend fun updateLogMotivation(logId: Long, motivation: Int)

    @Query("DELETE FROM session_logs WHERE id = :logId")
    suspend fun deleteLogById(logId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubTask(subTask: SubTaskEntity): Long

    @Update
    suspend fun updateSubTask(subTask: SubTaskEntity)

    @Delete
    suspend fun deleteSubTask(subTask: SubTaskEntity)

    @Query("DELETE FROM sub_tasks")
    suspend fun clearAllSubTasks()

    @Query("DELETE FROM session_logs")
    suspend fun clearAllLogs()

    @Query("DELETE FROM quests")
    suspend fun clearAllQuests()

    /** All or nothing: a failed insert rolls back the clears too. */
    @Transaction
    suspend fun replaceAllData(
        quests: List<QuestEntity>,
        logs: List<SessionLogEntity>,
        subTasks: List<SubTaskEntity> = emptyList()
    ) {
        clearAllSubTasks()
        clearAllLogs()
        clearAllQuests()
        quests.forEach { insertQuest(it) }
        logs.forEach { insertLog(it) }
        subTasks.forEach { insertSubTask(it) }
    }

    /**
     * Flips a sub task and, when it becomes done, moves the quest's next step to the
     * first step still undone. Reads the current rows inside the transaction, so a
     * stale list on screen cannot pick the wrong step.
     */
    @Transaction
    suspend fun toggleSubTask(subTaskId: Long) {
        val subTask = getSubTaskById(subTaskId) ?: return
        val toggled = subTask.copy(isDone = !subTask.isDone)
        updateSubTask(toggled)
        if (!toggled.isDone) return
        val quest = getQuestById(subTask.questId) ?: return
        if (!quest.type.tracksNextStep) return
        val steps = getSubTasksForQuest(quest.id).map { it.toStep() }
        val next = SubTaskSteps.nextStepAfterCompleting(steps, completedId = subTaskId) ?: return
        updateQuest(quest.copy(nextStep = next))
    }
}
