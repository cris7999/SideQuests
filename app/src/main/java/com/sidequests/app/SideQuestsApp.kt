package com.sidequests.app

import android.app.Application
import com.sidequests.app.data.local.SideQuestsDatabase
import com.sidequests.app.data.repository.QuestRepository
import com.sidequests.app.timer.TimerManager
import com.sidequests.app.ui.theme.ThemePreferences

class SideQuestsApp : Application() {
    val database: SideQuestsDatabase by lazy { SideQuestsDatabase.getInstance(this) }
    val repository: QuestRepository by lazy { QuestRepository(database.questDao()) }
    val timerManager: TimerManager by lazy { TimerManager(this, repository) }
    val themePreferences: ThemePreferences by lazy { ThemePreferences(this) }
}
