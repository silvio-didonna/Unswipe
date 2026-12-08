package io.github.silviodidonna.unswipe.data

import io.github.silviodidonna.unswipe.data.db.AttachmentEntity
import io.github.silviodidonna.unswipe.data.db.EntryDao
import io.github.silviodidonna.unswipe.data.db.EntryEntity
import io.github.silviodidonna.unswipe.data.db.FtsQuery
import io.github.silviodidonna.unswipe.data.db.IgnoredAppDao
import io.github.silviodidonna.unswipe.data.db.IgnoredAppEntity
import io.github.silviodidonna.unswipe.data.db.MessageEntity
import io.github.silviodidonna.unswipe.data.db.RemovalReason
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** Attachment file names returned by delete functions must be deleted by the caller. */
class NotificationRepository @Inject constructor(
  private val entries: EntryDao,
  private val ignoredApps: IgnoredAppDao,
) {
  /** Stores a new Entry; returns its id, or null for an Ignored app or an identical update. */
  suspend fun insert(entry: EntryEntity, messages: List<MessageEntity> = emptyList()): Long? {
    if (ignoredApps.isIgnored(entry.packageName)) return null
    val last = entries.latestForKey(entry.notificationKey)
    if (last != null && last.removalReason == null && last.sameContentAs(entry) && sameMessages(entries.messagesOf(last.id), messages)) {
      return null
    }
    return entries.insertWithMessages(entry, messages)
  }

  suspend fun addAttachment(entryId: Long, fileName: String, messageId: Long? = null) {
    entries.insertAttachment(AttachmentEntity(entryId = entryId, messageId = messageId, fileName = fileName))
  }

  /**
   * Removes the oldest Attachments until their files total at most [capBytes] (DECISIONS #18).
   * Returns the files to delete.
   */
  suspend fun trimAttachments(capBytes: Long, sizeOf: (String) -> Long): List<String> {
    val all = entries.attachmentsOldestFirst()
    var total = all.sumOf { sizeOf(it.fileName) }
    val dropped = mutableListOf<AttachmentEntity>()
    for (attachment in all) {
      if (total <= capBytes) break
      total -= sizeOf(attachment.fileName)
      dropped += attachment
    }
    if (dropped.isNotEmpty()) entries.deleteAttachments(dropped.map { it.id })
    return dropped.map { it.fileName }
  }

  fun observeEntries(packageName: String? = null): Flow<List<EntryEntity>> = entries.observeEntries(packageName)

  /** Full-text search; a blank query lists everything. */
  fun search(input: String, packageName: String? = null): Flow<List<EntryEntity>> =
    FtsQuery.build(input)?.let { entries.search(it, packageName) } ?: entries.observeEntries(packageName)

  fun observeMessages(entryId: Long) = entries.observeMessages(entryId)

  fun observeAttachments(entryId: Long) = entries.observeAttachments(entryId)

  suspend fun recordRemoval(key: String, time: Long, reason: RemovalReason) {
    entries.recordRemoval(key, time, reason)
  }

  suspend fun deleteEntry(id: Long): List<String> = entries.delete(id)

  suspend fun deleteAll(): List<String> = entries.deleteAll()

  suspend fun deleteOlderThan(cutoff: Long): List<String> = entries.deleteOlderThan(cutoff)

  /** Stops storing [packageName]; optionally deletes its history. */
  suspend fun ignoreApp(packageName: String, deleteHistory: Boolean): List<String> {
    ignoredApps.ignore(IgnoredAppEntity(packageName))
    return if (deleteHistory) entries.deleteApp(packageName) else emptyList()
  }

  suspend fun unignoreApp(packageName: String) = ignoredApps.unignore(packageName)

  fun observeIgnoredApps() = ignoredApps.observeAll()

  /** Files on disk that no Attachment references (ADR 0004 startup check). */
  suspend fun orphanFiles(filesOnDisk: Collection<String>): List<String> =
    filesOnDisk - entries.allAttachmentFiles().toSet()

  private fun sameMessages(stored: List<MessageEntity>, new: List<MessageEntity>) =
    stored.size == new.size && stored.zip(new).all { (a, b) -> a.sameContentAs(b) }
}
