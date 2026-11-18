package dev.thouthsky.app.ui.notes

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Note list of the current selection. */
@Composable
fun NotesScreen(state: NotesUiState) {
    Scaffold(topBar = { Text(state.title) }) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            items(state.notes, key = { it.fileName }) { Text(it.title) }
        }
    }
}
