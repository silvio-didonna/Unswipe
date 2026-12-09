package io.github.silviodidonna.unswipe.capture

import io.github.silviodidonna.unswipe.data.FakeEntryDao
import io.github.silviodidonna.unswipe.data.FakeIgnoredAppDao
import io.github.silviodidonna.unswipe.data.FakeRetentionStore
import io.github.silviodidonna.unswipe.data.MutableClock
import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.attachments.AttachmentStore
import io.github.silviodidonna.unswipe.data.capture.CaptureRecorder
import io.github.silviodidonna.unswipe.data.capture.Housekeeping
import io.github.silviodidonna.unswipe.data.capture.ImageSource
import io.github.silviodidonna.unswipe.data.capture.NotificationMapper
import io.github.silviodidonna.unswipe.data.capture.RawMessage
import io.github.silviodidonna.unswipe.data.db.RemovalReason
import io.github.silviodidonna.unswipe.data.retention.RetentionCleaner
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureRecorderTest {
  private val root = Files.createTempDirectory("rec").toFile()
  private val dao = FakeEntryDao()
  private val ignored = FakeIgnoredAppDao()
  private val repo = NotificationRepository(dao, ignored)
  private val settings = FakeCaptureSettings()
  private val store = AttachmentStore(File(root, "a"), XorKeyWrapper())
  private val loader = FakeImageLoader()
  private val recorder = CaptureRecorder(NotificationMapper("own"), repo, settings, store, loader)
  private val picture = ImageSource.Uri("content://x/1")

  @After fun cleanUp() {
    root.deleteRecursively()
  }

  @Test fun storesEntry() = runTest {
    recorder.onPosted(raw())
    assertEquals(listOf("k1"), dao.entries.value.map { it.notificationKey })
  }

  @Test fun skipsIgnoredNotification() = runTest {
    recorder.onPosted(raw(ongoing = true))
    assertTrue(dao.entries.value.isEmpty())
  }

  @Test fun ongoingIsStoredWhenSettingIsOn() = runTest {
    settings.captureOngoing = true
    recorder.onPosted(raw(ongoing = true))
    assertEquals(1, dao.entries.value.size)
  }

  @Test fun ignoredAppIsNotStored() = runTest {
    repo.ignoreApp("com.example.chat", deleteHistory = false)
    settings.attachmentsEnabled = true
    recorder.onPosted(raw(bigPicture = picture))
    assertTrue(dao.entries.value.isEmpty())
    assertTrue(loader.loaded.isEmpty())
  }

  @Test fun attachmentsAreOffByDefault() = runTest {
    recorder.onPosted(raw(bigPicture = picture))
    assertTrue(loader.loaded.isEmpty())
    assertTrue(dao.attachments.isEmpty())
  }

  @Test fun savesBigPictureWhenEnabled() = runTest {
    settings.attachmentsEnabled = true
    recorder.onPosted(raw(bigPicture = picture))
    val attachment = dao.attachments.single()
    assertEquals(1L, attachment.entryId)
    assertEquals(loader.bytes!!.toList(), store.read(attachment.fileName).toList())
  }

  @Test fun savesOnlyNewestMessagePhoto() = runTest {
    settings.attachmentsEnabled = true
    val old = RawMessage("Ann", 1, "a", ImageSource.Uri("content://old"))
    val new = RawMessage("Ann", 2, "b", ImageSource.Uri("content://new"))
    recorder.onPosted(raw().copy(messages = listOf(old, new)))
    assertEquals(listOf<ImageSource>(ImageSource.Uri("content://new")), loader.loaded)
  }

  @Test fun savesPhotoOfNewestMessageThatHasOne() = runTest {
    settings.attachmentsEnabled = true
    val photo = RawMessage("Ann", 1, "a", ImageSource.Uri("content://photo"))
    val textOnly = RawMessage("Ann", 2, "b")
    recorder.onPosted(raw().copy(messages = listOf(photo, textOnly)))
    assertEquals(listOf<ImageSource>(ImageSource.Uri("content://photo")), loader.loaded)
  }

  @Test fun retentionRunsFromThePostPathWithoutOrphanSweep() = runTest {
    val clock = MutableClock(100L * 24 * 60 * 60 * 1000)
    val orphan = store.save(ByteArray(3))
    File(root, "a/$orphan").setLastModified(1)
    val hk = Housekeeping(RetentionCleaner(repo, FakeRetentionStore(), clock), repo, store, settings, clock)
    val id = repo.insert(io.github.silviodidonna.unswipe.data.entry(time = 1))!!
    repo.addAttachment(id, store.save(ByteArray(3)))
    hk.runRetentionIfDue()
    assertTrue(dao.entries.value.isEmpty())
    assertEquals(listOf(orphan), store.listFiles())
  }

  @Test fun duplicateUpdateDoesNotSaveASecondAttachment() = runTest {
    settings.attachmentsEnabled = true
    recorder.onPosted(raw(bigPicture = picture))
    recorder.onPosted(raw(bigPicture = picture))
    assertEquals(1, dao.attachments.size)
    assertEquals(1, loader.loaded.size)
  }

  @Test fun imageArrivingInAnIdenticalUpdateIsStillSaved() = runTest {
    settings.attachmentsEnabled = true
    val textOnly = raw().copy(messages = listOf(RawMessage("Ann", 1, "a")))
    recorder.onPosted(textOnly)
    recorder.onPosted(textOnly.copy(messages = listOf(RawMessage("Ann", 1, "a", picture))))
    assertEquals(1, dao.entries.value.size)
    assertEquals(listOf(1L), dao.attachments.map { it.entryId })
  }

  @Test fun excludedAppGetsNoAttachment() = runTest {
    settings.attachmentsEnabled = true
    settings.attachmentExcludedApps = setOf("com.example.chat")
    recorder.onPosted(raw(bigPicture = picture))
    assertEquals(1, dao.entries.value.size)
    assertTrue(loader.loaded.isEmpty())
  }

  @Test fun unreadableImageIsSwallowedAndEntryKept() = runTest {
    settings.attachmentsEnabled = true
    loader.failure = SecurityException()
    recorder.onPosted(raw(bigPicture = picture))
    loader.failure = null
    loader.bytes = null
    recorder.onPosted(raw(text = "changed", bigPicture = picture))
    assertEquals(2, dao.entries.value.size)
    assertTrue(dao.attachments.isEmpty())
  }

  @Test fun capDropsOldestAttachmentRowsAndFiles() = runTest {
    settings.attachmentsEnabled = true
    settings.attachmentCapBytes = 25 // each stored file is 11 bytes
    for (i in 1..3) recorder.onPosted(raw(text = "t$i", bigPicture = picture))
    assertEquals(listOf(2L, 3L), dao.attachments.map { it.entryId })
    assertEquals(2, store.listFiles().size)
    assertEquals(dao.attachments.map { it.fileName }.toSet(), store.listFiles().toSet())
  }

  @Test fun removalIsRecorded() = runTest {
    recorder.onPosted(raw())
    recorder.onRemoved("k1", 9_000, RemovalReason.Swiped)
    assertEquals(RemovalReason.Swiped, dao.entries.value.single().removalReason)
    assertEquals(9_000L, dao.entries.value.single().removalTime)
  }

  @Test fun housekeepingDeletesExpiredAndOldOrphanFilesOnly() = runTest {
    val clock = MutableClock(100L * 24 * 60 * 60 * 1000)
    val kept = store.save(ByteArray(3))
    val orphan = store.save(ByteArray(3))
    val fresh = store.save(ByteArray(3))
    val id = repo.insert(io.github.silviodidonna.unswipe.data.entry())!!
    repo.addAttachment(id, kept)
    File(root, "a/$kept").setLastModified(1)
    File(root, "a/$orphan").setLastModified(1)
    val hk = Housekeeping(RetentionCleaner(repo, FakeRetentionStore(), clock), repo, store, settings.apply { retentionPeriod = RetentionPeriod.Never }, clock)
    clock.millis = 5_000_000_000
    File(root, "a/$fresh").setLastModified(clock.millis)
    hk.run()
    assertEquals(setOf(kept, fresh), store.listFiles().toSet())
  }
}
