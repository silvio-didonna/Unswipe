package io.github.silviodidonna.unswipe

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.silviodidonna.unswipe.data.attachments.AndroidImageLoader
import io.github.silviodidonna.unswipe.data.capture.ImageSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Real bitmap decoding and WebP encoding, which the JVM tests fake. */
@RunWith(AndroidJUnit4::class)
class AndroidImageLoaderTest {
  private val loader = AndroidImageLoader(InstrumentationRegistry.getInstrumentation().targetContext)

  private fun decode(webp: ByteArray) = BitmapFactory.decodeByteArray(webp, 0, webp.size)

  private fun assertWebp(bytes: ByteArray) {
    assertTrue(bytes.isNotEmpty())
    assertTrue(bytes.startsWith("RIFF".toByteArray()))
    assertEquals("WEBP", String(bytes, 8, 4))
  }

  @Test fun bigIconIsScaledDownToAtMost1080pxAndEncodedAsWebp() = runBlocking {
    val icon = Icon.createWithBitmap(Bitmap.createBitmap(3000, 1500, Bitmap.Config.ARGB_8888))
    val bytes = loader.load(ImageSource.Icon(icon))!!
    assertWebp(bytes)
    val image = decode(bytes)
    assertEquals(1080, image.width)
    assertEquals(540, image.height)
  }

  @Test fun smallBitmapKeepsItsSize() = runBlocking {
    val bytes = loader.load(ImageSource.Bitmap(Bitmap.createBitmap(100, 50, Bitmap.Config.ARGB_8888)))!!
    assertWebp(bytes)
    assertEquals(100, decode(bytes).width)
    assertEquals(50, decode(bytes).height)
  }
}
