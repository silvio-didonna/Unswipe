package io.github.silviodidonna.unswipe.data.capture

import android.content.Context
import androidx.core.content.edit
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod

/** User choices that steer capture; the settings screen comes in phase 4. */
interface CaptureSettings {
  var attachmentsEnabled: Boolean
  var attachmentExcludedApps: Set<String>
  var captureOngoing: Boolean
  var attachmentCapBytes: Long
  var retentionPeriod: RetentionPeriod
  var lockEnabled: Boolean

  /** One of [LOCK_GRACE_MINUTES]. */
  var lockGraceMinutes: Int

  /** True once the "Keep recording on" offer was answered, so it is shown only once. */
  var keepAliveOffered: Boolean

  /** One of [STALE_HOURS]: how long without a new Entry before the "capture looks stopped" card shows. */
  var staleHours: Int

  /** Post time of the newest Entry whose "capture looks stopped" card was dismissed; 0 = none. */
  var staleDismissedFor: Long

  companion object {
    /** Allowed hours without a new Entry before the capture looks stopped (DECISIONS #29). */
    val STALE_HOURS = listOf(6, 12, 24, 48)

    const val DEFAULT_STALE_HOURS = 12

    /** Allowed grace periods before the Lock engages (DECISIONS #15). */
    val LOCK_GRACE_MINUTES = listOf(0, 1, 5)

    const val DEFAULT_CAP_BYTES = 500L * 1024 * 1024
  }
}

class PrefsCaptureSettings(context: Context) : CaptureSettings {
  private val prefs = context.getSharedPreferences("capture", Context.MODE_PRIVATE)

  override var attachmentsEnabled: Boolean
    get() = prefs.getBoolean("attachments", false)
    set(value) = prefs.edit { putBoolean("attachments", value) }

  override var attachmentExcludedApps: Set<String>
    get() = prefs.getStringSet("excluded_apps", emptySet()).orEmpty().toSet()
    set(value) = prefs.edit { putStringSet("excluded_apps", value) }

  override var captureOngoing: Boolean
    get() = prefs.getBoolean("ongoing", false)
    set(value) = prefs.edit { putBoolean("ongoing", value) }

  override var attachmentCapBytes: Long
    get() = prefs.getLong("cap_bytes", CaptureSettings.DEFAULT_CAP_BYTES)
    set(value) = prefs.edit { putLong("cap_bytes", value) }

  override var retentionPeriod: RetentionPeriod
    get() = RetentionPeriod.entries.firstOrNull { it.name == prefs.getString("retention", null) } ?: RetentionPeriod.Default
    set(value) = prefs.edit { putString("retention", value.name) }

  override var lockEnabled: Boolean
    get() = prefs.getBoolean("lock", false)
    set(value) = prefs.edit { putBoolean("lock", value) }

  override var lockGraceMinutes: Int
    get() = prefs.getInt("lock_grace", 0).takeIf { it in CaptureSettings.LOCK_GRACE_MINUTES } ?: 0
    set(value) {
      require(value in CaptureSettings.LOCK_GRACE_MINUTES) { "Unsupported grace: $value" }
      prefs.edit { putInt("lock_grace", value) }
    }

  override var keepAliveOffered: Boolean
    get() = prefs.getBoolean("keep_alive_offered", false)
    set(value) = prefs.edit { putBoolean("keep_alive_offered", value) }

  override var staleHours: Int
    get() = prefs.getInt("stale_hours", CaptureSettings.DEFAULT_STALE_HOURS).takeIf { it in CaptureSettings.STALE_HOURS }
      ?: CaptureSettings.DEFAULT_STALE_HOURS
    set(value) {
      require(value in CaptureSettings.STALE_HOURS) { "Unsupported stale hours: $value" }
      prefs.edit { putInt("stale_hours", value) }
    }

  override var staleDismissedFor: Long
    get() = prefs.getLong("stale_dismissed_for", 0)
    set(value) = prefs.edit { putLong("stale_dismissed_for", value) }
}
