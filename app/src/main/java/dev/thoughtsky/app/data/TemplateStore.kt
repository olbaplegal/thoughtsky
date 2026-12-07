package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.NoteTemplate
import dev.thoughtsky.app.domain.baseFileName
import dev.thoughtsky.app.domain.fold
import dev.thoughtsky.app.domain.uniqueFileName
import java.io.File

/** The templates (MOD-01): the `.md` files of [dir], the `Modelos` folder inside the notes folder. */
class TemplateStore(private val dir: File) {

    /** Every template, by name (ignoring case and accents). */
    fun list(): List<NoteTemplate> =
        dir.listFiles { file -> file.isFile && file.name.endsWith(".md", ignoreCase = true) }.orEmpty()
            .map { NoteTemplate(it.name.dropLast(3), String(it.readBytes(), Charsets.UTF_8)) }
            .sortedBy { fold(it.name) }

    /** Saves [text] as a new template named after its first line ("Reunião 2" when taken); its name, or null when it failed. */
    fun save(text: String): String? = try {
        dir.mkdirs()
        val taken = dir.list().orEmpty().toSet()
        val name = uniqueFileName(baseFileName(text.substringBefore('\n').trim()), taken, null)
        File(dir, name).writeText(text)
        name.dropLast(3)
    } catch (_: Exception) {
        null
    }

    /** Deletes the template [name]; false when it failed. */
    fun delete(name: String): Boolean = File(dir, "$name.md").let { !it.exists() || it.delete() }
}
