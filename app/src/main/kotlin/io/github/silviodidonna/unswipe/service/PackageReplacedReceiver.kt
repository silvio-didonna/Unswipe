package io.github.silviodidonna.unswipe.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** After an app update the system may leave the listener unbound until the app is opened, so ask for a rebind. */
fun rebindIfAccessGranted(env: RecordingEnvironment) {
  if (env.accessGranted()) env.requestRebind()
}

/** Delivered only to this app (ACTION_MY_PACKAGE_REPLACED); needs no permission, unlike BOOT_COMPLETED (ADR 0002). */
@AndroidEntryPoint
class PackageReplacedReceiver : BroadcastReceiver() {
  @Inject lateinit var env: RecordingEnvironment

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) rebindIfAccessGranted(env)
  }
}
