package io.github.silviodidonna.unswipe.ui.screens

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.silviodidonna.unswipe.R
import io.github.silviodidonna.unswipe.ui.common.ConfirmDialog
import io.github.silviodidonna.unswipe.ui.lock.LockGate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LockGateTest {
  @get:Rule val rule = createComposeRule()

  @Test fun lockedAppStaysComposedButIsHiddenAndInert() {
    var locked by mutableStateOf(true)
    var clicks = 0
    var unlocks = 0
    rule.setContent {
      TestTheme {
        LockGate(locked, onUnlock = { unlocks++ }) {
          Button(onClick = { clicks++ }) { Text("secret") }
          ConfirmDialog("Delete?", "dialog text", "Delete", onConfirm = {}, onDismiss = {})
        }
      }
    }
    // Hidden from semantics (and so from accessibility), the dialog is not shown, and the unlock button is.
    rule.onNodeWithText("secret").assertDoesNotExist()
    rule.onNodeWithText("dialog text").assertDoesNotExist()
    rule.onNodeWithText(str(R.string.lock_unlock)).assertIsDisplayed().performClick()
    assertEquals(0, clicks)
    assertEquals(1, unlocks)

    // Unlocking brings back the same composition, with the dialog that was pending.
    locked = false
    rule.onNodeWithText("secret").assertIsDisplayed().performClick()
    rule.onNodeWithText("dialog text").assertIsDisplayed()
    assertEquals(1, clicks)
  }
}
