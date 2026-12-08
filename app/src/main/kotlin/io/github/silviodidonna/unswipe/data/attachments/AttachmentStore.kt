package io.github.silviodidonna.unswipe.data.attachments

import io.github.silviodidonna.unswipe.data.security.KeyWrapper
import java.io.File
import java.util.UUID

/** Image files in app-private storage, encrypted with [wrapper] (ADR 0004). Calls block: use an IO dispatcher. */
class AttachmentStore(private val dir: File, private val wrapper: KeyWrapper) {
  /** Encrypts and stores [bytes]; returns the file name to keep in the database. */
  fun save(bytes: ByteArray): String {
    dir.mkdirs()
    val name = "${UUID.randomUUID()}.bin"
    val tmp = File(dir, "$name.tmp")
    tmp.writeBytes(wrapper.wrap(bytes))
    check(tmp.renameTo(File(dir, name))) { "Could not store the attachment" }
    return name
  }

  // Names come from the database, but only the last path segment is ever used.
  private fun file(name: String) = File(dir, File(name).name)

  fun read(fileName: String): ByteArray = wrapper.unwrap(file(fileName).readBytes())

  fun delete(fileNames: Collection<String>) = fileNames.forEach { file(it).delete() }

  /** Size on disk; 0 for a missing file. */
  fun sizeOf(fileName: String): Long = file(fileName).length()

  /** Every file in the directory last written before [modifiedBefore] (leftover .tmp files included). */
  fun listFiles(modifiedBefore: Long = Long.MAX_VALUE): List<String> =
    dir.listFiles().orEmpty().filter { it.isFile && it.lastModified() < modifiedBefore }.map { it.name }
}
