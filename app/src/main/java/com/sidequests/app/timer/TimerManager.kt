package com.sidequests.app.timer

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.sidequests.app.data.repository.QuestRepository
import com.sidequests.app.widget.SideQuestsWidget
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

class TimerManager(
    private val appContext: Context,
    private val repository: QuestRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow<ActiveTimerState?>(null)
    val state: StateFlow<ActiveTimerState?> = _state.asStateFlow()

    fun start(questId: Long, questTitle: String) {
        tickerJob?.cancel()
        _state.value = ActiveTimerState(
            questId = questId,
            questTitle = questTitle,
            elapsedSeconds = 0L,
            isRunning = true
        )
        startTicker()
        startService(questTitle)
    }

    fun togglePause() {
        val current = _state.value ?: return
        val nextRunning = !current.isRunning
        _state.value = current.copy(isRunning = nextRunning)
        if (nextRunning) {
            startTicker()
        } else {
            tickerJob?.cancel()
        }
    }

    fun stopAndSave() {
        val current = _state.value ?: return
        tickerJob?.cancel()
        _state.value = null
        stopService()

        val minutes = (current.elapsedSeconds / 60.0).roundToInt().coerceAtLeast(1)
        scope.launch(Dispatchers.IO) {
            repository.logSession(current.questId, minutes, note = "Timer")
            SideQuestsWidget.refreshAll(appContext)
        }
    }

    fun discard() {
        tickerJob?.cancel()
        _state.value = null
        stopService()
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

    private fun startService(questTitle: String) {
        val intent = Intent(appContext, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_START
            putExtra(TimerForegroundService.EXTRA_TITLE, questTitle)
        }
        ContextCompat.startForegroundService(appContext, intent)
    }

    private fun stopService() {
        val intent = Intent(appContext, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_STOP
        }
        appContext.stopService(intent)
    }
}
