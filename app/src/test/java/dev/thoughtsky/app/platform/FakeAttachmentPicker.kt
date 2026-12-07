package dev.thoughtsky.app.platform

import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

/** Test attachment picker: answers every request with [result], and records the sources asked for. */
class FakeAttachmentPicker : AttachmentPicker {
    val requests = mutableListOf<AttachmentSource>()

    /** What [pick] returns; [PickResult.Cancelled] until a test sets it. */
    var result: PickResult = PickResult.Cancelled

    /** Times the `cleanup` of a [Picked] made by [picked] ran. */
    var cleanups = 0

    override suspend fun pick(source: AttachmentSource): PickResult {
        requests += source
        return result
    }

    /** Answers with a file named [name] (null: a camera photo) holding [bytes]. */
    fun picked(name: String?, bytes: ByteArray = byteArrayOf(1, 2, 3)) {
        result = PickResult.Picked(name, { ByteArrayInputStream(bytes) }, { cleanups++ })
    }

    /** Answers with a file named [name] whose bytes cannot be read. */
    fun pickedUnreadable(name: String?) {
        result = PickResult.Picked(name, { object : InputStream() { override fun read(): Int = throw IOException("unreadable") } }, { cleanups++ })
    }
}
