package io.github.silviodidonna.unswipe.data.attachments

import io.github.silviodidonna.unswipe.data.NotificationRepository
import javax.inject.Inject

/** Deletes Entries together with their Attachment files, so the UI never handles file names. */
class DataEraser @Inject constructor(
  private val repository: NotificationRepository,
  private val files: AttachmentReader,
) {
  suspend fun deleteAllData() = files.delete(repository.deleteAll())

  suspend fun deleteApp(packageName: String) = files.delete(repository.deleteApp(packageName))

  /** Stops storing [packageName]; with [deleteHistory] its Entries and files go too. */
  suspend fun ignoreApp(packageName: String, deleteHistory: Boolean) =
    files.delete(repository.ignoreApp(packageName, deleteHistory))

  suspend fun deleteEntry(id: Long) = files.delete(repository.deleteEntry(id))
}
