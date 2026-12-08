package io.github.silviodidonna.unswipe.ui.lock

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import io.github.silviodidonna.unswipe.ui.FakeSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LockViewModelTest {
  @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

  @After fun tearDown() = Dispatchers.resetMain()

  @Test fun followsTheSettings() {
    var time = 0L
    val settings = FakeSettingsRepository()
    val vm = LockViewModel(settings, { time })
    assertFalse(vm.locked.value) // lock off
    assertFalse(vm.secure.value)

    settings.setLockEnabled(true) // enabled from Settings after authenticating
    assertTrue(vm.secure.value)
    assertFalse(vm.locked.value)

    vm.onStop()
    time = 1
    vm.onStart()
    assertTrue(vm.locked.value)
    vm.unlock()
    assertFalse(vm.locked.value)

    settings.setLockGraceMinutes(1)
    vm.onStop()
    time += 59_999
    vm.onStart()
    assertFalse(vm.locked.value)
  }

  @Test fun coldStartWithLockOnIsLockedAndSecure() {
    val settings = FakeSettingsRepository().apply { setLockEnabled(true) }
    val vm = LockViewModel(settings, { 0 })
    assertTrue(vm.locked.value)
    assertTrue(vm.secure.value)
  }

  @Test fun authenticationRequestedToEnableTheLockEnablesItEvenIfTheActivityWasRecreated() {
    val settings = FakeSettingsRepository()
    val vm = LockViewModel(settings, { 0 })
    vm.requestEnable()
    // A rotation here recreates DeviceAuth; the purpose lives in the ViewModel, so the success still enables.
    vm.onAuthenticated()
    assertTrue(settings.lockEnabled.value)
    assertFalse(vm.locked.value)
    vm.onAuthenticated() // a later plain success only unlocks
    assertTrue(settings.lockEnabled.value)
  }

  @Test fun failedAuthenticationForgetsTheEnableRequest() {
    val settings = FakeSettingsRepository()
    val vm = LockViewModel(settings, { 0 })
    vm.requestEnable()
    vm.onAuthFailed()
    vm.onAuthenticated()
    assertFalse(settings.lockEnabled.value)
  }

  @Test fun lockCannotBeEnforcedWithoutAScreenLock() {
    assertFalse(canEnforceLock(BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED))
    assertFalse(canEnforceLock(BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE))
    assertFalse(canEnforceLock(BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED))
    assertTrue(canEnforceLock(BiometricManager.BIOMETRIC_SUCCESS))
    assertTrue(canEnforceLock(BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE)) // transient: stay locked
  }

  @Test fun authenticatorsAvoidTheCombinationApi28And29RejectSo() {
    assertEquals(BIOMETRIC_STRONG or DEVICE_CREDENTIAL, authenticators(26))
    assertEquals(BIOMETRIC_STRONG or DEVICE_CREDENTIAL, authenticators(27))
    assertEquals(BIOMETRIC_WEAK or DEVICE_CREDENTIAL, authenticators(28))
    assertEquals(BIOMETRIC_WEAK or DEVICE_CREDENTIAL, authenticators(29))
    assertEquals(BIOMETRIC_STRONG or DEVICE_CREDENTIAL, authenticators(30))
    assertEquals(BIOMETRIC_STRONG or DEVICE_CREDENTIAL, authenticators(37))
  }
}
