package io.github.silviodidonna.unswipe.data.capture

import android.service.notification.NotificationListenerService
import io.github.silviodidonna.unswipe.data.db.EntryEntity
import io.github.silviodidonna.unswipe.data.db.MessageEntity
import io.github.silviodidonna.unswipe.data.db.RemovalReason

class MappedNotification(val entry: EntryEntity, val messages: List<MessageEntity>)

/** Decides which notifications are stored (DECISIONS #11) and builds the Entry. */
class NotificationMapper(private val ownPackage: String) {
  /** Null when the notification must be ignored. System apps are stored. */
  fun map(raw: RawNotification, captureOngoing: Boolean): MappedNotification? {
    if (raw.packageName == ownPackage || raw.groupSummary || raw.progressShown) return null
    if ((raw.ongoing || raw.foregroundService) && !captureOngoing) return null
    val entry = EntryEntity(
      packageName = raw.packageName, appLabel = raw.appLabel, title = raw.title, text = raw.text,
      bigText = raw.bigText, postTime = raw.postTime, channelId = raw.channelId, category = raw.category,
      notificationKey = raw.key, actionLabels = raw.actionLabels,
    )
    return MappedNotification(entry, raw.messages.map { MessageEntity(entryId = 0, sender = it.sender, time = it.time, text = it.text) })
  }
}

/** Maps a NotificationListenerService.REASON_* value; only the user's own gestures are Swiped or Cleared. */
fun removalReasonOf(reason: Int) = when (reason) {
  NotificationListenerService.REASON_CANCEL -> RemovalReason.Swiped
  NotificationListenerService.REASON_CANCEL_ALL -> RemovalReason.Cleared
  else -> RemovalReason.Cancelled
}

/** Longest side, in px, of a stored image. */
const val MAX_IMAGE_SIDE = 1080

/** Fits (width, height) inside [max] on the longest side, keeping the aspect ratio; never upscales. */
fun scaledSize(width: Int, height: Int, max: Int = MAX_IMAGE_SIDE): Pair<Int, Int> {
  val longest = maxOf(width, height)
  if (longest <= max) return width to height
  val factor = max.toDouble() / longest
  return maxOf(1, Math.round(width * factor).toInt()) to maxOf(1, Math.round(height * factor).toInt())
}
