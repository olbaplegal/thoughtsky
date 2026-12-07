package dev.thoughtsky.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.NoteLink
import dev.thoughtsky.app.domain.noteLinks
import dev.thoughtsky.app.domain.tagRanges

/** Colors used to paint the markdown in the editor. */
data class EditorColors(
    val text: Color,
    val secondary: Color,
    /** Faded color of the markdown symbols. */
    val syntax: Color,
    val accent: Color,
    /** Label background behind tags. */
    val tagBackground: Color,
    /** Background of `==highlighted==` text. */
    val highlight: Color = Color(0x59FFD54F),
    /** Links between notes. */
    val link: Color = Color(0xFF7C4DDB),
)

const val UNCHECKED_BOX = '☐'
const val CHECKED_BOX = '☑'

private val HEADING = Regex("""^(#{1,4}) """, RegexOption.MULTILINE)
private val BOLD = Regex("""\*\*(?=\S)(.+?)(?<=\S)\*\*""")
private val ITALIC_STAR = Regex("""(?<![*\w])\*(?![*\s])(.+?)(?<![*\s])\*(?![*\w])""")
private val ITALIC_UNDERSCORE = Regex("""(?<!\w)_(?![_\s])(.+?)(?<![_\s])_(?!\w)""")
private val STRIKE = Regex("""~~(?=\S)(.+?)(?<=\S)~~""")
private val UNDERLINE = Regex("""<u>(.+?)</u>""")
private val CODE = Regex("""`([^`\n]+)`""")
private val HIGHLIGHT = Regex("""==(?=\S)(.+?)(?<=\S)==""")

/** Opening symbols, each followed by text; an opening with no closing styles the rest of its line. */
private val BOLD_OPEN = Regex("""\*\*(?=[^*\s])""")
private val ITALIC_STAR_OPEN = Regex("""(?<![*\w])\*(?![*\s])""")
private val ITALIC_UNDERSCORE_OPEN = Regex("""(?<!\w)_(?![_\s])""")
private val STRIKE_OPEN = Regex("""~~(?=[^~\s])""")
private val UNDERLINE_OPEN = Regex("""<u>(?=\S)""")
private val CODE_OPEN = Regex("""`(?=[^`\s])""")
private val HIGHLIGHT_OPEN = Regex("""==(?=[^=\s])""")

/** A divider line: three or more `-`, `*` or `_` (spaces between allowed), nothing else. */
private val DIVIDER = Regex("""^ {0,3}([-*_])(?: *\1){2,} *$""", RegexOption.MULTILINE)

/** Start offsets of the divider lines (`---`, `***`, `___`) of [text]. */
fun dividerLines(text: String): List<Int> = DIVIDER.findAll(text).map { it.range.first }.toList()

/**
 * Start offsets of the dividers drawn as a line: all of them, except the one under [cursor]
 * (its dashes show instead, to be edited). [cursor] is null when the editor is not focused or
 * "Ocultar markdown" is off.
 */
fun dividersToDraw(text: String, cursor: TextRange?): List<Int> = dividerLines(text).filter { start ->
    cursor == null || cursor.max < start || cursor.min > lineEnd(text, start)
}

/** `- [ ] ` or `- [x] ` at line start; group 1 is the box state. */
internal val TASK = Regex("""^- \[([ x])] """, RegexOption.MULTILINE)

private val headingStyles = listOf(
    SpanStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    SpanStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    // Level 4 (`#### `, GER-07 AC 5): the size of the default text, in bold.
    SpanStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold),
)

/** Characters kept in the text (identity mapping) but not shown. */
private val hidden = SpanStyle(color = Color.Transparent, fontSize = 1.sp)

/** Markdown symbols hidden away from the cursor: no color and (almost) no width. */
internal val hiddenSyntax = SpanStyle(color = Color.Transparent, fontSize = 0.01.sp, letterSpacing = 0.sp)

/**
 * Paints [text] as quiet markdown: headings, `**bold**`, `_italic_`/`*italic*`, `~~strike~~`,
 * `<u>underline</u>`, `` `code` ``, `==highlight==`, task boxes and #tags, with the markdown
 * symbols in [EditorColors.syntax]. The result has the same length as [text]: a task marker
 * `- [ ]`/`- [x]` keeps its 5 characters, shown as one box glyph. Symbols inside code are code text.
 * An opening symbol with no closing on its line styles the rest of that line (never the next one).
 *
 * With [hideSyntax] ("Ocultar markdown"), the symbols of a markup are drawn with [hiddenSyntax]
 * unless [cursor] touches it: from the first character of its opening symbol to just after its
 * closing one, both inclusive. A heading's `#` shows only while [cursor] is on its line; a null
 * [cursor] (editor not focused) hides them all. The text itself never changes.
 */
