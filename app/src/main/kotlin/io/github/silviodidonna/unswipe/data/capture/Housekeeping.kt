package io.github.silviodidonna.unswipe.data.capture

import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.attachments.AttachmentStore
import io.github.silviodidonna.unswipe.data.retention.RetentionCleaner
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Retention cleanup and the ADR 0004 orphan-file sweep; run from the listener and on app start. */
class Housekeeping @Inject constructor(
  private val cleaner: RetentionCleaner,
  private val repository: NotificationRepository,
  private val store: AttachmentStore,
  private val settings: CaptureSettings,
  private val clock: Clock,
) {
  // The listener and the ViewModel both call this; one run at a time.
  private val lock = Mutex()

  /** Retention only (at most once a day, cheap): called after each posted notification. */
  suspend fun runRetentionIfDue() = lock.withLock { retention() }

  suspend fun run() = lock.withLock {
    retention()
    // Recent files may still be waiting for their Attachment row, so they are left alone.
    store.delete(repository.orphanFiles(store.listFiles(modifiedBefore = clock.millis() - GRACE_MILLIS)))
  }

  private suspend fun retention() = store.delete(cleaner.runIfDue(settings.retentionPeriod))

  private companion object {
    const val GRACE_MILLIS = 60_000L
  }
}
