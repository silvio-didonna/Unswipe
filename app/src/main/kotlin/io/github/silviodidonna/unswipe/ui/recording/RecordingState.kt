package io.github.silviodidonna.unswipe.ui.recording

import io.github.silviodidonna.unswipe.R

enum class RecordingState {
  /** Access not granted and the user has not seen the disclosure yet. */
  Onboarding,

  /** Access revoked: history stays browsable, recording is stopped (DECISIONS #25). */
  AccessOff,

  /** Access granted but the system has not bound the listener. */
  Disconnected,
  Active,
}

fun recordingState(accessGranted: Boolean, connected: Boolean, onboardingDone: Boolean) = when {
  !accessGranted && !onboardingDone -> RecordingState.Onboarding
  !accessGranted -> RecordingState.AccessOff
  !connected -> RecordingState.Disconnected
  else -> RecordingState.Active
}

val RecordingState.showBanner get() = this == RecordingState.AccessOff || this == RecordingState.Disconnected

/** Access on but listener unbound: the way out is to toggle Unswipe in the system settings, so say that. */
val RecordingState.bannerMessage get() = if (this == RecordingState.Disconnected) R.string.recording_disconnected else R.string.recording_stopped
