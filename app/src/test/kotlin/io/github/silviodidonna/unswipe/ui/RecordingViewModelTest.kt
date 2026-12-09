package io.github.silviodidonna.unswipe.ui

import io.github.silviodidonna.unswipe.capture.FakeCaptureSettings
import io.github.silviodidonna.unswipe.capture.XorKeyWrapper
import io.github.silviodidonna.unswipe.data.FakeEntryDao
import io.github.silviodidonna.unswipe.data.FakeIgnoredAppDao
import io.github.silviodidonna.unswipe.data.FakeRetentionStore
import io.github.silviodidonna.unswipe.data.MutableClock
import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.attachments.AttachmentStore
import io.github.silviodidonna.unswipe.data.entry
import io.github.silviodidonna.unswipe.data.capture.Housekeeping
import io.github.silviodidonna.unswipe.data.retention.RetentionCleaner
import io.github.silviodidonna.unswipe.service.ListenerStatus
import io.github.silviodidonna.unswipe.service.FALLBACK_FIRST_DELAY_MILLIS
import io.github.silviodidonna.unswipe.service.FALLBACK_RETRY_MILLIS
import io.github.silviodidonna.unswipe.service.RecordingEnvironment
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.ui.recording.KeepAliveHint
import io.github.silviodidonna.unswipe.ui.recording.RecordingState
import io.github.silviodidonna.unswipe.ui.recording.RecordingViewModel
import io.github.silviodidonna.unswipe.ui.recording.keepAliveHint
import io.github.silviodidonna.unswipe.ui.recording.bannerMessage
import io.github.silviodidonna.unswipe.ui.recording.recordingState
import io.github.silviodidonna.unswipe.ui.recording.showBanner
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FakeEnvironment(var granted: Boolean = false, override var onboardingDone: Boolean = false) : RecordingEnvironment {
  var rebinds = 0
  var restarts = 0
  override fun accessGranted() = granted
  override fun requestRebind() { rebinds++ }
  override fun restartListenerComponent() { restarts++ }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RecordingViewModelTest {
  private val env = FakeEnvironment()
  private val status = ListenerStatus()
  private val root = Files.createTempDirectory("vm").toFile()

  @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

  @After fun tearDown() {
    Dispatchers.resetMain()
    root.deleteRecursively()
  }

  private val dao = FakeEntryDao()
  private val clock = MutableClock(0)
  private val settings = FakeSettingsRepository()

  private val gate = StartupGate()

  private fun viewModel(startupGate: StartupGate = gate): RecordingViewModel {
    val repo = NotificationRepository(dao, FakeIgnoredAppDao())
    val housekeeping = Housekeeping(RetentionCleaner(repo, FakeRetentionStore(), clock), repo, AttachmentStore(root, XorKeyWrapper()), FakeCaptureSettings(), clock)
    return RecordingViewModel(env, status, housekeeping, repo, settings, clock, startupGate)
  }

  @Test fun onboardingOpensTheStartupGateOtherStatesDoNot() {
    viewModel()
    assertFalse(gate.keepSplash(0))
    env.onboardingDone = true
    val other = StartupGate()
    viewModel(other)
    assertTrue(other.keepSplash(0))
  }

  @Test fun stateTable() {
    assertEquals(RecordingState.Onboarding, recordingState(false, false, false))
    assertEquals(RecordingState.AccessOff, recordingState(false, false, true))
    assertEquals(R.string.recording_disconnected, RecordingState.Disconnected.bannerMessage)
    assertEquals(R.string.recording_stopped, RecordingState.AccessOff.bannerMessage)
    assertEquals(RecordingState.Disconnected, recordingState(true, false, false))
    assertEquals(RecordingState.Active, recordingState(true, true, false))
    assertTrue(RecordingState.AccessOff.showBanner && RecordingState.Disconnected.showBanner)
    assertFalse(RecordingState.Active.showBanner || RecordingState.Onboarding.showBanner)
  }

  @Test fun onboardingContinuedMovesToAccessOff() = runTest {
    val vm = viewModel()
    vm.state.launchIn(backgroundScope)
    runCurrent()
    assertEquals(RecordingState.Onboarding, vm.state.value)
    vm.onboardingContinued()
    runCurrent()
    assertTrue(env.onboardingDone)
    assertEquals(RecordingState.AccessOff, vm.state.value)
  }

  @Test fun grantedButDisconnectedRequestsRebindThenBecomesActive() = runTest {
    env.granted = true
    val vm = viewModel()
    vm.state.launchIn(backgroundScope)
    runCurrent()
    assertEquals(RecordingState.Active, vm.state.value) // grace: no banner flash at cold start
    assertEquals(1, env.rebinds)
    advanceTimeBy(RecordingViewModel.CONNECT_GRACE_MILLIS + 1)
    assertEquals(RecordingState.Disconnected, vm.state.value)
    status.setConnected(true)
    runCurrent()
    assertEquals(RecordingState.Active, vm.state.value)
  }

  @Test fun restartsComponentAfterDelayThenEvery30sMax3WhileDisconnected() = runTest {
    env.granted = true
    val vm = viewModel()
    vm.state.launchIn(backgroundScope)
    runCurrent()
    assertEquals(0, env.restarts)
    advanceTimeBy(FALLBACK_FIRST_DELAY_MILLIS + 1)
    assertEquals(1, env.restarts)
    advanceTimeBy(FALLBACK_RETRY_MILLIS)
    assertEquals(2, env.restarts)
    advanceTimeBy(FALLBACK_RETRY_MILLIS * 5)
    assertEquals(3, env.restarts)
  }

  @Test fun revokingAccessCancelsTheFallback() = runTest {
    env.granted = true
    val vm = viewModel()
    vm.state.launchIn(backgroundScope)
    runCurrent()
    env.granted = false
    vm.refresh()
    advanceTimeBy(FALLBACK_FIRST_DELAY_MILLIS + FALLBACK_RETRY_MILLIS * 3)
    assertEquals(0, env.restarts)
  }

  @Test fun connectingCancelsTheFallback() = runTest {
    env.granted = true
    val vm = viewModel()
    vm.state.launchIn(backgroundScope)
    runCurrent()
    status.setConnected(true)
    advanceTimeBy(FALLBACK_FIRST_DELAY_MILLIS + FALLBACK_RETRY_MILLIS * 3)
    assertEquals(0, env.restarts)
  }

  @Test fun connectingDuringGraceNeverShowsDisconnected() = runTest {
    env.granted = true
    val vm = viewModel()
    vm.state.launchIn(backgroundScope)
    runCurrent()
    status.setConnected(true)
    advanceTimeBy(RecordingViewModel.CONNECT_GRACE_MILLIS + 1)
    assertEquals(RecordingState.Active, vm.state.value)
  }

  @Test fun refreshPicksUpGrantedAccess() = runTest {
    env.onboardingDone = true
    val vm = viewModel()
    vm.state.launchIn(backgroundScope)
    runCurrent()
    env.granted = true
    status.setConnected(true)
    vm.refresh()
    runCurrent()
    assertEquals(RecordingState.Active, vm.state.value)
    assertEquals(0, env.rebinds)
  }

  private val hour = 3_600_000L

  @Test fun hintTruthTable() {
    val a = RecordingState.Active
    // Stale only strictly after the threshold; exactly at it is still fine.
    assertEquals(KeepAliveHint.None, keepAliveHint(a, 1, 12 * hour + 1, 12, true, 0))
    assertEquals(KeepAliveHint.Stale, keepAliveHint(a, 1, 12 * hour + 2, 12, true, 0))
    // No entries: no warning, only the offer.
    assertEquals(KeepAliveHint.None, keepAliveHint(a, null, 100 * hour, 12, true, 0))
    assertEquals(KeepAliveHint.Offer, keepAliveHint(a, null, 100 * hour, 12, false, 0))
    assertEquals(KeepAliveHint.Offer, keepAliveHint(a, 5 * hour, 6 * hour, 12, false, 0))
    // Stale wins over Offer.
    assertEquals(KeepAliveHint.Stale, keepAliveHint(a, 1, 13 * hour + 2, 12, false, 0))
    // Dismissed for this newest entry: hidden; a newer entry brings the check back.
    assertEquals(KeepAliveHint.None, keepAliveHint(a, 1, 50 * hour, 12, true, 1))
    assertEquals(KeepAliveHint.Stale, keepAliveHint(a, 2, 50 * hour, 12, true, 1))
    // The dismissed newest entry was deleted: the older one must not bring the card back.
    assertEquals(KeepAliveHint.None, keepAliveHint(a, 1, 50 * hour, 12, true, 2))
    // Threshold option is honoured.
    assertEquals(KeepAliveHint.None, keepAliveHint(a, 1, 20 * hour, 24, true, 0))
    // Never together with the stopped banner or onboarding.
    for (s in listOf(RecordingState.AccessOff, RecordingState.Disconnected, RecordingState.Onboarding)) {
      assertEquals(KeepAliveHint.None, keepAliveHint(s, 1, 100 * hour, 12, false, 0))
    }
  }

  private fun postedAt(time: Long) {
    dao.entries.value = listOf(entry(key = "k", time = time).copy(id = 1))
  }

  @Test fun hintBecomesStaleOnRefreshAndDismissalIsRememberedPerEntry() = runTest {
    env.granted = true
    status.setConnected(true)
    settings.keepAliveOffered.value = true
    postedAt(1_000)
    val vm = viewModel()
    vm.hint.launchIn(backgroundScope)
    runCurrent()
    assertEquals(KeepAliveHint.None, vm.hint.value)
    clock.millis = 1_000 + 12 * hour + 1
    assertEquals(KeepAliveHint.None, vm.hint.value) // only re-evaluated on refresh
    vm.refresh()
    runCurrent()
    assertEquals(KeepAliveHint.Stale, vm.hint.value)
    vm.hintOpened()
    assertEquals(KeepAliveHint.Stale, vm.hint.value)
    vm.hintDismissed()
    runCurrent()
    assertEquals(1_000L, settings.staleDismissedFor.value)
    assertEquals(KeepAliveHint.None, vm.hint.value)
    postedAt(2_000) // a newer entry that is itself old again
    clock.millis = 2_000 + 13 * hour
    vm.refresh()
    runCurrent()
    assertEquals(KeepAliveHint.Stale, vm.hint.value)
  }

  @Test fun offerShowsOnceAndIsStoredWhenDismissedOrOpened() = runTest {
    env.granted = true
    status.setConnected(true)
    val vm = viewModel()
    vm.hint.launchIn(backgroundScope)
    runCurrent()
    assertEquals(KeepAliveHint.Offer, vm.hint.value)
    vm.hintDismissed()
    runCurrent()
    assertTrue(settings.keepAliveOffered.value)
    assertEquals(KeepAliveHint.None, vm.hint.value)

    settings.keepAliveOffered.value = false
    runCurrent()
    assertEquals(KeepAliveHint.Offer, vm.hint.value)
    vm.hintOpened()
    runCurrent()
    assertTrue(settings.keepAliveOffered.value)
  }

  @Test fun noHintWhileStoppedBannerShows() = runTest {
    env.granted = false
    env.onboardingDone = true
    val vm = viewModel()
    vm.hint.launchIn(backgroundScope)
    runCurrent()
    assertEquals(KeepAliveHint.None, vm.hint.value)
  }
}
