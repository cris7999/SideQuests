package com.sidequests.app.ui.theme

import android.content.Context
import com.sidequests.core.quest.DailyGoal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Settings the user picks: the theme and the daily goal of rescued minutes. */
interface UserPreferences {
    val selectedTheme: StateFlow<AppThemeId>
    val dailyGoalMinutes: StateFlow<Int>
    fun setTheme(themeId: AppThemeId)
    fun setDailyGoalMinutes(minutes: Int)
}

class SharedPrefsUserPreferences(context: Context) : UserPreferences {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _selectedTheme = MutableStateFlow(loadInitialTheme())
    override val selectedTheme: StateFlow<AppThemeId> = _selectedTheme.asStateFlow()

    private val _dailyGoalMinutes = MutableStateFlow(DailyGoal.clamp(prefs.getInt(KEY_DAILY_GOAL_MINUTES, DailyGoal.DEFAULT_MINUTES)))
    override val dailyGoalMinutes: StateFlow<Int> = _dailyGoalMinutes.asStateFlow()

    override fun setTheme(themeId: AppThemeId) {
        _selectedTheme.value = themeId
        prefs.edit().putString(KEY_THEME_ID, themeId.name).apply()
    }

    override fun setDailyGoalMinutes(minutes: Int) {
        val clamped = DailyGoal.clamp(minutes)
        _dailyGoalMinutes.value = clamped
        prefs.edit().putInt(KEY_DAILY_GOAL_MINUTES, clamped).apply()
    }

    private fun loadInitialTheme(): AppThemeId {
        val savedName = prefs.getString(KEY_THEME_ID, null)
        return AppThemeId.entries.find { it.name == savedName } ?: AppThemeId.IOS_LIQUID
    }

    private companion object {
        // Kept from the first release so existing settings still load.
        const val PREFS_NAME = "sidequests_theme_prefs"
        const val KEY_THEME_ID = "selected_theme_id"
        const val KEY_DAILY_GOAL_MINUTES = "daily_goal_minutes"
    }
}