fun highlight(text: String, colors: EditorColors, hideSyntax: Boolean = false, cursor: TextRange? = null): AnnotatedString {
    val syntaxStyle = SpanStyle(color = colors.syntax, fontWeight = FontWeight.Normal, fontStyle = FontStyle.Normal)
    val tasks = TASK.findAll(text).toList()
    val shown = StringBuilder(text).apply {
        tasks.forEach { task ->
            val open = task.range.first + 2
            setCharAt(open, if (task.groupValues[1] == "x") CHECKED_BOX else UNCHECKED_BOX)
            setCharAt(open + 1, ' ')
            setCharAt(open + 2, ' ')
        }
    }
    /** Whether the symbols of the markup spanning [start] until [end] (exclusive) are shown. */
    fun visible(start: Int, end: Int) = !hideSyntax || (cursor != null && cursor.min <= end && cursor.max >= start)

    val code = CODE.findAll(text).toList()
    val openCode = openCodeZones(text, code)
    val codeZones = code.map { it.range } + openCode
    fun inCode(i: Int) = codeZones.any { i in it }
    val symbolZones = mutableListOf<IntRange>()
    /** Closed markups of [regex] whose symbols are not code text. */
    fun closed(regex: Regex) = regex.findAll(text).filter { !inCode(it.range.first) && !inCode(it.range.last) }
        .toList().onEach { m ->
            val inner = m.groups[1]!!.range
            symbolZones += m.range.first until inner.first
            symbolZones += inner.last + 1..m.range.last
        }
    val bold = closed(BOLD)
    val italic = closed(ITALIC_STAR) + closed(ITALIC_UNDERSCORE)
    val strike = closed(STRIKE)
    val underline = closed(UNDERLINE)
    val highlighted = closed(HIGHLIGHT)
    /** Openings of [regex] that no closing matches: not code, not a symbol of a closed markup. */
    fun open(regex: Regex) = regex.findAll(text).map { it.range }.filter { r ->
        !inCode(r.first) && symbolZones.none { it.first <= r.last && r.first <= it.last }
    }.toList()

    return buildAnnotatedString {
        append(shown.toString())

        fun syntax(start: Int, end: Int, show: Boolean) {
            addStyle(syntaxStyle, start, end)
            if (!show) addStyle(hiddenSyntax, start, end)
        }

        fun markup(match: MatchResult, style: SpanStyle) {
            val inner = match.groups[1]!!.range
            val show = visible(match.range.first, match.range.last + 1)
            addStyle(style, inner.first, inner.last + 1)
            syntax(match.range.first, inner.first, show)
            syntax(inner.last + 1, match.range.last + 1, show)
        }

        // A divider is drawn as a line by the editor; its dashes are invisible (same height) unless
        // the cursor is on it.
        dividerLines(text).forEach { start ->
            val end = lineEnd(text, start)
            val underCursor = cursor != null && cursor.min <= end && cursor.max >= start
            addStyle(if (underCursor) syntaxStyle else SpanStyle(color = Color.Transparent), start, end)
        }
        HEADING.findAll(text).forEach { match ->
            val hashes = match.groups[1]!!.range
            val end = lineEnd(text, match.range.first)
            addStyle(headingStyles[hashes.count() - 1], match.range.first, end)
            syntax(hashes.first, hashes.last + 1, visible(match.range.first, end))
        }
        // Open markups first, so the symbols of a closed markup inside one keep their own style.
        // The opening symbol stays in the syntax color until it is closed.
        fun unclosed(openings: List<IntRange>, style: SpanStyle) = openings.forEach { r ->
            val end = lineEnd(text, r.first)
            addStyle(style, r.last + 1, end)
            syntax(r.first, r.last + 1, show = true)
        }
        unclosed(open(BOLD_OPEN), SpanStyle(fontWeight = FontWeight.Bold))
        unclosed(open(ITALIC_STAR_OPEN) + open(ITALIC_UNDERSCORE_OPEN), SpanStyle(fontStyle = FontStyle.Italic))
        unclosed(open(STRIKE_OPEN), SpanStyle(textDecoration = TextDecoration.LineThrough))
        unclosed(open(UNDERLINE_OPEN), SpanStyle(textDecoration = TextDecoration.Underline))
        unclosed(openCode.map { it.first..it.first }, SpanStyle(fontFamily = FontFamily.Monospace))
        unclosed(open(HIGHLIGHT_OPEN), SpanStyle(background = colors.highlight))

        bold.forEach { markup(it, SpanStyle(fontWeight = FontWeight.Bold)) }
        italic.forEach { markup(it, SpanStyle(fontStyle = FontStyle.Italic)) }
        strike.forEach { markup(it, SpanStyle(textDecoration = TextDecoration.LineThrough)) }
        underline.forEach { markup(it, SpanStyle(textDecoration = TextDecoration.Underline)) }
        code.forEach { markup(it, SpanStyle(fontFamily = FontFamily.Monospace)) }
        highlighted.forEach { markup(it, SpanStyle(background = colors.highlight)) }
        tasks.forEach { task ->
            val start = task.range.first
            val checked = task.groupValues[1] == "x"
            addStyle(hidden, start, start + 2)
            addStyle(SpanStyle(color = if (checked) colors.accent else colors.secondary), start + 2, start + 3)
            addStyle(hidden, start + 3, start + 5)
            if (checked) {
                addStyle(
                    SpanStyle(color = colors.secondary, textDecoration = TextDecoration.LineThrough),
                    task.range.last + 1,
                    lineEnd(text, start),
                )
            }
        }
        // Links between notes: the shown part in the link color; `[[`, `target|` and `]]` only under the
        // cursor, whatever "Ocultar markdown" says (LINK-01 AC 1-3).
        editorLinks(text, codeZones).forEach { link ->
            val show = cursor != null && cursor.min <= link.end && cursor.max >= link.start
            if (show) {
                addStyle(SpanStyle(color = colors.link), link.start + 2, link.end - 2)
                syntax(link.start, link.start + 2, show = true)
                syntax(link.end - 2, link.end, show = true)
            } else {
                addStyle(SpanStyle(color = colors.link), link.shownStart, link.shownEnd)
                syntax(link.start, link.shownStart, show = false)
                syntax(link.shownEnd, link.end, show = false)
            }
        }
        tagRanges(text).forEach { range ->
            addStyle(
                SpanStyle(color = colors.accent, background = colors.tagBackground, fontWeight = FontWeight.Medium),
                range.first,
                range.last + 1,
            )
        }
    }
}

