package io.github.silviodidonna.unswipe.ui.recording

import androidx.compose.foundation.layout.Arrangement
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
  Column(
    modifier = modifier.verticalScroll(rememberScrollState()).padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(stringResource(R.string.onboarding_title), style = MaterialTheme.typography.headlineMedium)
    Text(stringResource(R.string.onboarding_disclosure), style = MaterialTheme.typography.bodyLarge)
    Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.onboarding_continue)) }
    TextButton(onClick = onDecline, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.onboarding_decline)) }
    TextButton(onClick = onPrivacyPolicy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.privacy_policy)) }
  }
}

@Composable
fun RecordingStoppedBanner(onTurnOn: () -> Unit, modifier: Modifier = Modifier) {
  Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.errorContainer) {
    Row(
      modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        stringResource(R.string.recording_stopped),
        modifier = Modifier.weight(1f),
        color = MaterialTheme.colorScheme.onErrorContainer,
      )
      TextButton(onClick = onTurnOn) { Text(stringResource(R.string.recording_turn_on)) }
    }
  }
}
