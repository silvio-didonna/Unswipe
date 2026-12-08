package io.github.silviodidonna.unswipe.ui.recording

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
