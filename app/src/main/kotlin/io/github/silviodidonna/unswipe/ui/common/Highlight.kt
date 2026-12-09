package io.github.silviodidonna.unswipe.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

/** The words of a search [query], as the search treats them: split on whitespace, quotes and stars dropped. */
fun searchTerms(query: String): List<String> =
  query.split(Regex("\\s+")).map { it.replace("\"", "").replace("*", "") }.filter { it.isNotEmpty() }

/**
 * Where [terms] start a word in [text], ignoring case (the search matches word prefixes). Ranges are sorted and do not overlap.
 * shortcut: accents are not folded (the search folds them), so "cafe" finds "café" but is not highlighted there.
 */
fun highlightRanges(text: String, terms: List<String>): List<IntRange> {
  if (terms.isEmpty()) return emptyList()
  val regex = Regex(terms.sortedByDescending { it.length }.joinToString("|") { "(?<![\\p{L}\\p{N}])" + Regex.escape(it) }, RegexOption.IGNORE_CASE)
  return regex.findAll(text).map { it.range }.toList()
}

fun highlighted(text: String, terms: List<String>, background: Color, foreground: Color): AnnotatedString = buildAnnotatedString {
  append(text)
  highlightRanges(text, terms).forEach { addStyle(SpanStyle(background = background, color = foreground, fontWeight = FontWeight.Bold), it.first, it.last + 1) }
}
