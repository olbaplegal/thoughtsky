package dev.thoughtsky.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** PERF-02 AC 4: every text has its English translation, with the same values in it (%s, %1$d). */
class StringsTest {

    private val entry = Regex("""<(string|plurals) name="([^"]+)"(?:[^>]*)>([\s\S]*?)</\1>""")
    private val placeholder = Regex("""%(\d+\$)?[sd]""")

    /** Name → placeholders of each text of [file]. */
    private fun texts(file: String): Map<String, List<String>> =
        entry.findAll(File(file).readText()).associate { m -> m.groupValues[2] to placeholder.findAll(m.groupValues[3]).map { it.value }.toList().sorted() }

    @Test
    fun englishHasEveryTextWithTheSameValues() {
        val portuguese = texts("src/main/res/values/strings.xml") - "app_name"
        val english = texts("src/main/res/values-en/strings.xml")
        assertEquals(portuguese.keys.sorted(), english.keys.sorted())
        portuguese.forEach { (name, values) -> assertEquals(name, values.distinct(), english.getValue(name).distinct()) }
    }
}
