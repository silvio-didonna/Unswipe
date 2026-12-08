package io.github.silviodidonna.unswipe.ui.recording

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.silviodidonna.unswipe.data.capture.Housekeeping
import io.github.silviodidonna.unswipe.service.ListenerStatus
import javax.inject.Inject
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

  val state: StateFlow<RecordingState> = combine(granted, status.connected, onboardingDone, ::recordingState)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), recordingState(granted.value, status.connected.value, onboardingDone.value))

  init {
    // Retention and orphan cleanup also run on app start (ADR 0002).
    viewModelScope.launch { runCatching { housekeeping.run() } }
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
}
