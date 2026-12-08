package io.github.silviodidonna.unswipe.ui.recording

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.silviodidonna.unswipe.data.capture.Housekeeping
import io.github.silviodidonna.unswipe.service.ListenerStatus
import io.github.silviodidonna.unswipe.service.RecordingEnvironment
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RecordingViewModel @Inject constructor(
  private val env: RecordingEnvironment,
  status: ListenerStatus,
  housekeeping: Housekeeping,
) : ViewModel() {
  private val granted = MutableStateFlow(env.accessGranted())
  private val onboardingDone = MutableStateFlow(env.onboardingDone)

  // At cold start the system may not have bound the listener yet: no "stopped" banner until the grace has passed.
  private val settled = MutableStateFlow(false)

  val state: StateFlow<RecordingState> = combine(granted, status.connected, onboardingDone, settled) { g, c, o, s ->
    recordingState(g, c || !s, o)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), recordingState(granted.value, true, onboardingDone.value))

  init {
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
      combine(granted, status.connected) { g, c -> g && !c }.filter { it }.collect { env.requestRebind() }
    }
  }

  /** Call when the screen resumes: the user may have changed access in system settings. */
  fun refresh() {
    granted.value = env.accessGranted()
  }

  fun onboardingContinued() {
    env.onboardingDone = true
    onboardingDone.value = true
  }

  companion object {
    const val CONNECT_GRACE_MILLIS = 3_000L
  }
}
