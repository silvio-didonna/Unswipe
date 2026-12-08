package io.github.silviodidonna.unswipe.data

import io.github.silviodidonna.unswipe.data.retention.RetentionCleaner
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RetentionCleanerTest {
  private val day = 24L * 60 * 60 * 1000
  private val dao = FakeEntryDao()
  private val store = FakeRetentionStore()
  private val clock = MutableClock(100 * day)
  private val repo = NotificationRepository(dao, FakeIgnoredAppDao())
  private val cleaner = RetentionCleaner(repo, store, clock)

  private suspend fun seed() {
    val old = repo.insert(entry(key = "old", time = 60 * day))!!
    repo.addAttachment(old, "old.bin")
    repo.insert(entry(key = "new", time = 95 * day))
  }

  @Test fun defaultIs30Days() = assertEquals(RetentionPeriod.Days30, RetentionPeriod.Default)

  @Test fun deletesExpiredEntriesAndReturnsFiles() = runTest {
    seed()
    assertEquals(listOf("old.bin"), cleaner.runIfDue(RetentionPeriod.Days30))
    assertEquals(listOf("new"), dao.entries.value.map { it.notificationKey })
    assertEquals(100 * day, store.lastRunMillis)
  }

  @Test fun sevenDaysKeepsRecentEntry() = runTest {
    seed()
    cleaner.runIfDue(RetentionPeriod.Days7)
    assertEquals(listOf("new"), dao.entries.value.map { it.notificationKey })
  }

  @Test fun ninetyDaysKeepsEverythingHere() = runTest {
    seed()
    cleaner.runIfDue(RetentionPeriod.Days90)
    assertEquals(2, dao.entries.value.size)
  }

  @Test fun neverDeletesNothing() = runTest {
    seed()
    assertEquals(emptyList<String>(), cleaner.runIfDue(RetentionPeriod.Never))
    assertEquals(2, dao.entries.value.size)
  }

  @Test fun runsAtMostOncePerDay() = runTest {
    seed()
    cleaner.runIfDue(RetentionPeriod.Never)
    clock.millis += day - 1
    cleaner.runIfDue(RetentionPeriod.Days7)
    assertEquals(2, dao.entries.value.size)
    clock.millis += 1
    cleaner.runIfDue(RetentionPeriod.Days7)
    assertEquals(1, dao.entries.value.size)
  }

  @Test fun clockMovedBackwardsCountsAsDue() = runTest {
    seed()
    store.lastRunMillis = 200 * day
    cleaner.runIfDue(RetentionPeriod.Days7)
    assertEquals(1, dao.entries.value.size)
  }
}
