package io.github.silviodidonna.unswipe.data

import io.github.silviodidonna.unswipe.data.db.FtsQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FtsQueryTest {
  @Test fun wordsBecomeQuotedPrefixTerms() = assertEquals("\"one*\" \"two*\"", FtsQuery.build(" one   two "))

  @Test fun blankIsNull() {
    assertNull(FtsQuery.build(""))
    assertNull(FtsQuery.build("  \" \""))
    assertNull(FtsQuery.build(" * "))
  }

  @Test fun operatorsAndQuotesCannotBreakTheQuery() =
    assertEquals("\"a*\" \"OR*\" \"b*\"", FtsQuery.build("a OR \"b*\""))
}
