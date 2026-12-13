package com.sidequests.app.timer

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sidequests.core.timer.TimerSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PrefsTimerStateStoreTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `a running session survives a new store instance`() {
        val session = TimerSession(questId = 4, questTitle = "AWS", accumulatedSeconds = 30, resumedAtMillis = 9_000)
        PrefsTimerStateStore(context).save(session)
        assertEquals(session, PrefsTimerStateStore(context).load())
    }

    @Test
    fun `a paused session loads without a resume time`() {
        val session = TimerSession(questId = 4, questTitle = "AWS", accumulatedSeconds = 30, resumedAtMillis = null)
        PrefsTimerStateStore(context).save(session)
        assertEquals(session, PrefsTimerStateStore(context).load())
    }

    @Test
    fun `nothing saved loads as nothing`() {
        val store = PrefsTimerStateStore(context)
        assertNull(store.load())
        assertNull(store.loadPending())
    }

    @Test
    fun `clearing the session keeps a pending save`() {
        val store = PrefsTimerStateStore(context)
        store.save(TimerSession(1, "A", 0, 1_000))
        store.savePending(PendingSave(questId = 1, minutes = 3, stoppedAtMillis = 2_000))

        store.clear()

        assertNull(store.load())
        assertEquals(PendingSave(1, 3, 2_000), PrefsTimerStateStore(context).loadPending())
    }

    @Test
    fun `clearing the pending save keeps the session`() {
        val store = PrefsTimerStateStore(context)
        val session = TimerSession(1, "A", 0, 1_000)
        store.save(session)
        store.savePending(PendingSave(1, 3, 2_000))

        store.clearPending()

        assertNull(store.loadPending())
        assertEquals(session, store.load())
    }

    @Test
    fun `reads what the previous release wrote`() {
        context.getSharedPreferences("sidequests_timer_prefs", Context.MODE_PRIVATE).edit()
            .putLong("quest_id", 8)
            .putString("quest_title", "Legado")
            .putLong("accumulated_sec", 120)
            .putLong("resumed_at", 50_000)
            .putBoolean("is_running", true)
            .commit()

        assertEquals(TimerSession(8, "Legado", 120, 50_000), PrefsTimerStateStore(context).load())
    }
}
