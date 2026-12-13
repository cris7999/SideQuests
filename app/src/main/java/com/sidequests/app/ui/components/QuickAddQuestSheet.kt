package com.sidequests.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sidequests.core.quest.EnergyLevel
import com.sidequests.core.quest.QuestType
import com.sidequests.core.quest.QuestPlan
import com.sidequests.app.data.model.NewQuestForm

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddQuestSheet(
    onDismiss: () -> Unit,
    onCreate: (NewQuestForm) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(QuestType.PROJECT) }
    var showMoreOptions by remember { mutableStateOf(false) }

    var category by remember { mutableStateOf("") }
    var nextStep by remember { mutableStateOf("") }
    var estimatedMinutes by remember { mutableIntStateOf(15) }
    var energyLevel by remember { mutableStateOf(EnergyLevel.MEDIUM) }
    var weeklyGoalMinutesText by remember { mutableStateOf("60") }
    var weeklyGoalDaysText by remember { mutableStateOf("3") }
    var totalModulesText by remember { mutableStateOf("0") }
    var examDaysText by remember { mutableStateOf("") }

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
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Nueva SideQuest",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nombre") },
                placeholder = { Text("Ej: Certificación AWS, Leer 10 pág...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Tipo",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuestType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(onClick = { showMoreOptions = !showMoreOptions }) {
                Text(if (showMoreOptions) "Ocultar opciones" else "Más opciones (hueco, meta, próximo paso)")
            }

            AnimatedVisibility(visible = showMoreOptions) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (selectedType != QuestType.HABIT) {
                        OutlinedTextField(
                            value = nextStep,
                            onValueChange = { nextStep = it },
                            label = { Text("Próximo paso concreto") },
                            placeholder = { Text("Ej: Terminar módulo de redes") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Categoría (opcional)") },
                        placeholder = { Text("Tech, Idiomas, Salud...") },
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

                    if (selectedType == QuestType.HABIT) {
                        OutlinedTextField(
                            value = weeklyGoalDaysText,
                            onValueChange = { weeklyGoalDaysText = it.filter(Char::isDigit) },
                            label = { Text("Meta semanal (días/semana)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else {
                        OutlinedTextField(
                            value = weeklyGoalMinutesText,
                            onValueChange = { weeklyGoalMinutesText = it.filter(Char::isDigit) },
                            label = { Text("Meta semanal (minutos)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    if (selectedType == QuestType.CERTIFICATION) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = totalModulesText,
                                onValueChange = { totalModulesText = it.filter(Char::isDigit) },
                                label = { Text("Total módulos") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = examDaysText,
                                onValueChange = { examDaysText = it.filter(Char::isDigit) },
                                label = { Text("Examen en (días)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    onCreate(
                        NewQuestForm(
                            title = title,
                            type = selectedType,
                            category = category,
                            nextStep = nextStep,
                            estimatedMinutes = estimatedMinutes,
                            energyLevel = energyLevel,
                            // Out of range numbers are pulled back in by QuestPlan, in one place.
                            weeklyGoalMinutes = weeklyGoalMinutesText.toIntOrNull() ?: QuestPlan.DEFAULT_WEEKLY_GOAL_MINUTES,
                            weeklyGoalDays = weeklyGoalDaysText.toIntOrNull() ?: QuestPlan.DEFAULT_WEEKLY_GOAL_DAYS,
                            totalModules = totalModulesText.toIntOrNull() ?: 0,
                            examDaysFromNow = examDaysText.toIntOrNull()
                        )
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Crear SideQuest")
            }
        }
    }
}
