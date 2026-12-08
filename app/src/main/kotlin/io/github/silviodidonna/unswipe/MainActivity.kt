package io.github.silviodidonna.unswipe

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import android.view.WindowManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.silviodidonna.unswipe.ui.StartupGate
import io.github.silviodidonna.unswipe.ui.lock.DeviceAuth
import io.github.silviodidonna.unswipe.ui.lock.LocalDeviceAuth
import io.github.silviodidonna.unswipe.ui.lock.LockGate
import io.github.silviodidonna.unswipe.ui.lock.LockViewModel
import io.github.silviodidonna.unswipe.ui.nav.AppNavigation
import io.github.silviodidonna.unswipe.ui.common.openPrivacyPolicy
import io.github.silviodidonna.unswipe.ui.recording.OnboardingScreen
import io.github.silviodidonna.unswipe.ui.recording.RecordingState
import io.github.silviodidonna.unswipe.ui.recording.RecordingStoppedBanner
import io.github.silviodidonna.unswipe.ui.recording.bannerMessage
import io.github.silviodidonna.unswipe.ui.recording.RecordingViewModel
import io.github.silviodidonna.unswipe.ui.recording.showBanner
import io.github.silviodidonna.unswipe.ui.theme.UnswipeTheme
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
// FragmentActivity, not ComponentActivity: BiometricPrompt needs it.
class MainActivity : FragmentActivity() {
  private val recording: RecordingViewModel by viewModels()
  private val lock: LockViewModel by viewModels()
  private lateinit var auth: DeviceAuth

  @Inject lateinit var startupGate: StartupGate

  override fun onCreate(savedInstanceState: Bundle?) {
    val start = SystemClock.uptimeMillis()
    // Before super.onCreate. Holds the splash until the timeline has data; the gate caps the wait.
    installSplashScreen().setKeepOnScreenCondition { startupGate.keepSplash(SystemClock.uptimeMillis() - start) }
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
        val hint by recording.hint.collectAsStateWithLifecycle()
        val locked by lock.locked.collectAsStateWithLifecycle()
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          BackHandler(enabled = locked, onBack = ::finish)
          // The app stays composed under the Lock: tearing it down would reset navigation and drop the
          // result of the export file picker. Queries keep running while locked; the data is in memory anyway.
          LockGate(locked = locked, onUnlock = ::unlock) {
            if (state == RecordingState.Onboarding) {
              OnboardingScreen(
                modifier = Modifier.safeDrawingPadding(),
                onContinue = {
                  recording.onboardingContinued()
                  openAccessSettings()
                },
                // Declining leaves access off: the app stays usable and the stopped banner offers to turn it on (DECISIONS #25).
                onDecline = recording::onboardingContinued,
                onPrivacyPolicy = ::openPrivacyPolicyOrToast,
              )
            } else {
              Column {
                if (state.showBanner) {
                  RecordingStoppedBanner(
                    onTurnOn = ::openAccessSettings,
                    message = state.bannerMessage,
                    modifier = Modifier.background(MaterialTheme.colorScheme.errorContainer).statusBarsPadding(),
                  )
                }
                // The screens' Scaffolds handle the insets; the banner already took the status bar.
                val content = if (state.showBanner) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier
                CompositionLocalProvider(LocalDeviceAuth provides auth) { AppNavigation(hint, recording::hintOpened, recording::hintDismissed, content.weight(1f)) }
              }
            }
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

  private fun openPrivacyPolicyOrToast() {
    if (!openPrivacyPolicy()) Toast.makeText(this, R.string.privacy_policy_unavailable, Toast.LENGTH_LONG).show()
  }

  private fun openAccessSettings() = startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
}
