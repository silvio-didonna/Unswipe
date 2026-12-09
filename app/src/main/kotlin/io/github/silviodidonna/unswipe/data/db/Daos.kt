package io.github.silviodidonna.unswipe.data.db

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Entries of one Source app, for the grouped view and filters. */
data class AppSummary(
  val packageName: String,
  val appLabel: String,
  val count: Int,
  val latestPostTime: Long,
)

@Dao
abstract class EntryDao {
  @Insert protected abstract suspend fun insertEntry(entry: EntryEntity): Long

  @Insert protected abstract suspend fun insertMessages(messages: List<MessageEntity>)

  /** Adds Messages to an Entry that was stored without them. */
  @Transaction
  open suspend fun addMessages(entryId: Long, messages: List<MessageEntity>) = insertMessages(messages.map { it.copy(entryId = entryId) })

  @Insert abstract suspend fun insertAttachment(attachment: AttachmentEntity): Long

  @Transaction
  open suspend fun insertWithMessages(entry: EntryEntity, messages: List<MessageEntity>): Long {
    val id = insertEntry(entry)
    insertMessages(messages.map { it.copy(entryId = id) })
    return id
  }

  @Query("SELECT * FROM entry WHERE notificationKey = :key ORDER BY id DESC LIMIT 1")
  abstract suspend fun latestForKey(key: String): EntryEntity?

  @Query("SELECT * FROM message WHERE entryId = :entryId ORDER BY id")
  abstract suspend fun messagesOf(entryId: Long): List<MessageEntity>

  @Query("UPDATE message SET deletedTime = :time WHERE id IN (:ids)")
  protected abstract suspend fun markMessagesDeleted(ids: List<Long>, time: Long)

  @Query("UPDATE entry SET messageDeletedTime = :time WHERE id IN (SELECT entryId FROM message WHERE id IN (:ids))")
  protected abstract suspend fun markEntriesWithDeletedMessages(ids: List<Long>, time: Long)

  /** Flags [ids] as taken out of the conversation by the sender, and the Entries that hold them. */
  @Transaction
  open suspend fun markDeleted(ids: List<Long>, time: Long) {
    markMessagesDeleted(ids, time)
    markEntriesWithDeletedMessages(ids, time)
  }

  /** The newest [limit] Messages stored for a notification [key], across all its Entries, oldest first. */
  @Query(
    """
    SELECT * FROM (
      SELECT m.* FROM message m JOIN entry e ON e.id = m.entryId
      WHERE e.notificationKey = :key ORDER BY m.id DESC LIMIT :limit
    ) ORDER BY id
    """,
  )
  abstract suspend fun recentMessagesForKey(key: String, limit: Int): List<MessageEntity>

  @Query("SELECT * FROM message WHERE entryId = :entryId ORDER BY id")
  abstract fun observeMessages(entryId: Long): Flow<List<MessageEntity>>

  /**
   * Room adds LIMIT/OFFSET and re-creates the source when the tables change. With [allApps] the [packages] are ignored
   * (an empty list expands to `IN ()`, which SQLite accepts and never matches).
   */
  @Query(
    """
    SELECT * FROM entry
    WHERE (:allApps = 1 OR packageName IN (:packages))
      AND (:swipedOnly = 0 OR removalReason = 'Swiped')
    ORDER BY postTime DESC, id DESC
    """,
  )
  abstract fun pagedEntries(allApps: Boolean, packages: List<String>, swipedOnly: Boolean): PagingSource<Int, EntryEntity>

  @Query("SELECT * FROM entry WHERE id = :id")
  abstract fun observeEntry(id: Long): Flow<EntryEntity?>

  /** One row per Source app, newest first. appLabel comes from the app's newest Entry (SQLite bare column with MAX). */
  @Query(
    """
    SELECT packageName, appLabel, COUNT(*) AS count, MAX(postTime) AS latestPostTime
    FROM entry GROUP BY packageName ORDER BY latestPostTime DESC
    """,
  )
  abstract fun observeAppSummaries(): Flow<List<AppSummary>>

  /** Keyset page for export: Entries with id above [afterId], oldest first. */
  @Query(
    "SELECT * FROM entry WHERE (:allApps = 1 OR packageName IN (:packages)) AND id > :afterId ORDER BY id LIMIT :limit",
  )
  abstract suspend fun entriesAfter(allApps: Boolean, packages: List<String>, afterId: Long, limit: Int): List<EntryEntity>

