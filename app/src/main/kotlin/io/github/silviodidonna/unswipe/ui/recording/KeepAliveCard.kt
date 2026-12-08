package io.github.silviodidonna.unswipe.ui.recording

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.silviodidonna.unswipe.R

/** The Offer or Stale card; draws nothing for [KeepAliveHint.None]. */
@Composable
fun KeepAliveCard(hint: KeepAliveHint, onOpen: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
  if (hint == KeepAliveHint.None) return
  val stale = hint == KeepAliveHint.Stale
  Surface(
    modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    shape = MaterialTheme.shapes.large,
    color = if (stale) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
    contentColor = if (stale) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
  ) {
    Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
      Text(stringResource(if (stale) R.string.keepalive_stale_text else R.string.keepalive_offer_text))
      Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.keepalive_dismiss)) }
        TextButton(onClick = onOpen) { Text(stringResource(if (stale) R.string.keepalive_fix else R.string.keepalive_show)) }
      }
    }
  }
}
