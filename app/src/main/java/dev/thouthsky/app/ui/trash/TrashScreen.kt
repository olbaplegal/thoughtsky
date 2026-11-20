package dev.thouthsky.app.ui.trash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.domain.Note
import dev.thouthsky.app.domain.NoteMeta
import dev.thouthsky.app.domain.TRASH_PREFIX
import dev.thouthsky.app.platform.Authenticator
import dev.thouthsky.app.platform.LockSession
import dev.thouthsky.app.ui.notes.CircleIconButton
import dev.thouthsky.app.ui.notes.NO_CREDENTIAL_MESSAGE
import dev.thouthsky.app.ui.notes.NoteItem
import dev.thouthsky.app.ui.notes.UNLOCK_PROMPT_TITLE
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme
import kotlinx.coroutines.launch

const val TRASH_LIST_TAG = "trash_list"

/**
 * Notes in `.lixeira/`, with "Esvaziar lixeira" (confirmed) and the night sky when empty.
 * A locked note (keyed `.lixeira/<name>` in [meta]) shows the lock and "Nota bloqueada", and
 * opens only after biometrics/PIN (unless still unlocked in [lockSession]), which unlocks it there.
 */
@Composable
fun TrashScreen(
    trash: List<Note>,
    meta: NoteMeta,
    onBack: () -> Unit,
    onOpenNote: (fileName: String) -> Unit,
    onEmptyTrash: () -> Unit,
    authenticator: Authenticator,
    lockSession: LockSession,
    now: Long = System.currentTimeMillis(),
) {
    val colors = ThouthskyTheme.colors
    var confirming by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun open(fileName: String) {
        val key = TRASH_PREFIX + fileName
        // Still unlocked in this session (left less than the chosen time ago): no new prompt.
        if (!meta.isLocked(key) || lockSession.isUnlocked(key)) return onOpenNote(fileName)
        scope.launch {
            if (!authenticator.canAuthenticate()) {
                snackbarHostState.showSnackbar(NO_CREDENTIAL_MESSAGE)
            } else if (authenticator.authenticate(UNLOCK_PROMPT_TITLE)) {
                lockSession.unlock(key)
                onOpenNote(fileName)
            }
        }
    }
    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleIconButton(ThouthskyIcons.Back, "Voltar", onBack)
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(ThouthskyIcons.Trash, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Lixeira", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
                }
                Spacer(Modifier.size(44.dp))
            }
        },
    ) { padding ->
        if (trash.isEmpty()) {
            EmptyTrash(Modifier.padding(padding))
        } else {
            Column(Modifier.padding(padding)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (trash.size == 1) "1 nota" else "${trash.size} notas",
                        fontSize = 13.sp,
                        color = colors.secondary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { confirming = true }) {
                        Text("Esvaziar lixeira", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                    }
                }
                LazyColumn(Modifier.fillMaxSize().testTag(TRASH_LIST_TAG)) {
                    items(trash, key = { it.fileName }) { note ->
                        NoteItem(note, now, locked = meta.isLocked(TRASH_PREFIX + note.fileName), onClick = { open(note.fileName) })
                    }
                }
            }
        }
    }
    if (confirming) {
        ConfirmDialog(
            title = "Esvaziar lixeira?",
            text = "As notas da lixeira serão apagadas para sempre.",
            confirmLabel = "Esvaziar",
            onConfirm = {
                confirming = false
                onEmptyTrash()
            },
            onDismiss = { confirming = false },
        )
    }
}

/** Confirmation for an action that cannot be undone. */
@Composable
fun ConfirmDialog(title: String, text: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = ThouthskyTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(title, fontWeight = FontWeight.SemiBold, color = colors.text) },
        text = { Text(text, color = colors.secondary) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel, color = colors.danger, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = colors.text) }
        },
    )
}

@Composable
private fun EmptyTrash(modifier: Modifier) {
    val colors = ThouthskyTheme.colors
    Column(
        modifier.fillMaxSize().padding(bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.Bottom),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NightSky(lineColor = colors.syntax, moonColor = colors.accent, modifier = Modifier.fillMaxWidth().weight(1f, fill = false))
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Céu limpo por aqui", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            Text("A lixeira está vazia.", fontSize = 14.sp, color = colors.secondary)
        }
    }
}
