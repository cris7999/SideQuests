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
}
