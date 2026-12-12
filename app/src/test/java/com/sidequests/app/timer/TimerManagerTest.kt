package com.sidequests.app.timer

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sidequests.app.data.local.SideQuestsDatabase
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.repository.QuestRepository
import com.sidequests.app.testing.InMemoryTimerStateStore
import com.sidequests.app.testing.MutableClock
import com.sidequests.app.testing.RecordingServiceController
import com.sidequests.app.testing.eventually
import com.sidequests.app.testing.inMemoryDatabase
import com.sidequests.core.quest.QuestType
import com.sidequests.core.timer.TimerSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class TimerManagerTest {

    private lateinit var db: SideQuestsDatabase
    private lateinit var repository: QuestRepository
    private val clock = MutableClock()
    private val store = InMemoryTimerStateStore()
    private val controller = RecordingServiceController()
    private var widgetRefreshes = 0

    @Before
    fun setup() {
        db = inMemoryDatabase()
        repository = QuestRepository(db.questDao(), clock)
    }

    @After
    fun tearDown() = db.close()

    private fun TestScope.manager(): TimerManager {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        return TimerManager(
            repository = repository,
            serviceController = controller,
            stateStore = store,
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher,
            onRefreshWidget = { widgetRefreshes++ },
            nowMillis = clock::millis
        )
    }

    /** Moves the wall clock and lets the ticker publish. */
    private fun TestScope.wait(seconds: Long) {
        clock.advanceSeconds(seconds)
        advanceTimeBy(seconds * 1000 + 1)
        runCurrent()
    }

    private suspend fun quest(title: String = "Estudiar AWS") =
        repository.insertQuest(QuestEntity(title = title, type = QuestType.CERTIFICATION))

    @Test
    fun `start shows a running timer and starts the foreground service`() = runTest {
        val timer = manager()

        timer.start(questId = 1L, questTitle = "Estudiar AWS")
        wait(5)

        val state = timer.state.value!!
        assertTrue(state.isRunning)
        assertEquals(5L, state.elapsedSeconds)
        assertEquals(listOf("Estudiar AWS"), controller.started)
        timer.discard()
    }

    @Test
    fun `elapsed time follows the wall clock even when ticks are late`() = runTest {
        val timer = manager()
        timer.start(1L, "Proyecto")

        clock.advanceSeconds(90) // the process was frozen: no ticks for 90 s
        advanceTimeBy(1_001)
        runCurrent()

        assertEquals(90L, timer.state.value?.elapsedSeconds)
        timer.discard()
    }

    @Test
    fun `pause freezes the time and resume continues it`() = runTest {
        val timer = manager()
        timer.start(1L, "Proyecto")
        wait(3)

        timer.togglePause()
        assertFalse(timer.state.value!!.isRunning)
        wait(4)
        assertEquals(3L, timer.state.value?.elapsedSeconds)

        timer.togglePause()
        wait(2)
        assertTrue(timer.state.value!!.isRunning)
        assertEquals(5L, timer.state.value?.elapsedSeconds)
        timer.discard()
    }

    @Test
    fun `the running session is persisted so a new process can restore it`() = runTest {
        val killed = manager()
        killed.start(7L, "Persistente")
        clock.advanceSeconds(45) // the app was killed for 45 s

        val restored = manager()

        assertEquals(7L, restored.state.value?.questId)
        assertEquals(45L, restored.state.value?.elapsedSeconds)
        assertTrue(restored.state.value!!.isRunning)
        killed.discard()
        restored.discard()
    }

    @Test
    fun `stop logs the rounded minutes and reports the saved session`() = runTest {
        val questId = quest("Quick Fix")
        val timer = manager()
        var saved: SavedTimerSession? = null

        timer.start(questId, "Quick Fix")
        wait(125) // 2m 05s rounds to 2m
        timer.stopAndSave { saved = it }
        // The log is written on Room's own thread: wait for it in real time.
        eventually { saved }

        assertNull(timer.state.value)
        assertEquals(1, controller.stoppedCount)
        assertEquals(1, widgetRefreshes)
        val log = repository.observeAllLogs().first().single()
        assertEquals(2, log.minutes)
        assertEquals("Timer", log.note)
        assertEquals(SavedTimerSession(questId, 2, log.id), saved)
        assertNull(store.session)
        assertNull(store.pending)
    }

    @Test
    fun `a short session logs one minute`() = runTest {
        val questId = quest()
        val timer = manager()
        timer.start(questId, "Estudiar AWS")
        wait(10)
        timer.stopAndSave()
        assertEquals(1, eventually { repository.observeAllLogs().first().singleOrNull() }.minutes)
    }

    @Test
    fun `a session stopped before a crash is logged on the next start`() = runTest {
        val questId = quest()
        store.pending = PendingSave(questId, minutes = 12, stoppedAtMillis = 42_000)

        manager()

        val log = eventually { repository.observeAllLogs().first().singleOrNull() }
        eventually { if (store.pending == null) Unit else null }
        assertEquals(12, log.minutes)
        assertEquals(42_000L, log.timestampMillis)
        assertNull(store.pending)
    }

    @Test
    fun `a pending save that was already written is not logged twice`() = runTest {
        val questId = quest()
        repository.logSessionOnce(questId, 12, timestampMillis = 42_000, note = TimerManager.NOTE)
        store.pending = PendingSave(questId, minutes = 12, stoppedAtMillis = 42_000)

        manager()
        eventually { if (store.pending == null) Unit else null }

        assertEquals(1, repository.observeAllLogs().first().size)
        assertNull(store.pending)
    }

    @Test
    fun `a pending save for a deleted quest is dropped`() = runTest {
        store.pending = PendingSave(questId = 404L, minutes = 5, stoppedAtMillis = 1_000)

        manager()
        eventually { if (store.pending == null) Unit else null }

        assertTrue(repository.observeAllLogs().first().isEmpty())
        assertNull(store.pending)
    }

    @Test
    fun `discard stops the service without logging`() = runTest {
        val questId = quest("Descartada")
        val timer = manager()
        timer.start(questId, "Descartada")
        wait(60)

        timer.discard()
        runCurrent()

        assertNull(timer.state.value)
        assertNull(store.session)
        assertEquals(1, controller.stoppedCount)
        assertTrue(repository.observeAllLogs().first().isEmpty())
    }

    @Test
    fun `stopping or pausing with no timer does nothing`() = runTest {
        val timer = manager()
        timer.stopAndSave()
        timer.togglePause()
        timer.discard()
        runCurrent()
        assertNull(timer.state.value)
        assertEquals(0, controller.stoppedCount)
    }

    @Test
    fun `a paused session restores as paused`() = runTest {
        store.session = TimerSession(questId = 3L, questTitle = "Pausada", accumulatedSeconds = 30, resumedAtMillis = null)
        val timer = manager()
        clock.advanceSeconds(600)
        runCurrent()
        assertEquals(30L, timer.state.value?.elapsedSeconds)
        assertFalse(timer.state.value!!.isRunning)
    }
}
