package io.github.silviodidonna.unswipe.data.settings

import io.github.silviodidonna.unswipe.data.capture.CaptureSettings
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** User choices as Flows for the settings screen and the Lock; the setters write through to [CaptureSettings]. */
interface SettingsRepository {
  val retentionPeriod: Flow<RetentionPeriod>
  val attachmentsEnabled: Flow<Boolean>
  val attachmentCapBytes: Flow<Long>
  val captureOngoing: Flow<Boolean>

  /** Package names whose images are not saved (DECISIONS #19). */
  val attachmentExcludedApps: Flow<Set<String>>
  val lockEnabled: Flow<Boolean>

  /** One of [CaptureSettings.LOCK_GRACE_MINUTES]. */
  val lockGraceMinutes: Flow<Int>

  fun setRetentionPeriod(value: RetentionPeriod)

  fun setAttachmentsEnabled(value: Boolean)

  fun setAttachmentCapBytes(value: Long)

  fun setCaptureOngoing(value: Boolean)

  fun setAttachmentExcluded(packageName: String, excluded: Boolean)

  fun setLockEnabled(value: Boolean)

  /** @throws IllegalArgumentException if [minutes] is not in [CaptureSettings.LOCK_GRACE_MINUTES]. */
  fun setLockGraceMinutes(minutes: Int)
}

/** Only this class changes the settings while the app runs, so one in-memory snapshot stays in sync with the prefs. */
@Singleton
class DefaultSettingsRepository @Inject constructor(private val settings: CaptureSettings) : SettingsRepository {
  private data class Snapshot(
    val retention: RetentionPeriod,
    val attachments: Boolean,
    val capBytes: Long,
    val ongoing: Boolean,
    val excluded: Set<String>,
    val lock: Boolean,
    val grace: Int,
  )

  private val state = MutableStateFlow(
    Snapshot(
      settings.retentionPeriod, settings.attachmentsEnabled, settings.attachmentCapBytes,
      settings.captureOngoing, settings.attachmentExcludedApps, settings.lockEnabled, settings.lockGraceMinutes,
    ),
  )

  override val retentionPeriod = state.map { it.retention }.distinctUntilChanged()
  override val attachmentsEnabled = state.map { it.attachments }.distinctUntilChanged()
  override val attachmentCapBytes = state.map { it.capBytes }.distinctUntilChanged()
  override val captureOngoing = state.map { it.ongoing }.distinctUntilChanged()
  override val attachmentExcludedApps = state.map { it.excluded }.distinctUntilChanged()
  override val lockEnabled = state.map { it.lock }.distinctUntilChanged()
  override val lockGraceMinutes = state.map { it.grace }.distinctUntilChanged()

  override fun setRetentionPeriod(value: RetentionPeriod) {
    settings.retentionPeriod = value
    state.value = state.value.copy(retention = value)
  }

  override fun setAttachmentsEnabled(value: Boolean) {
    settings.attachmentsEnabled = value
    state.value = state.value.copy(attachments = value)
  }

  override fun setAttachmentCapBytes(value: Long) {
    settings.attachmentCapBytes = value
    state.value = state.value.copy(capBytes = value)
  }

  override fun setCaptureOngoing(value: Boolean) {
    settings.captureOngoing = value
    state.value = state.value.copy(ongoing = value)
  }

  override fun setAttachmentExcluded(packageName: String, excluded: Boolean) {
    val value = if (excluded) state.value.excluded + packageName else state.value.excluded - packageName
    settings.attachmentExcludedApps = value
    state.value = state.value.copy(excluded = value)
  }

  override fun setLockEnabled(value: Boolean) {
    settings.lockEnabled = value
    state.value = state.value.copy(lock = value)
  }

  override fun setLockGraceMinutes(minutes: Int) {
    require(minutes in CaptureSettings.LOCK_GRACE_MINUTES) { "Unsupported grace: $minutes" }
    settings.lockGraceMinutes = minutes
    state.value = state.value.copy(grace = minutes)
  }
}
