package io.github.silviodidonna.unswipe.ui.screens

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.ui.keepalive.Brand
import io.github.silviodidonna.unswipe.ui.keepalive.KeepAliveContent
import io.github.silviodidonna.unswipe.ui.recording.KeepAliveCard
import io.github.silviodidonna.unswipe.ui.recording.KeepAliveHint
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rUS-w360dp-h640dp-mdpi")
class KeepAliveScreenTest {
  @get:Rule val rule = createComposeRule()

  @Test fun showsBrandCardAndBothButtons() {
    var battery = 0
    var brand = 0
    rule.setContent { TestTheme { KeepAliveContent(Brand.Samsung, { battery++ }, { brand++ }) } }
    rule.onNodeWithText(str(R.string.keepalive_brand_samsung)).assertExists()
    rule.onNodeWithText(str(R.string.keepalive_battery_button)).assertHasClickAction().performClick()
    rule.onNodeWithText(str(R.string.keepalive_brand_button)).assertHasClickAction().performClick()
    assertEquals(1, battery)
    assertEquals(1, brand)
  }

  @Test fun unknownBrandShowsGenericText() {
    rule.setContent { TestTheme { KeepAliveContent(Brand.Other, {}, {}) } }
    rule.onNodeWithText(str(R.string.keepalive_brand_other)).assertExists()
  }

  @Test fun staleCardSendsFixAndDismiss() {
    var fix = 0
    var dismiss = 0
    rule.setContent { TestTheme { KeepAliveCard(KeepAliveHint.Stale, { fix++ }, { dismiss++ }) } }
    rule.onNodeWithText(str(R.string.keepalive_fix)).performClick()
    rule.onNodeWithText(str(R.string.keepalive_dismiss)).performClick()
    assertEquals(1, fix)
    assertEquals(1, dismiss)
  }

  @Test fun noneDrawsNothing() {
    rule.setContent { TestTheme { KeepAliveCard(KeepAliveHint.None, {}, {}) } }
    rule.onNodeWithText(str(R.string.keepalive_dismiss)).assertDoesNotExist()
  }
}
