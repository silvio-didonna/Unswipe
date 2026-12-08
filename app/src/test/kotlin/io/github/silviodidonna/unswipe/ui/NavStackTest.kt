package io.github.silviodidonna.unswipe.ui

import androidx.navigation3.runtime.NavKey
import io.github.silviodidonna.unswipe.ui.nav.AppsRoute
import io.github.silviodidonna.unswipe.ui.nav.DetailRoute
import io.github.silviodidonna.unswipe.ui.nav.TimelineRoute
import io.github.silviodidonna.unswipe.ui.nav.popDeletedApp
import io.github.silviodidonna.unswipe.ui.nav.push
import org.junit.Assert.assertEquals
import org.junit.Test

class NavStackTest {
  @Test fun pushIgnoresAnEqualTopKey() {
    val stack = mutableListOf<NavKey>(TimelineRoute())
    stack.push(AppsRoute)
    stack.push(AppsRoute)
    assertEquals(listOf(TimelineRoute(), AppsRoute), stack)
  }

  @Test fun deletedAppPopsDetailAndItsEmptyTimeline() {
    val stack = mutableListOf<NavKey>(TimelineRoute(), AppsRoute, TimelineRoute("a"), DetailRoute(1))
    stack.popDeletedApp("a")
    assertEquals(listOf(TimelineRoute(), AppsRoute), stack)
  }

  @Test fun deletedAppKeepsAnUnrelatedTimeline() {
    val stack = mutableListOf<NavKey>(TimelineRoute(), DetailRoute(1))
    stack.popDeletedApp("a")
    assertEquals(listOf<NavKey>(TimelineRoute()), stack)
  }
}
