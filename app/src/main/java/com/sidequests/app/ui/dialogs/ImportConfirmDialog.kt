package com.sidequests.app.ui.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.sidequests.core.backup.BackupSummary

/** Restoring a backup deletes everything first, so the user confirms it knowing what comes in. */
@Composable
fun ImportConfirmDialog(
    summary: BackupSummary,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Reemplazar todos tus datos?") },
        text = {
            Text(
                "Se borrarán tus SideQuests, sesiones y subtareas actuales y se cargarán " +
                    "${summary.quests} SideQuests, ${summary.sessions} sesiones y " +
                    "${summary.subTasks} subtareas de la copia. No se puede deshacer."
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Reemplazar", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
