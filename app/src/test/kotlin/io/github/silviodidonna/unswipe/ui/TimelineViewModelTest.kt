package io.github.silviodidonna.unswipe.ui

import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.db.RemovalReason
import io.github.silviodidonna.unswipe.data.entry
import io.github.silviodidonna.unswipe.data.export.ExportFormat
import androidx.paging.testing.asSnapshot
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

  private fun vm(pkg: String? = null) = TimelineViewModel(TimelineRoute(pkg), fx.repository, fx.eraser, fx.exporter, gate)

  private suspend fun TimelineViewModel.all() = items.asSnapshot()

  private suspend fun TimelineViewModel.rows() = all().filterIsInstance<TimelineItem.Row>().map { it.entry.notificationKey }

  private fun kotlinx.coroutines.test.TestScope.started(vm: TimelineViewModel) = vm.also { it.state.launchIn(backgroundScope) }

  @Test fun listsNewestFirstWithADayHeaderBeforeEachDay() = runTest {
    val day = 24L * 60 * 60 * 1000
    val noon = day / 2 // midday UTC keeps the day boundaries clear of any local time zone
    fx.seeded = listOf(entry("old", time = noon), entry("new", time = 5 * day + noon), entry("same", time = 5 * day + noon - 1_000))
    assertEquals(listOf("Header", "Row", "Row", "Header", "Row"), vm().all().map { it::class.simpleName })
    assertEquals(listOf("new", "same", "old"), vm().rows())
  }

  @Test fun appsForTheFilterSheet() = runTest {
    fx.seeded = listOf(entry("old", time = 1_000), entry("new", time = 2_000, pkg = "com.example.mail", label = "Mail"))
    val vm = started(vm())
    runCurrent()
    assertEquals(setOf("Chat", "Mail"), vm.state.value.apps.map { it.appLabel }.toSet())
  }

  @Test fun emptyTimelineHasNoItems() = runTest {
    assertTrue(vm().all().isEmpty())
  }

  @Test fun onlyTheUnscopedTimelineOpensTheStartupGate() = runTest {
    vm("com.example.chat").onFirstPageLoaded()
    assertTrue(gate.keepSplash(0))
    vm().onFirstPageLoaded()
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
    val vm = vm()
    vm.onSwipedOnlyChange(true)
    assertEquals(listOf("c", "a"), vm.rows())
    vm.onAppToggled("com.example.mail")
    assertEquals(listOf("c"), vm.rows())
    vm.onAppFilterCleared()
    vm.onSwipedOnlyChange(false)
    assertEquals(3, vm.rows().size)
  }

  @Test fun severalAppsCanBeSelectedAndToggledOff() = runTest {
    fx.seeded = listOf(
      entry("a", time = 1),
      entry("b", time = 2, pkg = "com.example.mail", label = "Mail"),
      entry("c", time = 3, pkg = "com.example.news", label = "News"),
    )
    val vm = started(vm())
    vm.onAppToggled("com.example.chat")
    vm.onAppToggled("com.example.news")
    runCurrent()
    assertEquals(setOf("com.example.chat", "com.example.news"), vm.state.value.packages)
    assertNull(vm.state.value.singlePackage)
    assertEquals(listOf("c", "a"), vm.rows())
    vm.onAppToggled("com.example.chat")
    runCurrent()
    assertEquals("News", vm.state.value.appLabel)
    assertEquals(listOf("c"), vm.rows())
    vm.onAppToggled("com.example.news")
    runCurrent()
    assertTrue(vm.state.value.packages.isEmpty())
    assertEquals(3, vm.rows().size)
  }

  @Test fun deleteAndIgnoreNeedExactlyOneSelectedApp() = runTest {
    fx.seeded = listOf(entry("a"), entry("b", pkg = "com.example.mail", label = "Mail"))
    val vm = started(vm())
    vm.onAppToggled("com.example.chat")
    vm.onAppToggled("com.example.mail")
    vm.deleteApp()
    vm.ignoreApp(deleteHistory = true)
    runCurrent()
    assertEquals(2, fx.seeded.size)
    assertFalse(fx.ignored.isIgnored("com.example.chat"))
  }

  @Test fun exportCoversTheSelectedApps() = runTest {
    fx.seeded = listOf(entry("a"), entry("b", pkg = "com.example.mail", label = "Mail"), entry("c", pkg = "com.example.news", label = "News"))
    val vm = started(vm())
    vm.onAppToggled("com.example.mail")
    vm.onAppToggled("com.example.news")
    runCurrent()
    vm.export(ExportFormat.Csv) { ByteArrayOutputStream() }
    runCurrent()
    assertEquals(UiMessage.ExportDone(2), vm.state.await { it.message != null }.message)
  }

  @Test fun searchIsDebounced() = runTest {
    val vm = started(vm())
    vm.items.launchIn(backgroundScope)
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

  @Test fun pagesLoadOnDemandInsteadOfAllAtOnce() = runTest {
    val total = 1_000
    fx.seeded = (1..total).map { entry("k$it", time = it.toLong()) }
    val vm = vm()
    val first = vm.rows()
    assertTrue(first.size in NotificationRepository.PAGE_SIZE until total)
    assertEquals("k$total", first.first())
    val scrolled = vm.items.asSnapshot { scrollTo(first.size + 100) }.filterIsInstance<TimelineItem.Row>()
    assertTrue(scrolled.size > first.size && scrolled.size < total)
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
    vm.onAppToggled("com.example.mail")
    runCurrent()
    vm.deleteApp()
    runCurrent()
    assertTrue(vm.state.value.packages.isEmpty())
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
