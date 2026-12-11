package com.sidequests.app.data.repository

import com.sidequests.app.data.model.EnergyLevel
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.QuestType
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.fakes.FakeQuestDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

class QuestRepositoryTest {

    private lateinit var dao: FakeQuestDao
    private lateinit var repository: QuestRepository

    @Before
    fun setup() {
        dao = FakeQuestDao()
        repository = QuestRepository(dao)
    }

    @Test
    fun `new quest starts with zero stats`() = runTest {
        repository.insertQuest(
            QuestEntity(title = "Aprender Kotlin", type = QuestType.PROJECT)
        )

        val stats = repository.observeQuestsWithStats().first()
        assertEquals(1, stats.size)
        val item = stats.first()
        assertEquals(0, item.totalMinutes)
        assertEquals(0, item.weekMinutes)
        assertEquals(0, item.weekDaysCount)
        assertEquals(0, item.todayMinutes)
        assertFalse(item.isDoneToday)
    }

    @Test
    fun `logSession accumulates minutes and marks done today`() = runTest {
        val id = repository.insertQuest(
            QuestEntity(title = "AWS SAA", type = QuestType.CERTIFICATION)
        )

        repository.logSession(id, 15)
        repository.logSession(id, 30)

        val item = repository.observeQuestsWithStats().first().first()
        assertEquals(45, item.totalMinutes)
        assertEquals(45, item.weekMinutes)
        assertEquals(45, item.todayMinutes)
        assertEquals(1, item.weekDaysCount)
        assertTrue(item.isDoneToday)
    }

    @Test
    fun `logSession ignores zero or negative minutes`() = runTest {
        val id = repository.insertQuest(
            QuestEntity(title = "Leer 10 páginas", type = QuestType.HABIT)
        )

        repository.logSession(id, 0)
        repository.logSession(id, -10)

        val item = repository.observeQuestsWithStats().first().first()
        assertEquals(0, item.totalMinutes)
        assertFalse(item.isDoneToday)
    }

    @Test
    fun `previous week logs count toward totalMinutes but not weekMinutes`() = runTest {
        val id = repository.insertQuest(
            QuestEntity(title = "SideQuest", type = QuestType.PROJECT)
        )
        val zone = ZoneId.systemDefault()
        val lastWeekMillis = LocalDate.now(zone)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .minusDays(3)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()

        dao.insertLog(SessionLogEntity(questId = id, minutes = 50, timestampMillis = lastWeekMillis))
        repository.logSession(id, 15)

        val item = repository.observeQuestsWithStats().first().first()
        assertEquals(65, item.totalMinutes)
        assertEquals(15, item.weekMinutes)
        assertEquals(15, item.todayMinutes)
        assertEquals(1, item.weekDaysCount)
    }

    @Test
    fun `seedSampleQuests inserts project certification and habit pinned`() = runTest {
        repository.seedSampleQuests()

        val active = repository.getActiveQuestsOnce()
        assertEquals(3, active.size)
        assertTrue(active.all { it.isPinned })
        assertEquals(
            setOf(QuestType.PROJECT, QuestType.CERTIFICATION, QuestType.HABIT),
            active.map { it.type }.toSet()
        )
    }

    @Test
    fun `export and import backup round-trip preserves quests and logs`() = runTest {
        val q1 = repository.insertQuest(
            QuestEntity(
                title = "Proyecto Alpha",
                type = QuestType.PROJECT,
                category = "Tech",
                nextStep = "Escribir tests",
                estimatedMinutes = 20,
                energyLevel = EnergyLevel.HIGH
            )
        )
        repository.logSession(q1, 25, note = "Sesión test")

        val json = repository.exportBackupJson()

        // Wipe and restore
        dao.clearAllLogs()
        dao.clearAllQuests()
        assertTrue(repository.observeQuestsWithStats().first().isEmpty())

        val result = repository.importBackupJson(json)
        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull())

        val restored = repository.observeQuestsWithStats().first().first()
        assertEquals("Proyecto Alpha", restored.quest.title)
        assertEquals("Escribir tests", restored.quest.nextStep)
        assertEquals(25, restored.totalMinutes)
    }

    @Test
    fun `importBackupJson returns failure for malformed json without wiping data`() = runTest {
        repository.insertQuest(QuestEntity(title = "Persistente", type = QuestType.HABIT))

        val result = repository.importBackupJson("{ invalid json")

        assertTrue(result.isFailure)
        assertEquals(1, repository.getActiveQuestsOnce().size)
    }

    @Test
    fun `deleting quest removes quest and its logs`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "Temporal", type = QuestType.HABIT))
        repository.logSession(id, 10)
        val quest = repository.getQuestById(id)!!

        repository.deleteQuest(quest)

        assertTrue(repository.observeQuestsWithStats().first().isEmpty())
        assertTrue(repository.observeAllLogs().first().isEmpty())
    }

    @Test
    fun `deleteLog undoes logged minutes`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "Undo Test", type = QuestType.PROJECT))
        val logId = repository.logSession(id, 15)!!

        assertEquals(15, repository.observeQuestsWithStats().first().first().totalMinutes)

        repository.deleteLog(logId)
        assertEquals(0, repository.observeQuestsWithStats().first().first().totalMinutes)
    }

    @Test
    fun `subTasks can be added toggled and restored in backup`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "Checklist Quest", type = QuestType.PROJECT))
        repository.addSubTask(id, "Paso 1", 0)
        repository.addSubTask(id, "Paso 2", 1)

        var stats = repository.observeQuestsWithStats().first().first()
        assertEquals(2, stats.subTasks.size)
        assertFalse(stats.subTasks[0].isDone)

        repository.toggleSubTask(stats.subTasks[0])
        stats = repository.observeQuestsWithStats().first().first()
        assertTrue(stats.subTasks[0].isDone)

        val backup = repository.exportBackupJson()
        dao.clearAllSubTasks()
        dao.clearAllQuests()

        val result = repository.importBackupJson(backup)
        assertTrue(result.isSuccess)
        val restored = repository.observeQuestsWithStats().first().first()
        assertEquals(2, restored.subTasks.size)
        assertTrue(restored.subTasks[0].isDone)
    }

    @Test
    fun `motivation ratings update log and compute quest average`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "Estudio", type = QuestType.CERTIFICATION))
        val log1 = repository.logSession(id, 15, motivation = 6)!!
        val log2 = repository.logSession(id, 20)!!
        repository.updateLogMotivation(log2, 9)

        val stats = repository.observeQuestsWithStats().first().first()
        assertEquals(7.5f, stats.averageMotivation!!, 0.01f)
        assertEquals(2, stats.recentLogs.size)
        assertEquals(6, stats.recentLogs.find { it.id == log1 }?.motivation)
        assertEquals(9, stats.recentLogs.find { it.id == log2 }?.motivation)
    }
}
