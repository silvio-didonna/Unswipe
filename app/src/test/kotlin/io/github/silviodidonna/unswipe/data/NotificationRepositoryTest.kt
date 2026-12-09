package io.github.silviodidonna.unswipe.data

import androidx.paging.PagingData
import androidx.paging.testing.asSnapshot
import io.github.silviodidonna.unswipe.data.db.AppSummary
import io.github.silviodidonna.unswipe.data.db.EntryEntity
import io.github.silviodidonna.unswipe.data.db.MessageEntity
import io.github.silviodidonna.unswipe.data.db.RemovalReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationRepositoryTest {
  private val dao = FakeEntryDao()
  private val ignored = FakeIgnoredAppDao()
  private val repo = NotificationRepository(dao, ignored)

  private fun msg(text: String) = MessageEntity(entryId = 0, sender = "Ann", time = 5, text = text)

  @Test fun identicalUpdateIsSkipped() = runTest {
    assertNotNull(repo.insert(entry()))
    assertNull(repo.insert(entry(time = 2_000)))
    assertEquals(1, dao.entries.value.size)
  }

  @Test fun changedTextCreatesNewEntry() = runTest {
    repo.insert(entry())
    assertNotNull(repo.insert(entry(text = "changed")))
    assertEquals(2, dao.entries.value.size)
  }

  @Test fun sameTextOnOtherKeyIsStored() = runTest {
    repo.insert(entry(key = "a"))
    assertNotNull(repo.insert(entry(key = "b")))
  }

  @Test fun newMessageCreatesNewEntryAndIdenticalMessagesAreSkipped() = runTest {
    repo.insert(entry(), listOf(msg("one")))
    assertNull(repo.insert(entry(), listOf(msg("one"))))
    assertNotNull(repo.insert(entry(), listOf(msg("one"), msg("two"))))
    assertEquals(listOf("one", "two"), dao.messages.map { it.text })
    assertEquals(listOf(1L, 2L), dao.messages.map { it.entryId })
  }

  // The time comes from the text, so the same line has the same time in every resend.
  private fun chat(vararg texts: String) = texts.map { t -> MessageEntity(entryId = 0, sender = "Ann", time = 100L + t.first().code, text = t) }

  @Test fun firstNotificationKeepsAllItsMessages() = runTest {
    repo.insert(entry(text = "c"), chat("a", "b", "c"))
    assertEquals(listOf("a", "b", "c"), dao.messages.map { it.text })
  }

  @Test fun resentConversationStoresOnlyTheNewMessages() = runTest {
    repo.insert(entry(text = "b"), chat("a", "b"))
    repo.insert(entry(text = "c"), chat("a", "b", "c"))
    repo.insert(entry(text = "d"), chat("a", "b", "c", "d"))
    assertEquals(listOf("a", "b", "c", "d"), dao.messages.map { it.text })
    assertEquals(listOf(1L, 1L, 2L, 3L), dao.messages.map { it.entryId })
  }

  @Test fun windowThatDroppedOldMessagesStillOverlaps() = runTest {
    repo.insert(entry(text = "c"), chat("a", "b", "c"))
    repo.insert(entry(text = "d"), chat("b", "c", "d"))
    assertEquals(listOf("a", "b", "c", "d"), dao.messages.map { it.text })
  }

  @Test fun changedTextWithNoNewMessageStillStoresTheEntry() = runTest {
    repo.insert(entry(text = "b"), chat("a", "b"))
    assertNotNull(repo.insert(entry(text = "b (edited)"), chat("a", "b")))
    assertEquals(2, dao.messages.size)
  }

  @Test fun messageMissingFromTheUpdateIsMarkedDeletedWithoutANewEntry() = runTest {
    repo.insert(entry(text = "a"), chat("a"))
    repo.insert(entry(text = "b"), chat("a", "b"))
    repo.insert(entry(text = "c"), chat("a", "b", "c"))
    repo.insert(entry(text = "d"), chat("a", "b", "c", "d"))
    assertNull(repo.insert(entry(text = "c"), chat("a", "c")))
    assertEquals(4, dao.entries.value.size)
    assertEquals(listOf(null, 1_000L, null, 1_000L), dao.messages.map { it.deletedTime })
    assertEquals(listOf(null, 1_000L, null, 1_000L), dao.entries.value.map { it.messageDeletedTime })
  }

  @Test fun messagesJoinTheIdenticalPlainEntryInsteadOfDuplicatingIt() = runTest {
    repo.insert(entry(text = "a"))
    assertNull(repo.insert(entry(text = "a"), chat("a")))
    assertEquals(1, dao.entries.value.size)
    assertEquals(listOf("a"), dao.messages.map { it.text })
    assertEquals(listOf(1L), dao.messages.map { it.entryId })
  }

  @Test fun messagesDoNotJoinAnEntryWithOtherText() = runTest {
    repo.insert(entry(text = "x"))
    assertNotNull(repo.insert(entry(text = "a"), chat("a")))
    assertEquals(2, dao.entries.value.size)
  }

  @Test fun oldMessagesDroppedFromTheFrontAreNotDeleted() = runTest {
    repo.insert(entry(text = "c"), chat("a", "b", "c"))
    repo.insert(entry(text = "d"), chat("b", "c", "d"))
    assertEquals(listOf(null, null, null, null), dao.messages.map { it.deletedTime })
  }

  @Test fun resetConversationStoresEverything() = runTest {
    repo.insert(entry(text = "b"), chat("a", "b"))
    val fresh = listOf(MessageEntity(entryId = 0, sender = "Ann", time = 900, text = "x"), MessageEntity(entryId = 0, sender = "Ann", time = 901, text = "y"))
    repo.insert(entry(text = "y"), fresh)
    assertEquals(listOf("a", "b", "x", "y"), dao.messages.map { it.text })
  }

  @Test fun sameTextAtAnotherTimeIsANewMessage() = runTest {
    repo.insert(entry(text = "ok"), chat("ok"))
    repo.insert(entry(text = "ok2"), listOf(MessageEntity(entryId = 0, sender = "Ann", time = 500, text = "ok")))
    assertEquals(2, dao.messages.size)
  }

  @Test fun otherNotificationKeyDoesNotShareHistory() = runTest {
    repo.insert(entry(key = "a", text = "b"), chat("a", "b"))
    repo.insert(entry(key = "b", text = "b"), chat("a", "b"))
    assertEquals(4, dao.messages.size)
  }

  @Test fun ignoredAppIsNotStored() = runTest {
    repo.ignoreApp("com.example.chat", deleteHistory = false)
    assertNull(repo.insert(entry()))
  }

  @Test fun ignoreAppKeepsHistoryUnlessAsked() = runTest {
    repo.insert(entry())
    assertEquals(emptyList<String>(), repo.ignoreApp("com.example.chat", deleteHistory = false))
    assertEquals(1, dao.entries.value.size)
  }

  @Test fun ignoreAppWithDeleteReturnsAttachmentFiles() = runTest {
    val id = repo.insert(entry())!!
    repo.addAttachment(id, "a.bin")
    repo.insert(entry(key = "other", pkg = "com.other"))
    assertEquals(listOf("a.bin"), repo.ignoreApp("com.example.chat", deleteHistory = true))
    assertEquals(listOf("com.other"), dao.entries.value.map { it.packageName })
  }

  @Test fun removalIsRecordedOnNewestEntryOnly() = runTest {
    repo.insert(entry(text = "v1"))
    repo.insert(entry(text = "v2"))
    repo.recordRemoval("k1", 9_000, RemovalReason.Swiped)
    val (v1, v2) = dao.entries.value
    assertNull(v1.removalReason)
    assertEquals(RemovalReason.Swiped, v2.removalReason)
    assertEquals(9_000L, v2.removalTime)
  }

  @Test fun lateRemovalDoesNotOverwriteEarlierOne() = runTest {
    repo.insert(entry())
    repo.recordRemoval("k1", 1_000, RemovalReason.Swiped)
    repo.recordRemoval("k1", 2_000, RemovalReason.Cancelled)
    val e = dao.entries.value.single()
    assertEquals(RemovalReason.Swiped, e.removalReason)
    assertEquals(1_000L, e.removalTime)
  }

  @Test fun repostAfterRemovalIsStoredAsNewEntry() = runTest {
    repo.insert(entry())
    repo.recordRemoval("k1", 1_000, RemovalReason.Swiped)
    assertNotNull(repo.insert(entry(time = 3_000)))
    assertEquals(2, dao.entries.value.size)
  }

  @Test fun deleteAllReturnsAllAttachmentFilesAndEmptiesEverything() = runTest {
    val a = repo.insert(entry(key = "a"), listOf(msg("x")))!!
    val b = repo.insert(entry(key = "b", pkg = "com.other"))!!
    repo.addAttachment(a, "a.bin")
    repo.addAttachment(b, "b.bin")
    assertEquals(listOf("a.bin", "b.bin"), repo.deleteAll())
    assertEquals(emptyList<Any>(), dao.entries.value)
    assertEquals(emptyList<Any>(), dao.messages)
    assertEquals(emptyList<Any>(), dao.attachments)
  }

  @Test fun eachRemovalReasonIsStored() = runTest {
    RemovalReason.entries.forEach { reason ->
      repo.insert(entry(key = reason.name))
      repo.recordRemoval(reason.name, 1, reason)
    }
    assertEquals(RemovalReason.entries, dao.entries.value.map { it.removalReason })
  }

  @Test fun removalOfUnknownKeyChangesNothing() = runTest {
    repo.insert(entry())
    repo.recordRemoval("nope", 1, RemovalReason.Cleared)
    assertNull(dao.entries.value.single().removalReason)
  }

  @Test fun deleteEntryReturnsItsAttachmentFilesAndRemovesRows() = runTest {
    val id = repo.insert(entry(), listOf(msg("x")))!!
    repo.addAttachment(id, "a.bin")
    repo.addAttachment(id, "b.bin")
    assertEquals(listOf("a.bin", "b.bin"), repo.deleteEntry(id))
    assertEquals(emptyList<Any>(), dao.entries.value)
    assertEquals(emptyList<Any>(), dao.attachments)
  }

  private suspend fun Flow<PagingData<EntryEntity>>.keys() = asSnapshot().map { it.notificationKey }

  @Test fun filterByApp() = runTest {
    repo.insert(entry(key = "a", pkg = "p1"))
    repo.insert(entry(key = "b", pkg = "p2"))
    assertEquals(listOf("b"), repo.entries(packages = setOf("p2")).keys())
    assertEquals(2, repo.entries().keys().size)
  }

  @Test fun filterBySeveralAppsKeepsNewestFirst() = runTest {
    repo.insert(entry(key = "a", pkg = "p1", time = 1))
    repo.insert(entry(key = "b", pkg = "p2", time = 2))
    repo.insert(entry(key = "c", pkg = "p3", time = 3))
    repo.insert(entry(key = "d", pkg = "p1", time = 4))
    assertEquals(listOf("d", "b", "a"), repo.entries(packages = setOf("p1", "p2")).keys())
    assertEquals(4, repo.entries(packages = emptySet()).keys().size)
  }

  @Test fun searchSendsSafeQueryAndBlankListsAll() = runTest {
    repo.insert(entry())
    repo.entries("""hel "lo""", setOf("p")).keys()
    assertEquals("\"hel*\" \"lo*\"", dao.lastFtsQuery)
    assertEquals(1, repo.entries("  ").keys().size)
  }

  @Test fun newestFirstAndSwipedOnlyFilters() = runTest {
    repo.insert(entry(key = "a", time = 1))
    repo.insert(entry(key = "b", time = 3))
    repo.insert(entry(key = "c", time = 2))
    repo.recordRemoval("a", 9, RemovalReason.Swiped)
    repo.recordRemoval("b", 9, RemovalReason.Cancelled)
    assertEquals(listOf("b", "c", "a"), repo.entries().keys())
    assertEquals(listOf("a"), repo.entries(swipedOnly = true).keys())
    repo.entries("x", setOf("p", "q"), swipedOnly = true).keys()
    assertEquals(Triple(false, listOf("p", "q"), true), dao.lastSearch)
    repo.entries("x").keys()
    assertEquals(Triple(true, emptyList<String>(), false), dao.lastSearch)
  }

  @Test fun observeEntryEmitsNullAfterDelete() = runTest {
    val id = repo.insert(entry())!!
    assertEquals(id, repo.observeEntry(id).first()?.id)
    repo.deleteEntry(id)
    assertNull(repo.observeEntry(id).first())
  }

  @Test fun appSummariesCountAndOrderByLatest() = runTest {
    repo.insert(entry(key = "a", pkg = "p1", time = 5, label = "One"))
    repo.insert(entry(key = "b", pkg = "p1", time = 6, label = "One"))
    repo.insert(entry(key = "c", pkg = "p2", time = 9, label = "Two"))
    assertEquals(
      listOf(AppSummary("p2", "Two", 1, 9), AppSummary("p1", "One", 2, 6)),
      repo.observeAppSummaries().first(),
    )
  }

  @Test fun ignoredAppInfosShowRemainingHistory() = runTest {
    repo.insert(entry(key = "a", pkg = "p1", label = "One"))
    repo.ignoreApp("p1", deleteHistory = false)
    repo.ignoreApp("p2", deleteHistory = false)
    assertEquals(
      listOf(IgnoredAppInfo("p1", "One", 1), IgnoredAppInfo("p2", null, 0)),
      repo.observeIgnoredAppInfos().first(),
    )
  }

  @Test fun deleteAppReturnsItsFilesOnly() = runTest {
    val a = repo.insert(entry(key = "a", pkg = "p1"))!!
    val b = repo.insert(entry(key = "b", pkg = "p2"))!!
    repo.addAttachment(a, "a.bin")
    repo.addAttachment(b, "b.bin")
    assertEquals(listOf("a.bin"), repo.deleteApp("p1"))
    assertEquals(listOf("p2"), dao.entries.value.map { it.packageName })
  }

  @Test fun exportPagesAfterIdWithDetails() = runTest {
    val a = repo.insert(entry(key = "a"), listOf(msg("one")))!!
    val b = repo.insert(entry(key = "b", pkg = "other"))!!
    repo.addAttachment(a, "a.bin")
    val first = repo.entriesForExport(emptySet(), 0, 1).single()
    assertEquals(listOf("one"), first.messages.map { it.text })
    assertEquals(listOf("a.bin"), first.attachments.map { it.fileName })
    assertEquals(b, repo.entriesForExport(emptySet(), a, 10).single().entry.id)
    assertEquals(emptyList<Any>(), repo.entriesForExport(setOf("nope"), 0, 10))
    assertEquals(listOf(a, b), repo.entriesForExport(setOf("nope", "other", "com.example.chat"), 0, 10).map { it.entry.id })
  }

  @Test fun orphanFilesAreOnDiskButNotReferenced() = runTest {
    val id = repo.insert(entry())!!
    repo.addAttachment(id, "keep.bin")
    assertEquals(listOf("stray.bin"), repo.orphanFiles(listOf("keep.bin", "stray.bin")))
  }
}
