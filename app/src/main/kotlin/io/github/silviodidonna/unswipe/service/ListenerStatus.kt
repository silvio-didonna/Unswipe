package io.github.silviodidonna.unswipe.service

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Whether the listener service is currently bound by the system. */
@Singleton
class ListenerStatus @Inject constructor() {
  private val _connected = MutableStateFlow(false)
  val connected: StateFlow<Boolean> = _connected

  fun setConnected(value: Boolean) {
    _connected.value = value
  }
}
