package io.github.silviodidonna.unswipe.service

import kotlinx.coroutines.delay

const val FALLBACK_FIRST_DELAY_MILLIS = 5_000L
const val FALLBACK_RETRY_MILLIS = 30_000L
const val FALLBACK_MAX_ATTEMPTS = 3

/**
 * Fallback when requestRebind did not bind the listener: restarts the component after a first delay, then every
 * retry interval, at most [maxAttempts] times in total ([attempts] counts across calls). Stops once connected;
 * cancelling the caller stops it too.
 */
suspend fun restartListenerUntilConnected(
  isConnected: () -> Boolean,
  restart: () -> Unit,
  attempts: () -> Int,
  onAttempt: () -> Unit,
  maxAttempts: Int = FALLBACK_MAX_ATTEMPTS,
) {
  delay(FALLBACK_FIRST_DELAY_MILLIS)
  while (!isConnected() && attempts() < maxAttempts) {
    onAttempt()
    restart()
    delay(FALLBACK_RETRY_MILLIS)
  }
}
