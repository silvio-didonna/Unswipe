package io.github.silviodidonna.unswipe.data.retention

import android.content.Context
import androidx.core.content.edit

class PrefsRetentionStore(context: Context) : RetentionStore {
  private val prefs = context.getSharedPreferences("retention", Context.MODE_PRIVATE)

  override var lastRunMillis: Long?
    get() = if (prefs.contains(KEY)) prefs.getLong(KEY, 0) else null
    set(value) = prefs.edit { if (value == null) remove(KEY) else putLong(KEY, value) }

  private companion object {
    const val KEY = "last_run"
  }
}
