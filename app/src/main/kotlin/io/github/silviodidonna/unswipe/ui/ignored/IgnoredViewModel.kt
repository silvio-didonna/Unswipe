package io.github.silviodidonna.unswipe.ui.ignored

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.silviodidonna.unswipe.data.IgnoredAppInfo
import io.github.silviodidonna.unswipe.data.NotificationRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class IgnoredUiState(val apps: List<IgnoredAppInfo>? = null)

@HiltViewModel
class IgnoredViewModel @Inject constructor(private val repository: NotificationRepository) : ViewModel() {
  val state: StateFlow<IgnoredUiState> = repository.observeIgnoredAppInfos().map(::IgnoredUiState)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IgnoredUiState())

  fun unignore(packageName: String) {
    viewModelScope.launch { repository.unignoreApp(packageName) }
  }
}
