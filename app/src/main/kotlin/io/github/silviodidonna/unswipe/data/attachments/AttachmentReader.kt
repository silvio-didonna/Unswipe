package io.github.silviodidonna.unswipe.data.attachments

import java.io.IOException
import java.security.GeneralSecurityException
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads and deletes Attachment files off the main thread; decoding to a bitmap is up to the UI. */
class AttachmentReader(private val store: AttachmentStore, private val io: CoroutineDispatcher) {
  @Inject constructor(store: AttachmentStore) : this(store, Dispatchers.IO)

  /** Decrypted bytes, or null when the file is missing or cannot be decrypted. */
  suspend fun read(fileName: String): ByteArray? = withContext(io) {
    try {
      store.read(fileName)
    } catch (e: CancellationException) {
      throw e
    } catch (e: IOException) {
      null
    } catch (e: GeneralSecurityException) {
      null
    }
  }

  suspend fun delete(fileNames: Collection<String>) = withContext(io) { store.delete(fileNames) }
}
