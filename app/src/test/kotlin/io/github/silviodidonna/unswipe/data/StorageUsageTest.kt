package io.github.silviodidonna.unswipe.data

import io.github.silviodidonna.unswipe.capture.XorKeyWrapper
import io.github.silviodidonna.unswipe.data.attachments.AttachmentStore
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class StorageUsageTest {
  private val root = Files.createTempDirectory("usage").toFile()
  private val store = AttachmentStore(root.resolve("a"), XorKeyWrapper())
  private val db = root.resolve("unswipe.db")
  private val usage = StorageUsage(db, store, Dispatchers.Unconfined)

  @After fun cleanUp() {
    root.deleteRecursively()
  }

  @Test fun countsZeroWhenNothingExists() = runTest { assertEquals(0L, usage.bytes()) }

  @Test fun addsDatabaseFilesAndAttachments() = runTest {
    db.writeBytes(ByteArray(100))
    root.resolve("unswipe.db-wal").writeBytes(ByteArray(10))
    val name = store.save(ByteArray(5))
    assertEquals(110L + store.sizeOf(name), usage.bytes())
  }
}
