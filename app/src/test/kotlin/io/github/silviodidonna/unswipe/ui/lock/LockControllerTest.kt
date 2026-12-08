package io.github.silviodidonna.unswipe.ui.lock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockControllerTest {
  private var time = 0L
  private val min = 60_000L
  private val lock = LockController { time }

  private fun backgroundFor(millis: Long) {
    lock.onStop()
    time += millis
    lock.onStart()
  }

  @Test fun startsLockedAfterColdStartWhenEnabled() {
    lock.configure(enabled = true, graceMinutes = 0)
    assertTrue(lock.locked.value)
  }

  @Test fun disabledLockIsNeverLocked() {
    lock.configure(enabled = false, graceMinutes = 0)
    assertFalse(lock.locked.value)
    backgroundFor(10 * min)
    assertFalse(lock.locked.value)
  }

  @Test fun unlockOpensTheApp() {
    lock.configure(true, 0)
    lock.unlock()
    assertFalse(lock.locked.value)
  }

  @Test fun noGraceLocksOnEveryBackground() {
    lock.configure(true, 0)
    lock.unlock()
    backgroundFor(0)
    assertTrue(lock.locked.value)
  }

  @Test fun graceBoundaryIsInclusive() {
    lock.configure(true, 1)
    lock.unlock()
    backgroundFor(min - 1)
    assertFalse(lock.locked.value)
    backgroundFor(min)
    assertTrue(lock.locked.value)
  }

  @Test fun fiveMinuteGrace() {
    lock.configure(true, 5)
    lock.unlock()
    backgroundFor(5 * min - 1)
    assertFalse(lock.locked.value)
    backgroundFor(5 * min)
    assertTrue(lock.locked.value)
  }

  @Test fun shortReturnsDoNotAddUp() {
    lock.configure(true, 1)
    lock.unlock()
    repeat(3) { backgroundFor(40_000) }
    assertFalse(lock.locked.value)
  }

  @Test fun startWithoutStopKeepsState() {
    lock.configure(true, 0)
    lock.unlock()
    lock.onStart()
    assertFalse(lock.locked.value)
  }

  @Test fun stayLockedUntilUnlocked() {
    lock.configure(true, 0)
    backgroundFor(0)
    backgroundFor(10 * min)
    assertTrue(lock.locked.value)
  }

  @Test fun disablingWhileUnlockedKeepsItUnlockedAndReEnablingNeedsNoSecondAuth() {
    lock.configure(true, 0)
    lock.unlock()
    lock.configure(false, 0)
    backgroundFor(10 * min)
    assertFalse(lock.locked.value)
    lock.configure(true, 0) // Settings asked for authentication before this
    assertFalse(lock.locked.value)
    backgroundFor(0)
    assertTrue(lock.locked.value)
  }

  @Test fun graceChangeAppliesToTheNextBackground() {
    lock.configure(true, 5)
    lock.unlock()
    lock.configure(true, 0)
    backgroundFor(1)
    assertTrue(lock.locked.value)
  }
}
