package io.github.silviodidonna.unswipe.ui.lock

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Decides whether the Lock is engaged. Starts locked, so a cold start or a first launch with the Lock on
 * asks for authentication. [now] must be monotonic (elapsed realtime), so clock changes cannot skip the grace.
 */
class LockController(private val now: () -> Long) {
  private val _locked = MutableStateFlow(true)
  val locked: StateFlow<Boolean> = _locked

  private var enabled = false
  private var graceMillis = 0L
  private var stoppedAt: Long? = null

  /**
   * Follows the settings. While the Lock is off the app counts as unlocked; turning it on needs an
   * authentication first (Settings), so it stays unlocked until the next background.
   */
  fun configure(enabled: Boolean, graceMinutes: Int) {
    this.enabled = enabled
    graceMillis = graceMinutes * 60_000L
    if (!enabled) _locked.value = false
  }

  fun onStop() {
    stoppedAt = now()
  }

  fun onStart() {
    val since = stoppedAt ?: return
    stoppedAt = null
    if (enabled && now() - since >= graceMillis) _locked.value = true
  }

  fun unlock() {
    _locked.value = false
  }
}
