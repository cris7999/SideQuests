package com.sidequests.app.ui.theme

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserPreferencesTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `defaults are the liquid theme and a 45 minute goal`() {
        val prefs = SharedPrefsUserPreferences(context)
        assertEquals(AppThemeId.IOS_LIQUID, prefs.selectedTheme.value)
        assertEquals(45, prefs.dailyGoalMinutes.value)
    }

    @Test
    fun `choices are remembered by the next instance`() {
        SharedPrefsUserPreferences(context).apply {
            setTheme(AppThemeId.PASTEL_MATCHA)
            setDailyGoalMinutes(90)
        }
        val reloaded = SharedPrefsUserPreferences(context)
        assertEquals(AppThemeId.PASTEL_MATCHA, reloaded.selectedTheme.value)
        assertEquals(90, reloaded.dailyGoalMinutes.value)
    }

    @Test
    fun `daily goal is kept between 10 minutes and 8 hours`() {
        val prefs = SharedPrefsUserPreferences(context)
        prefs.setDailyGoalMinutes(1)
        assertEquals(10, prefs.dailyGoalMinutes.value)
        prefs.setDailyGoalMinutes(10_000)
        assertEquals(480, SharedPrefsUserPreferences(context).dailyGoalMinutes.value)
    }

    @Test
    fun `an unknown saved theme falls back to the default`() {
        context.getSharedPreferences("sidequests_theme_prefs", Context.MODE_PRIVATE).edit()
            .putString("selected_theme_id", "REMOVED_THEME").commit()
        assertEquals(AppThemeId.IOS_LIQUID, SharedPrefsUserPreferences(context).selectedTheme.value)
    }
}
