package dev.thoughtsky.app.ui.settings

import dev.thoughtsky.app.R
import dev.thoughtsky.app.ui.text
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import dev.thoughtsky.app.ui.trash.ConfirmDialog

/** Name of the file "Compartilhar dados do aplicativo" sends (ADV-01 AC 2). */
const val SETTINGS_FILE_NAME = "thoughtsky-configuracoes.json"

/**
 * "Avançado" (ADV-01): "Excluir dados do aplicativo" asks first and then
 * runs [onReset] (settings back to the defaults; the notes are not touched).
 */
@Composable
fun AdvancedSettingsScreen(onReset: () -> Unit, onBack: () -> Unit, onClose: () -> Unit) {
    val colors = ThoughtskyTheme.colors
    var confirming by rememberSaveable { mutableStateOf(false) }
    SettingsScaffold(SettingsSection.ADVANCED.title.text(), onBack, onClose) {
        SettingsGroup {
            ActionRow(stringResource(R.string.delete_app_data), colors.danger) { confirming = true }
        }
    }
    if (confirming) {
        ConfirmDialog(
            title = stringResource(R.string.delete_app_data_title),
            text = stringResource(R.string.delete_app_data_text),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                confirming = false
                onReset()
            },
            onDismiss = { confirming = false },
        )
    }
}

@Composable
internal fun ActionRow(label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().findable(label).heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(label, fontSize = 15.sp, color = color)
    }
}
