package io.github.silviodidonna.unswipe.ui.common

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

const val PRIVACY_POLICY_URL = "https://silvio-didonna.github.io/Unswipe/PRIVACY"

/** Opens the privacy policy in the browser (no INTERNET permission needed). False if no app can show it. */
fun Context.openPrivacyPolicy(): Boolean {
  val intent = Intent(Intent.ACTION_VIEW, PRIVACY_POLICY_URL.toUri())
  if (this !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  return try {
    startActivity(intent)
    true
  } catch (_: ActivityNotFoundException) {
    false
  }
}
