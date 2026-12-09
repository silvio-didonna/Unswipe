package io.github.silviodidonna.unswipe.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.StorageUsage
import io.github.silviodidonna.unswipe.data.attachments.DataEraser
import io.github.silviodidonna.unswipe.data.db.AppSummary
import io.github.silviodidonna.unswipe.data.capture.CaptureSettings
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
  val staleHours: Int = CaptureSettings.DEFAULT_STALE_HOURS,
  val apps: List<AppSummary> = emptyList(),
  val excludedApps: Set<String> = emptySet(),
  /** Null until measured. */
  val storageBytes: Long? = null,
  val message: UiMessage? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
  private val settings: SettingsRepository,
  repository: NotificationRepository,
  private val eraser: DataEraser,
  private val exporter: EntryExporter,
  private val storageUsage: StorageUsage,
) : ViewModel() {
  private val message = MutableStateFlow<UiMessage?>(null)
  private val storageBytes = MutableStateFlow<Long?>(null)

  init {
    refreshStorage()
  }

  private fun refreshStorage() {
    viewModelScope.launch { storageBytes.value = storageUsage.bytes() }
  }

  private data class More(val grace: Int, val staleHours: Int, val excluded: Set<String>, val apps: List<AppSummary>, val storage: Long?)

  private val more = combine(
    settings.lockGraceMinutes, settings.staleHours, settings.attachmentExcludedApps, repository.observeAppSummaries(), storageBytes, ::More,
  )

  private val choices = combine(
    settings.retentionPeriod,
    settings.attachmentsEnabled,
    settings.attachmentCapBytes,
    settings.captureOngoing,
    settings.lockEnabled,
  ) { retention, attachments, cap, ongoing, lock -> SettingsUiState(retention, attachments, cap, ongoing, lock) }

  val state: StateFlow<SettingsUiState> = combine(choices, more, message) { s, m, msg ->
    s.copy(lockGraceMinutes = m.grace, staleHours = m.staleHours, apps = m.apps, excludedApps = m.excluded, storageBytes = m.storage, message = msg)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

  fun setRetention(value: RetentionPeriod) = settings.setRetentionPeriod(value)

  fun setAttachmentsEnabled(value: Boolean) = settings.setAttachmentsEnabled(value)

  fun setAttachmentCapBytes(value: Long) = settings.setAttachmentCapBytes(value)

  fun setCaptureOngoing(value: Boolean) = settings.setCaptureOngoing(value)

  fun setAttachmentExcluded(packageName: String, excluded: Boolean) = settings.setAttachmentExcluded(packageName, excluded)

  fun setLockEnabled(value: Boolean) = settings.setLockEnabled(value)

  fun setLockGraceMinutes(value: Int) = settings.setLockGraceMinutes(value)

  fun setStaleHours(value: Int) = settings.setStaleHours(value)

  fun deleteAll() {
    viewModelScope.launch {
      eraser.deleteAllData()
      refreshStorage()
      message.value = UiMessage.DataDeleted
    }
  }

  fun export(format: ExportFormat, discard: () -> Unit = {}, open: () -> OutputStream?) {
    viewModelScope.launch { message.value = exporter.exportTo(format, emptySet(), discard, open) }
  }

  fun messageShown() {
    message.value = null
  }
}
