package com.sidequests.app.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sidequests.app.ui.viewmodel.PostTimerPrompt
import com.sidequests.core.quest.Motivation
import com.sidequests.core.quest.tracksNextStep
import kotlin.math.roundToInt

private const val DEFAULT_MOTIVATION = 7f

/** Asks how the session felt and, for projects and certifications, what comes next. */
@Composable
fun PostTimerDialog(
    prompt: PostTimerPrompt,
    onSave: (motivation: Int, nextStep: String) -> Unit,
    onDismiss: () -> Unit
) {
    var nextStepText by remember(prompt.quest.id) { mutableStateOf(prompt.quest.nextStep) }
    var motivationValue by remember(prompt.quest.id, prompt.logId) { mutableFloatStateOf(DEFAULT_MOTIVATION) }
    val motivationScore = Motivation.clamped(motivationValue.roundToInt()).value
    val scale = Motivation.RANGE

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sesión guardada (+${prompt.savedMinutes}m)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Motivación (${scale.first}–${scale.last})", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "$motivationScore / ${scale.last}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = motivationValue,
                    onValueChange = { motivationValue = it },
                    valueRange = scale.first.toFloat()..scale.last.toFloat(),
                    steps = scale.last - scale.first - 1
                )
                if (prompt.quest.type.tracksNextStep) {
                    Text(
                        text = "¿Cuál es el próximo paso para ${prompt.quest.title}?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = nextStepText,
                        onValueChange = { nextStepText = it },
                        placeholder = { Text("Ej: Revisar módulo 5...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(motivationScore, nextStepText) }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Omitir") }
        }
    )
}
