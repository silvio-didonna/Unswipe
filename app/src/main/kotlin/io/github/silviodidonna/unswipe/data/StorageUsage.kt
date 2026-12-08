package io.github.silviodidonna.unswipe.data

import io.github.silviodidonna.unswipe.data.attachments.AttachmentStore
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Bytes the app uses on disk: the database files plus the Attachment files (DECISIONS #24). */
class StorageUsage(private val database: File, private val attachments: AttachmentStore, private val io: CoroutineDispatcher) {
  suspend fun bytes(): Long = withContext(io) {
    // -wal and -shm hold recent writes that are not yet in the main file.
    val db = listOf("", "-wal", "-shm").sumOf { File(database.path + it).length() }
    db + attachments.listFiles().sumOf(attachments::sizeOf)
  }
}
