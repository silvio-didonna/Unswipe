package io.github.silviodidonna.unswipe.capture

import io.github.silviodidonna.unswipe.data.FakeEntryDao
import io.github.silviodidonna.unswipe.data.FakeIgnoredAppDao
import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.entry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class TrimAttachmentsTest {
  private val dao = FakeEntryDao()
  private val repo = NotificationRepository(dao, FakeIgnoredAppDao())

  private suspend fun seed() {
    for (i in 1..3) repo.addAttachment(repo.insert(entry(key = "k$i"))!!, "f$i")
  }

  @Test fun underCapKeepsEverything() = runTest {
    seed()
    assertEquals(emptyList<String>(), repo.trimAttachments(30) { 10 })
    assertEquals(3, dao.attachments.size)
  }

  @Test fun overCapRemovesOldestFirstUntilItFits() = runTest {
    seed()
    assertEquals(listOf("f1", "f2"), repo.trimAttachments(10) { 10 })
    assertEquals(listOf("f3"), dao.attachments.map { it.fileName })
  }

  @Test fun entriesStayWhenAttachmentsAreTrimmed() = runTest {
    seed()
    repo.trimAttachments(0) { 10 }
    assertEquals(3, dao.entries.value.size)
  }
}
