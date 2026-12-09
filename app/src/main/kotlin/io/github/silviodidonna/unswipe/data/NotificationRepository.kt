package io.github.silviodidonna.unswipe.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import io.github.silviodidonna.unswipe.data.db.AppSummary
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
import kotlinx.coroutines.flow.combine

/** An [entry] with its Messages and Attachments. */
data class EntryWithDetails(
  val entry: EntryEntity,
  val messages: List<MessageEntity>,
  val attachments: List<AttachmentEntity>,
)

/** An Ignored app and how many of its Entries are still stored; [appLabel] is null when none are. */
data class IgnoredAppInfo(val packageName: String, val appLabel: String?, val count: Int)

/** Attachment file names returned by delete functions must be deleted by the caller. */
class NotificationRepository @Inject constructor(
  private val entries: EntryDao,
  private val ignoredApps: IgnoredAppDao,
) {
  /** Stores a new Entry; returns its id, or null for an Ignored app or an identical update. */
  suspend fun insert(entry: EntryEntity, messages: List<MessageEntity> = emptyList()): Long? =
    if (ignoredApps.isIgnored(entry.packageName) || identicalLatest(entry, messages) != null) null
    else entries.insertWithMessages(entry, messages)

  /**
   * Like [insert], but an identical update returns the id of the Entry it repeats, with [Stored.isNew] false.
   * Apps often post the text first and add the image in an identical-looking update.
   */
  suspend fun store(entry: EntryEntity, messages: List<MessageEntity> = emptyList()): Stored? {
    if (ignoredApps.isIgnored(entry.packageName)) return null
    identicalLatest(entry, messages)?.let { return Stored(it.id, isNew = false) }
    return Stored(entries.insertWithMessages(entry, messages), isNew = true)
  }

  class Stored(val entryId: Long, val isNew: Boolean)

  suspend fun hasAttachments(entryId: Long): Boolean = entries.attachmentsOfEntries(listOf(entryId)).isNotEmpty()

  private suspend fun identicalLatest(entry: EntryEntity, messages: List<MessageEntity>): EntryEntity? {
    val last = entries.latestForKey(entry.notificationKey) ?: return null
    return last.takeIf { it.removalReason == null && it.sameContentAs(entry) && sameMessages(entries.messagesOf(it.id), messages) }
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

  /**
   * Newest first, loaded in pages of [PAGE_SIZE] as the UI scrolls. A blank [input] lists everything, otherwise
   * full-text search. Only Entries of [packages] are listed; an empty set means all apps. [swipedOnly] keeps Entries whose Removal reason is Swiped.
   */
  fun entries(input: String = "", packages: Set<String> = emptySet(), swipedOnly: Boolean = false): Flow<PagingData<EntryEntity>> {
    val fts = FtsQuery.build(input)
    val list = packages.toList()
    return Pager(PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false)) {
      if (fts == null) entries.pagedEntries(list.isEmpty(), list, swipedOnly) else entries.search(fts, list.isEmpty(), list, swipedOnly)
    }.flow
  }

  fun observeEntry(id: Long): Flow<EntryEntity?> = entries.observeEntry(id)

  /** Source apps with stored Entries, newest first. */
  fun observeAppSummaries(): Flow<List<AppSummary>> = entries.observeAppSummaries()

  /** Ignored apps with the number of Entries still stored for them; label is null when none remain. */
  fun observeIgnoredAppInfos(): Flow<List<IgnoredAppInfo>> =
    combine(ignoredApps.observeAll(), entries.observeAppSummaries()) { ignored, summaries ->
      val byPackage = summaries.associateBy { it.packageName }
      ignored.map { IgnoredAppInfo(it.packageName, byPackage[it.packageName]?.appLabel, byPackage[it.packageName]?.count ?: 0) }
    }

  /** Entries with id above [afterId], oldest first, with their Messages and Attachments (export paging); empty [packages] means all apps. */
  suspend fun entriesForExport(packages: Set<String>, afterId: Long, limit: Int): List<EntryWithDetails> {
    val list = packages.toList()
    val page = entries.entriesAfter(list.isEmpty(), list, afterId, limit)
    if (page.isEmpty()) return emptyList()
    val ids = page.map { it.id }
    val messages = entries.messagesOfEntries(ids).groupBy { it.entryId }
    val attachments = entries.attachmentsOfEntries(ids).groupBy { it.entryId }
    return page.map { EntryWithDetails(it, messages[it.id].orEmpty(), attachments[it.id].orEmpty()) }
  }

  fun observeMessages(entryId: Long) = entries.observeMessages(entryId)

  fun observeAttachments(entryId: Long) = entries.observeAttachments(entryId)

  suspend fun recordRemoval(key: String, time: Long, reason: RemovalReason) {
    entries.recordRemoval(key, time, reason)
  }

  suspend fun deleteEntry(id: Long): List<String> = entries.delete(id)

  suspend fun deleteApp(packageName: String): List<String> = entries.deleteApp(packageName)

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

  companion object {
    const val PAGE_SIZE = 50
  }

  private fun sameMessages(stored: List<MessageEntity>, new: List<MessageEntity>) =
    stored.size == new.size && stored.zip(new).all { (a, b) -> a.sameContentAs(b) }
}
