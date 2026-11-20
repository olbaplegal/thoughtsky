package dev.thouthsky.app.ui.trash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.domain.Note
import dev.thouthsky.app.ui.notes.CircleIconButton
import dev.thouthsky.app.ui.LocalSettings
import dev.thouthsky.app.ui.theme.family
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val TRASH_NOTE_TEXT_TAG = "trash_note_text"

/** A trashed note, read only, with "Restaurar" and "Apagar para sempre" (confirmed). */
@Composable
fun TrashNoteScreen(
    note: Note?,
    onBack: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
) {
    val colors = ThouthskyTheme.colors
    val settings = LocalSettings.current
    var confirming by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        containerColor = colors.background,
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleIconButton(ThouthskyIcons.Back, "Voltar", onBack)
                Text(
                    "Na lixeira",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                )
            }
        },
        bottomBar = {
            if (note != null) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { confirming = true }, modifier = Modifier.height(48.dp)) {
                        Text("Apagar para sempre", color = colors.danger, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = onRestore, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(48.dp)) {
                        Text("Restaurar", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
    ) { padding ->
        if (note != null) {
            SelectionContainer(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
                Text(
                    note.text,
                    // The note typography of the settings, as in the editor.
                    fontFamily = settings.font.family(),
                    fontSize = settings.fontSize.sp,
                    lineHeight = (settings.fontSize * settings.lineHeight).sp,
                    color = colors.text,
                    modifier = Modifier.padding(horizontal = settings.margin.dp, vertical = 8.dp).testTag(TRASH_NOTE_TEXT_TAG),
                )
            }
        }
    }
    if (confirming) {
        ConfirmDialog(
            title = "Apagar para sempre?",
            text = "O arquivo da nota será excluído e não poderá ser recuperado.",
            confirmLabel = "Apagar",
            onConfirm = {
                confirming = false
                onDeleteForever()
            },
            onDismiss = { confirming = false },
        )
    }
}
