package io.github.silviodidonna.unswipe

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.silviodidonna.unswipe.ui.nav.AppNavigation
import io.github.silviodidonna.unswipe.ui.recording.OnboardingScreen
import io.github.silviodidonna.unswipe.ui.recording.RecordingState
import io.github.silviodidonna.unswipe.ui.recording.RecordingStoppedBanner
import io.github.silviodidonna.unswipe.ui.recording.RecordingViewModel
import io.github.silviodidonna.unswipe.ui.recording.showBanner
import io.github.silviodidonna.unswipe.ui.theme.UnswipeTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
  private val recording: RecordingViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      UnswipeTheme {
        val state by recording.state.collectAsStateWithLifecycle()
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          if (state == RecordingState.Onboarding) {
            OnboardingScreen(
              modifier = Modifier.safeDrawingPadding(),
              onContinue = {
                recording.onboardingContinued()
                openAccessSettings()
              },
            )
          } else {
            Column {
              if (state.showBanner) {
                RecordingStoppedBanner(
                  onTurnOn = ::openAccessSettings,
                  modifier = Modifier.background(MaterialTheme.colorScheme.errorContainer).statusBarsPadding(),
                )
              }
              // The screens' Scaffolds handle the insets; the banner already took the status bar.
              val content = if (state.showBanner) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier
              AppNavigation(modifier = content.weight(1f))
            }
          }
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    recording.refresh()
  }

  private fun openAccessSettings() = startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
}
