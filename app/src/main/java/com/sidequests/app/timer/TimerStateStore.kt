package com.sidequests.app.timer

import android.content.Context
import com.sidequests.core.timer.TimerSession

/** A stopped session whose log may not be in the database yet. */
data class PendingSave(val questId: Long, val minutes: Int, val stoppedAtMillis: Long)

/** Keeps the running timer, and a stopped session until it is logged, across process death. */
interface TimerStateStore {
    fun save(session: TimerSession)
    fun load(): TimerSession?
    fun clear()

    fun savePending(pending: PendingSave)
    fun loadPending(): PendingSave?
    fun clearPending()
}

class PrefsTimerStateStore(context: Context) : TimerStateStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun save(session: TimerSession) {
        prefs.edit()
            .putLong(KEY_QUEST_ID, session.questId)
            .putString(KEY_QUEST_TITLE, session.questTitle)
            .putLong(KEY_ACCUMULATED_SEC, session.accumulatedSeconds)
            .putLong(KEY_RESUMED_AT, session.resumedAtMillis ?: 0L)
            .putBoolean(KEY_IS_RUNNING, session.isRunning)
            .apply()
    }

    override fun load(): TimerSession? {
        val questId = prefs.getLong(KEY_QUEST_ID, -1L)
        if (questId <= 0L) return null
        val title = prefs.getString(KEY_QUEST_TITLE, null) ?: return null
        val isRunning = prefs.getBoolean(KEY_IS_RUNNING, false)
        return TimerSession(
            questId = questId,
            questTitle = title,
            accumulatedSeconds = prefs.getLong(KEY_ACCUMULATED_SEC, 0L),
            resumedAtMillis = if (isRunning) prefs.getLong(KEY_RESUMED_AT, 0L) else null
        )
    }

    override fun clear() {
        prefs.edit()
            .remove(KEY_QUEST_ID)
            .remove(KEY_QUEST_TITLE)
            .remove(KEY_ACCUMULATED_SEC)
            .remove(KEY_RESUMED_AT)
            .remove(KEY_IS_RUNNING)
            .apply()
    }

    // commit(), not apply(): the pending save must be on disk before the timer state is dropped.
    override fun savePending(pending: PendingSave) {
        prefs.edit()
            .putLong(KEY_PENDING_QUEST_ID, pending.questId)
            .putInt(KEY_PENDING_MINUTES, pending.minutes)
            .putLong(KEY_PENDING_STOPPED_AT, pending.stoppedAtMillis)
            .commit()
    }

    override fun loadPending(): PendingSave? {
        val questId = prefs.getLong(KEY_PENDING_QUEST_ID, -1L)
        if (questId <= 0L) return null
        return PendingSave(
            questId = questId,
            minutes = prefs.getInt(KEY_PENDING_MINUTES, 1),
            stoppedAtMillis = prefs.getLong(KEY_PENDING_STOPPED_AT, 0L)
        )
    }

    override fun clearPending() {
        prefs.edit()
            .remove(KEY_PENDING_QUEST_ID)
            .remove(KEY_PENDING_MINUTES)
            .remove(KEY_PENDING_STOPPED_AT)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "sidequests_timer_prefs"
        const val KEY_QUEST_ID = "quest_id"
        const val KEY_QUEST_TITLE = "quest_title"
        const val KEY_ACCUMULATED_SEC = "accumulated_sec"
        const val KEY_RESUMED_AT = "resumed_at"
        const val KEY_IS_RUNNING = "is_running"
        const val KEY_PENDING_QUEST_ID = "pending_quest_id"
        const val KEY_PENDING_MINUTES = "pending_minutes"
        const val KEY_PENDING_STOPPED_AT = "pending_stopped_at"
    }
}
