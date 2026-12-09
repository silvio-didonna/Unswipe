package io.github.silviodidonna.unswipe.ui.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.data.db.AppSummary
import io.github.silviodidonna.unswipe.data.db.AttachmentEntity
import io.github.silviodidonna.unswipe.data.db.MessageEntity
import io.github.silviodidonna.unswipe.data.db.RemovalReason
import io.github.silviodidonna.unswipe.data.entry
import io.github.silviodidonna.unswipe.data.export.ExportFormat
import io.github.silviodidonna.unswipe.data.retention.RetentionPeriod
import io.github.silviodidonna.unswipe.ui.common.ExportDialog
import io.github.silviodidonna.unswipe.ui.detail.DetailContent
import io.github.silviodidonna.unswipe.ui.detail.DetailUiState
import io.github.silviodidonna.unswipe.ui.lock.LockScreen
import io.github.silviodidonna.unswipe.ui.recording.OnboardingScreen
import io.github.silviodidonna.unswipe.ui.recording.RecordingState
import io.github.silviodidonna.unswipe.ui.recording.RecordingStoppedBanner
import io.github.silviodidonna.unswipe.ui.recording.bannerMessage
import io.github.silviodidonna.unswipe.ui.settings.SettingsContent
import io.github.silviodidonna.unswipe.ui.settings.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DetailSettingsDialogsTest {
  @get:Rule val rule = createComposeRule()

  // Detail

  private fun detail(state: DetailUiState, onOpenApp: (() -> Unit)? = null, onDelete: () -> Unit = {}) = rule.setContent {
    TestTheme {
      DetailContent(
        state = state, entry = state.entry!!, snackbar = SnackbarHostState(), loadImage = { null }, onOpenApp = onOpenApp,
        onBack = {}, onDelete = onDelete, onIgnore = {}, onDeleteApp = {},
      )
    }
  }

  @Test fun detailShowsContentMessagesActionsAndRemoval() {
    val e = entry(title = "Lunch?", text = "short").copy(
      id = 1, bigText = "Noon at the usual place", actionLabels = listOf("Reply", "Mute"),
      removalTime = 2_000, removalReason = RemovalReason.Swiped,
    )
    detail(DetailUiState(loaded = true, entry = e, messages = listOf(MessageEntity(1, 1, null, 1_500, "See you there"))))
    rule.onNodeWithText("Lunch?").assertExists()
    rule.onNodeWithText("Noon at the usual place").assertExists()
    rule.onNodeWithText("Reply · Mute").assertExists()
    rule.onNodeWithText("See you there").assertExists()
    rule.onNode(hasText(str(R.string.detail_unknown_sender), substring = true)).assertExists()
    rule.onNode(hasText(str(R.string.reason_swiped), substring = true)).assertExists()
  }

  @Test fun detailWithoutRemovalOrAttachmentLoadSaysSo() {
    val e = entry().copy(id = 1)
    detail(DetailUiState(loaded = true, entry = e, attachments = listOf(AttachmentEntity(1, 1, null, "a.bin"))))
    rule.onNodeWithText(str(R.string.detail_not_removed)).assertExists()
    rule.onNodeWithText(str(R.string.attachment_unavailable)).assertExists()
  }

  @Test fun detailOpenAppButtonOnlyWhenAppCanBeLaunched() {
    val state = DetailUiState(loaded = true, entry = entry().copy(id = 1))
    detail(state)
    rule.onNodeWithText(str(R.string.open_app, "Chat")).assertDoesNotExist()
  }

  @Test fun detailOpenAppAndDeleteCallbacks() {
    var opened = false
    var deleted = false
    detail(DetailUiState(loaded = true, entry = entry().copy(id = 1)), onOpenApp = { opened = true }, onDelete = { deleted = true })
    rule.onNodeWithText(str(R.string.open_app, "Chat")).performScrollTo().performClick()
    rule.onNodeWithContentDescription(str(R.string.delete_entry_title)).performClick()
    assertTrue("open app", opened)
    assertTrue("delete", deleted)
  }

  // Settings

  private fun settings(
    state: SettingsUiState,
    onRetention: (RetentionPeriod) -> Unit = {},
    onLock: (Boolean) -> Unit = {},
    onAttachments: (Boolean) -> Unit = {},
    onGrace: (Int) -> Unit = {},
    onDeleteAll: () -> Unit = {},
    onExport: () -> Unit = {},
    onPrivacyPolicy: () -> Unit = {},
  ) = rule.setContent {
    TestTheme {
      SettingsContent(
        state = state, onRetention = onRetention, onAttachments = onAttachments, onCap = {}, onExcluded = { _, _ -> },
        onOngoing = {}, onLock = onLock, onGrace = onGrace, onOpenIgnored = {}, onExport = onExport, onDeleteAll = onDeleteAll,
        onPrivacyPolicy = onPrivacyPolicy,
      )
    }
  }

  @Test fun settingsMarkSelectedRetentionAndSendChoice() {
    var chosen: RetentionPeriod? = null
    settings(SettingsUiState(retention = RetentionPeriod.Days30), onRetention = { chosen = it })
    rule.onNodeWithText(str(R.string.retention_30)).assertIsDisplayed().performClick() // the current choice; opens the menu
    rule.onNodeWithText(str(R.string.retention_7)).assertIsDisplayed().performClick()
    assertEquals(RetentionPeriod.Days7, chosen)
  }

  @Test fun settingsSwitchesShowStateAndReportTheNewValue() {
    var lock: Boolean? = null
    settings(SettingsUiState(lockEnabled = false, attachmentsEnabled = true), onLock = { lock = it })
    rule.onNodeWithText(str(R.string.settings_attachments)).performScrollTo().assertIsOn()
    rule.onNodeWithText(str(R.string.settings_lock_enable)).performScrollTo().assertIsOff().performClick()
    assertEquals(true, lock)
  }

  @Test fun settingsHideDependentOptionsWhileOff() {
    settings(SettingsUiState(attachmentsEnabled = false, lockEnabled = false, apps = listOf(AppSummary("p", "Chat", 1, 1))))
    rule.onNodeWithText(str(R.string.settings_cap_mb, 100)).assertDoesNotExist()
    rule.onNodeWithText(str(R.string.settings_grace_immediately)).assertDoesNotExist()
    rule.onNodeWithText(str(R.string.settings_attachments_excluded)).assertDoesNotExist()
  }

  @Test fun settingsShowDependentOptionsWhenOn() {
    var grace: Int? = null
    settings(
      SettingsUiState(attachmentsEnabled = true, attachmentCapBytes = 250L * 1024 * 1024, lockEnabled = true, lockGraceMinutes = 1),
      onGrace = { grace = it },
    )
    rule.onNodeWithText(str(R.string.settings_cap_mb, 250)).performScrollTo().assertExists()
    rule.onNodeWithText(str(R.string.settings_cap_short_mb, 250)).performScrollTo().assertIsSelected()
    rule.onNodeWithText(str(R.string.settings_cap_short_mb, 100)).performScrollTo().assertIsNotSelected()
    rule.onNodeWithText(str(R.string.settings_grace_minutes, 1)).performScrollTo().performClick() // opens the menu
    rule.onNodeWithText(str(R.string.settings_grace_minutes, 5)).performClick()
    assertEquals(5, grace)
  }

  @Test fun settingsExportAndDeleteAllCallbacks() {
    var exported = false
    var deleted = false
    settings(SettingsUiState(storageBytes = 2048), onExport = { exported = true }, onDeleteAll = { deleted = true })
    rule.onNodeWithText(str(R.string.settings_storage)).performScrollTo().assertExists()
    rule.onNodeWithText(str(R.string.export_all)).performScrollTo().performClick()
    rule.onNodeWithText(str(R.string.delete_all)).performScrollTo().performClick()
    assertTrue("export", exported)
    assertTrue("delete all", deleted)
  }

  // Export dialog, Lock, onboarding

  @Test fun exportDialogWarnsAboutUnencryptedFileAndReturnsTheFormat() {
    var chosen: ExportFormat? = null
    rule.setContent { TestTheme { ExportDialog(visible = true, onDismiss = {}, onChoose = { chosen = it }) } }
    rule.onNodeWithText(str(R.string.export_warning)).assertExists()
    val confirm = hasText(str(R.string.export_title)) and hasClickAction()
    rule.onNode(confirm).performClick()
    assertEquals(ExportFormat.Json, chosen)
    rule.onNodeWithText(str(R.string.export_csv)).performClick()
    rule.onNode(confirm).performClick()
    assertEquals(ExportFormat.Csv, chosen)
  }

  @Test fun exportDialogFormatsAreRadiosWithJsonDefaultAndReselectable() {
    var chosen: ExportFormat? = null
    rule.setContent { TestTheme { ExportDialog(visible = true, onDismiss = {}, onChoose = { chosen = it }) } }
    rule.onNodeWithText(str(R.string.export_json)).assertIsSelected()
    rule.onNodeWithText(str(R.string.export_csv)).assertIsNotSelected().performClick().assertIsSelected()
    rule.onNodeWithText(str(R.string.export_json)).assertIsNotSelected().performClick().assertIsSelected()
    rule.onNode(hasText(str(R.string.export_title)) and hasClickAction()).performClick()
    assertEquals(ExportFormat.Json, chosen)
  }

  @Test fun exportDialogHiddenWhileNotVisibleAndCancelDismisses() {
    var dismissed = false
    rule.setContent { TestTheme { ExportDialog(visible = false, onDismiss = { dismissed = true }, onChoose = {}) } }
    rule.onNodeWithText(str(R.string.export_warning)).assertDoesNotExist()
    assertEquals(false, dismissed)
  }

  @Test fun exportDialogCancelDismisses() {
    var dismissed = false
    rule.setContent { TestTheme { ExportDialog(visible = true, onDismiss = { dismissed = true }, onChoose = {}) } }
    rule.onNodeWithText(str(R.string.cancel)).performClick()
    assertEquals(true, dismissed)
  }

  @Test fun lockScreenOffersUnlock() {
    var unlocked = false
    rule.setContent { TestTheme { LockScreen(onUnlock = { unlocked = true }) } }
    rule.onNodeWithText(str(R.string.lock_locked)).assertExists()
    rule.onNodeWithText(str(R.string.lock_unlock)).performClick()
    assertEquals(true, unlocked)
  }

  @Test fun onboardingDisclosureComesBeforeContinue() {
    var next = false
    rule.setContent { TestTheme { OnboardingScreen(onContinue = { next = true }, onDecline = {}, onPrivacyPolicy = {}) } }
    rule.onNodeWithText(str(R.string.onboarding_title)).assertExists()
    rule.onNodeWithText(str(R.string.onboarding_point_reads)).assertExists()
    rule.onNodeWithText(str(R.string.onboarding_point_private)).assertExists()
    rule.onNodeWithText(str(R.string.onboarding_continue)).performScrollTo().performClick()
    assertEquals(true, next)
  }

  @Test fun onboardingDisclosureStatesRetentionAndUnencryptedExport() {
    assertTrue("30 days" in str(R.string.onboarding_point_retention))
    assertTrue("not encrypted" in str(R.string.onboarding_point_export))
  }

  @Test fun onboardingDeclineAndPolicyAreOfferedWithoutContinuing() {
    var continued = false
    var declined = false
    var policy = false
    rule.setContent {
      TestTheme { OnboardingScreen(onContinue = { continued = true }, onDecline = { declined = true }, onPrivacyPolicy = { policy = true }) }
    }
    rule.onNodeWithText(str(R.string.onboarding_decline)).performScrollTo().performClick()
    rule.onNodeWithText(str(R.string.privacy_policy)).performScrollTo().performClick()
    assertEquals(listOf(false, true, true), listOf(continued, declined, policy))
  }

  @Test fun settingsOpenPrivacyPolicy() {
    var opened = false
    settings(SettingsUiState(), onPrivacyPolicy = { opened = true })
    rule.onNodeWithText(str(R.string.privacy_policy_open)).performScrollTo().performClick()
    assertEquals(true, opened)
  }

  @Test fun settingsShowPrivacyFacts() {
    settings(SettingsUiState())
    listOf(R.string.settings_privacy_no_internet, R.string.settings_privacy_on_device, R.string.settings_privacy_no_analytics)
      .forEach { rule.onNodeWithText(str(it)).performScrollTo().assertExists() }
  }

  @Test fun disconnectedBannerExplainsToggling() {
    rule.setContent { TestTheme { RecordingStoppedBanner(onTurnOn = {}, message = RecordingState.Disconnected.bannerMessage) } }
    rule.onNodeWithText(str(R.string.recording_disconnected)).assertExists()
  }

  @Test fun recordingStoppedBannerTurnsRecordingOn() {
    var on = false
    rule.setContent { TestTheme { RecordingStoppedBanner(onTurnOn = { on = true }) } }
    rule.onNodeWithText(str(R.string.recording_stopped)).assertExists()
    rule.onNodeWithText(str(R.string.recording_turn_on)).performClick()
    assertEquals(true, on)
  }
}
