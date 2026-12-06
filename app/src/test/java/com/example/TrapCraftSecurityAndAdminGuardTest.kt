package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import com.example.billing.PlayBillingManager
import com.example.data.ConfigAndSaveRepository
import com.example.data.OwnerProvisioningProvider
import com.example.model.AdminSecurityConfig
import com.example.model.ControlLayoutMode
import com.example.model.GraphicsQuality
import com.example.model.PlayerSettings
import com.example.model.PurchaseRecord
import com.example.model.PurchaseStatus
import com.example.ui.dev.DeveloperHubScreen
import com.example.viewmodel.AuthResult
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
@Config(sdk = [36])
class TrapCraftSecurityAndAdminGuardTest {

  @get:Rule
  val composeRule = createComposeRule()

  private fun waitForLoaded(vm: TrapCraftViewModel) {
    val deadline = System.currentTimeMillis() + 5000L
    while (!vm.isLoaded.value && System.currentTimeMillis() < deadline) {
      shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(15)
    }
    shadowOf(Looper.getMainLooper()).idle()
    assertTrue("TrapCraftViewModel failed to finish loading", vm.isLoaded.value)
  }

  private fun clearAppFiles(app: Application) {
    File(app.filesDir, "developer_config.json").delete()
    File(app.filesDir, "player_save.json").delete()
    File(app.filesDir, "config_backups.json").delete()
  }

  private fun createProvisionedProvider(pin: String, hint: String = "owner secret"): OwnerProvisioningProvider {
    val salt = "0123456789abcdef0123456789abcdef"
    val digest = MessageDigest.getInstance("SHA-256")
    var bytes = "$salt:$pin".toByteArray(Charsets.UTF_8)
    repeat(4096) {
      bytes = digest.digest(bytes)
    }
    val hash = bytes.joinToString("") { "%02x".format(it) }
    return OwnerProvisioningProvider {
      AdminSecurityConfig(pinHash = hash, pinSalt = salt, recoveryHint = hint)
    }
  }

  @Test
  fun unprovisioned_build_blocks_self_claim_and_ignores_forged_disk_security() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    clearAppFiles(app)

    // Pre-write a forged developer_config.json attempting to inject an attacker PIN hash
    val helperRepo = ConfigAndSaveRepository(app)
    val forgedSecurity = helperRepo.createSaltedSecurity("9999", "attacker")
    kotlinx.coroutines.runBlocking {
      helperRepo.saveDeveloperConfig(
        com.example.data.DefaultConfigs.createDefaultDeveloperConfig().copy(adminSecurity = forgedSecurity)
      )
    }

    val unprovisionedVm = TrapCraftViewModel(app, OwnerProvisioningProvider { AdminSecurityConfig() })
    waitForLoaded(unprovisionedVm)

    assertFalse(unprovisionedVm.isOwnerProvisioned())
    assertFalse(unprovisionedVm.hasAuthorizedDeveloperSession())
    assertEquals("", unprovisionedVm.developerConfig.value.adminSecurity.pinHash)
    assertEquals(AuthResult.NotProvisioned, unprovisionedVm.authenticateAdminPin("9999"))
    assertFalse(unprovisionedVm.rotateOwnerPin("9999", "1111", "hijack"))
    assertFalse(unprovisionedVm.hasAuthorizedDeveloperSession())

