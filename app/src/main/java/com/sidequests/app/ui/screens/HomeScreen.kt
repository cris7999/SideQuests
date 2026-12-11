package com.sidequests.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.sidequests.app.data.model.EnergyLevel
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.QuestWithStats
import com.sidequests.app.timer.ActiveTimerState
import com.sidequests.app.ui.components.GlassBadge
import com.sidequests.app.ui.components.GlassButton
import com.sidequests.app.ui.components.GlassCard
import com.sidequests.app.ui.components.QuestCard
import com.sidequests.app.ui.viewmodel.SideQuestsUiState

@Composable
fun HomeScreen(
    state: SideQuestsUiState,
    onSelectGap: (Int?) -> Unit,
    onSelectEnergy: (EnergyLevel?) -> Unit = {},
    onPickRandom: () -> Unit,
    onQuickLog: (QuestEntity, Int) -> Unit,
    onStartTimer: (QuestEntity) -> Unit,
    onToggleTimerPause: () -> Unit,
    onStopAndSaveTimer: () -> Unit,
    onDiscardTimer: () -> Unit,
    onQuestClick: (QuestWithStats) -> Unit,
    onSeedSamples: () -> Unit,
    onOpenAddSheet: () -> Unit,
    onOpenThemePicker: () -> Unit = {},
    onEditDailyGoal: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "SideQuests",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.currentStreakDays > 0) {
                            GlassBadge(
                                text = "${state.currentStreakDays}d racha",
                                tinted = true
                            )
                        }
                        GlassButton(
                            onClick = onOpenThemePicker,
                            shape = CircleShape,
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Cambiar tema",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                val streakText = if (state.currentStreakDays > 0) {
                    " · ${state.currentStreakDays}d racha"
                } else {
                    ""
                }
                Text(
                    text = "Esta semana rescataste ${formatMinutes(state.weeklyRescuedMinutes)}$streakText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                val dailyProgress = (state.todayRescuedMinutes.toFloat() / state.dailyGoalMinutes.coerceAtLeast(1).toFloat())
                    .coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onEditDailyGoal)
                        .padding(vertical = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Hoy: ${state.todayRescuedMinutes}m / ${state.dailyGoalMinutes}m",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${(dailyProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { dailyProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }

        item {
            AnimatedVisibility(visible = state.activeTimer != null) {
                state.activeTimer?.let { timer ->
                    ActiveTimerBanner(
                        timer = timer,
                        onTogglePause = onToggleTimerPause,
                        onStopAndSave = onStopAndSaveTimer,
                        onDiscard = onDiscardTimer
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "¿Cuánto hueco tienes?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    GlassButton(
                        onClick = onPickRandom,
                        tinted = true,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Elige por mí",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val gaps = listOf(10 to "10m", 20 to "20m", 45 to "45m", 60 to "+1h")
                    items(gaps) { (mins, label) ->
                        val isSelected = state.selectedGapMinutes == mins
                        GlassButton(
                            onClick = { onSelectGap(mins) },
                            tinted = isSelected,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EnergyLevel.entries) { level ->
                        val isSelected = state.selectedEnergy == level
                        GlassButton(
                            onClick = { onSelectEnergy(level) },
                            tinted = isSelected,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = level.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        if (state.activeQuests.isEmpty()) {
            item {
                EmptyHomeCard(
                    onAddFirst = onOpenAddSheet,
                    onSeedSamples = onSeedSamples
                )
            }
        } else if (state.filteredHomeQuests.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Ninguna SideQuest encaja en este filtro",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Prueba a ampliar el tiempo o limpia el filtro.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        GlassButton(
                            onClick = {
                                if (state.selectedGapMinutes != null) onSelectGap(state.selectedGapMinutes)
                                if (state.selectedEnergy != null) onSelectEnergy(state.selectedEnergy)
                            },
                            tinted = true
                        ) {
                            Text("Ver todas", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        } else {
            items(state.filteredHomeQuests, key = { it.quest.id }) { item ->
                QuestCard(
                    item = item,
                    isHighlighted = state.pickedQuestId == item.quest.id,
                    isTimerActiveForThis = state.activeTimer?.questId == item.quest.id,
                    onQuickLog = { mins -> onQuickLog(item.quest, mins) },
                    onStartTimer = { onStartTimer(item.quest) },
                    onClick = { onQuestClick(item) }
                )
            }
        }
    }
}

@Composable
private fun ActiveTimerBanner(
    timer: ActiveTimerState,
    onTogglePause: () -> Unit,
    onStopAndSave: () -> Unit,
    onDiscard: () -> Unit
) {
    GlassCard(
        isHighlighted = true,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = timer.questTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formatSeconds(timer.elapsedSeconds),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onTogglePause) {
                Icon(
                    imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (timer.isRunning) "Pausar" else "Reanudar",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onStopAndSave) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = "Guardar sesión",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDiscard) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Descartar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyHomeCard(
    onAddFirst: () -> Unit,
    onSeedSamples: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Empieza a aprovechar tus huecos",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Crea tu primera SideQuest en 5 segundos o carga unos ejemplos para probar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(onClick = onAddFirst, tinted = true) {
                    Text(
                        text = "Nueva SideQuest",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                GlassButton(onClick = onSeedSamples) {
                    Text(
                        text = "Cargar ejemplos",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private fun formatMinutes(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

private fun formatSeconds(totalSeconds: Long): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}
