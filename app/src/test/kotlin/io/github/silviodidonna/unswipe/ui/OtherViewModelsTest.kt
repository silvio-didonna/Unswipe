package io.github.silviodidonna.unswipe.ui

import io.github.silviodidonna.unswipe.data.IgnoredAppInfo
import io.github.silviodidonna.unswipe.data.db.IgnoredAppEntity
import io.github.silviodidonna.unswipe.data.entry
import io.github.silviodidonna.unswipe.data.export.ExportFormat
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod
import io.github.silviodidonna.unswipe.ui.apps.AppsViewModel
import io.github.silviodidonna.unswipe.ui.common.UiMessage
import io.github.silviodidonna.unswipe.ui.detail.AttachmentBitmapLoader
import io.github.silviodidonna.unswipe.ui.detail.DetailViewModel
import io.github.silviodidonna.unswipe.ui.ignored.IgnoredViewModel
import io.github.silviodidonna.unswipe.ui.nav.DetailRoute
import io.github.silviodidonna.unswipe.ui.settings.SettingsViewModel
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
class OtherViewModelsTest {
  private val fx = UiFixture()

  @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

  @After fun tearDown() {
    Dispatchers.resetMain()
    fx.close()
  }

  private fun TestScope.apps() = AppsViewModel(fx.repository, fx.eraser, fx.exporter).also { it.state.launchIn(backgroundScope) }

  @Test fun appsGroupWithCountsAndDelete() = runTest {
    fx.seeded = listOf(entry("a"), entry("b"), entry("c", pkg = "com.example.mail", label = "Mail"))
    val vm = apps()
    runCurrent()
    assertEquals(mapOf("Chat" to 2, "Mail" to 1), vm.state.value.apps!!.associate { it.appLabel to it.count })
    vm.deleteApp("com.example.chat")
    runCurrent()
    assertEquals(listOf("Mail"), vm.state.value.apps!!.map { it.appLabel })
  }

  @Test fun appsAndIgnoredAreNullUntilTheFirstLoad() = runTest {
    assertNull(AppsViewModel(fx.repository, fx.eraser, fx.exporter).state.value.apps)
    assertNull(IgnoredViewModel(fx.repository).state.value.apps)
  }

  @Test fun appsExportOnlyThatApp() = runTest {
    fx.seeded = listOf(entry("a"), entry("c", pkg = "com.example.mail", label = "Mail"))
    val vm = apps()
    runCurrent()
    vm.export("com.example.chat", ExportFormat.Json) { ByteArrayOutputStream() }
    runCurrent()
    assertEquals(UiMessage.ExportDone(1), vm.state.await { it.message != null }.message)
  }

  @Test fun ignoredListsCountsAndUnignores() = runTest {
    fx.seeded = listOf(entry("a"))
    fx.ignored.apps.value = listOf(IgnoredAppEntity("com.example.chat"), IgnoredAppEntity("com.example.gone"))
    val vm = IgnoredViewModel(fx.repository).also { it.state.launchIn(backgroundScope) }
    runCurrent()
    assertEquals(
      listOf(IgnoredAppInfo("com.example.chat", "Chat", 1), IgnoredAppInfo("com.example.gone", null, 0)),
      vm.state.value.apps,
    )
    vm.unignore("com.example.chat")
    runCurrent()
    assertEquals(listOf("com.example.gone"), vm.state.value.apps!!.map { it.packageName })
  }

  private fun TestScope.detail(id: Long) =
    DetailViewModel(DetailRoute(id), fx.repository, fx.eraser, AttachmentBitmapLoader(fx.reader)).also { it.state.launchIn(backgroundScope) }

  @Test fun detailLoadsEntryThenClosesWhenDeleted() = runTest {
    fx.seeded = listOf(entry("a").copy(id = 7))
    val vm = detail(7)
    runCurrent()
    assertEquals("a", vm.state.value.entry!!.notificationKey)
    vm.deleteEntry()
    runCurrent()
    assertTrue(vm.state.value.loaded)
    assertNull(vm.state.value.entry)
  }

