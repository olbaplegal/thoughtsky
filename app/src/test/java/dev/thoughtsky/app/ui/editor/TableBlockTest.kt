package dev.thoughtsky.app.ui.editor

import org.junit.Assert.assertEquals
import org.junit.Test

/** TAB-02 AC 3: the widths of the columns of a grid. */
class TableBlockTest {

    private fun assertWidths(expected: List<Float>, actual: List<Float>) {
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (e, a) -> assertEquals(e, a, 0.01f) }
    }

    @Test
    fun columnsThatFitKeepTheirWidth() {
        assertWidths(listOf(50f, 80f), columnWidths(listOf(50f, 80f), 300f, 40f))
    }

    @Test
    fun narrowColumnsKeepTheirWidthAndWideOnesShareTheRest() {
        // 300 for 3: the 60 column keeps 60; 200 and 400 share 240 as 1:2.
        assertWidths(listOf(60f, 80f, 160f), columnWidths(listOf(60f, 200f, 400f), 300f, 40f))
    }

    @Test
    fun allWideColumnsShareInProportion() {
        assertWidths(listOf(100f, 200f), columnWidths(listOf(300f, 600f), 300f, 40f))
    }

    @Test
    fun aNarrowColumnLeavesTheRestToTheWideOne() {
        assertWidths(listOf(100f, 200f), columnWidths(listOf(100f, 2000f), 300f, 40f))
    }

    // Too many columns for the width: none under the minimum (the grid gets wider than the editor).
    @Test
    fun noColumnGoesUnderTheMinimum() {
        assertWidths(listOf(30f, 40f, 40f), columnWidths(listOf(30f, 2000f, 2000f), 100f, 40f))
    }
}
