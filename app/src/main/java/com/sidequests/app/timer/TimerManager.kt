package com.sidequests.app.timer

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.sidequests.app.data.repository.QuestRepository
import com.sidequests.app.widget.SideQuestsWidget
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class ActiveTimerState(
    val questId: Long,
    val questTitle: String,
    val elapsedSeconds: Long,
    val isRunning: Boolean
)

data class PersistedTimerSnapshot(
    val questId: Long,
    val questTitle: String,
    val accumulatedSeconds: Long,
    val lastResumedAtMillis: Long,
    val isRunning: Boolean
)

interface TimerStateStore {
    fun save(snapshot: PersistedTimerSnapshot)
    fun load(): PersistedTimerSnapshot?
    fun clear()
}

class PrefsTimerStateStore(context: Context) : TimerStateStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun save(snapshot: PersistedTimerSnapshot) {
        prefs.edit()
            .putLong(KEY_QUEST_ID, snapshot.questId)
            .putString(KEY_QUEST_TITLE, snapshot.questTitle)
            .putLong(KEY_ACCUMULATED_SEC, snapshot.accumulatedSeconds)
            .putLong(KEY_RESUMED_AT, snapshot.lastResumedAtMillis)
            .putBoolean(KEY_IS_RUNNING, snapshot.isRunning)
            .apply()
    }

    override fun load(): PersistedTimerSnapshot? {
        val questId = prefs.getLong(KEY_QUEST_ID, -1L)
        if (questId <= 0L) return null
        val title = prefs.getString(KEY_QUEST_TITLE, null) ?: return null
        return PersistedTimerSnapshot(
            questId = questId,
            questTitle = title,
            accumulatedSeconds = prefs.getLong(KEY_ACCUMULATED_SEC, 0L),
            lastResumedAtMillis = prefs.getLong(KEY_RESUMED_AT, System.currentTimeMillis()),
            isRunning = prefs.getBoolean(KEY_IS_RUNNING, false)
        )
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "sidequests_timer_prefs"
        private const val KEY_QUEST_ID = "quest_id"
        private const val KEY_QUEST_TITLE = "quest_title"
        private const val KEY_ACCUMULATED_SEC = "accumulated_sec"
        private const val KEY_RESUMED_AT = "resumed_at"
        private const val KEY_IS_RUNNING = "is_running"
    }
}

class InMemoryTimerStateStore : TimerStateStore {
    private var snapshot: PersistedTimerSnapshot? = null
    override fun save(snapshot: PersistedTimerSnapshot) {
        this.snapshot = snapshot
    }
    override fun load(): PersistedTimerSnapshot? = snapshot
    override fun clear() {
        snapshot = null
    }
}

interface TimerServiceController {
    fun startForeground(questTitle: String)
    fun stopForeground()
}

class AndroidTimerServiceController(private val appContext: Context) : TimerServiceController {
    override fun startForeground(questTitle: String) {
        val intent = Intent(appContext, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_START
            putExtra(TimerForegroundService.EXTRA_TITLE, questTitle)
        }
        ContextCompat.startForegroundService(appContext, intent)
    }

    override fun stopForeground() {
        val intent = Intent(appContext, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_STOP
        }
        appContext.stopService(intent)
    }
}

class TimerManager(
    private val appContext: Context,
    private val repository: QuestRepository,
    private val serviceController: TimerServiceController = AndroidTimerServiceController(appContext),
    private val stateStore: TimerStateStore = PrefsTimerStateStore(appContext),
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val onRefreshWidget: suspend () -> Unit = { SideQuestsWidget.refreshAll(appContext) },
    private val nowMillisProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow<ActiveTimerState?>(null)
    val state: StateFlow<ActiveTimerState?> = _state.asStateFlow()

    init {
        restoreIfPresent()
    }

    private fun restoreIfPresent() {
        val saved = stateStore.load() ?: return
        val extraSec = if (saved.isRunning) {
            ((nowMillisProvider() - saved.lastResumedAtMillis) / 1000L).coerceAtLeast(0L)
        } else {
            0L
        }
        _state.value = ActiveTimerState(
            questId = saved.questId,
            questTitle = saved.questTitle,
            elapsedSeconds = saved.accumulatedSeconds + extraSec,
            isRunning = saved.isRunning
        )
        if (saved.isRunning) {
            startTicker()
        }
    }

    fun start(questId: Long, questTitle: String) {
        tickerJob?.cancel()
        val now = nowMillisProvider()
        _state.value = ActiveTimerState(
            questId = questId,
            questTitle = questTitle,
            elapsedSeconds = 0L,
            isRunning = true
        )
        stateStore.save(
            PersistedTimerSnapshot(
                questId = questId,
                questTitle = questTitle,
                accumulatedSeconds = 0L,
                lastResumedAtMillis = now,
                isRunning = true
            )
        )
        startTicker()
        serviceController.startForeground(questTitle)
    }

    fun togglePause() {
        val current = _state.value ?: return
        val nextRunning = !current.isRunning
        _state.value = current.copy(isRunning = nextRunning)
        stateStore.save(
            PersistedTimerSnapshot(
                questId = current.questId,
                questTitle = current.questTitle,
                accumulatedSeconds = current.elapsedSeconds,
                lastResumedAtMillis = nowMillisProvider(),
                isRunning = nextRunning
            )
        )
        if (nextRunning) {
            startTicker()
        } else {
            tickerJob?.cancel()
        }
    }

    fun stopAndSave(onSaved: suspend (Long?) -> Unit = {}) {
        val current = _state.value ?: return
        tickerJob?.cancel()
        _state.value = null
        stateStore.clear()
        serviceController.stopForeground()

        val minutes = (current.elapsedSeconds / 60.0).roundToInt().coerceAtLeast(1)
        scope.launch(ioDispatcher) {
            val logId = repository.logSession(current.questId, minutes, note = "Timer")
            onRefreshWidget()
            onSaved(logId)
        }
    }

    fun discard() {
        tickerJob?.cancel()
        _state.value = null
        stateStore.clear()
        serviceController.stopForeground()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val current = _state.value
                if (current != null && current.isRunning) {
                    _state.value = current.copy(elapsedSeconds = current.elapsedSeconds + 1L)
                }
            }
        }
    }
}
