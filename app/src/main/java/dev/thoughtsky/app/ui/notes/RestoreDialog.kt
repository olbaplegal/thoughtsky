package dev.thoughtsky.app.ui.notes

import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme


/** Confirmation of "Restaurar backup" once a file was chosen (BKP-02 AC 2). */
@Composable
fun RestoreDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = ThoughtskyTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        text = { Text(stringResource(R.string.restore_question), color = colors.text) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.restore), color = colors.accent, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.text) }
        },
    )
}
