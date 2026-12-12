package com.sidequests.app.timer

import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.sidequests.app.SideQuestsApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SideQuestTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val app get() = application as SideQuestsApp
    private var listening: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        // The tile follows the timer, whoever changes it.
        listening?.cancel()
        listening = scope.launch { app.timerManager.state.collectLatest { refreshTile(it) } }
    }

    override fun onStopListening() {
        super.onStopListening()
        listening?.cancel()
        listening = null
    }

    override fun onClick() {
        super.onClick()
        val timerManager = app.timerManager
        if (timerManager.state.value != null) {
            timerManager.stopAndSave()
            return
        }
        scope.launch {
            val target = withContext(Dispatchers.IO) { app.repository.getActiveQuestsOnce().firstOrNull() }
            if (target != null) timerManager.start(target.id, target.title)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    private fun refreshTile(activeTimer: ActiveTimerState?) {
        val tile = qsTile ?: return
        tile.icon = Icon.createWithResource(this, android.R.drawable.ic_media_play)
        tile.state = if (activeTimer != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (activeTimer != null) "Parar Quest" else "SideQuest"
        // Subtitles exist from Android 10; on 8 and 9 setting one would crash the tile.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = activeTimer?.questTitle ?: "Iniciar timer"
        }
        tile.updateTile()
    }
}
