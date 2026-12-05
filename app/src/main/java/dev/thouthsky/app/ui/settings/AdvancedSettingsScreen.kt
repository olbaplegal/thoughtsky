package dev.thouthsky.app.ui.settings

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
import dev.thouthsky.app.ui.theme.ThouthskyTheme
import dev.thouthsky.app.ui.trash.ConfirmDialog

const val SHARE_APP_DATA_LABEL = "Compartilhar dados do aplicativo"
const val DELETE_APP_DATA_LABEL = "Excluir dados do aplicativo"

/** Name of the file "Compartilhar dados do aplicativo" sends (ADV-01 AC 2). */
const val SETTINGS_FILE_NAME = "thouthsky-configuracoes.json"

/**
 * "Avançado" (ADV-01): [onShare] sends the settings; "Excluir dados do aplicativo" asks first and then
 * runs [onReset] (settings back to the defaults; the notes are not touched).
 */
@Composable
fun AdvancedSettingsScreen(onShare: () -> Unit, onReset: () -> Unit, onBack: () -> Unit, onClose: () -> Unit) {
    val colors = ThouthskyTheme.colors
    var confirming by rememberSaveable { mutableStateOf(false) }
    SettingsScaffold(SettingsSection.ADVANCED.title, onBack, onClose) {
        SettingsGroup {
            ActionRow(SHARE_APP_DATA_LABEL, colors.text, onShare)
            GroupDivider()
            ActionRow(DELETE_APP_DATA_LABEL, colors.danger) { confirming = true }
        }
    }
    if (confirming) {
        ConfirmDialog(
            title = "Excluir dados do aplicativo?",
            text = "Todas as configurações voltam ao padrão. As notas não mudam.",
            confirmLabel = "Excluir",
            onConfirm = {
                confirming = false
                onReset()
            },
            onDismiss = { confirming = false },
        )
    }
}

@Composable
private fun ActionRow(label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().findable(label).heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(label, fontSize = 15.sp, color = color)
    }
}
