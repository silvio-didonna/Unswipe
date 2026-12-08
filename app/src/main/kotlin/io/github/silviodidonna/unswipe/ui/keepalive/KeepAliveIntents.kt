package io.github.silviodidonna.unswipe.ui.keepalive

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.net.toUri

// Starting an activity needs no package visibility, so no <queries> entry and no permission is involved.
// ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS is deliberately not used: it needs a restricted permission.

private fun Context.launch(intent: Intent): Boolean {
  if (this !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  return try {
    startActivity(intent)
    true
  } catch (_: ActivityNotFoundException) {
    false
  } catch (_: SecurityException) {
    false // A vendor activity that is not exported to us.
  }
}

private fun Context.openAppDetails() {
  launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
}

/** The system's battery optimization list, or Unswipe's app details page if the device has no such screen. */
fun Context.openBatterySettings() {
  if (!launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) openAppDetails()
}

/** The first of [brand]'s autostart screens that opens, else Unswipe's app details page. */
fun Context.openBrandSettings(brand: Brand) {
  val opened = brand.settingsComponents().any { launch(Intent().setComponent(ComponentName(it.packageName, it.className))) }
  if (!opened) openAppDetails()
}
