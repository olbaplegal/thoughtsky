package dev.thoughtsky.app.domain

/** Restrictions typed as `@` shortcuts; each one works like the drawer category of the same name. */
enum class SearchScope { TODAY, TASKS, PINNED, LOCKED }

/** The `@` shortcuts as typed (already folded), in the order the suggestions show them. */
val SCOPE_SHORTCUTS: Map<String, SearchScope> = linkedMapOf(
    "@hoje" to SearchScope.TODAY,
    "@tarefas" to SearchScope.TASKS,
    "@fixadas" to SearchScope.PINNED,
    "@bloqueadas" to SearchScope.LOCKED,
)

/** [words] are folded ([fold]); [tags] are paths without `#`, as typed. */
data class SearchQuery(
    val words: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val scopes: Set<SearchScope> = emptySet(),
) {
    val isEmpty: Boolean get() = words.isEmpty() && tags.isEmpty() && scopes.isEmpty()
}

private val SPACES = Regex("""\s+""")

/**
 * Splits [raw] by whitespace: `#x` is a tag (a lone `#` is ignored), the four `@` shortcuts
 * (ignoring case and accents) are scopes, and every other term is a folded word.
 */
fun parseQuery(raw: String): SearchQuery {
    val words = mutableListOf<String>()
    val tags = mutableListOf<String>()
    val scopes = linkedSetOf<SearchScope>()
    for (term in raw.split(SPACES)) {
        if (term.isEmpty()) continue
        val folded = fold(term)
        val scope = SCOPE_SHORTCUTS[folded]
        when {
            term.startsWith('#') -> term.drop(1).takeIf { it.isNotEmpty() }?.let(tags::add)
            scope != null -> scopes += scope
            else -> words += folded
        }
    }
    return SearchQuery(words, tags, scopes)
}
