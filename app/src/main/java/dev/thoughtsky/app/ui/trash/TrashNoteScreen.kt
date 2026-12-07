package dev.thoughtsky.app.ui.trash

import dev.thoughtsky.app.ui.rememberTexts
import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.TextStyle
import dev.thoughtsky.app.data.AttachmentStore
import dev.thoughtsky.app.domain.AttachmentLine
import dev.thoughtsky.app.domain.attachmentLines
import dev.thoughtsky.app.platform.FileOpener
import dev.thoughtsky.app.ui.attachments.AttachmentBlock
import dev.thoughtsky.app.ui.attachments.AttachmentImages
import dev.thoughtsky.app.ui.attachments.AttachmentKind
import kotlinx.coroutines.launch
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
import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.ui.notes.CircleIconButton
import dev.thoughtsky.app.ui.LocalSettings
import dev.thoughtsky.app.ui.theme.family
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val TRASH_NOTE_TEXT_TAG = "trash_note_text"

/** A trashed note, read only, with "Restaurar" and "Apagar para sempre" (confirmed). */
@Composable
fun TrashNoteScreen(
    note: Note?,
    onBack: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    attachments: AttachmentStore,
    attachmentImages: AttachmentImages,
    fileOpener: FileOpener,
) {
    val texts = rememberTexts()
    val colors = ThoughtskyTheme.colors
    val settings = LocalSettings.current
    var confirming by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleIconButton(ThoughtskyIcons.Back, stringResource(R.string.back), onBack)
                Text(
                    stringResource(R.string.in_trash),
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
                        Text(stringResource(R.string.delete_forever), color = colors.danger, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = onRestore, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.restore), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
    ) { padding ->
        if (note != null) {
            val lines = remember(note.text) { attachmentLines(note.text) }
            val typography = TextStyle(
                // The note typography of the settings, as in the editor.
                fontFamily = settings.font.family(),
                fontSize = settings.fontSize.sp,
                lineHeight = (settings.fontSize * settings.lineHeight).sp,
                color = colors.text,
            )
            val textModifier = Modifier.padding(horizontal = settings.margin.dp, vertical = 8.dp)
            SelectionContainer(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
                if (lines.isEmpty()) {
                    Text(note.text, style = typography, modifier = textModifier.testTag(TRASH_NOTE_TEXT_TAG))
                } else {
                    Column {
                        // The text around the attachment lines stays; each of those lines is a block (tap opens it).
                        var from = 0
                        var index = 0
                        @Composable
                        fun text(until: Int, next: Int) {
                            val part = note.text.substring(from, until).trim('\n')
                            if (part.isNotEmpty()) {
                                Text(part, style = typography, modifier = textModifier.testTag("$TRASH_NOTE_TEXT_TAG:${index++}"))
                            }
                            from = next
                        }
                        for (line in lines) {
                            text(line.start, line.end)
                            TrashAttachment(
                                line, attachments, attachmentImages,
                                Modifier.padding(horizontal = settings.margin.dp, vertical = 8.dp),
                            ) {
                                if (!fileOpener.open(attachments.file(line.path))) {
                                    scope.launch { snackbarHostState.showSnackbar(texts.get(R.string.no_app_to_open)) }
                                }
                            }
                        }
                        text(note.text.length, note.text.length)
                    }
                }
            }
        }
    }
    if (confirming) {
        ConfirmDialog(
            title = stringResource(R.string.delete_forever_title),
            text = stringResource(R.string.delete_forever_text),
            confirmLabel = stringResource(R.string.delete_confirm),
            onConfirm = {
                confirming = false
                onDeleteForever()
            },
            onDismiss = { confirming = false },
        )
    }
}

/** An attachment line of a trashed note: image, file card or "not found" card; a tap opens it, nothing else. */
@Composable
private fun TrashAttachment(
    line: AttachmentLine,
    attachments: AttachmentStore,
    images: AttachmentImages,
    modifier: Modifier,
    onOpen: () -> Unit,
) {
    val file = attachments.file(line.path)
    val kind by produceState<AttachmentKind?>(null, line.path, line.image) { value = images.kind(file, line.image) }
    kind?.let {
        AttachmentBlock(
            kind = it,
            name = file.name,
            bitmap = { width -> images.bitmap(file, width) },
            onOpen = onOpen,
            onRemove = null,
            modifier = modifier,
        )
    }
}
