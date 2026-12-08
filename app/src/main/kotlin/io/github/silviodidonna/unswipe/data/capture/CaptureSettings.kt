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

  companion object {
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
}
