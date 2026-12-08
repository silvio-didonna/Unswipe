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

  val keepAliveOffered: Flow<Boolean>

  /** One of [CaptureSettings.STALE_HOURS]. */
  val staleHours: Flow<Int>

  /** Post time of the newest Entry whose stale card was dismissed; 0 = none. */
  val staleDismissedFor: Flow<Long>

  fun setRetentionPeriod(value: RetentionPeriod)

  fun setAttachmentsEnabled(value: Boolean)

  fun setAttachmentCapBytes(value: Long)

  fun setCaptureOngoing(value: Boolean)

  fun setAttachmentExcluded(packageName: String, excluded: Boolean)

  fun setLockEnabled(value: Boolean)

  /** @throws IllegalArgumentException if [minutes] is not in [CaptureSettings.LOCK_GRACE_MINUTES]. */
  fun setLockGraceMinutes(minutes: Int)

  fun setKeepAliveOffered(value: Boolean)

  /** @throws IllegalArgumentException if [hours] is not in [CaptureSettings.STALE_HOURS]. */
  fun setStaleHours(hours: Int)

  fun setStaleDismissedFor(postTime: Long)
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
    val offered: Boolean,
    val staleHours: Int,
    val dismissedFor: Long,
  )

  private val state = MutableStateFlow(
    Snapshot(
      settings.retentionPeriod, settings.attachmentsEnabled, settings.attachmentCapBytes,
      settings.captureOngoing, settings.attachmentExcludedApps, settings.lockEnabled, settings.lockGraceMinutes,
      settings.keepAliveOffered, settings.staleHours, settings.staleDismissedFor,
    ),
  )

  override val retentionPeriod = state.map { it.retention }.distinctUntilChanged()
  override val attachmentsEnabled = state.map { it.attachments }.distinctUntilChanged()
  override val attachmentCapBytes = state.map { it.capBytes }.distinctUntilChanged()
  override val captureOngoing = state.map { it.ongoing }.distinctUntilChanged()
  override val attachmentExcludedApps = state.map { it.excluded }.distinctUntilChanged()
  override val lockEnabled = state.map { it.lock }.distinctUntilChanged()
  override val lockGraceMinutes = state.map { it.grace }.distinctUntilChanged()
  override val keepAliveOffered = state.map { it.offered }.distinctUntilChanged()
  override val staleHours = state.map { it.staleHours }.distinctUntilChanged()
  override val staleDismissedFor = state.map { it.dismissedFor }.distinctUntilChanged()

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

  override fun setKeepAliveOffered(value: Boolean) {
    settings.keepAliveOffered = value
    state.value = state.value.copy(offered = value)
  }

  override fun setStaleHours(hours: Int) {
    require(hours in CaptureSettings.STALE_HOURS) { "Unsupported stale hours: $hours" }
    settings.staleHours = hours
    state.value = state.value.copy(staleHours = hours)
  }

  override fun setStaleDismissedFor(postTime: Long) {
    settings.staleDismissedFor = postTime
    state.value = state.value.copy(dismissedFor = postTime)
  }
}
