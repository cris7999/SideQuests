package com.sidequests.app.testing

import com.sidequests.app.data.backup.BackupFiles
import com.sidequests.app.ui.theme.AppThemeId
import com.sidequests.app.ui.theme.UserPreferences
import com.sidequests.core.quest.DailyGoal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** Waits, in real time, until [probe] returns a value. For work running on real threads. */
suspend fun <T : Any> eventually(timeoutMillis: Long = 5_000, probe: suspend () -> T?): T =
    withContext(Dispatchers.Default) {
        withTimeout(timeoutMillis) {
            var value = probe()
            while (value == null) {
                delay(10)
                value = probe()
            }
            value
        }
    }

class FakeBackupFiles : BackupFiles {
    val files = mutableMapOf<String, String>()
    override suspend fun read(location: String): String? = files[location]
    override suspend fun write(location: String, text: String): Boolean {
        files[location] = text
        return true
    }
}

class FakeUserPreferences : UserPreferences {
    override val selectedTheme = MutableStateFlow(AppThemeId.IOS_LIQUID)
    override val dailyGoalMinutes = MutableStateFlow(DailyGoal.DEFAULT_MINUTES)
    override fun setTheme(themeId: AppThemeId) {
        selectedTheme.value = themeId
    }
    override fun setDailyGoalMinutes(minutes: Int) {
        dailyGoalMinutes.value = DailyGoal.clamp(minutes)
    }
}
