package io.github.silviodidonna.unswipe.data.capture

import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.attachments.AttachmentStore
import io.github.silviodidonna.unswipe.data.retention.RetentionCleaner
import java.time.Clock
import javax.inject.Inject

/** Retention cleanup and the ADR 0004 orphan-file sweep; run from the listener and on app start. */
class Housekeeping @Inject constructor(
  private val cleaner: RetentionCleaner,
  private val repository: NotificationRepository,
  private val store: AttachmentStore,
  private val settings: CaptureSettings,
  private val clock: Clock,
) {
  suspend fun run() {
    store.delete(cleaner.runIfDue(settings.retentionPeriod))
    // Recent files may still be waiting for their Attachment row, so they are left alone.
    store.delete(repository.orphanFiles(store.listFiles(modifiedBefore = clock.millis() - GRACE_MILLIS)))
  }

  private companion object {
    const val GRACE_MILLIS = 60_000L
  }
}