  @Query("SELECT * FROM message WHERE entryId IN (:entryIds) ORDER BY id")
  abstract suspend fun messagesOfEntries(entryIds: List<Long>): List<MessageEntity>

  @Query("SELECT * FROM attachment WHERE entryId IN (:entryIds) ORDER BY id")
  abstract suspend fun attachmentsOfEntries(entryIds: List<Long>): List<AttachmentEntity>

  /** Paged like [pagedEntries]. [ftsQuery] must come from [FtsQuery.build]; matches Entry title/text and Message text. */
  @Query(
    """
    SELECT * FROM entry
    WHERE (:allApps = 1 OR packageName IN (:packages))
      AND (:swipedOnly = 0 OR removalReason = 'Swiped')
      AND (id IN (SELECT rowid FROM entry_fts WHERE entry_fts MATCH :ftsQuery)
        OR id IN (SELECT entryId FROM message
                  WHERE id IN (SELECT rowid FROM message_fts WHERE message_fts MATCH :ftsQuery)))
    ORDER BY postTime DESC, id DESC
    """,
  )
  abstract fun search(ftsQuery: String, allApps: Boolean, packages: List<String>, swipedOnly: Boolean): PagingSource<Int, EntryEntity>

  @Query("SELECT * FROM attachment WHERE entryId = :entryId ORDER BY id")
  abstract fun observeAttachments(entryId: Long): Flow<List<AttachmentEntity>>

  @Query("SELECT * FROM attachment ORDER BY id")
  abstract suspend fun attachmentsOldestFirst(): List<AttachmentEntity>

  @Query("DELETE FROM attachment WHERE id IN (:ids)")
  abstract suspend fun deleteAttachments(ids: List<Long>)

  @Query("SELECT fileName FROM attachment")
  abstract suspend fun allAttachmentFiles(): List<String>

  /** Marks the newest Entry of [key] as removed unless it already is. Returns the rows changed. */
  @Query(
    """
    UPDATE entry SET removalTime = :time, removalReason = :reason
    WHERE id = (SELECT MAX(id) FROM entry WHERE notificationKey = :key) AND removalReason IS NULL
    """,
  )
  abstract suspend fun recordRemoval(key: String, time: Long, reason: RemovalReason): Int

  @Query("SELECT fileName FROM attachment WHERE entryId = :id")
  protected abstract suspend fun filesOfEntry(id: Long): List<String>

  @Query("SELECT fileName FROM attachment WHERE entryId IN (SELECT id FROM entry WHERE packageName = :packageName)")
  protected abstract suspend fun filesOfApp(packageName: String): List<String>

  @Query("SELECT fileName FROM attachment WHERE entryId IN (SELECT id FROM entry WHERE postTime < :cutoff)")
  protected abstract suspend fun filesBefore(cutoff: Long): List<String>

  @Query("DELETE FROM entry")
  protected abstract suspend fun deleteEverything()

  @Query("DELETE FROM entry WHERE id = :id")
  protected abstract suspend fun deleteById(id: Long)

  @Query("DELETE FROM entry WHERE packageName = :packageName")
  protected abstract suspend fun deleteByApp(packageName: String)

  @Query("DELETE FROM entry WHERE postTime < :cutoff")
  protected abstract suspend fun deleteBefore(cutoff: Long)

  // The delete functions return the attachment files the caller must now delete.
  @Transaction
  open suspend fun delete(id: Long): List<String> = filesOfEntry(id).also { deleteById(id) }

  @Transaction
  open suspend fun deleteApp(packageName: String): List<String> =
    filesOfApp(packageName).also { deleteByApp(packageName) }

  @Transaction
  open suspend fun deleteAll(): List<String> = allAttachmentFiles().also { deleteEverything() }

  @Transaction
  open suspend fun deleteOlderThan(cutoff: Long): List<String> =
    filesBefore(cutoff).also { deleteBefore(cutoff) }
}

@Dao
interface IgnoredAppDao {
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun ignore(app: IgnoredAppEntity)

  @Query("DELETE FROM ignored_app WHERE packageName = :packageName")
  suspend fun unignore(packageName: String)

  @Query("SELECT EXISTS(SELECT 1 FROM ignored_app WHERE packageName = :packageName)")
  suspend fun isIgnored(packageName: String): Boolean

  @Query("SELECT * FROM ignored_app ORDER BY packageName")
  fun observeAll(): Flow<List<IgnoredAppEntity>>
}
