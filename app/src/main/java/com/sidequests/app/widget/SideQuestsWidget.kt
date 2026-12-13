package com.sidequests.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.sidequests.app.MainActivity
import com.sidequests.app.SideQuestsApp
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.core.quest.QuestType
import com.sidequests.core.quest.QuickLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SideQuestsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val quests = withContext(Dispatchers.IO) {
            val app = context.applicationContext as SideQuestsApp
            app.repository.getActiveQuestsOnce().take(3)
        }

        provideContent {
            GlanceTheme {
                WidgetContent(quests)
            }
        }
    }

    @Composable
    private fun WidgetContent(quests: List<QuestEntity>) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .padding(14.dp)
        ) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SideQuests",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "Abrir",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            if (quests.isEmpty()) {
                Text(
                    text = "Añade una SideQuest en la app para verla aquí.",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                )
            } else {
                quests.forEach { quest ->
                    WidgetQuestRow(quest)
                    Spacer(modifier = GlanceModifier.height(6.dp))
                }
            }
        }
    }

    @Composable
    private fun WidgetQuestRow(quest: QuestEntity) {
        val quickMinutes = QuickLog.minutesFor(quest.type, quest.estimatedMinutes)
        val actionLabel = if (quest.type == QuestType.HABIT) "✓" else "+${quickMinutes}m"

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.surfaceVariant)
                .cornerRadius(12.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = quest.title,
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                if (quest.nextStep.isNotBlank()) {
                    Text(
                        text = quest.nextStep,
                        maxLines = 1,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    )
                }
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = actionLabel,
                modifier = GlanceModifier
                    .background(GlanceTheme.colors.primary)
                    .cornerRadius(8.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .clickable(
                        actionRunCallback<QuickLogActionCallback>(
                            actionParametersOf(
                                QuickLogActionCallback.QuestIdKey to quest.id,
                                QuickLogActionCallback.MinutesKey to quickMinutes
                            )
                        )
                    ),
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            runCatching { SideQuestsWidget().updateAll(context) }
        }
    }
}
