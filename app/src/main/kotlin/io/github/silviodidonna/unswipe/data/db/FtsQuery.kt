package io.github.silviodidonna.unswipe.data.db

object FtsQuery {
  /**
   * Turns free user input into a safe FTS MATCH expression: every word becomes a quoted
   * prefix term (FTS4 wants the star inside the quotes), all of them must match. Returns null when there is nothing to search.
   */
  fun build(input: String): String? =
    input.split(Regex("\\s+"))
      .map { it.replace("\"", "").replace("*", "") }
      .filter { it.isNotEmpty() }
      .joinToString(" ") { "\"$it*\"" }
      .ifEmpty { null }
}