  @Test fun detailIgnoreAndDeleteApp() = runTest {
    fx.seeded = listOf(entry("a").copy(id = 1), entry("b").copy(id = 2))
    val vm = detail(1)
    runCurrent()
    vm.ignoreApp(deleteHistory = false)
    runCurrent()
    assertTrue(fx.ignored.isIgnored("com.example.chat"))
    assertEquals(UiMessage.AppIgnored, vm.state.value.message)
    vm.deleteApp()
    runCurrent()
    assertTrue(fx.dao.entries.value.isEmpty())
    assertNull(vm.state.value.entry)
    assertEquals("com.example.chat", vm.state.value.deletedApp)
  }

  @Test fun detailIgnoreWithHistoryDeletion() = runTest {
    fx.seeded = listOf(entry("a").copy(id = 1))
    val vm = detail(1)
    runCurrent()
    vm.ignoreApp(deleteHistory = true)
    runCurrent()
    assertTrue(fx.dao.entries.value.isEmpty())
    assertEquals(UiMessage.AppIgnored, vm.state.value.message)
  }

  @Test fun settingsReflectAndWrite() = runTest {
    val settings = FakeSettingsRepository()
    val vm = SettingsViewModel(settings, fx.repository, fx.eraser, fx.exporter, fx.storage).also { it.state.launchIn(backgroundScope) }
    runCurrent()
    assertEquals(RetentionPeriod.Default, vm.state.value.retention)
    vm.setRetention(RetentionPeriod.Never)
    runCurrent()
    vm.setAttachmentsEnabled(true)
    runCurrent()
    vm.setAttachmentCapBytes(123)
    runCurrent()
    vm.setCaptureOngoing(true)
    runCurrent()
    vm.setLockEnabled(true)
    runCurrent()
    vm.setLockGraceMinutes(5)
    runCurrent()
    vm.setAttachmentExcluded("com.example.chat", true)
    runCurrent()
    val s = vm.state.value
    assertEquals(RetentionPeriod.Never, s.retention)
    assertTrue(s.attachmentsEnabled && s.captureOngoing && s.lockEnabled)
    assertEquals(123L, s.attachmentCapBytes)
    assertEquals(5, s.lockGraceMinutes)
    assertEquals(setOf("com.example.chat"), s.excludedApps)
    vm.setAttachmentExcluded("com.example.chat", false)
    runCurrent()
    assertTrue(vm.state.value.excludedApps.isEmpty())
  }

  @Test fun settingsListAppsAndMeasureStorage() = runTest {
    fx.seeded = listOf(entry("a"))
    val vm = SettingsViewModel(FakeSettingsRepository(), fx.repository, fx.eraser, fx.exporter, fx.storage)
      .also { it.state.launchIn(backgroundScope) }
    runCurrent()
    assertEquals(listOf("com.example.chat"), vm.state.value.apps.map { it.packageName })
    assertEquals(0L, vm.state.value.storageBytes)
  }

  @Test fun settingsDeleteAllAndExportEverything() = runTest {
    fx.seeded = listOf(entry("a"), entry("c", pkg = "com.example.mail", label = "Mail"))
    val vm = SettingsViewModel(FakeSettingsRepository(), fx.repository, fx.eraser, fx.exporter, fx.storage).also { it.state.launchIn(backgroundScope) }
    runCurrent()
    vm.export(ExportFormat.Json) { ByteArrayOutputStream() }
    runCurrent()
    assertEquals(UiMessage.ExportDone(2), vm.state.await { it.message != null }.message)
    vm.messageShown()
    runCurrent()
    vm.deleteAll()
    runCurrent()
    assertTrue(fx.dao.entries.value.isEmpty())
    assertEquals(UiMessage.DataDeleted, vm.state.value.message)
  }
}
