package io.github.silviodidonna.unswipe.ui.recording

import io.github.silviodidonna.unswipe.ui.common.transparentListItemColors
import io.github.silviodidonna.unswipe.ui.common.MaxContentWidth
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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

/** Prominent disclosure shown before the user is sent to the system's notification access settings. */
@Composable
fun OnboardingScreen(onContinue: () -> Unit, onDecline: () -> Unit, onPrivacyPolicy: () -> Unit, modifier: Modifier = Modifier) {
  Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
    Column(
      Modifier.widthIn(max = MaxContentWidth).padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(88.dp)) {
        Icon(
          Icons.Filled.Notifications,
          contentDescription = null,
          modifier = Modifier.padding(24.dp),
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
      Text(
        stringResource(R.string.onboarding_title),
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
      )
      Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth()) {
          PrivacyPoint(Icons.Filled.Notifications, R.string.onboarding_point_reads)
          PrivacyPoint(Icons.Filled.Lock, R.string.onboarding_point_private)
          PrivacyPoint(Icons.Filled.DateRange, R.string.onboarding_point_retention)
          PrivacyPoint(Icons.Filled.Share, R.string.onboarding_point_export)
        }
      }
      Text(
        stringResource(R.string.onboarding_footer),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.onboarding_continue)) }
      TextButton(onClick = onDecline, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.onboarding_decline)) }
      TextButton(onClick = onPrivacyPolicy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.privacy_policy)) }
    }
  }
}

@Composable
private fun PrivacyPoint(icon: ImageVector, @StringRes text: Int, modifier: Modifier = Modifier) {
  ListItem(
    modifier = modifier,
    colors = transparentListItemColors(),
    leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
    headlineContent = { Text(stringResource(text)) },
  )
}

@Composable
fun RecordingStoppedBanner(
  onTurnOn: () -> Unit,
  modifier: Modifier = Modifier,
  @StringRes message: Int = R.string.recording_stopped,
) {
  Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.errorContainer) {
    Row(
      modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        stringResource(message),
        modifier = Modifier.weight(1f),
        color = MaterialTheme.colorScheme.onErrorContainer,
      )
      TextButton(onClick = onTurnOn) { Text(stringResource(R.string.recording_turn_on)) }
    }
  }
}
