package io.github.silviodidonna.unswipe.ui.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.attachments.DataEraser
import io.github.silviodidonna.unswipe.data.db.AppSummary
import io.github.silviodidonna.unswipe.data.export.EntryExporter
import io.github.silviodidonna.unswipe.data.export.ExportFormat
import io.github.silviodidonna.unswipe.ui.common.UiMessage
import io.github.silviodidonna.unswipe.ui.common.exportTo
import java.io.OutputStream
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppsUiState(val apps: List<AppSummary>? = null, val message: UiMessage? = null)

@HiltViewModel
class AppsViewModel @Inject constructor(
  repository: NotificationRepository,
  private val eraser: DataEraser,
  private val exporter: EntryExporter,
) : ViewModel() {
  private val message = MutableStateFlow<UiMessage?>(null)

  /** `apps` is null until the first load. */
  val state: StateFlow<AppsUiState> = combine(repository.observeAppSummaries(), message, ::AppsUiState)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppsUiState())

  fun deleteApp(packageName: String) {
    viewModelScope.launch { eraser.deleteApp(packageName) }
  }

  fun export(packageName: String, format: ExportFormat, discard: () -> Unit = {}, open: () -> OutputStream?) {
    viewModelScope.launch { message.value = exporter.exportTo(format, setOf(packageName), discard, open) }
  }

  fun messageShown() {
    message.value = null
  }
}
