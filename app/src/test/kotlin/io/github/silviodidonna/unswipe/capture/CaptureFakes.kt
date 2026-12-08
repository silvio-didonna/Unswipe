package io.github.silviodidonna.unswipe.capture

import io.github.silviodidonna.unswipe.data.capture.CaptureSettings
import io.github.silviodidonna.unswipe.data.capture.ImageLoader
import io.github.silviodidonna.unswipe.data.capture.ImageSource
import io.github.silviodidonna.unswipe.data.capture.RawNotification
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod
import io.github.silviodidonna.unswipe.data.security.KeyWrapper

class FakeCaptureSettings(
  override var attachmentsEnabled: Boolean = false,
  override var attachmentExcludedApps: Set<String> = emptySet(),
  override var captureOngoing: Boolean = false,
  override var attachmentCapBytes: Long = CaptureSettings.DEFAULT_CAP_BYTES,
  override var retentionPeriod: RetentionPeriod = RetentionPeriod.Default,
  override var lockEnabled: Boolean = false,
  override var lockGraceMinutes: Int = 0,
  override var keepAliveOffered: Boolean = false,
  override var staleHours: Int = CaptureSettings.DEFAULT_STALE_HOURS,
  override var staleDismissedFor: Long = 0,
) : CaptureSettings

/** Reversible stand-in for the Keystore: XOR keeps the size close to real and proves bytes are transformed. */
class XorKeyWrapper : KeyWrapper {
  override fun wrap(plain: ByteArray) = byteArrayOf(0x5A) + plain.map { (it.toInt() xor 0x5A).toByte() }
  override fun unwrap(wrapped: ByteArray) = wrapped.drop(1).map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
}

class FakeImageLoader(var bytes: ByteArray? = ByteArray(10) { it.toByte() }, var failure: Exception? = null) : ImageLoader {
  val loaded = mutableListOf<ImageSource>()
  override suspend fun load(source: ImageSource): ByteArray? {
    loaded += source
    failure?.let { throw it }
    return bytes
  }
}

fun raw(
  key: String = "k1",
  pkg: String = "com.example.chat",
  text: String? = "hello",
  ongoing: Boolean = false,
  foregroundService: Boolean = false,
  groupSummary: Boolean = false,
  progressShown: Boolean = false,
  bigPicture: ImageSource? = null,
) = RawNotification(
  key = key, packageName = pkg, appLabel = "Chat", postTime = 1_000, title = "Title", text = text,
  ongoing = ongoing, foregroundService = foregroundService, groupSummary = groupSummary,
  progressShown = progressShown, bigPicture = bigPicture, actionLabels = listOf("Reply"),
)