/** Code zones the highlighter paints: closed `` `code` `` and, for a backtick left open, the rest of its line. */
private fun openCodeZones(text: String, closed: List<MatchResult>): List<IntRange> {
    val closedRanges = closed.map { it.range }
    return CODE_OPEN.findAll(text).map { it.range.first }.filter { i -> closedRanges.none { i in it } }
        .map { it until lineEnd(text, it) }.toList()
}

private fun codeZonesOf(text: String): List<IntRange> {
    val closed = CODE.findAll(text).toList()
    return closed.map { it.range } + openCodeZones(text, closed)
}

/** The [noteLinks] the editor paints: also none inside a backtick left open on its line. */
private fun editorLinks(text: String, codeZones: List<IntRange>): List<NoteLink> =
    noteLinks(text).filter { link -> codeZones.none { link.start in it } }

/**
 * Shown parts of the links whose target finds no note ([linkExists] false), to be underlined with
 * dashes by the editor (LINK-01 AC 4).
 */
fun brokenLinkRanges(text: String, linkExists: (NoteLink) -> Boolean): List<IntRange> =
    editorLinks(text, codeZonesOf(text)).filterNot(linkExists).map { it.shownStart until it.shownEnd }

private fun lineEnd(text: String, from: Int) = text.indexOf('\n', from).let { if (it == -1) text.length else it }

/** [highlight] as a [VisualTransformation]; offsets map 1:1 because the length never changes. */
data class MarkdownVisualTransformation(
    val colors: EditorColors,
    /** "Ocultar markdown": symbols show only in the markup under [cursor]. */
    val hideSyntax: Boolean = false,
    /** The editor's selection, or null when it is not focused. */
    val cursor: TextRange? = null,
) : VisualTransformation {
    override fun filter(text: AnnotatedString) =
        TransformedText(highlight(text.text, colors, hideSyntax, cursor), OffsetMapping.Identity)
}
