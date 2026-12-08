package io.github.silviodidonna.unswipe.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Encrypts small secrets with a key that never leaves secure storage. */
interface KeyWrapper {
  fun wrap(plain: ByteArray): ByteArray

  fun unwrap(wrapped: ByteArray): ByteArray
}

/** AES-GCM wrapper backed by an Android Keystore key. Output is IV (12 bytes) + ciphertext. */
class KeystoreKeyWrapper(private val alias: String = "unswipe_db_wrap_key") : KeyWrapper {
  override fun wrap(plain: ByteArray): ByteArray {
    val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
    return cipher.iv + cipher.doFinal(plain)
  }

  override fun unwrap(wrapped: ByteArray): ByteArray {
    val cipher = Cipher.getInstance(TRANSFORMATION).apply {
      init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, wrapped, 0, IV_BYTES))
    }
    return cipher.doFinal(wrapped, IV_BYTES, wrapped.size - IV_BYTES)
  }

  private fun key(): SecretKey {
    val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
    (store.getKey(alias, null) as? SecretKey)?.let { return it }
    val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .setKeySize(256)
      .build()
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).apply { init(spec) }.generateKey()
  }

  private companion object {
    const val PROVIDER = "AndroidKeyStore"
    const val TRANSFORMATION = "AES/GCM/NoPadding"
    const val IV_BYTES = 12
    const val TAG_BITS = 128
  }
}

/**
 * The database passphrase: 32 random bytes created on first run, stored in [file] wrapped by
 * [wrapper]. Never logged. If the wrapping key is lost, unwrap throws and the history is gone (ADR 0001).
 */
class DatabasePassphrase(
  private val wrapper: KeyWrapper,
  private val file: File,
  private val random: SecureRandom = SecureRandom(),
) {
  fun get(): ByteArray {
    if (file.exists()) return wrapper.unwrap(file.readBytes())
    val passphrase = ByteArray(SIZE).also(random::nextBytes)
    val tmp = File(file.parentFile, file.name + ".tmp")
    tmp.writeBytes(wrapper.wrap(passphrase))
    check(tmp.renameTo(file)) { "Could not store the wrapped passphrase" }
    return passphrase
  }

  private companion object {
    const val SIZE = 32
  }
}
