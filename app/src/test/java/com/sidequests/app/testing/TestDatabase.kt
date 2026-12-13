package com.sidequests.app.testing

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sidequests.app.data.local.SideQuestsDatabase
import com.sidequests.app.timer.PendingSave
import com.sidequests.app.timer.TimerServiceController
import com.sidequests.app.timer.TimerStateStore
import com.sidequests.core.timer.TimerSession
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** A real Room database in memory. Use from Robolectric tests. */
fun inMemoryDatabase(): SideQuestsDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), SideQuestsDatabase::class.java)
        .allowMainThreadQueries()
        .build()

/** A clock tests can move forward. Starts on Friday 2026-12-11 at 18:00 UTC. */
class MutableClock(
    var instant: Instant = Instant.parse("2026-12-11T18:00:00Z"),
    private val zone: ZoneId = ZoneOffset.UTC
) : Clock() {
    override fun getZone(): ZoneId = zone
    override fun withZone(zone: ZoneId): Clock = MutableClock(instant, zone)
    override fun instant(): Instant = instant
    fun advanceSeconds(seconds: Long) {
        instant = instant.plusSeconds(seconds)
    }
}

class InMemoryTimerStateStore : TimerStateStore {
    var session: TimerSession? = null
    var pending: PendingSave? = null
    override fun save(session: TimerSession) {
        this.session = session
    }
    override fun load(): TimerSession? = session
    override fun clear() {
        session = null
    }
    override fun savePending(pending: PendingSave) {
        this.pending = pending
    }
    override fun loadPending(): PendingSave? = pending
    override fun clearPending() {
        pending = null
    }
}

class RecordingServiceController : TimerServiceController {
    val started = mutableListOf<String>()
    var stoppedCount = 0
    override fun startForeground(questTitle: String) {
        started += questTitle
    }
    override fun stopForeground() {
        stoppedCount++
    }
}
