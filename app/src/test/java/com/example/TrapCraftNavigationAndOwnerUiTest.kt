package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.OwnerProvisioningProvider
import com.example.model.AdminSecurityConfig
import com.example.ui.theme.TrapCraftTheme
import com.example.viewmodel.TrapCraftViewModel
import java.io.File
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h400dp-land")
class TrapCraftNavigationAndOwnerUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  private fun createProvisionedProvider(pin: String): OwnerProvisioningProvider {
    val salt = "fedcba9876543210fedcba9876543210"
    val digest = MessageDigest.getInstance("SHA-256")
    var bytes = "$salt:$pin".toByteArray(Charsets.UTF_8)
    repeat(4096) { bytes = digest.digest(bytes) }
    val hash = bytes.joinToString("") { "%02x".format(it) }
    return OwnerProvisioningProvider {
      AdminSecurityConfig(pinHash = hash, pinSalt = salt, recoveryHint = "provisioned owner")
    }
  }

  private fun createReadyViewModel(provider: OwnerProvisioningProvider): TrapCraftViewModel {
    val app = ApplicationProvider.getApplicationContext<Application>()
    File(app.filesDir, "developer_config.json").delete()
    File(app.filesDir, "player_save.json").delete()
    File(app.filesDir, "config_backups.json").delete()
    val vm = TrapCraftViewModel(app, provider)
    val deadline = System.currentTimeMillis() + 5000L
    while (!vm.isLoaded.value && System.currentTimeMillis() < deadline) {
      shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(15)
    }
    shadowOf(Looper.getMainLooper()).idle()
    assertTrue(vm.isLoaded.value)
    return vm
  }

  private fun waitForMainMenu() {
    composeRule.waitUntil(timeoutMillis = 6000L) {
      composeRule.onAllNodesWithTag("menu_btn_play").fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  fun provisioned_owner_7_tap_unlocks_developer_hub_and_lock_revokes_access() {
    val vm = createReadyViewModel(createProvisionedProvider("4829"))
    composeRule.setContent {
      TrapCraftTheme {
        TrapCraftApp(viewModel = vm)
      }
    }
    waitForMainMenu()

    // Normal UI must not expose Dev Studio
    composeRule.onAllNodesWithText("DEV STUDIO").assertCountEquals(0)

    // 7-tap opens PIN dialog for provisioned build
    repeat(7) {
      composeRule.onNodeWithTag("menu_title").performClick()
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dev_pin_input").assertIsDisplayed()
    composeRule.onAllNodesWithTag("dev_unprovisioned_notice").assertCountEquals(0)

    // Wrong PIN is rejected
    composeRule.onNodeWithTag("dev_pin_input").performTextInput("0000")
    composeRule.onNodeWithTag("dev_auth_submit").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Incorrect PIN", substring = true).assertIsDisplayed()
    assertFalse(vm.hasAuthorizedDeveloperSession())

    // Correct PIN opens 12-section Developer Hub
    composeRule.onNodeWithTag("dev_pin_input").performTextReplacement("4829")
    composeRule.onNodeWithTag("dev_auth_submit").performClick()
    composeRule.waitForIdle()

    assertTrue(vm.hasAuthorizedDeveloperSession())
    composeRule.onNodeWithText("DEV STUDIO").assertIsDisplayed()
    composeRule.onNodeWithTag("dev_nav_ASSET_MANAGER").assertIsDisplayed()
    composeRule.onNodeWithTag("dev_nav_LEVEL_EDITOR").assertIsDisplayed()
    composeRule.onNodeWithTag("dev_nav_CONTROL_EDITOR").performClick()
    composeRule.waitForIdle()

    // Explicit Lock clears session and returns to Main Menu
    composeRule.onNodeWithTag("dev_hub_lock_button").performClick()
    composeRule.waitForIdle()
    assertFalse(vm.hasAuthorizedDeveloperSession())
    composeRule.onNodeWithTag("menu_btn_play").assertIsDisplayed()

    // Re-tapping requires PIN again
    repeat(7) {
      composeRule.onNodeWithTag("menu_title").performClick()
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dev_pin_input").assertIsDisplayed()
    composeRule.onNodeWithTag("dev_auth_cancel").performClick()
  }

  @Test
  fun normal_player_cannot_open_locked_levels_or_bypass_to_dev_hub() {
    val vm = createReadyViewModel(createProvisionedProvider("4829"))
    composeRule.setContent {
      TrapCraftTheme {
        TrapCraftApp(viewModel = vm)
      }
    }
    waitForMainMenu()

    // Player starts at Level 1 unlocked
    assertEquals(1, vm.playerSave.value.unlockedLevelNumber)

    composeRule.onNodeWithTag("menu_btn_levels").performClick()
    composeRule.waitForIdle()

    // Locked Level 2 and Level 15 cards ignore taps and never launch Gameplay
    composeRule.onNodeWithTag("level_card_2").performClick()
    composeRule.waitForIdle()
    composeRule.onAllNodesWithText("LVL 2", substring = true).assertCountEquals(0)

    composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(14)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("level_card_15").performClick()
    composeRule.waitForIdle()
    composeRule.onAllNodesWithText("LVL 15", substring = true).assertCountEquals(0)
    composeRule.onNodeWithTag("levels_back_button").performClick()
    composeRule.waitForIdle()

    // Main Menu remains active with zero admin access
    composeRule.onNodeWithTag("menu_btn_play").assertIsDisplayed()
    assertFalse(vm.hasAuthorizedDeveloperSession())
  }
}
