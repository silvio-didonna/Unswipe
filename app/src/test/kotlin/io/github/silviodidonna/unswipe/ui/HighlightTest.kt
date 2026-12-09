package io.github.silviodidonna.unswipe.ui

import io.github.silviodidonna.unswipe.ui.common.highlightRanges
import io.github.silviodidonna.unswipe.ui.common.searchTerms
import org.junit.Assert.assertEquals
import org.junit.Test

class HighlightTest {
  @Test fun termsAreSplitAndCleaned() = assertEquals(listOf("ciao", "mondo"), searchTerms("  \"ciao*\"  mondo "))

  @Test fun noTermsNoRanges() = assertEquals(emptyList<IntRange>(), highlightRanges("hello", emptyList()))

  @Test fun matchesWordPrefixesIgnoringCase() = assertEquals(listOf(0..4, 13..17), highlightRanges("Hello world, helloo", listOf("hello")))

  @Test fun doesNotMatchInsideAWord() = assertEquals(emptyList<IntRange>(), highlightRanges("shell", listOf("hell")))

  @Test fun matchesSeveralTerms() = assertEquals(listOf(0..2, 9..11), highlightRanges("foo, and bar!", listOf("foo", "bar")))
}
