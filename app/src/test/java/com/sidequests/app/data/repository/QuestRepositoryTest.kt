package com.sidequests.app.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sidequests.app.data.local.SideQuestsDatabase
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.SessionLogEntity
import com.sidequests.app.testing.MutableClock
import com.sidequests.app.testing.inMemoryDatabase
import com.sidequests.core.backup.BackupCodec
import com.sidequests.core.backup.BackupDecodeResult
import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.QuestType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class QuestRepositoryTest {

    private lateinit var db: SideQuestsDatabase
    private val clock = MutableClock()
    private lateinit var repository: QuestRepository

    @Before
    fun setup() {
        db = inMemoryDatabase()
        repository = QuestRepository(db.questDao(), clock)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun onlyStats() = repository.observeQuestsWithStats().first().single()

    @Test
    fun `new quest starts with zero stats`() = runTest {
        repository.insertQuest(QuestEntity(title = "Aprender Kotlin", type = QuestType.PROJECT))

        val item = onlyStats()
        assertEquals(0, item.totalMinutes)
        assertEquals(0, item.weekMinutes)
        assertEquals(0, item.weekDaysCount)
        assertEquals(0, item.todayMinutes)
        assertFalse(item.isDoneToday)
    }

    @Test
    fun `logSession accumulates minutes and marks done today`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "AWS SAA", type = QuestType.CERTIFICATION))

        repository.logSession(id, 15)
        repository.logSession(id, 30)

        val item = onlyStats()
        assertEquals(45, item.totalMinutes)
        assertEquals(45, item.weekMinutes)
        assertEquals(45, item.todayMinutes)
        assertEquals(1, item.weekDaysCount)
        assertTrue(item.isDoneToday)
    }

    @Test
    fun `sessions are stamped with the injected clock`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "Reloj", type = QuestType.PROJECT))
        repository.logSession(id, 15)
        assertEquals(clock.millis(), repository.observeAllLogs().first().single().timestampMillis)
    }

    @Test
    fun `logSession ignores zero or negative minutes`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "Leer 10 páginas", type = QuestType.HABIT))

        assertNull(repository.logSession(id, 0))
        assertNull(repository.logSession(id, -10))

        assertEquals(0, onlyStats().totalMinutes)
    }

    @Test
    fun `last week logs count toward total but not this week`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "SideQuest", type = QuestType.PROJECT))
        // Friday 2026-12-11; the previous Friday is last week.
        val lastWeek = Instant.parse("2026-12-04T10:00:00Z").toEpochMilli()
        db.questDao().insertLog(SessionLogEntity(questId = id, minutes = 50, timestampMillis = lastWeek))
        repository.logSession(id, 15)

        val item = onlyStats()
        assertEquals(65, item.totalMinutes)
        assertEquals(15, item.weekMinutes)
        assertEquals(15, item.todayMinutes)
    }

    @Test
    fun `seeding samples twice adds them once`() = runTest {
        assertEquals(3, repository.seedSampleQuests())
        assertEquals(0, repository.seedSampleQuests())

        val active = repository.getActiveQuestsOnce()
        assertEquals(3, active.size)
        assertTrue(active.all { it.isPinned })
        assertEquals(QuestType.entries.toSet(), active.map { it.type }.toSet())
    }

    @Test
    fun `seeding only adds the samples that are missing`() = runTest {
        repository.seedSampleQuests()
        val habit = repository.getActiveQuestsOnce().first { it.type == QuestType.HABIT }
        repository.deleteQuest(habit)

        assertEquals(1, repository.seedSampleQuests())
        assertEquals(3, repository.getActiveQuestsOnce().size)
    }

    @Test
    fun `export then restore keeps quests logs and sub tasks`() = runTest {
        val id = repository.insertQuest(
            QuestEntity(
                title = "Proyecto Alpha", type = QuestType.PROJECT, category = "Tech",
                nextStep = "Escribir tests", estimatedMinutes = 20, energyLevel = EnergyLevel.HIGH
            )
        )
        val logId = repository.logSession(id, 25, note = "Sesión test", motivation = 8)!!
        repository.addSubTask(id, "Paso 1", 0)
        val json = repository.exportBackupJson()

        repository.deleteQuest(repository.getQuestById(id)!!)
        assertTrue(repository.observeQuestsWithStats().first().isEmpty())

        val document = (BackupCodec.decode(json) as BackupDecodeResult.Valid).document
        repository.restoreBackup(document)

        val restored = onlyStats()
        assertEquals("Proyecto Alpha", restored.quest.title)
        assertEquals("Escribir tests", restored.quest.nextStep)
        assertEquals(25, restored.totalMinutes)
        assertEquals(8, restored.recentLogs.single { it.id == logId }.motivation)
        assertEquals(listOf("Paso 1"), restored.subTasks.map { it.title })
    }

    @Test
    fun `export states when it was made`() = runTest {
        val json = repository.exportBackupJson()
        val document = (BackupCodec.decode(json) as BackupDecodeResult.Valid).document
        assertEquals(clock.millis(), document.exportedAtMillis)
    }

    @Test
    fun `restore replaces what was there`() = runTest {
        repository.insertQuest(QuestEntity(title = "Vieja", type = QuestType.HABIT))
        val other = QuestRepository(inMemoryDatabase().questDao(), clock)
        other.insertQuest(QuestEntity(title = "Nueva", type = QuestType.PROJECT))
        val document = (BackupCodec.decode(other.exportBackupJson()) as BackupDecodeResult.Valid).document

        repository.restoreBackup(document)

        assertEquals(listOf("Nueva"), repository.getActiveQuestsOnce().map { it.title })
    }

    @Test
    fun `deleting a quest removes its logs`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "Temporal", type = QuestType.HABIT))
        repository.logSession(id, 10)

        repository.deleteQuest(repository.getQuestById(id)!!)

        assertTrue(repository.observeQuestsWithStats().first().isEmpty())
        assertTrue(repository.observeAllLogs().first().isEmpty())
    }

    @Test
    fun `deleteLog undoes logged minutes`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "Undo Test", type = QuestType.PROJECT))
        val logId = repository.logSession(id, 15)!!
        assertEquals(15, onlyStats().totalMinutes)

        repository.deleteLog(logId)

        assertEquals(0, onlyStats().totalMinutes)
    }

    @Test
    fun `toggling a sub task advances the next step`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "Checklist", type = QuestType.PROJECT))
        val first = repository.addSubTask(id, "  Paso 1 ", 0)
        repository.addSubTask(id, "Paso 2", 1)

        repository.toggleSubTask(first)

        val item = onlyStats()
        assertTrue(item.subTasks.first { it.id == first }.isDone)
        assertEquals("Paso 1", item.subTasks.first { it.id == first }.title)
        assertEquals("Paso 2", item.quest.nextStep)
    }

    @Test
    fun `motivation is kept within 0 to 10 and averaged per quest`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "Estudio", type = QuestType.CERTIFICATION))
        val first = repository.logSession(id, 15, motivation = 14)!!
        val second = repository.logSession(id, 20)!!
        repository.updateLogMotivation(second, -3)

        val stats = onlyStats()
        assertEquals(10, stats.recentLogs.first { it.id == first }.motivation)
        assertEquals(0, stats.recentLogs.first { it.id == second }.motivation)
        assertEquals(5f, stats.averageMotivation!!, 0.01f)
    }

    @Test
    fun `logSessionOnce stores a session only once`() = runTest {
        val id = repository.insertQuest(QuestEntity(title = "Timer", type = QuestType.PROJECT))

        val first = repository.logSessionOnce(id, 12, timestampMillis = 5_000, note = "Timer")
        val again = repository.logSessionOnce(id, 12, timestampMillis = 5_000, note = "Timer")

        assertEquals(first, again)
        assertEquals(1, repository.observeAllLogs().first().size)
    }
}
