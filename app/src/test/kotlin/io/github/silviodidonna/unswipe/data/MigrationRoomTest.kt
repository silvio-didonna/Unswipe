package io.github.silviodidonna.unswipe.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.silviodidonna.unswipe.data.db.EntryDao
import io.github.silviodidonna.unswipe.data.db.FtsQuery
import io.github.silviodidonna.unswipe.data.db.MIGRATION_1_2
import io.github.silviodidonna.unswipe.data.db.MessageEntity
import io.github.silviodidonna.unswipe.data.db.UnswipeDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The 1 to 2 data migration on real Room tables (platform SQLite under Robolectric). */
@RunWith(AndroidJUnit4::class)
class MigrationRoomTest {
  private lateinit var db: UnswipeDatabase
  private lateinit var dao: EntryDao

  @Before fun open() {
    db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), UnswipeDatabase::class.java)
      .allowMainThreadQueries().build()
    dao = db.entryDao()
  }

  @After fun close() = db.close()

  private fun msg(text: String, time: Long = 1) = MessageEntity(entryId = 0, sender = "Ann", time = time, text = text)

  private fun texts(key: String) = runBlocking { dao.recentMessagesForKey(key, 100).map { it.text } }

  @Test fun keepsEachMessageOnlyInTheFirstEntryAndTheSearchIndexFollows() = runBlocking {
    dao.insertWithMessages(entry("k", text = "a"), listOf(msg("alpha", 1)))
    dao.insertWithMessages(entry("k", text = "b"), listOf(msg("alpha", 1), msg("beta", 2)))
    dao.insertWithMessages(entry("k", text = "c"), listOf(msg("alpha", 1), msg("beta", 2), msg("gamma", 3)))
    dao.insertWithMessages(entry("other", text = "a"), listOf(msg("alpha", 1)))

    MIGRATION_1_2.migrate(db.openHelper.writableDatabase)

    assertEquals(listOf("alpha", "beta", "gamma"), texts("k"))
    assertEquals(listOf("alpha"), texts("other"))
    assertEquals(listOf(1L), dao.messagesOf(1).map { it.entryId }.distinct())
    assertEquals(listOf(3L), dao.messagesOf(3).map { it.entryId }.distinct())
    val hits = db.openHelper.writableDatabase.query("SELECT COUNT(*) FROM message_fts WHERE message_fts MATCH '${FtsQuery.build("alpha")!!.replace("'", "''")}'")
    hits.moveToFirst()
    assertEquals(2, hits.getInt(0)) // one for "k", one for "other"
    hits.close()
  }

  @Test fun keepsRepeatedTextAtADifferentTime() = runBlocking {
    dao.insertWithMessages(entry("k", text = "a"), listOf(msg("ok", 1)))
    dao.insertWithMessages(entry("k", text = "b"), listOf(msg("ok", 2)))
    MIGRATION_1_2.migrate(db.openHelper.writableDatabase)
    assertEquals(listOf("ok", "ok"), texts("k"))
  }

  @Test fun sendersDeletionMarkersAreStored() = runBlocking {
    dao.insertWithMessages(entry("k", text = "a"), listOf(msg("one", 1), msg("two", 2)))
    val ids = dao.messagesOf(1).map { it.id }
    dao.markDeleted(listOf(ids[1]), 77)
    assertEquals(listOf(null, 77L), dao.messagesOf(1).map { it.deletedTime })
    assertEquals(77L, dao.observeEntryOnce(1)?.messageDeletedTime)
  }

  private suspend fun EntryDao.observeEntryOnce(id: Long) = observeEntry(id).first()
}
