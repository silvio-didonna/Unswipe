package io.github.silviodidonna.unswipe.ui.detail

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.silviodidonna.unswipe.data.attachments.AttachmentReader
import io.github.silviodidonna.unswipe.ui.common.sampleSize
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Decrypts an Attachment and decodes it off the main thread, downscaled to at most [MAX_SIDE] pixels. */
class AttachmentBitmapLoader @Inject constructor(private val reader: AttachmentReader) {
  suspend fun load(fileName: String): ImageBitmap? {
    val bytes = reader.read(fileName) ?: return null
    return withContext(Dispatchers.Default) {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
      val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_SIDE) }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
    }
  }

  private companion object {
    const val MAX_SIDE = 1080
  }
}
