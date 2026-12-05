package dev.thouthsky.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.ui.theme.ThouthskyTheme
import kotlinx.coroutines.launch

const val IMPORT_NOTES_LABEL = "Importar notas"

/**
 * "Importação" (IMP-01 AC 7, photo 9): the two import switches (off by default) and "Importar notas",
 * which runs [onImport]; its message shows here and the person stays on this screen.
 */
@Composable
fun ImportSettingsScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onImport: (show: (String) -> Unit) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val colors = ThouthskyTheme.colors
    Box(Modifier.fillMaxSize()) {
        SettingsScaffold(SettingsSection.IMPORT.title, onBack, onClose) {
            SettingsGroup {
                SwitchRow(IMPORT_FILE_NAME_LABEL, settings.importUseFileName) { on ->
                    onUpdate { it.copy(importUseFileName = on) }
                }
                GroupDivider()
                SwitchRow(IMPORT_ACCIDENTAL_TAGS_LABEL, settings.importAvoidAccidentalTags) { on ->
                    onUpdate { it.copy(importAvoidAccidentalTags = on) }
                }
            }
            SettingsGroup {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .findable(IMPORT_NOTES_LABEL)
                        .heightIn(min = 52.dp)
                        .clickable(role = Role.Button) { onImport { message -> scope.launch { snackbarHostState.showSnackbar(message) } } }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(IMPORT_NOTES_LABEL, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                }
            }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}
