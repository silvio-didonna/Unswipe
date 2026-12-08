package io.github.silviodidonna.unswipe.ui

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow

/** Keeps the splash screen up until the main timeline has its first page, but never longer than [MAX_HOLD_MILLIS]. */
@Singleton
class StartupGate @Inject constructor() {
  private val ready = MutableStateFlow(false)

  fun markReady() {
    ready.value = true
  }

  fun keepSplash(elapsedMillis: Long): Boolean = !ready.value && elapsedMillis < MAX_HOLD_MILLIS

  companion object {
    const val MAX_HOLD_MILLIS = 1_500L
  }
}
