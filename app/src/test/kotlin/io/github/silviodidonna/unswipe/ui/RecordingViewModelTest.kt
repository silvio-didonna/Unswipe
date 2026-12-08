package io.github.silviodidonna.unswipe.ui

import io.github.silviodidonna.unswipe.capture.FakeCaptureSettings
import io.github.silviodidonna.unswipe.capture.XorKeyWrapper
import io.github.silviodidonna.unswipe.data.FakeEntryDao
import io.github.silviodidonna.unswipe.data.FakeIgnoredAppDao
import io.github.silviodidonna.unswipe.data.FakeRetentionStore
import io.github.silviodidonna.unswipe.data.MutableClock
import io.github.silviodidonna.unswipe.data.NotificationRepository
import io.github.silviodidonna.unswipe.data.attachments.AttachmentStore
import io.github.silviodidonna.unswipe.data.capture.Housekeeping
import io.github.silviodidonna.unswipe.data.retention.RetentionCleaner
import io.github.silviodidonna.unswipe.service.ListenerStatus
import io.github.silviodidonna.unswipe.service.RecordingEnvironment
import io.github.silviodidonna.unswipe.ui.recording.RecordingState
import io.github.silviodidonna.unswipe.ui.recording.RecordingViewModel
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
  override fun accessGranted() = granted
  override fun requestRebind() { rebinds++ }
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

  private fun viewModel(): RecordingViewModel {
    val repo = NotificationRepository(FakeEntryDao(), FakeIgnoredAppDao())
    val clock = MutableClock(0)
    val housekeeping = Housekeeping(RetentionCleaner(repo, FakeRetentionStore(), clock), repo, AttachmentStore(root, XorKeyWrapper()), FakeCaptureSettings(), clock)
    return RecordingViewModel(env, status, housekeeping)
  }

  @Test fun stateTable() {
    assertEquals(RecordingState.Onboarding, recordingState(false, false, false))
    assertEquals(RecordingState.AccessOff, recordingState(false, false, true))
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
}
