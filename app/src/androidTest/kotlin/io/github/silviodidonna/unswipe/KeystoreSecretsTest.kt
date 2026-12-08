package io.github.silviodidonna.unswipe

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.silviodidonna.unswipe.data.attachments.AttachmentStore
import io.github.silviodidonna.unswipe.data.security.DatabasePassphrase
import io.github.silviodidonna.unswipe.data.security.KeystoreKeyWrapper
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The real Android Keystore: wrapped passphrase and encrypted attachment files (ADR 0001, ADR 0004). */
@RunWith(AndroidJUnit4::class)
class KeystoreSecretsTest {
  private val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "keystore-test-${UUID.randomUUID()}")
  private val alias = "unswipe_test_${UUID.randomUUID()}"

  @Before fun setUp() {
    dir.mkdirs()
  }

  @After fun tearDown() {
    dir.deleteRecursively()
    deleteKeystoreKey(alias)
  }

  @Test fun passphraseIsGeneratedOnceAndReusedAfterReopen() {
    val file = File(dir, "db.key")
    val first = DatabasePassphrase(KeystoreKeyWrapper(alias), file).get()
    val second = DatabasePassphrase(KeystoreKeyWrapper(alias), file).get()
    assertEquals(32, first.size)
    assertArrayEquals(first, second)
  }

  @Test fun passphraseIsNeverPlainOnDisk() {
    val file = File(dir, "db.key")
    val passphrase = DatabasePassphrase(KeystoreKeyWrapper(alias), file).get()
    val stored = file.readBytes()
    assertEquals(12 + 32 + 16, stored.size) // IV + ciphertext + GCM tag
    assertFalse(String(stored, Charsets.ISO_8859_1).contains(String(passphrase, Charsets.ISO_8859_1)))
  }

  @Test fun attachmentRoundTripsAndFileIsNotAnImage() {
    val png = ByteArrayOutputStream().also { Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    val webp = ByteArrayOutputStream().also {
      @Suppress("DEPRECATION") Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.WEBP, 80, it)
    }.toByteArray()
    val store = AttachmentStore(dir, KeystoreKeyWrapper(alias))
    for (image in listOf(png, webp)) {
      val name = store.save(image)
      val onDisk = File(dir, name).readBytes()
      assertArrayEquals(image, store.read(name))
      assertFalse(onDisk.contentEquals(image))
      assertFalse(onDisk.startsWith(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte())))
      assertFalse(onDisk.startsWith("RIFF".toByteArray()))
    }
    assertTrue(store.listFiles().size == 2)
  }
}
