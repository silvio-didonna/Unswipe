package io.github.silviodidonna.unswipe

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.silviodidonna.unswipe.ui.lock.DeviceAuth
import io.github.silviodidonna.unswipe.ui.lock.LocalDeviceAuth
import io.github.silviodidonna.unswipe.ui.lock.LockScreen
import io.github.silviodidonna.unswipe.ui.lock.LockViewModel
import io.github.silviodidonna.unswipe.ui.nav.AppNavigation
import io.github.silviodidonna.unswipe.ui.recording.OnboardingScreen
import io.github.silviodidonna.unswipe.ui.recording.RecordingState
import io.github.silviodidonna.unswipe.ui.recording.RecordingStoppedBanner
import io.github.silviodidonna.unswipe.ui.recording.RecordingViewModel
import io.github.silviodidonna.unswipe.ui.recording.showBanner
import io.github.silviodidonna.unswipe.ui.theme.UnswipeTheme
import kotlinx.coroutines.launch

@AndroidEntryPoint
// FragmentActivity, not ComponentActivity: BiometricPrompt needs it.
class MainActivity : FragmentActivity() {
  private val recording: RecordingViewModel by viewModels()
  private val lock: LockViewModel by viewModels()
  private lateinit var auth: DeviceAuth

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    auth = DeviceAuth(this, lock)
    // Secure whenever the Lock is on: recents takes its thumbnail before the app locks.
    lifecycleScope.launch {
      repeatOnLifecycle(Lifecycle.State.CREATED) {
        lock.secure.collect { secure ->
          if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
      }
    }
    setContent {
      UnswipeTheme {
        val state by recording.state.collectAsStateWithLifecycle()
        val locked by lock.locked.collectAsStateWithLifecycle()
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          // The app stays composed under the Lock screen: tearing it down would reset navigation and drop the
          // result of the export file picker. It is hidden, unreachable by touch, focus and accessibility.
          BackHandler(enabled = locked, onBack = ::finish)
          Box {
            val hidden = if (locked) Modifier.alpha(0f).clearAndSetSemantics {}.focusProperties { canFocus = false } else Modifier
            Box(modifier = Modifier.fillMaxSize().then(hidden)) {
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
                  CompositionLocalProvider(LocalDeviceAuth provides auth) { AppNavigation(modifier = content.weight(1f)) }
                }
              }
            }
            if (locked) LockScreen(onUnlock = ::unlock)
          }
        }
      }
    }
  }

  override fun onStart() {
    super.onStart()
    lock.onStart()
  }

  override fun onResume() {
    super.onResume()
    recording.refresh()
    if (lock.locked.value) unlock()
  }

  override fun onStop() {
    // A rotation recreates the activity without leaving the app.
    if (!isChangingConfigurations) lock.onStop()
    super.onStop()
  }

  private fun unlock() {
    if (auth.canEnforce()) auth.authenticate() else lock.unlock()
  }

  private fun openAccessSettings() = startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
}
