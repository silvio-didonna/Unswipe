package io.github.silviodidonna.unswipe.capture

import io.github.silviodidonna.unswipe.data.attachments.AttachmentStore
import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttachmentStoreTest {
  private val root = Files.createTempDirectory("att").toFile()
  private val dir = File(root, "attachments")
  private val store = AttachmentStore(dir, XorKeyWrapper())
  private val data = ByteArray(100) { it.toByte() }

  @After fun cleanUp() {
    root.deleteRecursively()
  }

  @Test fun roundTripAndEncryptedOnDisk() {
    val name = store.save(data)
    assertArrayEquals(data, store.read(name))
    assertFalse(File(dir, name).readBytes().contentEquals(data))
    assertEquals(listOf(name), store.listFiles())
    assertEquals(101L, store.sizeOf(name))
  }

  @Test fun deleteRemovesFilesAndIgnoresMissingOrPathNames() {
    val name = store.save(data)
    store.delete(listOf(name, "missing.bin", "../outside"))
    assertTrue(store.listFiles().isEmpty())
    assertEquals(0L, store.sizeOf(name))
  }

  @Test fun readAndSizeOfIgnorePathSegments() {
    val name = store.save(data)
    File(root, "secret.bin").writeBytes(ByteArray(7))
    assertArrayEquals(data, store.read("../$name"))
    assertEquals(0L, store.sizeOf("../secret.bin"))
    assertTrue(runCatching { store.read("../secret.bin") }.isFailure)
  }

  @Test fun listFilesFiltersByModifiedTime() {
    val name = store.save(data)
    File(dir, name).setLastModified(1_000)
    assertEquals(emptyList<String>(), store.listFiles(modifiedBefore = 1_000))
    assertEquals(listOf(name), store.listFiles(modifiedBefore = 1_001))
  }
}
