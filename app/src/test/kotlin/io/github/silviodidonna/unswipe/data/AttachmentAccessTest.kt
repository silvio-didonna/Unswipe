package io.github.silviodidonna.unswipe.data

import io.github.silviodidonna.unswipe.capture.XorKeyWrapper
import io.github.silviodidonna.unswipe.data.attachments.AttachmentReader
import io.github.silviodidonna.unswipe.data.attachments.AttachmentStore
import io.github.silviodidonna.unswipe.data.attachments.DataEraser
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AttachmentAccessTest {
  private val root = Files.createTempDirectory("att").toFile()
  private val store = AttachmentStore(root.resolve("a"), XorKeyWrapper())
  private val reader = AttachmentReader(store, Dispatchers.Unconfined)
  private val dao = FakeEntryDao()
  private val repo = NotificationRepository(dao, FakeIgnoredAppDao())

  @After fun cleanUp() {
    root.deleteRecursively()
  }

  @Test fun readsDecryptedBytesAndNullWhenMissing() = runTest {
    val bytes = byteArrayOf(1, 2, 3)
    assertArrayEquals(bytes, reader.read(store.save(bytes)))
    assertNull(reader.read("missing.bin"))
  }

  @Test fun eraserDeletesRowsAndFiles() = runTest {
    val keep = store.save(byteArrayOf(1))
    val gone = store.save(byteArrayOf(2))
    val a = repo.insert(entry(key = "a", pkg = "p1"))!!
    val b = repo.insert(entry(key = "b", pkg = "p2"))!!
    repo.addAttachment(a, gone)
    repo.addAttachment(b, keep)
    val eraser = DataEraser(repo, reader)
    eraser.deleteApp("p1")
    assertEquals(listOf(keep), store.listFiles())
    eraser.deleteAllData()
    assertEquals(emptyList<String>(), store.listFiles())
    assertEquals(emptyList<Any>(), dao.entries.value)
  }
}
