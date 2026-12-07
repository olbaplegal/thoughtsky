package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.NoteTemplate
import dev.thoughtsky.app.domain.TEMPLATES_FOLDER
import dev.thoughtsky.app.domain.baseFileName
import dev.thoughtsky.app.domain.fold
import dev.thoughtsky.app.domain.uniqueFileName

/** The templates (MOD-01): the `.md` files of the `Modelos` folder inside the notes folder of [storage]. */
class TemplateStore(private val storage: Storage) {

    /** Every template, by name (ignoring case and accents). */
    fun list(): List<NoteTemplate> =
        storage.files(TEMPLATES_FOLDER).filter { it.name.endsWith(".md", ignoreCase = true) }
            .mapNotNull { entry -> storage.read("$TEMPLATES_FOLDER/${entry.name}")?.let { NoteTemplate(entry.name.dropLast(3), String(it, Charsets.UTF_8)) } }
            .sortedBy { fold(it.name) }

    /** Saves [text] as a new template named after its first line ("Reunião 2" when taken); its name, or null when it failed. */
    fun save(text: String): String? = try {
        val taken = storage.files(TEMPLATES_FOLDER).map { it.name }.toSet()
        val name = uniqueFileName(baseFileName(text.substringBefore('\n').trim()), taken, null)
        storage.write("$TEMPLATES_FOLDER/$name", text.toByteArray(Charsets.UTF_8))
        name.dropLast(3)
    } catch (_: Exception) {
        null
    }

    /** Deletes the template [name]; false when it failed. */
    fun delete(name: String): Boolean = storage.delete("$TEMPLATES_FOLDER/$name.md")
}
