package dev.thoughtsky.app.ui.settings

import dev.thoughtsky.app.R
import dev.thoughtsky.app.ui.text
import androidx.compose.ui.res.stringResource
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
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import kotlinx.coroutines.launch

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
    val colors = ThoughtskyTheme.colors
    Box(Modifier.fillMaxSize()) {
        SettingsScaffold(SettingsSection.IMPORT.title.text(), onBack, onClose) {
            SettingsGroup {
                SwitchRow(stringResource(R.string.import_file_name), settings.importUseFileName) { on ->
                    onUpdate { it.copy(importUseFileName = on) }
                }
                GroupDivider()
                SwitchRow(stringResource(R.string.import_accidental_tags), settings.importAvoidAccidentalTags) { on ->
                    onUpdate { it.copy(importAvoidAccidentalTags = on) }
                }
            }
            SettingsGroup {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .findable(stringResource(R.string.import_notes))
                        .heightIn(min = 52.dp)
                        .clickable(role = Role.Button) { onImport { message -> scope.launch { snackbarHostState.showSnackbar(message) } } }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(stringResource(R.string.import_notes), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                }
            }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}
