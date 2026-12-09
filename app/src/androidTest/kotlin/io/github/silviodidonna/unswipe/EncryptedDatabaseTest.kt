package io.github.silviodidonna.unswipe

import android.content.Context
import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.silviodidonna.unswipe.data.db.EntryEntity
import io.github.silviodidonna.unswipe.data.db.FtsQuery
import io.github.silviodidonna.unswipe.data.db.MessageEntity
import io.github.silviodidonna.unswipe.data.db.UnswipeDatabase
import java.util.UUID
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The real Room + SQLCipher stack on a device (ADR 0001). */
@RunWith(AndroidJUnit4::class)
class EncryptedDatabaseTest {
  private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
  private val name = "test-${UUID.randomUUID()}.db"
  private val passphrase = ByteArray(32) { it.toByte() }
  private val opened = mutableListOf<UnswipeDatabase>()

  @Before fun loadNativeLibrary() {
    System.loadLibrary("sqlcipher")
  }

  @After fun tearDown() {
    opened.forEach { it.close() }
    context.deleteDatabase(name)
  }

  private fun open(key: ByteArray) = Room.databaseBuilder(context, UnswipeDatabase::class.java, name)
    .openHelperFactory(SupportOpenHelperFactory(key)).build().also(opened::add)

  private fun entry(title: String, text: String) = EntryEntity(
    packageName = "com.example.chat", appLabel = "Chat", title = title, text = text, bigText = null,
    postTime = 1_000, channelId = null, category = null, notificationKey = "k-$title",
  )

  private fun search(db: UnswipeDatabase, input: String) =
    runBlocking {
      val page = db.entryDao().search(FtsQuery.build(input)!!, true, emptyList(), false).load(PagingSource.LoadParams.Refresh(null, 10, false))
      (page as PagingSource.LoadResult.Page).data
    }

  @Test fun insertedEntriesAreFoundByFullTextSearchInEntriesAndMessages() = runBlocking {
    val dao = open(passphrase).entryDao()
    dao.insertWithMessages(entry("Lunch", "Noon at the usual place"), listOf(MessageEntity(entryId = 0, sender = "Ana", time = 1, text = "see you at the bistro")))
    dao.insertWithMessages(entry("Invoice", "Your invoice is ready"), emptyList())
    val db = opened.single()
    assertEquals(listOf("Lunch"), search(db, "usu").map { it.title })
    assertEquals(listOf("Lunch"), search(db, "BISTRO").map { it.title })
    assertEquals(listOf("Invoice"), search(db, "invoice ready").map { it.title })
    assertTrue(search(db, "missing").isEmpty())
  }

  @Test fun reopeningWithTheSamePassphraseKeepsTheData() = runBlocking {
    open(passphrase).entryDao().insertWithMessages(entry("Lunch", "Noon"), emptyList())
    opened.single().close()
    assertEquals(1, search(open(passphrase), "lunch").size)
  }

  @Test fun wrongPassphraseCannotOpenTheDatabase() = runBlocking {
    open(passphrase).entryDao().insertWithMessages(entry("Lunch", "Noon"), emptyList())
    opened.single().close()
    val wrong = open(ByteArray(32) { 1 })
    assertTrue(runCatching { wrong.openHelper.writableDatabase }.isFailure)
  }

  @Test fun fileIsNotPlainSqliteAndHoldsNoPlainText() = runBlocking {
    open(passphrase).entryDao().insertWithMessages(entry("Lunch", "Noon at the usual place"), emptyList())
    opened.single().close()
    val bytes = context.getDatabasePath(name).readBytes()
    assertFalse(bytes.startsWith("SQLite format 3".toByteArray()))
    assertFalse(String(bytes, Charsets.ISO_8859_1).contains("usual place"))
  }
}
