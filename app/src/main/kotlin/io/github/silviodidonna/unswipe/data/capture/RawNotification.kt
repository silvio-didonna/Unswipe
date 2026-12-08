package io.github.silviodidonna.unswipe.data.capture

/** Where a notification image can be read from. Resolved to bytes by an [ImageLoader]. */
sealed interface ImageSource {
  data class Uri(val uri: String) : ImageSource

  /** An android.graphics.Bitmap, typed as Any so the capture model stays testable on the JVM. */
  class Bitmap(val bitmap: Any) : ImageSource

  /** An android.graphics.drawable.Icon (EXTRA_PICTURE_ICON, API 31+), typed as Any for the same reason. */
  class Icon(val icon: Any) : ImageSource
}

data class RawMessage(val sender: String?, val time: Long, val text: String, val image: ImageSource? = null)

/** A notification as read from the system, before the ignore rules. Never log it. */
data class RawNotification(
  val key: String,
  val packageName: String,
  val appLabel: String,
  val postTime: Long,
  val channelId: String? = null,
  val category: String? = null,
  val ongoing: Boolean = false,
  val foregroundService: Boolean = false,
  val groupSummary: Boolean = false,
  /** True while a progress bar (determinate or not) is showing. */
  val progressShown: Boolean = false,
  val title: String? = null,
  val text: String? = null,
  val bigText: String? = null,
  val actionLabels: List<String> = emptyList(),
  val messages: List<RawMessage> = emptyList(),
  val bigPicture: ImageSource? = null,
)
