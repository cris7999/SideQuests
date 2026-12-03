package com.sidequests.app.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _selectedTheme = MutableStateFlow(loadInitialTheme())
    val selectedTheme: StateFlow<AppThemeId> = _selectedTheme.asStateFlow()

    private val _dailyGoalMinutes = MutableStateFlow(loadDailyGoal())
    val dailyGoalMinutes: StateFlow<Int> = _dailyGoalMinutes.asStateFlow()

    fun setTheme(themeId: AppThemeId) {
        _selectedTheme.value = themeId
        prefs.edit().putString(KEY_THEME_ID, themeId.name).apply()
    }

    fun setDailyGoalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(10, 480)
        _dailyGoalMinutes.value = clamped
        prefs.edit().putInt(KEY_DAILY_GOAL_MINUTES, clamped).apply()
    }

    private fun loadInitialTheme(): AppThemeId {
        val savedName = prefs.getString(KEY_THEME_ID, null)
        return AppThemeId.entries.find { it.name == savedName } ?: AppThemeId.OBSIDIAN_INDIGO
    }

    private fun loadDailyGoal(): Int {
        return prefs.getInt(KEY_DAILY_GOAL_MINUTES, DEFAULT_DAILY_GOAL).coerceIn(10, 480)
    }

    companion object {
        private const val PREFS_NAME = "sidequests_theme_prefs"
        private const val KEY_THEME_ID = "selected_theme_id"
        private const val KEY_DAILY_GOAL_MINUTES = "daily_goal_minutes"
        private const val DEFAULT_DAILY_GOAL = 45
    }
}
