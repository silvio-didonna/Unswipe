package io.github.silviodidonna.unswipe.data.capture

import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.attachments.AttachmentStore
import io.github.silviodidonna.unswipe.data.db.RemovalReason
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** Reads an image and returns it downscaled and compressed, or null when it cannot be read. */
interface ImageLoader {
  suspend fun load(source: ImageSource): ByteArray?
}

class CaptureRecorder @Inject constructor(
  private val mapper: NotificationMapper,
  private val repository: NotificationRepository,
  private val settings: CaptureSettings,
  private val store: AttachmentStore,
  private val loader: ImageLoader,
) {
  suspend fun onPosted(raw: RawNotification) {
    val mapped = mapper.map(raw, settings.captureOngoing) ?: return
    val stored = repository.store(mapped.entry, mapped.messages) ?: return
    val entryId = stored.entryId
    if (!settings.attachmentsEnabled || raw.packageName in settings.attachmentExcludedApps) return
    // An identical update repeats an Entry: only add an image it did not have yet (the app may attach it late).
    if (!stored.isNew && repository.hasAttachments(entryId)) return
    // Only the newest Message photo: older ones were saved with earlier Entries.
    val sources = listOfNotNull(raw.bigPicture, raw.messages.lastOrNull { it.image != null }?.image)
    val saved = sources.map { saveAttachment(entryId, it) }.any { it }
    if (saved) store.delete(repository.trimAttachments(settings.attachmentCapBytes, store::sizeOf))
  }

  suspend fun onRemoved(key: String, time: Long, reason: RemovalReason) = repository.recordRemoval(key, time, reason)

  // Images are best effort (apps grant access only briefly): any failure is swallowed, without logging content.
  private suspend fun saveAttachment(entryId: Long, source: ImageSource): Boolean = try {
    val bytes = loader.load(source)
    if (bytes == null) false else { repository.addAttachment(entryId, store.save(bytes)); true }
  } catch (e: CancellationException) {
    throw e
  } catch (_: Exception) {
    false
  }
}
