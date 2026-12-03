package com.sidequests.app.timer

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.sidequests.app.SideQuestsApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SideQuestTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val app = application as SideQuestsApp
        val timerManager = app.timerManager
        if (timerManager.state.value != null) {
            timerManager.stopAndSave()
            refreshTile()
        } else {
            scope.launch {
                val target = app.repository.getActiveQuestsOnce().firstOrNull()
                if (target != null) {
                    timerManager.start(target.id, target.title)
                }
                refreshTile()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val app = application as SideQuestsApp
        val activeTimer = app.timerManager.state.value

        tile.icon = Icon.createWithResource(this, android.R.drawable.ic_media_play)
        if (activeTimer != null) {
            tile.state = Tile.STATE_ACTIVE
            tile.label = "Parar Quest"
            tile.subtitle = activeTimer.questTitle
        } else {
            tile.state = Tile.STATE_INACTIVE
            tile.label = "SideQuest"
            tile.subtitle = "Iniciar timer"
        }
        tile.updateTile()
    }
}
