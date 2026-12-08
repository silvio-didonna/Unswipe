package io.github.silviodidonna.unswipe.ui

import io.github.silviodidonna.unswipe.data.entry
import io.github.silviodidonna.unswipe.ui.common.TimelineItem
import io.github.silviodidonna.unswipe.ui.common.groupByDay
import io.github.silviodidonna.unswipe.ui.common.sampleSize
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatTest {
  private val day = 24L * 60 * 60 * 1000

  @Test fun groupsByLocalDayWithHeaders() {
    val list = listOf(
      entry("a", time = 3 * day + 5).copy(id = 1),
      entry("b", time = 3 * day + 1).copy(id = 2),
      entry("c", time = 2 * day + 9).copy(id = 3),
    )
    val items = groupByDay(list, ZoneOffset.UTC)
    assertEquals(listOf("Header", "Row", "Row", "Header", "Row"), items.map { it::class.simpleName })
    assertEquals(setOf("day-1970-01-04", "entry-1", "entry-2", "day-1970-01-03", "entry-3"), items.map { it.key }.toSet())
  }

  @Test fun zoneMovesTheDayBoundary() {
    val e = entry("a", time = day - 1000).copy(id = 1)
    val utc = (groupByDay(listOf(e), ZoneOffset.UTC)[0] as TimelineItem.Header).day
    val plus2 = (groupByDay(listOf(e), ZoneOffset.ofHours(2))[0] as TimelineItem.Header).day
    assertEquals(plus2, utc.plusDays(1))
  }

  @Test fun emptyListHasNoItems() = assertTrue(groupByDay(emptyList(), ZoneOffset.UTC).isEmpty())

  @Test fun sampleSizeHalvesUntilWithinLimit() {
    assertEquals(1, sampleSize(1080, 600, 1080))
    assertEquals(2, sampleSize(2200, 1000, 1080))
    assertEquals(4, sampleSize(4400, 100, 1080))
  }
}
