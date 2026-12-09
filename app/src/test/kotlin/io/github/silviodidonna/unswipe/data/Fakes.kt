package io.github.silviodidonna.unswipe.data

import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.testing.asPagingSourceFactory
import io.github.silviodidonna.unswipe.data.db.AppSummary
import io.github.silviodidonna.unswipe.data.db.AttachmentEntity
import io.github.silviodidonna.unswipe.data.db.EntryDao
import io.github.silviodidonna.unswipe.data.db.EntryEntity
import io.github.silviodidonna.unswipe.data.db.IgnoredAppDao
import io.github.silviodidonna.unswipe.data.db.IgnoredAppEntity
import io.github.silviodidonna.unswipe.data.db.MessageEntity
import io.github.silviodidonna.unswipe.data.db.RemovalReason
import io.github.silviodidonna.unswipe.data.retention.RetentionStore
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** In-memory stand-in: Room DAOs need a device (SQLCipher native libs), see the PR notes. */
class FakeEntryDao : EntryDao() {
  val entries = MutableStateFlow<List<EntryEntity>>(emptyList())
  val messages = mutableListOf<MessageEntity>()
  val attachments = mutableListOf<AttachmentEntity>()
  var lastFtsQuery: String? = null
  private var nextId = 1L
  private var nextMessageId = 0L

  override suspend fun insertEntry(entry: EntryEntity): Long {
    val id = nextId++
    entries.value += entry.copy(id = id)
    changed()
    return id
  }

  override suspend fun insertMessages(messages: List<MessageEntity>) {
    this.messages += messages.map { it.copy(id = ++nextMessageId) }
  }

  override suspend fun insertAttachment(attachment: AttachmentEntity): Long {
    val id = (attachments.maxOfOrNull { it.id } ?: 0) + 1
    attachments += attachment.copy(id = id)
    return id
  }

  override suspend fun attachmentsOldestFirst() = attachments.sortedBy { it.id }

  override suspend fun deleteAttachments(ids: List<Long>) {
    attachments.removeAll { it.id in ids }
  }

  override suspend fun latestForKey(key: String) = entries.value.lastOrNull { it.notificationKey == key }

  override suspend fun markMessagesDeleted(ids: List<Long>, time: Long) {
    for (i in messages.indices) if (messages[i].id in ids) messages[i] = messages[i].copy(deletedTime = time)
  }

  override suspend fun markEntriesWithDeletedMessages(ids: List<Long>, time: Long) {
    val entryIds = messages.filter { it.id in ids }.map { it.entryId }.toSet()
    entries.value = entries.value.map { if (it.id in entryIds) it.copy(messageDeletedTime = time) else it }
  }

  override suspend fun messagesOf(entryId: Long) = messages.filter { it.entryId == entryId }

  override suspend fun recentMessagesForKey(key: String, limit: Int): List<MessageEntity> {
    val ids = entries.value.filter { it.notificationKey == key }.map { it.id }.toSet()
    return messages.filter { it.entryId in ids }.takeLast(limit)
  }

  override fun observeMessages(entryId: Long): Flow<List<MessageEntity>> = flowOf(messages.filter { it.entryId == entryId })

  private val sources = mutableListOf<PagingSource<*, *>>()

  /** Invalidates the live paging sources, as Room does when a table changes. */
  fun changed() {
    sources.forEach { it.invalidate() }
    sources.clear()
  }

  /** Reads the rows when a page loads (not when the source is created), like a real query. */
  override fun pagedEntries(allApps: Boolean, packages: List<String>, swipedOnly: Boolean): PagingSource<Int, EntryEntity> = object : PagingSource<Int, EntryEntity>() {
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, EntryEntity> {
      val all = entries.value
        .filter { (allApps || it.packageName in packages) && (!swipedOnly || it.removalReason == RemovalReason.Swiped) }
        .sortedWith(compareByDescending<EntryEntity> { it.postTime }.thenByDescending { it.id })
      val start = params.key ?: 0
      val end = minOf(start + params.loadSize, all.size)
      return LoadResult.Page(all.subList(start, end), prevKey = null, nextKey = end.takeIf { it < all.size })
    }

    override fun getRefreshKey(state: PagingState<Int, EntryEntity>) = state.anchorPosition?.let { maxOf(0, it - state.config.initialLoadSize / 2) }
  }.also { sources += it }

