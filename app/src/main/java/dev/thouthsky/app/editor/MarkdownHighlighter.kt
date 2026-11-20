package dev.thouthsky.app.editor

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
import dev.thouthsky.app.domain.tagRanges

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
)

const val UNCHECKED_BOX = '☐'
const val CHECKED_BOX = '☑'

private val HEADING = Regex("""^(#{1,3}) """, RegexOption.MULTILINE)
private val BOLD = Regex("""\*\*(?=\S)(.+?)(?<=\S)\*\*""")
private val ITALIC_STAR = Regex("""(?<![*\w])\*(?![*\s])(.+?)(?<![*\s])\*(?![*\w])""")
private val ITALIC_UNDERSCORE = Regex("""(?<!\w)_(?![_\s])(.+?)(?<![_\s])_(?!\w)""")
private val STRIKE = Regex("""~~(?=\S)(.+?)(?<=\S)~~""")
private val UNDERLINE = Regex("""<u>(.+?)</u>""")
private val CODE = Regex("""`([^`\n]+)`""")
private val HIGHLIGHT = Regex("""==(?=\S)(.+?)(?<=\S)==""")

/** `- [ ] ` or `- [x] ` at line start; group 1 is the box state. */
internal val TASK = Regex("""^- \[([ x])] """, RegexOption.MULTILINE)

private val headingStyles = listOf(
    SpanStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    SpanStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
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
    val codeZones = code.map { it.range }
    fun inCode(i: Int) = codeZones.any { i in it }
    /** Closed markups of [regex] whose symbols are not code text. */
    fun closed(regex: Regex) = regex.findAll(text).filter { !inCode(it.range.first) && !inCode(it.range.last) }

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

        HEADING.findAll(text).forEach { match ->
            val hashes = match.groups[1]!!.range
            val end = lineEnd(text, match.range.first)
            addStyle(headingStyles[hashes.count() - 1], match.range.first, end)
            syntax(hashes.first, hashes.last + 1, visible(match.range.first, end))
        }
        closed(BOLD).forEach { markup(it, SpanStyle(fontWeight = FontWeight.Bold)) }
        (closed(ITALIC_STAR) + closed(ITALIC_UNDERSCORE)).forEach { markup(it, SpanStyle(fontStyle = FontStyle.Italic)) }
        closed(STRIKE).forEach { markup(it, SpanStyle(textDecoration = TextDecoration.LineThrough)) }
        closed(UNDERLINE).forEach { markup(it, SpanStyle(textDecoration = TextDecoration.Underline)) }
        code.forEach { markup(it, SpanStyle(fontFamily = FontFamily.Monospace)) }
        closed(HIGHLIGHT).forEach { markup(it, SpanStyle(background = colors.highlight)) }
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
        tagRanges(text).forEach { range ->
            addStyle(
                SpanStyle(color = colors.accent, background = colors.tagBackground, fontWeight = FontWeight.Medium),
                range.first,
                range.last + 1,
            )
        }
    }
}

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
