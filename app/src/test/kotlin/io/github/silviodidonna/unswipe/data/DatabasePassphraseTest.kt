package io.github.silviodidonna.unswipe.data

import io.github.silviodidonna.unswipe.data.security.DatabasePassphrase
import io.github.silviodidonna.unswipe.data.security.KeyWrapper
import java.io.File
import java.security.SecureRandom
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DatabasePassphraseTest {
  @get:Rule val tmp = TemporaryFolder()

  /** Reversible stand-in for the Keystore: just flips bits so plain text is not stored as is. */
  private object XorWrapper : KeyWrapper {
    override fun wrap(plain: ByteArray) = ByteArray(plain.size) { (plain[it].toInt() xor 0x5A).toByte() }

    override fun unwrap(wrapped: ByteArray) = wrap(wrapped)
  }

  @Test fun generatesOnceAndReusesIt() {
    val file = File(tmp.root, "db.key")
    val first = DatabasePassphrase(XorWrapper, file, SecureRandom()).get()
    val second = DatabasePassphrase(XorWrapper, file, SecureRandom()).get()
    assertEquals(32, first.size)
    assertArrayEquals(first, second)
  }

  @Test fun storesOnlyTheWrappedForm() {
    val file = File(tmp.root, "db.key")
    val passphrase = DatabasePassphrase(XorWrapper, file).get()
    assertFalse(passphrase.contentEquals(file.readBytes()))
    assertArrayEquals(passphrase, XorWrapper.unwrap(file.readBytes()))
    assertFalse(File(tmp.root, "db.key.tmp").exists())
  }

  @Test fun differentInstallsGetDifferentPassphrases() {
    val a = DatabasePassphrase(XorWrapper, File(tmp.root, "a")).get()
    val b = DatabasePassphrase(XorWrapper, File(tmp.root, "b")).get()
    assertTrue(!a.contentEquals(b))
  }
}
