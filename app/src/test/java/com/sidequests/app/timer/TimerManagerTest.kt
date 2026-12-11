package com.sidequests.app.timer

import android.app.Application
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.QuestType
import com.sidequests.app.data.repository.QuestRepository
import com.sidequests.app.fakes.FakeQuestDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TimerManagerTest {

    private class FakeServiceController : TimerServiceController {
        var startedCount = 0
        var stoppedCount = 0
        var lastTitle: String? = null

        override fun startForeground(questTitle: String) {
            startedCount++
            lastTitle = questTitle
        }

        override fun stopForeground() {
            stoppedCount++
        }
    }

    @Test
    fun `start ticks elapsedSeconds and starts foreground service`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dao = FakeQuestDao()
        val repo = QuestRepository(dao)
        val controller = FakeServiceController()
        val manager = TimerManager(
            appContext = Application(),
            repository = repo,
            serviceController = controller,
            stateStore = InMemoryTimerStateStore(),
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher,
            onRefreshWidget = {}
        )

        manager.start(questId = 1L, questTitle = "Estudiar AWS")
        runCurrent()

        assertEquals(1, controller.startedCount)
        assertEquals("Estudiar AWS", controller.lastTitle)
        assertNotNull(manager.state.value)
        assertTrue(manager.state.value!!.isRunning)

        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(5L, manager.state.value?.elapsedSeconds)

        manager.discard()
        runCurrent()
    }

    @Test
    fun `togglePause freezes and resumes ticker`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repo = QuestRepository(FakeQuestDao())
        val controller = FakeServiceController()
        val manager = TimerManager(
            appContext = Application(),
            repository = repo,
            serviceController = controller,
            stateStore = InMemoryTimerStateStore(),
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher,
            onRefreshWidget = {}
        )

        manager.start(1L, "Proyecto")
        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(3L, manager.state.value?.elapsedSeconds)

        manager.togglePause()
        assertFalse(manager.state.value!!.isRunning)
        advanceTimeBy(4_000L)
        runCurrent()
        assertEquals(3L, manager.state.value?.elapsedSeconds)

        manager.togglePause()
        assertTrue(manager.state.value!!.isRunning)
        advanceTimeBy(2_000L)
        runCurrent()
        assertEquals(5L, manager.state.value?.elapsedSeconds)

        manager.discard()
        runCurrent()
    }

    @Test
    fun `stopAndSave logs rounded minutes with minimum of 1 and refreshes widget`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dao = FakeQuestDao()
        val repo = QuestRepository(dao)
        val questId = repo.insertQuest(QuestEntity(title = "Quick Fix", type = QuestType.PROJECT))
        val controller = FakeServiceController()
        var widgetRefreshed = false

        val manager = TimerManager(
            appContext = Application(),
            repository = repo,
            serviceController = controller,
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher,
            onRefreshWidget = { widgetRefreshed = true }
        )

        manager.start(questId, "Quick Fix")
        advanceTimeBy(125_000L) // 2m 05s -> rounds to 2m
        runCurrent()

        manager.stopAndSave()
        runCurrent()

        assertNull(manager.state.value)
        assertEquals(1, controller.stoppedCount)
        assertTrue(widgetRefreshed)

        val logs = repo.observeAllLogs().first()
        assertEquals(1, logs.size)
        assertEquals(2, logs.first().minutes)
    }

    @Test
    fun `discard stops service without logging session`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dao = FakeQuestDao()
        val repo = QuestRepository(dao)
        val questId = repo.insertQuest(QuestEntity(title = "Descartada", type = QuestType.HABIT))
        val controller = FakeServiceController()

        val manager = TimerManager(
            appContext = Application(),
            repository = repo,
            serviceController = controller,
            stateStore = InMemoryTimerStateStore(),
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher,
            onRefreshWidget = {}
        )

        manager.start(questId, "Descartada")
        advanceTimeBy(60_000L)
        runCurrent()

        manager.discard()
        runCurrent()

        assertNull(manager.state.value)
        assertEquals(1, controller.stoppedCount)
        assertTrue(repo.observeAllLogs().first().isEmpty())
    }

    @Test
    fun `persisted running timer restores elapsed time on new instance`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repo = QuestRepository(FakeQuestDao())
        val controller = FakeServiceController()
        val store = InMemoryTimerStateStore()
        var nowMs = 1_000_000L

        val manager1 = TimerManager(
            appContext = Application(),
            repository = repo,
            serviceController = controller,
            stateStore = store,
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher,
            onRefreshWidget = {},
            nowMillisProvider = { nowMs }
        )

        manager1.start(7L, "Persistente")
        nowMs += 45_000L // 45s passed while app was killed

        val manager2 = TimerManager(
            appContext = Application(),
            repository = repo,
            serviceController = controller,
            stateStore = store,
            mainDispatcher = dispatcher,
            ioDispatcher = dispatcher,
            onRefreshWidget = {},
            nowMillisProvider = { nowMs }
        )

        assertEquals(7L, manager2.state.value?.questId)
        assertEquals(45L, manager2.state.value?.elapsedSeconds)
        assertTrue(manager2.state.value?.isRunning == true)

        manager2.discard()
        runCurrent()
    }
}
