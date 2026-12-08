package io.github.silviodidonna.unswipe

import java.security.KeyStore

/** Removes a Keystore key a test created, so runs do not leave keys behind on the device. */
fun deleteKeystoreKey(alias: String) {
  KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(alias)
}

fun ByteArray.startsWith(prefix: ByteArray) = size >= prefix.size && copyOf(prefix.size).contentEquals(prefix)
