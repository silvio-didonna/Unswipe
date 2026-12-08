package io.github.silviodidonna.unswipe.service

import io.github.silviodidonna.unswipe.ui.FakeEnvironment
import org.junit.Assert.assertEquals
import org.junit.Test

class PackageReplacedReceiverTest {
  @Test fun rebindsWhenAccessIsGranted() {
    val env = FakeEnvironment(granted = true)
    rebindIfAccessGranted(env)
    assertEquals(1, env.rebinds)
    assertEquals(1, env.restarts)
  }

  @Test fun doesNothingWhenAccessIsOff() {
    val env = FakeEnvironment(granted = false)
    rebindIfAccessGranted(env)
    assertEquals(0, env.rebinds)
    assertEquals(0, env.restarts)
  }
}
