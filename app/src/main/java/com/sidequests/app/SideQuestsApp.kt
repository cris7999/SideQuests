package com.sidequests.app

import android.app.Application
import com.sidequests.app.data.local.SideQuestsDatabase
import com.sidequests.app.data.repository.QuestRepository
import com.sidequests.app.timer.AndroidTimerServiceController
import com.sidequests.app.timer.PrefsTimerStateStore
import com.sidequests.app.timer.TimerManager
import com.sidequests.app.ui.theme.SharedPrefsUserPreferences
import com.sidequests.app.ui.theme.UserPreferences
import com.sidequests.app.widget.SideQuestsWidget

/** Builds the app's single instances. Nothing else reaches for Android singletons. */
class SideQuestsApp : Application() {
    val database: SideQuestsDatabase by lazy { SideQuestsDatabase.getInstance(this) }
    val repository: QuestRepository by lazy { QuestRepository(database.questDao()) }
    val timerManager: TimerManager by lazy {
        TimerManager(
            repository = repository,
            serviceController = AndroidTimerServiceController(this),
            stateStore = PrefsTimerStateStore(this),
            onRefreshWidget = ::refreshWidgets
        )
    }
    val userPreferences: UserPreferences by lazy { SharedPrefsUserPreferences(this) }

    suspend fun refreshWidgets() = SideQuestsWidget.refreshAll(this)
}
