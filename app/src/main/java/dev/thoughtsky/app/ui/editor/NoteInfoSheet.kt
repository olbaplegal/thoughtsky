package dev.thoughtsky.app.ui.editor

import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import dev.thoughtsky.app.domain.Note
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.infoDate
import dev.thoughtsky.app.domain.noteStats
import dev.thoughtsky.app.domain.tagsOf
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import java.time.ZoneId

const val INFO_ROW_TAG = "info:row"
const val INFO_SHEET_TAG = "info:sheet"
const val CITED_BY_TAG = "info:cited_by"


/** Shown for the dates and the file of a note that has no file yet. */
const val NO_VALUE = "—"

/** Shown for "Tags" when the note has none. */
const val NO_TAGS = "Nenhuma"

/**
 * Bottom sheet of the (i) button: words, characters, paragraphs and reading time of [text] (recomputed
 * whenever it changes), the creation and modification dates, the `.md` file and the tags.
 * [fileName], [createdAt] and [modifiedAt] are null while the note has no file. [citedBy] are the notes
 * that link to this one, shown by title under "Citada por" (no section when empty); tapping a title
 * calls [onOpenNote] with its file (LINK-04).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteInfoSheet(
    text: String,
    fileName: String?,
    createdAt: Long?,
    modifiedAt: Long?,
    onDismiss: () -> Unit,
    zone: ZoneId = ZoneId.systemDefault(),
    citedBy: List<Note> = emptyList(),
    onOpenNote: (fileName: String) -> Unit = {},
) {
    val colors = ThoughtskyTheme.colors
    val stats = noteStats(text)
    val tags = tagsOf(text)
    val datePattern = stringResource(R.string.info_date_pattern)
    fun date(millis: Long?) = millis?.let { infoDate(it, zone, datePattern) } ?: NO_VALUE
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface, modifier = Modifier.testTag(INFO_SHEET_TAG)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
            InfoRow(stringResource(R.string.info_words), stats.words.toString())
            InfoRow(stringResource(R.string.info_characters), stats.characters.toString())
            InfoRow(stringResource(R.string.info_paragraphs), stats.paragraphs.toString())
            InfoRow(stringResource(R.string.info_reading_time), stringResource(R.string.info_reading_minutes, stats.readingMinutes))
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = colors.divider)
            InfoRow(stringResource(R.string.info_created), date(createdAt))
            InfoRow(stringResource(R.string.info_modified), date(modifiedAt))
            InfoRow(stringResource(R.string.info_file), fileName ?: NO_VALUE)
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = colors.divider)
            InfoRow(stringResource(R.string.info_tags)) { TagChips(tags) }
            if (citedBy.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = colors.divider)
                CitedBy(citedBy, onOpenNote)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) = InfoRow(label) {
    Text(value, fontSize = 15.sp, color = ThoughtskyTheme.colors.text)
}

@Composable
private fun InfoRow(label: String, value: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) {}.testTag(INFO_ROW_TAG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 15.sp, color = ThoughtskyTheme.colors.secondary)
        value()
    }
}

/** "Citada por" and the titles of [notes] (only the title, also for a locked note), each one opening its note. */
@Composable
private fun CitedBy(notes: List<Note>, onOpenNote: (fileName: String) -> Unit) {
    val colors = ThoughtskyTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(CITED_BY_TAG), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(R.string.cited_by), fontSize = 15.sp, color = colors.secondary, modifier = Modifier.padding(top = 4.dp))
        Column(horizontalAlignment = Alignment.End) {
            notes.forEach { note ->
                Text(
                    note.title,
                    fontSize = 15.sp,
                    color = colors.link,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) { onOpenNote(note.fileName) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagChips(tags: List<String>) {
    val colors = ThoughtskyTheme.colors
    if (tags.isEmpty()) {
        Text(NO_TAGS, fontSize = 15.sp, color = colors.text)
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        tags.forEach { tag ->
            Text(
                tag,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.accent,
                modifier = Modifier
                    .background(colors.accent.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}
