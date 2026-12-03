package com.sidequests.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.QuestType
import com.sidequests.app.data.model.SessionLogEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuestDaoInstrumentedTest {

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
}
