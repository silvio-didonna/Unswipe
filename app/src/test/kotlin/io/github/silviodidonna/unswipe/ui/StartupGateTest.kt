package io.github.silviodidonna.unswipe.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupGateTest {
  @Test fun holdsUntilReady() {
    val gate = StartupGate()
    assertTrue(gate.keepSplash(0))
    gate.markReady()
    assertFalse(gate.keepSplash(0))
  }

  @Test fun neverHoldsPastTheCap() {
    val gate = StartupGate()
    assertTrue(gate.keepSplash(StartupGate.MAX_HOLD_MILLIS - 1))
    assertFalse(gate.keepSplash(StartupGate.MAX_HOLD_MILLIS))
  }
}
