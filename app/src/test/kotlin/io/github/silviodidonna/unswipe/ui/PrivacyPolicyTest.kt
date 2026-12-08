package io.github.silviodidonna.unswipe.ui

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.silviodidonna.unswipe.ui.common.PRIVACY_POLICY_URL
import io.github.silviodidonna.unswipe.ui.common.openPrivacyPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class PrivacyPolicyTest {
  private val app = ApplicationProvider.getApplicationContext<Application>()

  @Test fun opensTheUrlWithActionView() {
    assertTrue(app.openPrivacyPolicy())
    val intent = shadowOf(app).nextStartedActivity
    assertEquals(Intent.ACTION_VIEW, intent.action)
    assertEquals(PRIVACY_POLICY_URL, intent.dataString)
  }

  @Test fun noBrowserReturnsFalseInsteadOfCrashing() {
    val noBrowser = object : ContextWrapper(app) {
      override fun startActivity(intent: Intent) = throw ActivityNotFoundException()
    }
    assertFalse((noBrowser as Context).openPrivacyPolicy())
  }
}
