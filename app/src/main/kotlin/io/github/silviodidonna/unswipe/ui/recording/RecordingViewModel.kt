package io.github.silviodidonna.unswipe.ui.recording

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.capture.Housekeeping
import io.github.silviodidonna.unswipe.data.settings.SettingsRepository
import io.github.silviodidonna.unswipe.service.ListenerStatus
import io.github.silviodidonna.unswipe.service.RecordingEnvironment
import io.github.silviodidonna.unswipe.service.restartListenerUntilConnected
import io.github.silviodidonna.unswipe.ui.StartupGate
import java.time.Clock
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RecordingViewModel @Inject constructor(
  private val env: RecordingEnvironment,
  status: ListenerStatus,
  housekeeping: Housekeeping,
  repository: NotificationRepository,
  private val settings: SettingsRepository,
  private val clock: Clock,
  startupGate: StartupGate,
) : ViewModel() {
  private var restarts = 0 // per ViewModel, which lives as long as the process in practice
  private val granted = MutableStateFlow(env.accessGranted())
  private val onboardingDone = MutableStateFlow(env.onboardingDone)

  // At cold start the system may not have bound the listener yet: no "stopped" banner until the grace has passed.
  private val settled = MutableStateFlow(false)

  val state: StateFlow<RecordingState> = combine(granted, status.connected, onboardingDone, settled) { g, c, o, s ->
    recordingState(g, c || !s, o)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), recordingState(granted.value, true, onboardingDone.value))

  // Post time of the newest Entry, or null when there is none.
  private val lastCapture: StateFlow<Long?> = repository.observeAppSummaries()
    .map { apps -> apps.maxOfOrNull { it.latestPostTime } }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

  // Re-read on refresh(): the check runs when the app comes to the foreground, not on a timer.
  private val now = MutableStateFlow(clock.millis())

  private data class Prefs(val staleHours: Int, val offered: Boolean, val dismissedFor: Long)

  private val prefs = combine(settings.staleHours, settings.keepAliveOffered, settings.staleDismissedFor, ::Prefs)

  val hint: StateFlow<KeepAliveHint> = combine(state, lastCapture, now, prefs) { s, last, n, p ->
    keepAliveHint(s, last, n, p.staleHours, p.offered, p.dismissedFor)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KeepAliveHint.None)

  init {
    // Onboarding is shown instead of the timeline, so no first page will ever arrive: do not hold the splash.
    if (state.value == RecordingState.Onboarding) startupGate.markReady()
    // Retention and orphan cleanup also run on app start (ADR 0002).
    viewModelScope.launch {
      delay(CONNECT_GRACE_MILLIS)
      settled.value = true
    }
    viewModelScope.launch {
      try {
        housekeeping.run()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Cleanup is retried on the next start.
      }
    }
    viewModelScope.launch {
      // collectLatest cancels the fallback as soon as the listener connects or access is revoked.
      combine(granted, status.connected) { g, c -> g && !c }.collectLatest { needsRebind ->
        if (!needsRebind) return@collectLatest
        env.requestRebind()
        restartListenerUntilConnected({ status.connected.value }, env::restartListenerComponent, { restarts }, { restarts++ })
      }
    }
  }

  /** Call when the screen resumes: the user may have changed access in system settings. */
  fun refresh() {
    granted.value = env.accessGranted()
    now.value = clock.millis()
  }

  /** The user opened the steps from the card: a one-time Offer is answered, a Stale card stays until capture resumes. */
  fun hintOpened() {
    if (hint.value == KeepAliveHint.Offer) settings.setKeepAliveOffered(true)
  }

  /** Hides the shown card: the Offer for good, the Stale card until a newer Entry arrives. */
  fun hintDismissed() {
    when (hint.value) {
      KeepAliveHint.Offer -> settings.setKeepAliveOffered(true)
      KeepAliveHint.Stale -> lastCapture.value?.let(settings::setStaleDismissedFor)
      KeepAliveHint.None -> Unit
    }
  }

  fun onboardingContinued() {
    env.onboardingDone = true
    onboardingDone.value = true
  }

  companion object {
    // The system binds the listener ~7 s after a cold start (measured on a release build); 15 s leaves a margin.
    const val CONNECT_GRACE_MILLIS = 15_000L
  }
}
