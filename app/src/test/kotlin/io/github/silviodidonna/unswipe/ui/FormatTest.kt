package io.github.silviodidonna.unswipe.ui

import io.github.silviodidonna.unswipe.data.entry
import io.github.silviodidonna.unswipe.ui.common.TimelineItem
import io.github.silviodidonna.unswipe.ui.common.daySeparator
import io.github.silviodidonna.unswipe.ui.common.formatDuration
import io.github.silviodidonna.unswipe.ui.common.sampleSize
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatTest {
  private val day = 24L * 60 * 60 * 1000

  private fun row(id: Long, time: Long) = TimelineItem.Row(entry("k$id", time = time).copy(id = id))

  @Test fun headerBeforeTheFirstRowAndWhenTheLocalDayChanges() {
    val a = row(1, 3 * day + 5)
    val b = row(2, 3 * day + 1)
    val c = row(3, 2 * day + 9)
    assertEquals("day-1970-01-04", daySeparator(null, a, ZoneOffset.UTC)?.key)
    assertNull(daySeparator(a, b, ZoneOffset.UTC))
    assertEquals("day-1970-01-03", daySeparator(b, c, ZoneOffset.UTC)?.key)
  }

  @Test fun noHeaderAfterTheLastRow() = assertNull(daySeparator(row(1, 5), null, ZoneOffset.UTC))

  @Test fun zoneMovesTheDayBoundary() {
    val r = row(1, day - 1000)
    val utc = daySeparator(null, r, ZoneOffset.UTC)!!.day
    val plus2 = daySeparator(null, r, ZoneOffset.ofHours(2))!!.day
    assertEquals(plus2, utc.plusDays(1))
  }

  @Test fun sampleSizeHalvesUntilWithinLimit() {
    assertEquals(1, sampleSize(1080, 600, 1080))
    assertEquals(2, sampleSize(2200, 1000, 1080))
    assertEquals(4, sampleSize(4400, 100, 1080))
  }

  @Test fun durationIsCompact() {
    assertEquals("0 s", formatDuration(-5))
    assertEquals("23 s", formatDuration(23_900))
    assertEquals("2 min 5 s", formatDuration(125_000))
    assertEquals("1 h 3 min", formatDuration(3_780_000))
  }
}
