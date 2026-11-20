package dev.thouthsky.app.ui.notes

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val RESTORE_QUESTION = "Restaurar o backup? As notas atuais são mantidas."

/** Confirmation of "Restaurar backup" once a file was chosen (BKP-02 AC 2). */
@Composable
fun RestoreDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = ThouthskyTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        text = { Text(RESTORE_QUESTION, color = colors.text) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Restaurar", color = colors.accent, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = colors.text) }
        },
    )
}
