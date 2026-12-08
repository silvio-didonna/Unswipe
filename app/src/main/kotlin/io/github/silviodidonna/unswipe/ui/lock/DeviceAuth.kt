package io.github.silviodidonna.unswipe.ui.lock

import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import io.github.silviodidonna.unswipe.R

/**
 * False when the device has no screen lock or biometric to ask for. Then the Lock cannot be enforced, and
 * keeping the app locked would lock the user out for good: anyone holding such a device can open it anyway.
 */
fun canEnforceLock(canAuthenticateCode: Int): Boolean = canAuthenticateCode !in setOf(
  BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED,
  BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
  BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED,
)

/** API 28-29 do not support BIOMETRIC_STRONG with DEVICE_CREDENTIAL; a Class 2 biometric stands in there. */
internal fun authenticators(sdk: Int): Int =
  if (sdk in Build.VERSION_CODES.P..Build.VERSION_CODES.Q) BIOMETRIC_WEAK or DEVICE_CREDENTIAL else BIOMETRIC_STRONG or DEVICE_CREDENTIAL

/**
 * Biometric or device credential prompt. Needs a [FragmentActivity] (BiometricPrompt requirement) and must be
 * created in `onCreate`: BiometricPrompt then re-attaches its callback to a prompt that survived a rotation.
 * That new instance has lost the lambda given to [authenticate], so a success without one runs [onUnlocked].
 */
class DeviceAuth(private val activity: FragmentActivity, private val onUnlocked: () -> Unit) {
  private var prompting = false
  private var pending: (() -> Unit)? = null

  private val prompt = BiometricPrompt(
    activity,
    ContextCompat.getMainExecutor(activity),
    object : BiometricPrompt.AuthenticationCallback() {
      override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
        prompting = false
        val action = pending ?: onUnlocked
        pending = null
        action()
      }

      override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
        prompting = false
        pending = null
      }
    },
  )

  fun canEnforce(): Boolean =
    canEnforceLock(BiometricManager.from(activity).canAuthenticate(authenticators(Build.VERSION.SDK_INT)))

  /** Shows the system prompt; [onSuccess] (default: unlock) runs only after a successful authentication. Ignored while one is open. */
  fun authenticate(onSuccess: (() -> Unit)? = null) {
    if (prompting) return
    prompting = true
    pending = onSuccess
    val info = BiometricPrompt.PromptInfo.Builder()
      .setTitle(activity.getString(R.string.lock_prompt_title))
      .setAllowedAuthenticators(authenticators(Build.VERSION.SDK_INT))
      .build()
    prompt.authenticate(info)
  }
}

/** Provided by MainActivity so Settings can ask for authentication before turning the Lock on. */
val LocalDeviceAuth = staticCompositionLocalOf<DeviceAuth?> { null }
