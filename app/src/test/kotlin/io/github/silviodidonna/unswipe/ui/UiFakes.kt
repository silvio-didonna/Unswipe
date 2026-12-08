package io.github.silviodidonna.unswipe.ui

import io.github.silviodidonna.unswipe.capture.XorKeyWrapper
import io.github.silviodidonna.unswipe.data.FakeEntryDao
import io.github.silviodidonna.unswipe.data.FakeIgnoredAppDao
import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.StorageUsage
import io.github.silviodidonna.unswipe.data.attachments.AttachmentReader
import io.github.silviodidonna.unswipe.data.attachments.AttachmentStore
import io.github.silviodidonna.unswipe.data.attachments.DataEraser
import io.github.silviodidonna.unswipe.data.db.EntryEntity
import io.github.silviodidonna.unswipe.data.export.EntryExporter
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod
import io.github.silviodidonna.unswipe.data.settings.SettingsRepository
import java.nio.file.Files
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/** Real repository over the in-memory fake DAOs, plus the classes the ViewModels share. */
class UiFixture {
  val dao = FakeEntryDao()
  val ignored = FakeIgnoredAppDao()
  val repository = NotificationRepository(dao, ignored)
  private val files = Files.createTempDirectory("ui").toFile()
  val reader = AttachmentReader(AttachmentStore(files, XorKeyWrapper()), UnconfinedTestDispatcher())
  val eraser = DataEraser(repository, reader)
  val exporter = EntryExporter(repository, UnconfinedTestDispatcher())
  private val dbFile = Files.createTempFile("ui", ".db").toFile()
  val storage = StorageUsage(dbFile, AttachmentStore(files, XorKeyWrapper()), UnconfinedTestDispatcher())

  /** Seeds the fake table; entries without an id get one (export pages by id). */
  var seeded: List<EntryEntity>
    get() = dao.entries.value
    set(value) {
      dao.entries.value = value.mapIndexed { i, e -> if (e.id != 0L) e else e.copy(id = i + 1L) }
      dao.changed()
    }

  fun close() {
    files.deleteRecursively()
    dbFile.delete()
  }
}

class FakeSettingsRepository : SettingsRepository {
  override val retentionPeriod = MutableStateFlow(RetentionPeriod.Default)
  override val attachmentsEnabled = MutableStateFlow(false)
  override val attachmentCapBytes = MutableStateFlow(500L)
  override val captureOngoing = MutableStateFlow(false)
  override val attachmentExcludedApps = MutableStateFlow(emptySet<String>())
  override val lockEnabled = MutableStateFlow(false)
  override val lockGraceMinutes = MutableStateFlow(0)
  override val keepAliveOffered = MutableStateFlow(false)
  override val staleHours = MutableStateFlow(12)
  override val staleDismissedFor = MutableStateFlow(0L)

  override fun setRetentionPeriod(value: RetentionPeriod) { retentionPeriod.value = value }

  override fun setAttachmentsEnabled(value: Boolean) { attachmentsEnabled.value = value }

  override fun setAttachmentCapBytes(value: Long) { attachmentCapBytes.value = value }

  override fun setCaptureOngoing(value: Boolean) { captureOngoing.value = value }

  override fun setAttachmentExcluded(packageName: String, excluded: Boolean) {
    attachmentExcludedApps.value = if (excluded) attachmentExcludedApps.value + packageName else attachmentExcludedApps.value - packageName
  }

  override fun setLockEnabled(value: Boolean) { lockEnabled.value = value }

  override fun setLockGraceMinutes(minutes: Int) { lockGraceMinutes.value = minutes }

  override fun setKeepAliveOffered(value: Boolean) { keepAliveOffered.value = value }

  override fun setStaleHours(hours: Int) { staleHours.value = hours }

  override fun setStaleDismissedFor(postTime: Long) { staleDismissedFor.value = postTime }
}

/** Waits (in real time too, for the export on the IO dispatcher) until [predicate] holds. */
suspend fun <T> StateFlow<T>.await(predicate: (T) -> Boolean): T = first(predicate)
