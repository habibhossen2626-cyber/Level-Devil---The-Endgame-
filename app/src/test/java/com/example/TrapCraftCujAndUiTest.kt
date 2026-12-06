package com.example

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.ConfigAndSaveRepository
import com.example.data.DefaultConfigs
import com.example.data.OwnerProvisioningProvider
import com.example.model.AdminSecurityConfig
import com.example.model.ControlLayoutMode
import com.example.viewmodel.TrapCraftViewModel
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h400dp-land")
class TrapCraftCujAndUiTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  private fun waitForMainMenu() {
    composeRule.waitUntil(timeoutMillis = 6000L) {
      composeRule.onAllNodesWithTag("menu_btn_play").fetchSemanticsNodes().isNotEmpty()
    }
  }

  private fun advanceFrames(count: Int) {
    repeat(count) {
      composeRule.mainClock.advanceTimeByFrame()
    }
  }

  @Test
  fun normal_player_menus_hide_developer_mode_and_navigate_all_screens() {
    waitForMainMenu()

    composeRule.onNodeWithTag("menu_title").assertIsDisplayed()
    composeRule.onNodeWithTag("menu_btn_play").assertIsDisplayed()
    composeRule.onNodeWithTag("menu_btn_levels").assertIsDisplayed()
    composeRule.onNodeWithTag("menu_btn_shop").assertIsDisplayed()
    composeRule.onNodeWithTag("menu_btn_customize").assertIsDisplayed()
    composeRule.onNodeWithTag("menu_btn_settings").assertIsDisplayed()

    composeRule.onAllNodesWithTag("open_developer_mode_button").assertCountEquals(0)
    composeRule.onAllNodesWithText("DEV MODE", substring = true, ignoreCase = true).assertCountEquals(0)
    composeRule.onAllNodesWithText("DEV STUDIO", substring = true, ignoreCase = true).assertCountEquals(0)

    composeRule.onNodeWithTag("menu_btn_shop").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("shop_tab_virtual").assertIsDisplayed()
    composeRule.onNodeWithTag("shop_tab_real").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("restore_purchases_button").assertIsDisplayed()
    composeRule.onNodeWithTag("shop_tab_history").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("shop_back_button").performClick()
    composeRule.waitForIdle()

    composeRule.mainClock.autoAdvance = false
    composeRule.onNodeWithTag("menu_btn_customize").performClick()
    composeRule.mainClock.advanceTimeBy(700L)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("customize_shop_button").assertIsDisplayed()
    composeRule.onNodeWithTag("customize_back_button").performClick()
    composeRule.mainClock.advanceTimeBy(700L)
    composeRule.mainClock.autoAdvance = true
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("menu_btn_settings").performClick()
    composeRule.waitForIdle()
    composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(3)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("reset_player_save_button").assertIsDisplayed()
    composeRule.onAllNodesWithText("Owner PIN", substring = true, ignoreCase = true).assertCountEquals(0)
    composeRule.onNodeWithTag("settings_back_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("menu_btn_levels").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("level_card_1").assertIsDisplayed()
    composeRule.onAllNodesWithText("EDIT IN STUDIO").assertCountEquals(0)
    composeRule.onNodeWithTag("levels_back_button").performClick()
    composeRule.waitForIdle()
  }

  @Test
  fun hidden_7_tap_gesture_blocks_unprovisioned_self_claim_and_never_exposes_create_pin() {
    waitForMainMenu()

    // 6 taps must NOT open Developer Mode dialog
    repeat(6) {
      composeRule.onNodeWithTag("menu_title").performClick()
    }
    composeRule.waitForIdle()
    composeRule.onAllNodesWithTag("dev_unprovisioned_notice").assertCountEquals(0)
    composeRule.onAllNodesWithTag("dev_pin_input").assertCountEquals(0)

    // 7th tap opens Developer Auth notice: without owner provisioning at build time, self-claim is disabled!
    composeRule.onNodeWithTag("menu_title").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("dev_unprovisioned_notice").assertIsDisplayed()
    composeRule.onAllNodesWithTag("dev_pin_confirm_input").assertCountEquals(0)
    composeRule.onAllNodesWithTag("dev_pin_input").assertCountEquals(0)
    composeRule.onAllNodesWithText("CREATE PIN", substring = true, ignoreCase = true).assertCountEquals(0)

    composeRule.onNodeWithTag("dev_auth_cancel").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("menu_btn_play").assertIsDisplayed()
  }

  @Test
  fun gameplay_pause_game_over_and_level_completed_screens_work() {
    waitForMainMenu()

    composeRule.onNodeWithTag("menu_btn_levels").performClick()
    composeRule.waitForIdle()
    composeRule.mainClock.autoAdvance = false
    composeRule.onNodeWithTag("level_card_1").performClick()
    composeRule.mainClock.advanceTimeBy(700L)
    advanceFrames(4)

    composeRule.onNodeWithTag("hud_pause_button").assertIsDisplayed()
    composeRule.onNodeWithTag("hud_restart_button").assertIsDisplayed()
    composeRule.onNodeWithTag("control_left").assertIsDisplayed()
    composeRule.onNodeWithTag("control_right").assertIsDisplayed()
    composeRule.onNodeWithTag("control_jump").assertIsDisplayed()

    composeRule.onNodeWithTag("hud_pause_button").performClick()
    advanceFrames(3)
    composeRule.onNodeWithTag("pause_resume_button").assertIsDisplayed().performClick()
    advanceFrames(3)
    composeRule.onNodeWithTag("hud_pause_button").performClick()
    advanceFrames(3)
    composeRule.onNodeWithTag("pause_restart_button").assertIsDisplayed().performClick()
    advanceFrames(3)

    // Walk right into Level 1 pit to trigger real Death + Game Over screen -> Retry!
    composeRule.onNodeWithTag("touch_controls_overlay").performTouchInput {
      down(pointerId = 0, Offset(width * 0.21f, height * 0.80f))
    }
    advanceFrames(175)
    composeRule.onRoot().performTouchInput { up(pointerId = 0) }

    composeRule.onNodeWithTag("gameover_retry_button").assertIsDisplayed()
    composeRule.onNodeWithTag("gameover_menu_button").assertIsDisplayed()
    composeRule.onNodeWithTag("gameover_retry_button").performClick()
    advanceFrames(4)

    composeRule.onNodeWithTag("control_right").assertIsDisplayed()

    // Complete Level 1 via multi-touch controls
    composeRule.onNodeWithTag("touch_controls_overlay").performTouchInput {
      down(pointerId = 0, Offset(width * 0.21f, height * 0.80f))
    }
    advanceFrames(72)
    composeRule.onNodeWithTag("touch_controls_overlay").performTouchInput {
      down(pointerId = 1, Offset(width * 0.88f, height * 0.80f))
    }
    advanceFrames(24)
    composeRule.onRoot().performTouchInput { up(pointerId = 1) }
    advanceFrames(48)
    composeRule.onNodeWithTag("touch_controls_overlay").performTouchInput {
      down(pointerId = 1, Offset(width * 0.88f, height * 0.80f))
    }
    advanceFrames(24)
    composeRule.onRoot().performTouchInput { up(pointerId = 1) }
    advanceFrames(80)
    composeRule.onRoot().performTouchInput { up(pointerId = 0) }

    composeRule.onNodeWithTag("win_replay_button").assertIsDisplayed()
    composeRule.onNodeWithTag("win_next_button").assertIsDisplayed().performClick()
    composeRule.mainClock.advanceTimeBy(700L)
    advanceFrames(4)
    composeRule.onNodeWithText("LVL 2", substring = true).assertIsDisplayed()

    composeRule.mainClock.autoAdvance = true
  }

  @Test
  fun saved_customizations_persist_across_app_restart() = runTest {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val salt = "0123456789abcdef0123456789abcdef"
    val digest = MessageDigest.getInstance("SHA-256")
    var bytes = "$salt:4829".toByteArray(Charsets.UTF_8)
    repeat(4096) { bytes = digest.digest(bytes) }
    val provider = OwnerProvisioningProvider {
      AdminSecurityConfig(pinHash = bytes.joinToString("") { "%02x".format(it) }, pinSalt = salt, recoveryHint = "test")
    }

    val repo = ConfigAndSaveRepository(app, provider)
    val base = repo.loadDeveloperConfig()
    val sec = repo.createSaltedSecurity("9876", "countdown")
    val editedLevels = base.levels.map { if (it.number == 1) it.copy(name = "Edited Intro") else it }
    val edited = base.copy(
      adminSecurity = sec,
      physics = base.physics.copy(gravity = 1480f, jumpForce = 710f),
      levels = editedLevels,
      controls = base.controls.copy(layoutMode = ControlLayoutMode.JOYSTICK),
    )
    repo.saveDeveloperConfig(edited)
    repo.createBackup("Pre-Release Backup", edited)

    val restartedRepo = ConfigAndSaveRepository(app, provider)
    val loaded = restartedRepo.loadDeveloperConfig()
    val backups = restartedRepo.loadBackups()

    assertTrue(restartedRepo.verifyPin("9876", loaded.adminSecurity))
    assertEquals(1480f, loaded.physics.gravity, 0.01f)
    assertEquals(710f, loaded.physics.jumpForce, 0.01f)
    assertEquals("Edited Intro", loaded.levels.first().name)
    assertEquals(ControlLayoutMode.JOYSTICK, loaded.controls.layoutMode)
    assertTrue(backups.any { it.label == "Pre-Release Backup" })

    File(app.filesDir, "developer_config.json").delete()
    restartedRepo.saveDeveloperConfig(restartedRepo.enforceOwnerSecurity(DefaultConfigs.createDefaultDeveloperConfig()))
  }
}
