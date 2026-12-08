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

/** Biometric or device credential prompt. Needs a [FragmentActivity] (BiometricPrompt requirement). */
class DeviceAuth(private val activity: FragmentActivity) {
  private var prompting = false

  fun canEnforce(): Boolean =
    canEnforceLock(BiometricManager.from(activity).canAuthenticate(authenticators(Build.VERSION.SDK_INT)))

  /** Shows the system prompt; [onSuccess] runs only after a successful authentication. Ignored while one is open. */
  fun authenticate(onSuccess: () -> Unit) {
    if (prompting) return
    prompting = true
    val callback = object : BiometricPrompt.AuthenticationCallback() {
      override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
        prompting = false
        onSuccess()
      }

      override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
        prompting = false
      }
    }
    val info = BiometricPrompt.PromptInfo.Builder()
      .setTitle(activity.getString(R.string.lock_prompt_title))
      .setAllowedAuthenticators(authenticators(Build.VERSION.SDK_INT))
      .build()
    BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback).authenticate(info)
  }
}

/** Provided by MainActivity so Settings can ask for authentication before turning the Lock on. */
val LocalDeviceAuth = staticCompositionLocalOf<DeviceAuth?> { null }
