package io.github.silviodidonna.unswipe.data.attachments

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.scale
import androidx.core.net.toUri
import io.github.silviodidonna.unswipe.data.capture.ImageLoader
import io.github.silviodidonna.unswipe.data.capture.ImageSource
import io.github.silviodidonna.unswipe.data.capture.MAX_IMAGE_SIDE
import io.github.silviodidonna.unswipe.data.capture.scaledSize
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Thin Android wrapper: decode, downscale to [MAX_IMAGE_SIDE] px, compress to WebP. Errors propagate to the recorder. */
class AndroidImageLoader(private val context: Context) : ImageLoader {
  override suspend fun load(source: ImageSource): ByteArray? = withContext(Dispatchers.IO) {
    val bitmap = when (source) {
      is ImageSource.Bitmap -> source.bitmap as? Bitmap
      is ImageSource.Icon -> (source.icon as? Icon)?.let(::render)
      is ImageSource.Uri -> decode(source.uri.toUri())
    } ?: return@withContext null
    val (w, h) = scaledSize(bitmap.width, bitmap.height)
    val scaled = if (w == bitmap.width && h == bitmap.height) bitmap else bitmap.scale(w, h)
    ByteArrayOutputStream().also { scaled.compress(FORMAT, QUALITY, it) }.toByteArray()
  }

  // An Icon can be a resource, a file or a content Uri; drawing it handles all of them. Capped before allocating.
  private fun render(icon: Icon): Bitmap? {
    val drawable = icon.loadDrawable(context) ?: return null
    if (drawable.intrinsicWidth <= 0 || drawable.intrinsicHeight <= 0) return null
    val (w, h) = scaledSize(drawable.intrinsicWidth, drawable.intrinsicHeight)
    return drawable.toBitmap(w, h)
  }

  private fun decode(uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    // Power-of-two subsampling keeps huge photos from filling memory; exact scaling happens after.
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_IMAGE_SIDE) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
  }

  private companion object {
    const val QUALITY = 80

    @Suppress("DEPRECATION")
    val FORMAT = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
  }
}
