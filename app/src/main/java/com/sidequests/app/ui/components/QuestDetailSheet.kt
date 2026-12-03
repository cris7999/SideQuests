package com.sidequests.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sidequests.app.data.model.QuestEntity
import com.sidequests.app.data.model.QuestType
import com.sidequests.app.data.model.QuestWithStats

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestDetailSheet(
    item: QuestWithStats,
    onDismiss: () -> Unit,
    onUpdate: (QuestEntity) -> Unit,
    onIncrementModule: (Int) -> Unit,
    onDelete: () -> Unit
) {
    val quest = item.quest
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nextStep by remember(quest.id) { mutableStateOf(quest.nextStep) }
    var isPinned by remember(quest.id) { mutableStateOf(quest.isPinned) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = quest.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "${quest.type.label} · ${item.totalMinutes}m acumulados",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    onUpdate(quest.copy(nextStep = nextStep.trim(), isPinned = isPinned))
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
