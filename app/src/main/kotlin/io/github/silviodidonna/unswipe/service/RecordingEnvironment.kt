package io.github.silviodidonna.unswipe.service

import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject

/** What the recording UI needs from Android; a seam so the ViewModel is testable on the JVM. */
interface RecordingEnvironment {
  fun accessGranted(): Boolean

  fun requestRebind()

  var onboardingDone: Boolean
}

class AndroidRecordingEnvironment @Inject constructor(
  @ApplicationContext private val context: Context,
) : RecordingEnvironment {
  private val prefs = context.getSharedPreferences("recording", Context.MODE_PRIVATE)

  override fun accessGranted() = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

  override fun requestRebind() =
    NotificationListenerService.requestRebind(ComponentName(context, UnswipeListenerService::class.java))

  override var onboardingDone: Boolean
    get() = prefs.getBoolean("onboarding_done", false)
    set(value) = prefs.edit { putBoolean("onboarding_done", value) }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RecordingEnvironmentModule {
  @Binds abstract fun recordingEnvironment(impl: AndroidRecordingEnvironment): RecordingEnvironment
}
