package com.sidequests.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.sidequests.app.SideQuestsApp
import com.sidequests.core.quest.QuickLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class QuickLogActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val questId = parameters[QuestIdKey] ?: return
        val minutes = parameters[MinutesKey] ?: QuickLog.DEFAULT_MINUTES

        withContext(Dispatchers.IO) {
            val app = context.applicationContext as SideQuestsApp
            app.repository.logSession(questId, minutes, note = "Widget")
        }
        SideQuestsWidget.refreshAll(context)
    }

    companion object {
        val QuestIdKey = ActionParameters.Key<Long>("quest_id")
        val MinutesKey = ActionParameters.Key<Int>("minutes")
    }
}
