package dev.thouthsky.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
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

/** Markdown symbols hidden outside the cursor's line: no color and (almost) no width. */
internal val hiddenSyntax = SpanStyle(color = Color.Transparent, fontSize = 0.01.sp, letterSpacing = 0.sp)

/**
 * Paints [text] as quiet markdown: headings, `**bold**`, `_italic_`/`*italic*`, `~~strike~~`,
 * `<u>underline</u>`, `` `code` ``, `==highlight==`, task boxes and #tags, with the markdown
 * symbols in [EditorColors.syntax]. The result has the same length as [text]: a task marker
 * `- [ ]`/`- [x]` keeps its 5 characters, shown as one box glyph.
 *
 * With [hideSyntaxOutside] (the cursor's line), the markdown symbols outside it are drawn with
 * [hiddenSyntax]; inside it they keep the syntax color. The text itself never changes.
 */
fun highlight(text: String, colors: EditorColors, hideSyntaxOutside: IntRange? = null): AnnotatedString {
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
    return buildAnnotatedString {
        append(shown.toString())

        // SPEC_DEVIATION: also hides the `*` of `*italic*` (not in the spec's symbol list).
        // Reason: every symbol painted as syntax hides the same way; `_` hidden but `*` shown would be inconsistent.
        fun syntax(start: Int, end: Int) {
            addStyle(syntaxStyle, start, end)
            val keep = hideSyntaxOutside ?: return
            val before = minOf(end, keep.first)
            if (start < before) addStyle(hiddenSyntax, start, before)
            val after = maxOf(start, keep.last + 1)
            if (after < end) addStyle(hiddenSyntax, after, end)
        }

        HEADING.findAll(text).forEach { match ->
            val hashes = match.groups[1]!!.range
            addStyle(headingStyles[hashes.count() - 1], match.range.first, lineEnd(text, match.range.first))
            syntax(hashes.first, hashes.last + 1)
        }
        BOLD.findAll(text).forEach { match ->
            val inner = match.groups[1]!!.range
            addStyle(SpanStyle(fontWeight = FontWeight.Bold), inner.first, inner.last + 1)
            syntax(match.range.first, inner.first)
            syntax(inner.last + 1, match.range.last + 1)
        }
        (ITALIC_STAR.findAll(text) + ITALIC_UNDERSCORE.findAll(text)).forEach { match ->
            val inner = match.groups[1]!!.range
            addStyle(SpanStyle(fontStyle = FontStyle.Italic), inner.first, inner.last + 1)
            syntax(match.range.first, inner.first)
            syntax(inner.last + 1, match.range.last + 1)
        }
        val inline = listOf(
            STRIKE to SpanStyle(textDecoration = TextDecoration.LineThrough),
            UNDERLINE to SpanStyle(textDecoration = TextDecoration.Underline),
            CODE to SpanStyle(fontFamily = FontFamily.Monospace),
            HIGHLIGHT to SpanStyle(background = colors.highlight),
        )
        inline.forEach { (regex, style) ->
            regex.findAll(text).forEach { match ->
                val inner = match.groups[1]!!.range
                addStyle(style, inner.first, inner.last + 1)
                syntax(match.range.first, inner.first)
                syntax(inner.last + 1, match.range.last + 1)
            }
        }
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
    /** The cursor's line when "Ocultar markdown" is on: symbols outside it are hidden. */
    val hideSyntaxOutside: IntRange? = null,
) : VisualTransformation {
    override fun filter(text: AnnotatedString) =
        TransformedText(highlight(text.text, colors, hideSyntaxOutside), OffsetMapping.Identity)
}
