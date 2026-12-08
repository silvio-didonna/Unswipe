package io.github.silviodidonna.unswipe.service

import android.app.Notification
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.NotificationListenerService.RankingMap
import android.service.notification.StatusBarNotification
import androidx.core.os.BundleCompat
import androidx.core.app.NotificationCompat
import dagger.hilt.android.AndroidEntryPoint
import io.github.silviodidonna.unswipe.data.capture.CaptureRecorder
import io.github.silviodidonna.unswipe.data.capture.Housekeeping
import io.github.silviodidonna.unswipe.data.capture.ImageSource
import io.github.silviodidonna.unswipe.data.capture.RawMessage
import io.github.silviodidonna.unswipe.data.capture.RawNotification
import io.github.silviodidonna.unswipe.data.capture.removalReasonOf
import java.time.Clock
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class UnswipeListenerService : NotificationListenerService() {
  @Inject lateinit var recorder: CaptureRecorder
  @Inject lateinit var housekeeping: Housekeeping
  @Inject lateinit var status: ListenerStatus
  @Inject lateinit var clock: Clock

  private sealed interface Event {
    class Posted(val raw: RawNotification) : Event
    class Removed(val key: String, val time: Long, val reason: Int) : Event
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  // One consumer keeps posts and removals in the order the system delivered them.
  private val events = Channel<Event>(Channel.UNLIMITED)

  override fun onCreate() {
    super.onCreate()
    scope.launch {
      for (event in events) {
        try {
          when (event) {
            is Event.Posted -> {
              // The label lookup is a binder call, so it happens here and not in the callback.
              recorder.onPosted(event.raw.copy(appLabel = appLabel(event.raw.packageName)))
              // Keeps the daily cleanup running when the listener stays bound for days.
              housekeeping.runRetentionIfDue()
            }
            is Event.Removed -> recorder.onRemoved(event.key, event.time, removalReasonOf(event.reason))
          }
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          // One bad notification must not stop capture; nothing is logged because it holds user content.
        }
      }
    }
  }

  override fun onListenerConnected() {
    status.setConnected(true)
    scope.launch {
      try {
        housekeeping.run()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Cleanup is retried on the next start.
      }
    }
  }

  override fun onListenerDisconnected() {
    status.setConnected(false)
    requestRebind(ComponentName(this, UnswipeListenerService::class.java))
  }

  override fun onNotificationPosted(sbn: StatusBarNotification) {
    events.trySend(Event.Posted(extract(sbn)))
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification, rankingMap: RankingMap, reason: Int) {
    events.trySend(Event.Removed(sbn.key, clock.millis(), reason))
  }

  override fun onDestroy() {
    status.setConnected(false)
    scope.cancel()
    super.onDestroy()
  }

  private fun extract(sbn: StatusBarNotification): RawNotification {
    val n = sbn.notification
    val extras = n.extras
    val messages = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n)?.messages.orEmpty().mapNotNull {
      val text = it.text?.toString() ?: return@mapNotNull null
      val image = it.dataUri?.takeIf { _ -> it.dataMimeType?.startsWith("image/") == true }
      RawMessage(it.person?.name?.toString(), it.timestamp, text, image?.let { uri -> ImageSource.Uri(uri.toString()) })
    }
    // Since API 31 a big picture given as an Icon is stored under EXTRA_PICTURE_ICON, not EXTRA_PICTURE.
    val picture = BundleCompat.getParcelable(extras, Notification.EXTRA_PICTURE, Bitmap::class.java)?.let { ImageSource.Bitmap(it) }
      ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        BundleCompat.getParcelable(extras, Notification.EXTRA_PICTURE_ICON, Icon::class.java)?.let { ImageSource.Icon(it) }
      } else {
        null
      }
    return RawNotification(
      key = sbn.key,
      packageName = sbn.packageName,
      appLabel = sbn.packageName, // placeholder, resolved by the consumer
      postTime = sbn.postTime,
      channelId = n.channelId,
      category = n.category,
      ongoing = n.flags and Notification.FLAG_ONGOING_EVENT != 0,
      foregroundService = n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0,
      groupSummary = n.flags and Notification.FLAG_GROUP_SUMMARY != 0,
      progressShown = extras.getInt(Notification.EXTRA_PROGRESS_MAX) > 0 ||
        extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE),
      title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
      text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
      bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
      actionLabels = (n.actions ?: emptyArray()).mapNotNull { it.title?.toString() },
      messages = messages,
      bigPicture = picture,
    )
  }

  // Packages without a launcher activity are invisible without QUERY_ALL_PACKAGES (ADR 0002): fall back to the id.
  private fun appLabel(packageName: String) = try {
    packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()
  } catch (_: PackageManager.NameNotFoundException) {
    packageName
  }
}
