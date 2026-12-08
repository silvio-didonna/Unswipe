package io.github.silviodidonna.unswipe.ui

import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.db.RemovalReason
import io.github.silviodidonna.unswipe.data.entry
import io.github.silviodidonna.unswipe.data.export.ExportFormat
import io.github.silviodidonna.unswipe.ui.StartupGate
import io.github.silviodidonna.unswipe.ui.common.TimelineItem
import io.github.silviodidonna.unswipe.ui.common.UiMessage
import io.github.silviodidonna.unswipe.ui.nav.TimelineRoute
import io.github.silviodidonna.unswipe.ui.timeline.TimelineViewModel
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TimelineViewModelTest {
  private val fx = UiFixture()
  private val gate = StartupGate()

  @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

  @After fun tearDown() {
    Dispatchers.resetMain()
    fx.close()
  }

  private fun vm(pkg: String? = null) = TimelineViewModel(TimelineRoute(pkg), fx.repository, fx.eraser, fx.exporter, gate).also { it.groupingDispatcher = UnconfinedTestDispatcher() }

  private fun TimelineViewModel.rows() = state.value.items.filterIsInstance<TimelineItem.Row>().map { it.entry.notificationKey }

  private fun kotlinx.coroutines.test.TestScope.started(vm: TimelineViewModel) = vm.also { it.state.launchIn(backgroundScope) }

  @Test fun listsNewestFirstWithAppsForTheFilterMenu() = runTest {
    fx.seeded = listOf(entry("old", time = 1_000), entry("new", time = 2_000, pkg = "com.example.mail", label = "Mail"))
    val vm = started(vm())
    runCurrent()
    assertEquals(listOf("new", "old"), vm.rows())
    assertEquals(setOf("Chat", "Mail"), vm.state.value.apps.map { it.appLabel }.toSet())
  }

  @Test fun notLoadedUntilFirstEmissionThenLoadedEvenWhenEmpty() = runTest {
    val vm = vm()
    assertFalse(vm.state.value.loaded)
    vm.state.launchIn(backgroundScope)
    runCurrent()
    assertTrue(vm.state.value.loaded)
    assertTrue(vm.state.value.items.isEmpty())
  }

  @Test fun onlyTheUnscopedTimelineOpensTheStartupGate() = runTest {
    started(vm("com.example.chat"))
    runCurrent()
    assertTrue(gate.keepSplash(0))
    started(vm())
    runCurrent()
    assertFalse(gate.keepSplash(0))
  }

  @Test fun routeAppFiltersAndKeepsItsLabel() = runTest {
    fx.seeded = listOf(entry("a"), entry("b", pkg = "com.example.mail", label = "Mail"))
    val vm = started(vm("com.example.mail"))
    runCurrent()
    assertEquals(listOf("b"), vm.rows())
    assertEquals("Mail", vm.state.value.appLabel)
  }

  @Test fun swipedOnlyAndAppFilterApply() = runTest {
    fx.seeded = listOf(
      entry("a", time = 1).copy(removalReason = RemovalReason.Swiped),
      entry("b", time = 2),
      entry("c", time = 3, pkg = "com.example.mail", label = "Mail").copy(removalReason = RemovalReason.Swiped),
    )
    val vm = started(vm())
    runCurrent()
    vm.onSwipedOnlyChange(true)
    runCurrent()
    assertEquals(listOf("c", "a"), vm.rows())
    vm.onAppFilter("com.example.mail")
    runCurrent()
    assertEquals(listOf("c"), vm.rows())
    vm.onAppFilter(null)
    runCurrent()
    vm.onSwipedOnlyChange(false)
    runCurrent()
    assertEquals(3, vm.rows().size)
  }

  @Test fun searchIsDebounced() = runTest {
    val vm = started(vm())
    runCurrent()
    vm.onQueryChange("he")
    runCurrent()
    vm.onQueryChange("hello")
    runCurrent()
    advanceTimeBy(TimelineViewModel.SEARCH_DEBOUNCE_MILLIS - 1)
    assertNull(fx.dao.lastFtsQuery)
    advanceTimeBy(2)
    assertTrue(fx.dao.lastFtsQuery!!.contains("hello"))
    assertEquals("hello", vm.state.value.query)
  }

  @Test fun loadMoreRaisesTheLimitOnlyWhenAPageIsFull() = runTest {
    val size = NotificationRepository.PAGE_SIZE
    fx.seeded = (1..size + 10).map { entry("k$it", time = it.toLong()) }
    val vm = started(vm())
    runCurrent()
    assertEquals(size, vm.rows().size)
    assertTrue(vm.state.value.hasMore)
    vm.loadMore()
    runCurrent()
    assertEquals(size + 10, vm.rows().size)
    assertFalse(vm.state.value.hasMore)
    vm.loadMore() // no more pages: no change
    assertEquals(size + 10, vm.rows().size)
  }

  @Test fun changingAFilterResetsTheLimit() = runTest {
    fx.seeded = (1..120).map { entry("k$it", time = it.toLong()) }
    val vm = started(vm())
    runCurrent()
    vm.loadMore()
    runCurrent()
    assertEquals(100, vm.rows().size)
    vm.onSwipedOnlyChange(true)
    runCurrent()
    vm.onSwipedOnlyChange(false)
    runCurrent()
    assertEquals(50, vm.rows().size)
  }

  @Test fun sameQueryDoesNotResetPagination() = runTest {
    fx.seeded = (1..120).map { entry("k$it", time = it * 1000L) }
    val vm = started(vm())
    runCurrent()
    vm.loadMore()
    runCurrent()
    assertEquals(100, vm.rows().size)
    vm.onQueryChange("") // the search field re-reports its initial text
    runCurrent()
    assertEquals(100, vm.rows().size)
  }

  @Test fun deleteAppOnAnAppScreenPopsBack() = runTest {
    fx.seeded = listOf(entry("a"), entry("b", pkg = "com.example.mail", label = "Mail"))
    val vm = vm("com.example.mail")
    val backs = mutableListOf<Unit>()
    vm.back.onEach { backs += it }.launchIn(backgroundScope)
    vm.deleteApp()
    runCurrent()
    assertEquals(1, backs.size)
  }

  @Test fun ignoreWithHistoryOnAnAppScreenPopsBackButKeepingHistoryDoesNot() = runTest {
    fx.seeded = listOf(entry("a"))
    val vm = vm("com.example.chat")
    val backs = mutableListOf<Unit>()
    vm.back.onEach { backs += it }.launchIn(backgroundScope)
    vm.ignoreApp(deleteHistory = false)
    runCurrent()
    assertTrue(backs.isEmpty())
    vm.ignoreApp(deleteHistory = true)
    runCurrent()
    assertEquals(1, backs.size)
  }

  @Test fun deleteAppRemovesItsEntriesAndClearsTheFilter() = runTest {
    fx.seeded = listOf(entry("a"), entry("b", pkg = "com.example.mail", label = "Mail"))
    val vm = started(vm())
    vm.onAppFilter("com.example.mail")
    runCurrent()
    vm.deleteApp()
    runCurrent()
    assertNull(vm.state.value.packageName)
    assertEquals(listOf("a"), vm.rows())
  }

  @Test fun ignoreKeepsHistoryByDefault() = runTest {
    fx.seeded = listOf(entry("a"))
    val vm = started(vm("com.example.chat"))
    runCurrent()
    vm.ignoreApp(deleteHistory = false)
    runCurrent()
    assertTrue(fx.ignored.isIgnored("com.example.chat"))
    assertEquals(listOf("a"), vm.rows())
    assertEquals(UiMessage.AppIgnored, vm.state.value.message)
    vm.messageShown()
    runCurrent()
    assertNull(vm.state.value.message)
  }

  @Test fun ignoreCanAlsoDeleteHistory() = runTest {
    fx.seeded = listOf(entry("a"))
    val vm = started(vm("com.example.chat"))
    runCurrent()
    vm.ignoreApp(deleteHistory = true)
    runCurrent()
    assertTrue(fx.ignored.isIgnored("com.example.chat"))
    assertTrue(vm.rows().isEmpty())
    assertEquals(UiMessage.AppIgnored, vm.state.value.message)
  }

  @Test fun exportWritesTheAppsEntriesAndReportsTheCount() = runTest {
    fx.seeded = listOf(entry("a"), entry("b", pkg = "com.example.mail", label = "Mail"))
    val vm = started(vm("com.example.mail"))
    runCurrent()
    val out = ByteArrayOutputStream()
    vm.export(ExportFormat.Csv) { out }
    runCurrent()
    assertEquals(UiMessage.ExportDone(1), vm.state.await { it.message != null }.message)
    assertTrue(out.toString().contains("Mail"))
  }

  @Test fun exportFailsWhenTheDocumentCannotBeOpened() = runTest {
    val vm = started(vm())
    runCurrent()
    vm.export(ExportFormat.Json) { null }
    runCurrent()
    assertEquals(UiMessage.ExportFailed, vm.state.await { it.message != null }.message)
  }
}
