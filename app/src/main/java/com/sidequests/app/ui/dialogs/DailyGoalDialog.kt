package com.sidequests.app.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.sidequests.core.format.Durations
import com.sidequests.core.quest.DailyGoal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyGoalDialog(
    currentGoalMinutes: Int,
    onSelectGoal: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Objetivo diario") },
        text = {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DailyGoal.CHOICES.forEach { mins ->
                    FilterChip(
                        selected = currentGoalMinutes == mins,
                        onClick = { onSelectGoal(mins) },
                        label = { Text(Durations.minutes(mins)) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
