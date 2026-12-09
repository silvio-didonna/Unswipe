package io.github.silviodidonna.unswipe.ui.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.silviodidonna.unswipe.data.IgnoredAppInfo
import io.github.silviodidonna.unswipe.data.db.AppSummary
import io.github.silviodidonna.unswipe.data.db.MessageEntity
import io.github.silviodidonna.unswipe.data.db.RemovalReason
import io.github.silviodidonna.unswipe.data.entry
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod
import io.github.silviodidonna.unswipe.ui.apps.AppsContent
import io.github.silviodidonna.unswipe.ui.common.ExportDialog
import io.github.silviodidonna.unswipe.ui.common.TimelineItem
import io.github.silviodidonna.unswipe.ui.detail.DetailContent
import io.github.silviodidonna.unswipe.ui.detail.DetailUiState
import io.github.silviodidonna.unswipe.ui.ignored.IgnoredContent
import io.github.silviodidonna.unswipe.ui.keepalive.Brand
import io.github.silviodidonna.unswipe.ui.keepalive.KeepAliveContent
import io.github.silviodidonna.unswipe.ui.lock.LockScreen
import io.github.silviodidonna.unswipe.ui.recording.KeepAliveCard
import io.github.silviodidonna.unswipe.ui.recording.KeepAliveHint
import io.github.silviodidonna.unswipe.ui.recording.OnboardingScreen
import io.github.silviodidonna.unswipe.ui.recording.RecordingStoppedBanner
import io.github.silviodidonna.unswipe.ui.settings.SettingsContent
import io.github.silviodidonna.unswipe.ui.settings.SettingsUiState
import io.github.silviodidonna.unswipe.ui.timeline.AppFilterSheet
import io.github.silviodidonna.unswipe.ui.timeline.TimelineContent
import io.github.silviodidonna.unswipe.ui.timeline.TimelineUiState
import java.time.LocalDate
import java.util.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Reference images in src/test/screenshots. Fixed 360x640 px canvas, fixed locale, time zone and colors, so the
 * images only change when the UI changes. Dark variants for the screens with the most content.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rUS-w360dp-h640dp-mdpi")
class ScreenshotTest {
  @get:Rule val rule = createComposeRule()

  private val originalZone = TimeZone.getDefault()

  @Before fun fixedTimeZone() = TimeZone.setDefault(TimeZone.getTimeZone("UTC"))

  @After fun restoreTimeZone() = TimeZone.setDefault(originalZone)

  private val apps = listOf(AppSummary("com.example.chat", "Chat", 2, 2_000), AppSummary("com.example.mail", "Mail", 1, 1_000))
  private val chat = entry(key = "a", title = "Lunch?", text = "Noon at the usual place", time = 1_700_000_000_000).copy(id = 1)
  private val mail = entry(key = "b", title = "Invoice", text = "Your invoice is ready", pkg = "com.example.mail", label = "Mail", time = 1_699_990_000_000).copy(id = 2)
  private val timeline = TimelineUiState(apps = apps)
  private val timelineItems = listOf(TimelineItem.Header(LocalDate.of(2023, 11, 14), chat.postTime), TimelineItem.Row(chat), TimelineItem.Row(mail))
  private val detailEntry = chat.copy(actionLabels = listOf("Reply", "Mute"), removalTime = chat.postTime + 60_000, removalReason = RemovalReason.Swiped)

  private fun shot(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
    rule.setContent { TestTheme(dark) { Surface(content = content) } }
    rule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
  }

  private fun timeline(dark: Boolean) = shot("timeline${if (dark) "_dark" else ""}", dark) {
    TimelineContent(timeline, pagingItems(timelineItems), SnackbarHostState(), {}, {}, {}, {}, { _, _ -> }, {}, {}, null, {}, {}, {})
  }

  @Test fun timelineLight() = timeline(false)

  @Test fun timelineDark() = timeline(true)

  @Test fun timelineEmpty() = shot("timeline_empty") {
    TimelineContent(TimelineUiState(), pagingItems(), SnackbarHostState(), {}, {}, {}, {}, { _, _ -> }, {}, {}, null, {}, {}, {})
  }

  @Test fun apps() = shot("apps") { AppsContent(apps, SnackbarHostState(), {}, {}, {}) }

  @Test fun ignored() = shot("ignored") {
    IgnoredContent(listOf(IgnoredAppInfo("com.example.old", null, 3), IgnoredAppInfo("com.example.chat", "Chat", 0)), {}, {})
  }

  private fun detail(dark: Boolean) = shot("detail${if (dark) "_dark" else ""}", dark) {
    DetailContent(
      DetailUiState(loaded = true, entry = detailEntry, messages = listOf(MessageEntity(1, 1, "Ana", chat.postTime, "See you there"))),
      detailEntry, SnackbarHostState(), { null }, {}, {}, {}, {}, {},
    )
  }

  @Test fun detailLight() = detail(false)

  @Test fun detailDark() = detail(true)

  private fun settings(dark: Boolean) = shot("settings${if (dark) "_dark" else ""}", dark) {
    SettingsContent(
      SettingsUiState(
        retention = RetentionPeriod.Days30, attachmentsEnabled = true, attachmentCapBytes = 250L * 1024 * 1024, lockEnabled = true,
        lockGraceMinutes = 1, apps = apps, excludedApps = setOf("com.example.mail"), storageBytes = 2_000_000,
      ),
      {}, {}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {}, {},
    )
  }

  @Test fun settingsLight() = settings(false)

  @Test fun settingsDark() = settings(true)

  @Test fun keepAlive() = shot("keep_alive") { KeepAliveContent(Brand.Xiaomi, {}, {}) }

  @Test fun keepAliveStaleCard() = shot("keep_alive_stale_card") { KeepAliveCard(KeepAliveHint.Stale, {}, {}) }

  @Test fun lock() = shot("lock") { LockScreen({}) }

  @Test fun onboarding() = shot("onboarding") { OnboardingScreen({}, {}, {}) }

  @Test fun recordingStoppedBanner() = shot("recording_stopped_banner") { RecordingStoppedBanner({}) }

  @OptIn(ExperimentalRoborazziApi::class)
  @Test fun exportDialog() {
    rule.setContent { TestTheme { ExportDialog(visible = true, onDismiss = {}, onChoose = {}) } }
    rule.waitForIdle()
    // The dialog is its own window, so the root node alone would miss it.
    captureScreenRoboImage("src/test/screenshots/export_dialog.png")
  }

  @Test fun timelineWithAppFilterChips() = shot("timeline_app_filter") {
    TimelineContent(
      TimelineUiState(apps = apps, packages = setOf("com.example.chat", "com.example.mail")),
      pagingItems(timelineItems), SnackbarHostState(), {}, {}, {}, {}, { _, _ -> }, {}, {}, null, {}, {}, {},
    )
  }

  @OptIn(ExperimentalRoborazziApi::class)
  @Test fun appFilterSheet() {
    rule.setContent { TestTheme { AppFilterSheet(apps, setOf("com.example.mail"), {}, {}, {}) } }
    rule.waitForIdle()
    captureScreenRoboImage("src/test/screenshots/app_filter_sheet.png")
  }
}
