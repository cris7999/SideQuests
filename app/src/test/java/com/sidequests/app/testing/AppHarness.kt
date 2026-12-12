package com.sidequests.app.testing

import com.sidequests.app.data.local.SideQuestsDatabase
import com.sidequests.app.data.repository.QuestRepository
import com.sidequests.app.timer.TimerManager
import com.sidequests.app.ui.viewmodel.SideQuestsViewModel
import kotlinx.coroutines.Dispatchers

/**
 * The app wired as in production, except for Android services: a real Room database
 * in memory, fake files, preferences and timer service, and a clock tests control.
 */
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
        mainDispatcher = Dispatchers.Main.immediate,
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