  override fun observeEntry(id: Long): Flow<EntryEntity?> = entries.map { list -> list.firstOrNull { it.id == id } }

  override fun observeAppSummaries(): Flow<List<AppSummary>> = entries.map { list ->
    list.groupBy { it.packageName }.map { (pkg, items) ->
      val newest = items.maxBy { it.postTime }
      AppSummary(pkg, newest.appLabel, items.size, newest.postTime)
    }.sortedByDescending { it.latestPostTime }
  }

  override suspend fun entriesAfter(allApps: Boolean, packages: List<String>, afterId: Long, limit: Int) =
    entries.value.filter { it.id > afterId && (allApps || it.packageName in packages) }.sortedBy { it.id }.take(limit)

  override suspend fun messagesOfEntries(entryIds: List<Long>) = messages.filter { it.entryId in entryIds }

  override suspend fun attachmentsOfEntries(entryIds: List<Long>) = attachments.filter { it.entryId in entryIds }

  var lastSearch: Triple<Boolean, List<String>, Boolean>? = null

  override fun search(ftsQuery: String, allApps: Boolean, packages: List<String>, swipedOnly: Boolean): PagingSource<Int, EntryEntity> {
    lastFtsQuery = ftsQuery
    lastSearch = Triple(allApps, packages, swipedOnly)
    return emptyList<EntryEntity>().asPagingSourceFactory()()
  }

  override fun observeAttachments(entryId: Long): Flow<List<AttachmentEntity>> =
    flowOf(attachments.filter { it.entryId == entryId })

  override suspend fun allAttachmentFiles() = attachments.map { it.fileName }

  override suspend fun recordRemoval(key: String, time: Long, reason: RemovalReason): Int {
    val last = latestForKey(key)?.takeIf { it.removalReason == null } ?: return 0
    entries.value = entries.value.map { if (it.id == last.id) it.copy(removalTime = time, removalReason = reason) else it }
    changed()
    return 1
  }

  private fun filesOf(ids: Set<Long>) = attachments.filter { it.entryId in ids }.map { it.fileName }

  private fun remove(ids: Set<Long>) {
    entries.value = entries.value.filter { it.id !in ids }
    changed()
    messages.removeAll { it.entryId in ids }
    attachments.removeAll { it.entryId in ids } // the real database cascades
  }

  override suspend fun filesOfEntry(id: Long) = filesOf(setOf(id))

  override suspend fun filesOfApp(packageName: String) =
    filesOf(entries.value.filter { it.packageName == packageName }.map { it.id }.toSet())

  override suspend fun filesBefore(cutoff: Long) =
    filesOf(entries.value.filter { it.postTime < cutoff }.map { it.id }.toSet())

  override suspend fun deleteEverything() = remove(entries.value.map { it.id }.toSet())

  override suspend fun deleteById(id: Long) = remove(setOf(id))

  override suspend fun deleteByApp(packageName: String) =
    remove(entries.value.filter { it.packageName == packageName }.map { it.id }.toSet())

  override suspend fun deleteBefore(cutoff: Long) =
    remove(entries.value.filter { it.postTime < cutoff }.map { it.id }.toSet())
}

class FakeIgnoredAppDao : IgnoredAppDao {
  val apps = MutableStateFlow<List<IgnoredAppEntity>>(emptyList())

  override suspend fun ignore(app: IgnoredAppEntity) {
    if (app !in apps.value) apps.value += app
  }

  override suspend fun unignore(packageName: String) {
    apps.value = apps.value.filter { it.packageName != packageName }
  }

  override suspend fun isIgnored(packageName: String) = apps.value.any { it.packageName == packageName }

  override fun observeAll() = apps
}

class FakeRetentionStore(override var lastRunMillis: Long? = null) : RetentionStore

class MutableClock(var millis: Long) : Clock() {
  override fun getZone() = ZoneOffset.UTC

  override fun withZone(zone: java.time.ZoneId) = this

  override fun instant(): Instant = Instant.ofEpochMilli(millis)
}

fun entry(
  key: String = "k1",
  text: String? = "hello",
  pkg: String = "com.example.chat",
  time: Long = 1_000,
  title: String? = "Title",
  label: String = "Chat",
) = EntryEntity(
  packageName = pkg, appLabel = label, title = title, text = text, bigText = null,
  postTime = time, channelId = null, category = null, notificationKey = key,
)
