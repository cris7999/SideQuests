package com.sidequests.app.testing

import com.sidequests.app.data.local.SideQuestsDatabase
import com.sidequests.app.data.repository.QuestRepository
import com.sidequests.app.timer.TimerManager
import com.sidequests.app.ui.viewmodel.SideQuestsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi

/**
 * The app wired as in production, except for Android services: a real Room database
 * in memory, fake files, preferences and timer service, and a clock tests control.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppHarness {
    val clock = MutableClock()
    val db: SideQuestsDatabase = inMemoryDatabase()
    val repository = QuestRepository(db.questDao(), clock)
    val files = FakeBackupFiles()
    val preferences = FakeUserPreferences()
    val serviceController = RecordingServiceController()
    val timerStore = InMemoryTimerStateStore()
    var widgetRefreshes = 0

    val timerManager = TimerManager(
        repository = repository,
        serviceController = serviceController,
        stateStore = timerStore,
        // Its own single thread: the ticker never ends, and on the main looper it would keep
        // Robolectric and Compose tests from ever becoming idle. Still a single writer.
        mainDispatcher = Dispatchers.Default.limitedParallelism(1),
        ioDispatcher = Dispatchers.IO,
        onRefreshWidget = { widgetRefreshes++ },
        nowMillis = clock::millis
    )

    val viewModel = SideQuestsViewModel(
        repository = repository,
        timerManager = timerManager,
        preferences = preferences,
        backupFiles = files,
        refreshWidgets = { widgetRefreshes++ },
        clock = clock,
        ioDispatcher = Dispatchers.IO
    )

    fun close() = db.close()
}
