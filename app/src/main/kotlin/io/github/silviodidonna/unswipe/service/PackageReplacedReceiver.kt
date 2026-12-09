package io.github.silviodidonna.unswipe.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** After an app update the system may leave the listener unbound until the app is opened, so ask for a rebind. */
fun rebindIfAccessGranted(env: RecordingEnvironment) {
  if (!env.accessGranted()) return
  env.requestRebind()
  // Measured on a Honor phone: requestRebind alone can leave the listener unbound for minutes (ADR 0002).
  env.restartListenerComponent()
}

/** Delivered only to this app (ACTION_MY_PACKAGE_REPLACED); needs no permission, unlike BOOT_COMPLETED (ADR 0002). */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface PackageReplacedEntryPoint {
  fun recordingEnvironment(): RecordingEnvironment
}

class PackageReplacedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
    rebindIfAccessGranted(EntryPointAccessors.fromApplication<PackageReplacedEntryPoint>(context).recordingEnvironment())
  }
}
