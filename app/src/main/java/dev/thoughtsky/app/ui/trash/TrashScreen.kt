package dev.thoughtsky.app.ui.trash

import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val TRASH_LIST_TAG = "trash_list"
const val NIGHT_SKY_TAG = "night_sky"

/** Confirmation for an action that cannot be undone; [text] is left out when null. */
@Composable
fun ConfirmDialog(title: String, text: String?, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = ThoughtskyTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(title, fontWeight = FontWeight.SemiBold, color = colors.text) },
        text = text?.let { { Text(it, color = colors.secondary) } },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel, color = colors.danger, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.text) }
        },
    )
}

/** The empty trash (VIS-04 AC 6): the night sky and one line of text. */
@Composable
fun EmptyTrash(modifier: Modifier) {
    val colors = ThoughtskyTheme.colors
    Column(
        modifier.fillMaxSize().padding(bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.Bottom),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NightSky(lineColor = colors.syntax, moonColor = colors.accent, modifier = Modifier.fillMaxWidth().weight(1f, fill = false).testTag(NIGHT_SKY_TAG))
        Text(stringResource(R.string.empty_trash_message), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
    }
}