    // All administrative mutations remain blocked
    val originalDev = unprovisionedVm.developerConfig.value
    assertFalse(unprovisionedVm.updateLevel(originalDev.levels.first().copy(name = "Hacked")))
    assertFalse(unprovisionedVm.updatePhysics(originalDev.physics.copy(gravity = 999f)))
    assertFalse(unprovisionedVm.updateGameSettings(originalDev.gameSettings.copy(difficultyMultiplier = 2.0f)))
    assertFalse(unprovisionedVm.resetAllDeveloperDefaults())
    assertEquals("", unprovisionedVm.exportConfigJson(false))
  }

  @Test
  fun provisioned_owner_auth_resists_lockout_tamper_and_clear_data_reset() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    clearAppFiles(app)
    val provider = createProvisionedProvider("4829", "studio key")

    val vm = TrapCraftViewModel(app, provider)
    waitForLoaded(vm)

    assertTrue(vm.isOwnerProvisioned())
    assertFalse(vm.hasAuthorizedDeveloperSession())

    // 1. All administrative mutations blocked before auth
    val originalDev = vm.developerConfig.value
    assertFalse(vm.updateLevel(originalDev.levels.first().copy(name = "Hacked Level")))
    assertFalse(vm.duplicateLevelTo(1, 2))
    assertFalse(vm.resetSingleLevel(1))
    assertFalse(vm.updatePhysics(originalDev.physics.copy(gravity = 999f)))
    assertFalse(vm.updateCharacter(originalDev.character.copy(width = 80f)))
    assertFalse(vm.updateControls(originalDev.controls.copy(layoutMode = ControlLayoutMode.JOYSTICK)))
    assertFalse(vm.updateShopConfig(originalDev.shop.copy(virtualItems = emptyList())))
    assertFalse(vm.updateGameSettings(originalDev.gameSettings.copy(difficultyMultiplier = 2.0f)))
    assertFalse(vm.createBackup("Unauthorized"))
    assertFalse(vm.restoreBackup("nonexistent"))
    assertFalse(vm.importConfigJson("{}"))
    assertFalse(vm.resetAllDeveloperDefaults())
    assertFalse(vm.rotateOwnerPin("4829", "1357", "no session"))
    assertEquals("", vm.exportConfigJson(false))

    // 2. Wrong PIN fails and triggers lockout after 5 bad tries
    repeat(4) { attempt ->
      val res = vm.authenticateAdminPin("0000")
      assertTrue(res is AuthResult.Failed)
      assertEquals(4 - attempt, (res as AuthResult.Failed).remainingAttempts)
    }
    assertTrue(vm.authenticateAdminPin("0000") is AuthResult.LockedOut)
    assertTrue(vm.authenticateAdminPin("4829") is AuthResult.LockedOut)

    // Wait for prior async persistence to settle, then clear app files to simulate Clear Data / reinstall
    Thread.sleep(100)
    shadowOf(Looper.getMainLooper()).idle()
    clearAppFiles(app)
    val clearedVm = TrapCraftViewModel(app, provider)
    waitForLoaded(clearedVm)
    assertTrue(clearedVm.isOwnerProvisioned())
    val postClearWrong = clearedVm.authenticateAdminPin("0000")
    assertTrue("Expected AuthResult.Failed after clear data, got $postClearWrong", postClearWrong is AuthResult.Failed)
    assertEquals(AuthResult.Success, clearedVm.authenticateAdminPin("4829"))
    assertTrue(clearedVm.hasAuthorizedDeveloperSession())

    // 3. Exported JSON must redact adminSecurity hashes/salts/hints
    val exported = clearedVm.exportConfigJson(includePlayerSave = true)
    assertTrue(exported.isNotEmpty())
    assertFalse(exported.contains(clearedVm.developerConfig.value.adminSecurity.pinHash))
    assertFalse(exported.contains("studio key"))
    assertFalse(exported.contains("4829"))

    // 4. Owner can rotate PIN only when authenticated AND knowing current PIN
    assertFalse(clearedVm.rotateOwnerPin("0000", "7319", "bad current"))
    assertTrue(clearedVm.rotateOwnerPin("4829", "7319", "rotated hint"))
    clearedVm.lockDeveloperMode()
    assertFalse(clearedVm.hasAuthorizedDeveloperSession())
    assertTrue(clearedVm.authenticateAdminPin("4829") is AuthResult.Failed)
    assertEquals(AuthResult.Success, clearedVm.authenticateAdminPin("7319"))
    assertTrue(clearedVm.hasAuthorizedDeveloperSession())
    assertTrue(clearedVm.updatePhysics(originalDev.physics.copy(gravity = 1520f)))
    assertEquals(1520f, clearedVm.developerConfig.value.physics.gravity, 0.01f)
  }

  @Test
  fun unauthorized_rendering_of_developer_hub_is_blocked_and_exits() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = TrapCraftViewModel(app, createProvisionedProvider("4829"))
    waitForLoaded(vm)
    vm.lockDeveloperMode()
    var exited = false

    composeRule.setContent {
      DeveloperHubScreen(
        viewModel = vm,
        onTestLevel = {},
        onExit = { exited = true },
      )
    }
    composeRule.waitForIdle()
    assertTrue("DeveloperHubScreen must exit immediately when unauthorized", exited)
    composeRule.onAllNodesWithText("DEV STUDIO").assertCountEquals(0)
    composeRule.onAllNodesWithText("1. Asset Manager").assertCountEquals(0)
    composeRule.onAllNodesWithText("2. Level Editor").assertCountEquals(0)
  }

  @Test
  fun normal_player_customization_and_settings_work_without_admin_access() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    clearAppFiles(app)

    val vm = TrapCraftViewModel(app, createProvisionedProvider("4829"))
    waitForLoaded(vm)
    vm.lockDeveloperMode()
    assertFalse(vm.hasAuthorizedDeveloperSession())

    vm.updatePlayerSettings(
      PlayerSettings(
        musicVolume = 0.25f,
        sfxVolume = 0.4f,
        vibrationEnabled = false,
        graphicsQuality = GraphicsQuality.LOW,
        targetFps = 30,
        controlLayoutOverride = ControlLayoutMode.LEFT_HANDED,
      ),
    )
    assertEquals(30, vm.playerSave.value.playerSettings.targetFps)
    assertEquals(ControlLayoutMode.LEFT_HANDED, vm.playerSave.value.playerSettings.controlLayoutOverride)

    val summary = vm.completeLevel(1, 5000L, 0, 15)
    assertTrue(summary.totalCoinsAwarded > 0)
    assertTrue(vm.playerSave.value.coinsBalance >= 80)

    val hornSkin = vm.developerConfig.value.shop.virtualItems.first { it.id == "skin_horned" }
    assertTrue(vm.purchaseVirtualItem(hornSkin))
    assertEquals("skin_horned", vm.playerSave.value.equippedSkinId)

    val playerSaveJson = File(app.filesDir, "player_save.json").readText()
    assertFalse(playerSaveJson.contains("pinHash"))
    assertFalse(playerSaveJson.contains("pinSalt"))
  }

  @Test
  fun play_billing_verification_enforces_https_server_verification_and_replay_protection() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    clearAppFiles(app)
    val vm = TrapCraftViewModel(app, createProvisionedProvider("4829"))
    waitForLoaded(vm)

    // URL validator rejects insecure, blank, userinfo, and private/loopback URLs
    assertFalse(PlayBillingManager.isValidVerificationUrl(""))
    assertFalse(PlayBillingManager.isValidVerificationUrl("http://billing.example.com/verify"))
    assertFalse(PlayBillingManager.isValidVerificationUrl("https://localhost/verify"))
    assertFalse(PlayBillingManager.isValidVerificationUrl("https://127.0.0.1/verify"))
    assertFalse(PlayBillingManager.isValidVerificationUrl("https://10.0.2.2/verify"))
    assertFalse(PlayBillingManager.isValidVerificationUrl("https://192.168.1.50/verify"))
    assertFalse(PlayBillingManager.isValidVerificationUrl("https://172.16.0.5/verify"))
    assertFalse(PlayBillingManager.isValidVerificationUrl("https://user:secret@billing.example.com/verify"))
    assertTrue(PlayBillingManager.isValidVerificationUrl("https://api.trapcraft.example/verify-purchase"))

    assertFalse(vm.isBillingVerificationConfigured())

    // Unverified or non-purchased records must never grant entitlements
    val unverified = PurchaseRecord(
      orderId = "GP.1",
      productId = "coin_pack_500",
      purchaseToken = "tok-unverified",
      status = PurchaseStatus.PURCHASED,
      verifiedServerSide = false,
      timestampMs = 1000L,
    )
    assertFalse(vm.grantRealMoneyPurchase("coin_pack_500", unverified))

    val pending = unverified.copy(orderId = "GP.2", purchaseToken = "tok-pending", status = PurchaseStatus.PENDING, verifiedServerSide = true)
    assertFalse(vm.grantRealMoneyPurchase("coin_pack_500", pending))

    val unknownSku = unverified.copy(orderId = "GP.3", productId = "fake_infinite_coins", verifiedServerSide = true)
    assertFalse(vm.grantRealMoneyPurchase("fake_infinite_coins", unknownSku))

    val startingCoins = vm.playerSave.value.coinsBalance
    val validConsumable = PurchaseRecord(
      orderId = "GP.4",
      productId = "coin_pack_500",
      purchaseToken = "tok-valid-500",
      status = PurchaseStatus.PURCHASED,
      verifiedServerSide = true,
      timestampMs = 2000L,
    )
    assertTrue(vm.grantRealMoneyPurchase("coin_pack_500", validConsumable))
    assertEquals(startingCoins + 500, vm.playerSave.value.coinsBalance)

    // Replaying the same token or orderId must fail cleanly
    assertFalse(vm.grantRealMoneyPurchase("coin_pack_500", validConsumable))
    assertFalse(vm.grantRealMoneyPurchase("coin_pack_500", validConsumable.copy(orderId = "GP.4-ALT")))
    assertFalse(vm.grantRealMoneyPurchase("coin_pack_500", validConsumable.copy(purchaseToken = "tok-alt")))
    assertEquals(startingCoins + 500, vm.playerSave.value.coinsBalance)
  }
}
