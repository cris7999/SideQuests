package com.sidequests.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.sidequests.app.data.model.EnergyLevel
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.QuestType
import com.sidequests.app.data.model.QuestWithStats
import com.sidequests.app.data.model.SubTaskEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuestDetailSheet(
    item: QuestWithStats,
    onDismiss: () -> Unit,
    onUpdate: (QuestEntity) -> Unit,
    onIncrementModule: (Int) -> Unit,
    onAddSubTask: (String) -> Unit = {},
    onToggleSubTask: (SubTaskEntity) -> Unit = {},
    onDeleteSubTask: (SubTaskEntity) -> Unit = {},
    onDeleteLog: (Long) -> Unit = {},
    onDelete: () -> Unit
) {
    val quest = item.quest
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(quest.id, quest.title) { mutableStateOf(quest.title) }
    var nextStep by remember(quest.id, quest.nextStep) { mutableStateOf(quest.nextStep) }
    var estimatedMinutes by remember(quest.id, quest.estimatedMinutes) { mutableIntStateOf(quest.estimatedMinutes) }
    var energyLevel by remember(quest.id, quest.energyLevel) { mutableStateOf(quest.energyLevel) }
    var weeklyGoalText by remember(quest.id, quest.weeklyGoalMinutes, quest.weeklyGoalDays) {
        mutableStateOf(
            if (quest.type == QuestType.HABIT) quest.weeklyGoalDays.toString()
            else quest.weeklyGoalMinutes.toString()
        )
    }
    var isPinned by remember(quest.id, quest.isPinned) { mutableStateOf(quest.isPinned) }
    var newSubTaskTitle by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = quest.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            val avgMotText = item.averageMotivation?.let {
                " · Motivación media: ${String.format("%.1f", it)}/10"
            } ?: ""
            Text(
                text = "${quest.type.label} · ${item.totalMinutes}m acumulados$avgMotText",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Column {
                Text(
                    text = "Hueco mínimo recomendado",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 15, 20, 30, 45).forEach { mins ->
                        FilterChip(
                            selected = estimatedMinutes == mins,
                            onClick = { estimatedMinutes = mins },
                            label = { Text("${mins}m") }
                        )
                    }
                }
            }

            Column {
                Text(
                    text = "Energía requerida",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EnergyLevel.entries.forEach { level ->
                        FilterChip(
                            selected = energyLevel == level,
                            onClick = { energyLevel = level },
                            label = { Text(level.label) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = weeklyGoalText,
                onValueChange = { weeklyGoalText = it.filter(Char::isDigit) },
                label = {
                    Text(
                        if (quest.type == QuestType.HABIT) "Meta semanal (días/semana)"
                        else "Meta semanal (minutos)"
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            if (quest.type != QuestType.HABIT) {
                OutlinedTextField(
                    value = nextStep,
                    onValueChange = { nextStep = it },
                    label = { Text("Próximo paso") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Text(
                    text = "Mini-checklist",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                item.subTasks.forEach { subTask ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = subTask.isDone,
                            onCheckedChange = { onToggleSubTask(subTask) }
                        )
                        Text(
                            text = subTask.title,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (subTask.isDone) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (subTask.isDone) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onDeleteSubTask(subTask) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Eliminar subtarea",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newSubTaskTitle,
                        onValueChange = { newSubTaskTitle = it },
                        placeholder = { Text("Añadir micro-tarea...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    FilledTonalButton(
                        onClick = {
                            if (newSubTaskTitle.isNotBlank()) {
                                onAddSubTask(newSubTaskTitle)
                                newSubTaskTitle = ""
                            }
                        },
                        enabled = newSubTaskTitle.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Añadir",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (quest.type == QuestType.CERTIFICATION && quest.totalModules > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Módulos: ${quest.completedModules}/${quest.totalModules}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onIncrementModule(-1) }) { Text("-1") }
                        FilledTonalButton(onClick = { onIncrementModule(1) }) { Text("+1") }
                    }
                }
            }

            if (item.recentLogs.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text(
                    text = "Últimas sesiones",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val formatter = remember {
                    DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault())
                }
                item.recentLogs.forEach { log ->
                    val motText = log.motivation?.let { " · $it/10" } ?: ""
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "+${log.minutes}m$motText · ${formatter.format(Instant.ofEpochMilli(log.timestampMillis))}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = { onDeleteLog(log.id) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Borrar sesión",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Fijar arriba y en el widget", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = isPinned,
                    onCheckedChange = { isPinned = it }
                )
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim().ifBlank { quest.title }
                    val parsedGoal = weeklyGoalText.toIntOrNull()
                    onUpdate(
                        quest.copy(
                            title = cleanTitle,
                            nextStep = nextStep.trim(),
                            estimatedMinutes = estimatedMinutes,
                            energyLevel = energyLevel,
                            weeklyGoalMinutes = if (quest.type == QuestType.HABIT) quest.weeklyGoalMinutes
                            else (parsedGoal ?: quest.weeklyGoalMinutes).coerceAtLeast(10),
                            weeklyGoalDays = if (quest.type == QuestType.HABIT) (parsedGoal ?: quest.weeklyGoalDays).coerceIn(1, 7)
                            else quest.weeklyGoalDays,
                            isPinned = isPinned
                        )
                    )
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("Guardar cambios")
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = {
                        onUpdate(quest.copy(isArchived = !quest.isArchived))
                        onDismiss()
                    }
                ) {
                    Text(if (quest.isArchived) "Desarchivar" else "Archivar")
                }

                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    }
                ) {
                    Text(
                        text = "Eliminar",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
