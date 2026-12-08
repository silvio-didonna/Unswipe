package io.github.silviodidonna.unswipe.ui.lock

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.silviodidonna.unswipe.data.settings.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.stateIn

/** Holds the [LockController] across rotations; a new process starts locked again. */
@HiltViewModel
class LockViewModel internal constructor(private val settings: SettingsRepository, now: () -> Long) : ViewModel() {
  @Inject constructor(settings: SettingsRepository) : this(settings, SystemClock::elapsedRealtime)

  private val controller = LockController(now)

  val locked: StateFlow<Boolean> = controller.locked

  /**
   * Whether the window is marked secure. It must hold whenever the Lock is on, not only while locked:
   * the recents thumbnail is taken when the app goes to the background, before it locks.
   * Starts true so nothing shows before the setting is read.
   */
  val secure: StateFlow<Boolean> = settings.lockEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true)

  init {
    combine(settings.lockEnabled, settings.lockGraceMinutes, controller::configure).launchIn(viewModelScope)
  }

  fun onStart() = controller.onStart()

  fun onStop() = controller.onStop()

  fun unlock() = controller.unlock()

  // Lives here, not in a lambda: a rotation recreates the activity and DeviceAuth with it, losing any lambda.
  private var enableAfterAuth = false

  /** The next successful authentication turns the Lock on instead of unlocking (Settings, DECISIONS #15). */
  fun requestEnable() { enableAfterAuth = true }

  fun onAuthenticated() {
    if (enableAfterAuth) {
      enableAfterAuth = false
      settings.setLockEnabled(true)
    } else {
      unlock()
    }
  }

  fun onAuthFailed() { enableAfterAuth = false }
}
