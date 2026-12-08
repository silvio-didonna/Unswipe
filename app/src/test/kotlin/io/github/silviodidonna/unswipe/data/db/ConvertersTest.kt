package io.github.silviodidonna.unswipe.data.db

import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {
  private val c = Converters()

  private fun roundTrip(labels: List<String>) = c.toLabels(c.fromLabels(labels))

  @Test fun emptyListRoundTrips() = assertEquals(emptyList<String>(), roundTrip(emptyList()))

  @Test fun labelsRoundTrip() = listOf(listOf("Reply"), listOf("Reply", "Mark as read", "Mute")).forEach {
    assertEquals(it, roundTrip(it))
  }

  // A single empty label must not collapse into "no labels".
  @Test fun emptyLabelsSurvive() {
    assertEquals(listOf(""), roundTrip(listOf("")))
    assertEquals(listOf("", "a", ""), roundTrip(listOf("", "a", "")))
  }
}
