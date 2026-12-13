package com.sidequests.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.core.quest.QuestType
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.data.model.SubTaskEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuestDaoTest {

    private lateinit var db: SideQuestsDatabase
    private lateinit var dao: QuestDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SideQuestsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.questDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun activeQuests_areOrderedByPinnedFirstThenCreatedDesc() = runTest {
        dao.insertQuest(QuestEntity(title = "Old Unpinned", type = QuestType.HABIT, isPinned = false, createdAtMillis = 100))
        dao.insertQuest(QuestEntity(title = "Pinned", type = QuestType.PROJECT, isPinned = true, createdAtMillis = 50))
        dao.insertQuest(QuestEntity(title = "Archived", type = QuestType.HABIT, isArchived = true, createdAtMillis = 300))

        val active = dao.getActiveQuestsOnce()
        assertEquals(2, active.size)
        assertEquals("Pinned", active[0].title)
        assertEquals("Old Unpinned", active[1].title)
    }

    @Test
    fun deleteQuest_cascadesSessionLogs() = runTest {
        val questId = dao.insertQuest(QuestEntity(title = "Cert", type = QuestType.CERTIFICATION))
        dao.insertLog(SessionLogEntity(questId = questId, minutes = 25))
        dao.insertLog(SessionLogEntity(questId = questId, minutes = 15))

        assertEquals(2, dao.observeAllLogs().first().size)

        val quest = dao.getQuestById(questId)!!
        dao.deleteQuest(quest)

        assertTrue(dao.observeAllQuests().first().isEmpty())
        assertTrue(dao.observeAllLogs().first().isEmpty())
    }

    @Test
    fun replaceAllData_swapsQuestsAndLogsAtomically() = runTest {
        val oldId = dao.insertQuest(QuestEntity(title = "Old", type = QuestType.HABIT))
        dao.insertLog(SessionLogEntity(questId = oldId, minutes = 10))

        val newQuest = QuestEntity(id = 99L, title = "Restored", type = QuestType.PROJECT)
        val newLog = SessionLogEntity(id = 1L, questId = 99L, minutes = 40)

        dao.replaceAllData(listOf(newQuest), listOf(newLog))

        val quests = dao.getAllQuestsOnce()
        val logs = dao.getAllLogsOnce()
        assertEquals(1, quests.size)
        assertEquals("Restored", quests.first().title)
        assertEquals(1, logs.size)
        assertEquals(40, logs.first().minutes)
    }

    @Test
    fun replaceAllData_rollsBackEverythingWhenAnInsertFails() = runTest {
        val oldId = dao.insertQuest(QuestEntity(title = "Old", type = QuestType.HABIT))
        dao.insertLog(SessionLogEntity(questId = oldId, minutes = 10))

        val orphanLog = SessionLogEntity(id = 1L, questId = 404L, minutes = 40)
        val result = runCatching {
            dao.replaceAllData(listOf(QuestEntity(id = 99L, title = "New", type = QuestType.PROJECT)), listOf(orphanLog))
        }

        assertTrue(result.isFailure)
        assertEquals(listOf("Old"), dao.getAllQuestsOnce().map { it.title })
        assertEquals(1, dao.getAllLogsOnce().size)
    }

    @Test
    fun toggleSubTask_movesNextStepToFirstUndoneStep() = runTest {
        val questId = dao.insertQuest(QuestEntity(title = "Proyecto", type = QuestType.PROJECT, nextStep = "Paso 1"))
        val first = dao.insertSubTask(SubTaskEntity(questId = questId, title = "Paso 1", orderIndex = 0))
        dao.insertSubTask(SubTaskEntity(questId = questId, title = "Paso 2", orderIndex = 1))

        dao.toggleSubTask(first)

        assertTrue(dao.getSubTaskById(first)!!.isDone)
        assertEquals("Paso 2", dao.getQuestById(questId)!!.nextStep)
    }

    @Test
    fun toggleSubTask_readsCurrentRowsNotAStaleList() = runTest {
        val questId = dao.insertQuest(QuestEntity(title = "Proyecto", type = QuestType.PROJECT))
        val first = dao.insertSubTask(SubTaskEntity(questId = questId, title = "Paso 1", orderIndex = 0))
        val second = dao.insertSubTask(SubTaskEntity(questId = questId, title = "Paso 2", orderIndex = 1))
        dao.insertSubTask(SubTaskEntity(questId = questId, title = "Paso 3", orderIndex = 2))
        // "Paso 2" was completed elsewhere after the screen loaded its list.
        dao.updateSubTask(dao.getSubTaskById(second)!!.copy(isDone = true))

        dao.toggleSubTask(first)

        assertEquals("Paso 3", dao.getQuestById(questId)!!.nextStep)
    }

    @Test
    fun toggleSubTask_undoingAStepLeavesNextStepAlone() = runTest {
        val questId = dao.insertQuest(QuestEntity(title = "Proyecto", type = QuestType.PROJECT, nextStep = "Paso 2"))
        val first = dao.insertSubTask(SubTaskEntity(questId = questId, title = "Paso 1", isDone = true))
        dao.insertSubTask(SubTaskEntity(questId = questId, title = "Paso 2", orderIndex = 1))

        dao.toggleSubTask(first)

        assertTrue(!dao.getSubTaskById(first)!!.isDone)
        assertEquals("Paso 2", dao.getQuestById(questId)!!.nextStep)
    }

    @Test
    fun toggleSubTask_neverSetsANextStepOnHabits() = runTest {
        val questId = dao.insertQuest(QuestEntity(title = "Leer", type = QuestType.HABIT))
        val first = dao.insertSubTask(SubTaskEntity(questId = questId, title = "Libro 1"))
        dao.insertSubTask(SubTaskEntity(questId = questId, title = "Libro 2", orderIndex = 1))

        dao.toggleSubTask(first)

        assertEquals("", dao.getQuestById(questId)!!.nextStep)
    }

    @Test
    fun findLogId_matchesQuestTimestampAndNote() = runTest {
        val questId = dao.insertQuest(QuestEntity(title = "Cert", type = QuestType.CERTIFICATION))
        val logId = dao.insertLog(SessionLogEntity(questId = questId, minutes = 25, timestampMillis = 1_000, note = "Timer"))

        assertEquals(logId, dao.findLogId(questId, 1_000, "Timer"))
        assertEquals(null, dao.findLogId(questId, 1_001, "Timer"))
        assertEquals(null, dao.findLogId(questId, 1_000, "Widget"))
    }
}
