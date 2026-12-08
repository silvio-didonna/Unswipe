package io.github.silviodidonna.unswipe.ui.recording

/** The card the timeline shows about OEM background kills (DECISIONS #29). */
enum class KeepAliveHint {
  None,

  /** One-time offer of the "Keep recording on" steps. */
  Offer,

  /** Listener looks alive but no new Entry arrived for longer than the threshold. */
  Stale,
}

private const val HOUR_MILLIS = 60 * 60 * 1000L

/**
 * [lastCaptureMillis] is the post time of the newest Entry (null: none yet, so nothing to warn about).
 * [dismissedFor] is the newest-Entry time whose Stale card was dismissed (0 = none). Stale wins over Offer;
 * no card shows while the stopped banner does.
 */
fun keepAliveHint(
  state: RecordingState,
  lastCaptureMillis: Long?,
  nowMillis: Long,
  staleHours: Int,
  offered: Boolean,
  dismissedFor: Long,
): KeepAliveHint = when {
  state != RecordingState.Active -> KeepAliveHint.None
  lastCaptureMillis != null && lastCaptureMillis != dismissedFor && nowMillis - lastCaptureMillis > staleHours * HOUR_MILLIS -> KeepAliveHint.Stale
  !offered -> KeepAliveHint.Offer
  else -> KeepAliveHint.None
}
