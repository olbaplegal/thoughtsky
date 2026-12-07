package dev.thoughtsky.app.ui.search

import dev.thoughtsky.app.platform.Texts
import dev.thoughtsky.app.ui.rememberTexts
import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.SearchHit
import dev.thoughtsky.app.ui.LocalSettings
import dev.thoughtsky.app.ui.notes.listDate
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val SEARCH_RESULTS_TAG = "search_results"

/** Alpha of the accent behind each found word. */
const val HIGHLIGHT_ALPHA = 0.35f

/** "1 nota" or "N notas". */
fun resultCount(count: Int, texts: Texts) = texts.count(R.plurals.result_count, count)

/** [text] with the accent fill behind each of [ranges]. */
fun highlighted(text: String, ranges: List<IntRange>, fill: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    for (range in ranges) addStyle(SpanStyle(background = fill), range.first, range.last + 1)
}

/** The count, then one row per hit; "Nenhuma nota encontrada" when nothing matched. */
@Composable
internal fun SearchResults(
    hits: List<SearchHit>,
    pinned: (fileName: String) -> Boolean,
    now: Long,
    onOpen: (SearchHit) -> Unit,
) {
    val colors = ThoughtskyTheme.colors
    if (hits.isEmpty()) return CenteredMessage(stringResource(R.string.no_results))
    val listState = rememberLazyListState()
    // New results start from the top (the list would otherwise follow the key of the first row seen).
    LaunchedEffect(hits) { listState.scrollToItem(0) }
    Column(Modifier.fillMaxSize()) {
        Text(
            resultCount(hits.size, rememberTexts()),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colors.secondary,
            modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 4.dp),
        )
        LazyColumn(Modifier.fillMaxSize().testTag(SEARCH_RESULTS_TAG), state = listState) {
            items(hits, key = { it.note.fileName }) { hit ->
                ResultItem(hit, pinned(hit.note.fileName), now, onClick = { onOpen(hit) })
            }
        }
    }
}

/**
 * Like the list's NoteItem, with the found words highlighted in the title and the snippet.
 * A locked note shows the lock and "Nota bloqueada" instead of the snippet.
 */
@Composable
private fun ResultItem(hit: SearchHit, pinned: Boolean, now: Long, onClick: () -> Unit) {
    val colors = ThoughtskyTheme.colors
    val fill = colors.accent.copy(alpha = HIGHLIGHT_ALPHA)
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.background)
            .clickable(onClick = onClick)
            .padding(start = 24.dp),
    ) {
        Column(
            Modifier.padding(top = 14.dp, bottom = 14.dp, end = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hit.locked) {
                    Icon(ThoughtskyIcons.Lock, contentDescription = stringResource(R.string.locked_description), tint = colors.secondary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    highlighted(hit.note.title, hit.titleRanges, fill),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (hit.locked) {
                // Never the note's text: the domain leaves the snippet empty and this shows the placeholder.
                Text(stringResource(R.string.locked_preview), fontSize = 14.sp, lineHeight = 20.sp, color = colors.secondary, maxLines = 1)
            } else if (hit.snippet.isNotEmpty()) {
                Text(
                    highlighted(hit.snippet, hit.snippetRanges, fill),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (pinned) {
                    Icon(ThoughtskyIcons.Pin, contentDescription = stringResource(R.string.pinned_note), tint = colors.accent, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(listDate(hit.note.modifiedAt, now, iso = LocalSettings.current.isoDates, texts = rememberTexts()), fontSize = 12.sp, color = colors.secondary)
            }
        }
        HorizontalDivider(color = colors.divider)
    }
}
