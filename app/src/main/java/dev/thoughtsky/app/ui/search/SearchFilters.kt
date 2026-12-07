package dev.thoughtsky.app.ui.search

import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.SearchFilter
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

/** Chip labels, in the order they are shown. */
val FILTER_LABELS: Map<SearchFilter, Int> = linkedMapOf(
    SearchFilter.ALL to R.string.filter_all,
    SearchFilter.TITLES to R.string.filter_titles,
    SearchFilter.TASKS to R.string.filter_tasks,
)

/** "Tudo", "Só títulos" and "Tarefas": exactly one is selected. */
@Composable
internal fun SearchFilters(selected: SearchFilter, onSelect: (SearchFilter) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FILTER_LABELS.forEach { (filter, label) ->
            FilterChip(stringResource(label), filter == selected, onClick = { onSelect(filter) })
        }
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = ThoughtskyTheme.colors
    Box(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) colors.accent else colors.surface)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onAccent else colors.text,
        )
    }
}
