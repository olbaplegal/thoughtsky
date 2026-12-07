package dev.thoughtsky.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thoughtsky.app.data.NoteRepository
import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.domain.NoteMeta
import dev.thoughtsky.app.domain.SearchFilter
import dev.thoughtsky.app.domain.SearchHit
import dev.thoughtsky.app.domain.tagPaths
import dev.thoughtsky.app.domain.parseQuery
import dev.thoughtsky.app.domain.search
import dev.thoughtsky.app.domain.visibleNotes
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.time.Clock

data class SearchUiState(
    /** Text the [hits] were computed for. */
    val query: String = "",
    val filter: SearchFilter = SearchFilter.ALL,
    val hits: List<SearchHit> = emptyList(),
    /** Pinned and locked notes. */
    val meta: NoteMeta = NoteMeta(),
    /** Every tag path (subtags included) of the notes that are not archived, for the `#` suggestions. */
    val tags: List<String> = emptyList(),
)

/**
 * State of the search screen. Results are recomputed on [dispatcher] whenever the text, the filter,
 * the notes or their pinned/locked marks change; a newer change cancels the previous computation.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(
    repository: NoteRepository,
    /** Decides what `@hoje` is (current instant and the phone's time zone). */
    private val clock: Clock = Clock.systemDefaultZone(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(SearchFilter.ALL)

    val state: StateFlow<SearchUiState> =
        combine(repository.notes, repository.meta, query, filter) { notes, meta, text, chip -> Input(notes, meta, text, chip) }
            .mapLatest { input ->
                withContext(dispatcher) {
                    SearchUiState(
                        query = input.text,
                        filter = input.filter,
                        hits = search(input.notes, input.meta, parseQuery(input.text), input.filter, clock.millis(), clock.zone),
                        meta = input.meta,
                        tags = tagPaths(visibleNotes(input.notes, input.meta)),
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, SearchUiState())

    fun setQuery(text: String) {
        query.value = text
    }

    fun setFilter(newFilter: SearchFilter) {
        filter.value = newFilter
    }

    private data class Input(
        val notes: List<Note>,
        val meta: NoteMeta,
        val text: String,
        val filter: SearchFilter,
    )
}
