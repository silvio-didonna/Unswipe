package io.github.silviodidonna.unswipe.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.silviodidonna.unswipe.data.attachments.DataEraser
import io.github.silviodidonna.unswipe.data.export.EntryExporter
import io.github.silviodidonna.unswipe.data.export.ExportFormat
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod
import io.github.silviodidonna.unswipe.data.settings.SettingsRepository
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

data class SettingsUiState(
  val retention: RetentionPeriod = RetentionPeriod.Default,
  val attachmentsEnabled: Boolean = false,
  val attachmentCapBytes: Long = 0,
  val captureOngoing: Boolean = false,
  val lockEnabled: Boolean = false,
  val lockGraceMinutes: Int = 0,
  val message: UiMessage? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
  private val settings: SettingsRepository,
  private val eraser: DataEraser,
  private val exporter: EntryExporter,
) : ViewModel() {
  private val message = MutableStateFlow<UiMessage?>(null)

  private val choices = combine(
    settings.retentionPeriod,
    settings.attachmentsEnabled,
    settings.attachmentCapBytes,
    settings.captureOngoing,
    settings.lockEnabled,
  ) { retention, attachments, cap, ongoing, lock -> SettingsUiState(retention, attachments, cap, ongoing, lock) }

  val state: StateFlow<SettingsUiState> = combine(choices, settings.lockGraceMinutes, message) { s, grace, msg ->
    s.copy(lockGraceMinutes = grace, message = msg)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

  fun setRetention(value: RetentionPeriod) = settings.setRetentionPeriod(value)

  fun setAttachmentsEnabled(value: Boolean) = settings.setAttachmentsEnabled(value)

  fun setAttachmentCapBytes(value: Long) = settings.setAttachmentCapBytes(value)

  fun setCaptureOngoing(value: Boolean) = settings.setCaptureOngoing(value)

  fun setLockEnabled(value: Boolean) = settings.setLockEnabled(value)

  fun setLockGraceMinutes(value: Int) = settings.setLockGraceMinutes(value)

  fun deleteAll() {
    viewModelScope.launch {
      eraser.deleteAllData()
      message.value = UiMessage.DataDeleted
    }
  }

  fun export(format: ExportFormat, open: () -> OutputStream?) {
    viewModelScope.launch { message.value = exporter.exportTo(format, null, open) }
  }

  fun messageShown() {
    message.value = null
  }
}
