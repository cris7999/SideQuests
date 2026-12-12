package com.sidequests.app.timer

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.sidequests.app.data.repository.QuestRepository
import com.sidequests.core.timer.TimerSession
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
import kotlinx.coroutines.withContext

/** What the screens show of the running timer. */
data class ActiveTimerState(
    val questId: Long,
    val questTitle: String,
    val elapsedSeconds: Long,
    val isRunning: Boolean
)

/** Result of stopping a timer, once its session is logged. */
data class SavedTimerSession(val questId: Long, val minutes: Int, val logId: Long)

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

/**
 * The one timer of the app. Every change to it runs on [mainDispatcher], whoever calls
 * (screen, notification, quick settings tile), so there is a single writer.
 * Elapsed time comes from [TimerSession] and the wall clock, never from counting ticks.
 */
class TimerManager(
    private val repository: QuestRepository,
    private val serviceController: TimerServiceController,
    private val stateStore: TimerStateStore,
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val onRefreshWidget: suspend () -> Unit = {},
    private val nowMillis: () -> Long = System::currentTimeMillis
) {
    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private var tickerJob: Job? = null
    private var session: TimerSession? = null

    private val _state = MutableStateFlow<ActiveTimerState?>(null)
    val state: StateFlow<ActiveTimerState?> = _state.asStateFlow()

    init {
        scope.launch {
            stateStore.load()?.let { setSession(it) }
            stateStore.loadPending()?.let { logPending(it) }
        }
    }

    fun start(questId: Long, questTitle: String) = onMain {
        setSession(TimerSession.start(questId, questTitle, nowMillis()))
        serviceController.startForeground(questTitle)
    }

    fun togglePause() = onMain {
        session?.let { setSession(it.togglePause(nowMillis())) }
    }

    /**
     * Stops the timer and logs the session. The stopped session is written to [stateStore]
     * first, so a crash before the database write is retried on the next start, and the
     * repository write is idempotent, so a crash after it does not log twice.
     */
    fun stopAndSave(onSaved: suspend (SavedTimerSession) -> Unit = {}) = onMain {
        val current = session ?: return@onMain
        val now = nowMillis()
        val pending = PendingSave(current.questId, current.minutesToLog(now), stoppedAtMillis = now)
        stateStore.savePending(pending)
        setSession(null)
        serviceController.stopForeground()
        logPending(pending, onSaved)
    }

    fun discard() = onMain {
        if (session == null) return@onMain
        setSession(null)
        serviceController.stopForeground()
    }

    private fun logPending(pending: PendingSave, onSaved: suspend (SavedTimerSession) -> Unit = {}) {
        scope.launch {
            // Fails only when the quest was deleted meanwhile; then there is nothing to log.
            val logId = runCatching {
                withContext(ioDispatcher) {
                    repository.logSessionOnce(pending.questId, pending.minutes, pending.stoppedAtMillis, NOTE)
                }
            }.getOrNull()
            stateStore.clearPending()
            if (logId == null) return@launch
            withContext(ioDispatcher) { onRefreshWidget() }
            onSaved(SavedTimerSession(pending.questId, pending.minutes, logId))
        }
    }

    private fun setSession(next: TimerSession?) {
        session = next
        if (next == null) stateStore.clear() else stateStore.save(next)
        publish()
        tickerJob?.cancel()
        if (next?.isRunning == true) {
            tickerJob = scope.launch {
                while (true) {
                    delay(TICK_MILLIS)
                    publish()
                }
            }
        }
    }

    private fun publish() {
        _state.value = session?.let {
            ActiveTimerState(it.questId, it.questTitle, it.elapsedSeconds(nowMillis()), it.isRunning)
        }
    }

    private fun onMain(block: () -> Unit) {
        scope.launch { block() }
    }

    companion object {
        const val NOTE = "Timer"
        private const val TICK_MILLIS = 1000L
    }
}
