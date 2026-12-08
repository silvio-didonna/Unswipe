package io.github.silviodidonna.unswipe.data.settings

import io.github.silviodidonna.unswipe.capture.FakeCaptureSettings
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SettingsRepositoryTest {
  private val store = FakeCaptureSettings(lockGraceMinutes = 1)
  private val repo = DefaultSettingsRepository(store)

  @Test fun startsFromStoredValuesWithLockOffByDefault() = runTest {
    assertFalse(repo.lockEnabled.first())
    assertEquals(1, repo.lockGraceMinutes.first())
    assertEquals(RetentionPeriod.Default, repo.retentionPeriod.first())
  }

  @Test fun settersWriteThroughAndEmit() = runTest {
    repo.setRetentionPeriod(RetentionPeriod.Never)
    repo.setAttachmentsEnabled(true)
    repo.setAttachmentCapBytes(42)
    repo.setCaptureOngoing(true)
    repo.setLockEnabled(true)
    repo.setLockGraceMinutes(5)
    assertEquals(RetentionPeriod.Never, store.retentionPeriod)
    assertTrue(store.attachmentsEnabled && store.captureOngoing && store.lockEnabled)
    assertEquals(42L, store.attachmentCapBytes)
    assertEquals(5, store.lockGraceMinutes)
    assertEquals(RetentionPeriod.Never, repo.retentionPeriod.first())
    assertEquals(42L, repo.attachmentCapBytes.first())
    assertEquals(5, repo.lockGraceMinutes.first())
    assertTrue(repo.lockEnabled.first() && repo.attachmentsEnabled.first() && repo.captureOngoing.first())
  }

  @Test fun unsupportedGraceIsRejectedAndNothingChanges() = runTest {
    try {
      repo.setLockGraceMinutes(3)
      fail()
    } catch (_: IllegalArgumentException) {
    }
    assertEquals(1, store.lockGraceMinutes)
    assertEquals(1, repo.lockGraceMinutes.first())
  }

  @Test fun keepAliveFieldsStartDefaultWriteThroughAndRejectInvalidHours() = runTest {
    assertFalse(repo.keepAliveOffered.first())
    assertEquals(12, repo.staleHours.first())
    assertEquals(0L, repo.staleDismissedFor.first())
    repo.setKeepAliveOffered(true)
    repo.setStaleHours(48)
    repo.setStaleDismissedFor(1_234)
    assertTrue(store.keepAliveOffered && repo.keepAliveOffered.first())
    assertEquals(48, store.staleHours)
    assertEquals(48, repo.staleHours.first())
    assertEquals(1_234L, store.staleDismissedFor)
    assertEquals(1_234L, repo.staleDismissedFor.first())
    try {
      repo.setStaleHours(7)
      fail()
    } catch (_: IllegalArgumentException) {
    }
    assertEquals(48, store.staleHours)
    assertEquals(48, repo.staleHours.first())
  }
}
