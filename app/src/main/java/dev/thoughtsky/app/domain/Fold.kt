package dev.thoughtsky.app.domain

import java.text.Normalizer

private val COMBINING_MARKS = Regex("""\p{M}+""")

/**
 * [text] without accents and in lowercase, with the **same length** as the original, so an index
 * found in the folded text points at the same character in [text]. Each character becomes its base
 * letter (NFD without combining marks); when that is not a single character (ligatures, surrogate
 * halves), the character is only lowercased.
 */
fun fold(text: String): String {
    val out = CharArray(text.length)
    for (i in text.indices) out[i] = foldChar(text[i])
    return String(out)
}

private fun foldChar(c: Char): Char {
    if (c.isSurrogate()) return c
    val base = Normalizer.normalize(c.toString(), Normalizer.Form.NFD).replace(COMBINING_MARKS, "")
    return (if (base.length == 1) base[0] else c).lowercaseChar()
}
