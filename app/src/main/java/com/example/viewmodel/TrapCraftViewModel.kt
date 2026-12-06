package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.billing.BillingUiState
import com.example.billing.PlayBillingManager
import com.example.data.BuildConfigOwnerProvisioningProvider
import com.example.data.ConfigAndSaveRepository
import com.example.data.DefaultConfigs
import com.example.data.DefaultLevels
import com.example.data.OwnerProvisioningProvider
import com.example.data.hasProvisionedCredential
import com.example.model.*
import java.security.SecureRandom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HiddenAccessTapTracker(
  private val requiredTaps: Int = 7,
  private val windowMs: Long = 5_000L,
) {
  private val timestamps = ArrayDeque<Long>()

  fun registerTap(nowMs: Long = System.currentTimeMillis()): Boolean {
    while (timestamps.isNotEmpty() && nowMs - timestamps.first() > windowMs) {
      timestamps.removeFirst()
    }
    timestamps.addLast(nowMs)
    return if (timestamps.size >= requiredTaps) {
      timestamps.clear()
      true
    } else {
      false
    }
  }
}

sealed interface AuthResult {
  data object Success : AuthResult
  data object NotProvisioned : AuthResult
  data class Failed(val remainingAttempts: Int) : AuthResult
  data class LockedOut(val secondsRemaining: Long) : AuthResult
}

data class LevelCompletionSummary(
  val levelNumber: Int,
  val levelName: String,
  val timeMs: Long,
  val deaths: Int,
  val stars: Int,
  val baseCoins: Int,
  val bonusCoins: Int,
  val pickupCoins: Int,
  val milestoneBonus: Int,
  val totalCoinsAwarded: Int,
  val hasNextLevel: Boolean,
)

class TrapCraftViewModel(
  application: Application,
  provisioningProvider: OwnerProvisioningProvider,
) : AndroidViewModel(application) {

  constructor(application: Application) : this(application, BuildConfigOwnerProvisioningProvider)

  private val repo = ConfigAndSaveRepository(application, provisioningProvider)
  val soundEngine = SoundEngine(application)

  private val _isLoaded = MutableStateFlow(false)
  val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

  private val _developerConfig = MutableStateFlow(repo.enforceOwnerSecurity(DefaultConfigs.createDefaultDeveloperConfig()))
  val developerConfig: StateFlow<DeveloperConfig> = _developerConfig.asStateFlow()

  private val _playerSave = MutableStateFlow(PlayerSaveData())
  val playerSave: StateFlow<PlayerSaveData> = _playerSave.asStateFlow()

  private val _backups = MutableStateFlow<List<ConfigBackupEntry>>(emptyList())
  val backups: StateFlow<List<ConfigBackupEntry>> = _backups.asStateFlow()

  private val _isDeveloperUnlocked = MutableStateFlow(false)
  val isDeveloperUnlocked: StateFlow<Boolean> = _isDeveloperUnlocked.asStateFlow()

  private var adminSessionSecret: String? = null

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  val billingManager: PlayBillingManager =
    PlayBillingManager(
      context = application,
      onEntitlementGranted = { productId, record ->
        grantRealMoneyPurchase(productId, record)
      },
      onPurchaseStatusUpdated = { record ->
        recordPurchaseStatus(record)
      },
    )

  val billingState: StateFlow<BillingUiState> = billingManager.billingState
  val productDetailsMap = billingManager.productDetailsMap

  init {
    viewModelScope.launch {
      val dev = repo.loadDeveloperConfig()
      val save = repo.loadPlayerSave()
      val bk = repo.loadBackups()
      _developerConfig.value = dev
      _playerSave.value = save
      _backups.value = bk
      _isLoaded.value = true

      soundEngine.updateSettings(
        musicVol = save.playerSettings.musicVolume,
        sfxVol = save.playerSettings.sfxVolume,
        vibrate = save.playerSettings.vibrationEnabled,
        assetMap = dev.assets,
      )
      billingManager.configure(dev.shop.realMoneyProducts, dev.gameSettings.billingVerificationEndpoint)
    }
  }

  fun dismissBanner() {
    _statusBanner.value = null
  }

  fun showBanner(msg: String) {
    _statusBanner.value = msg
  }

  // --- Gameplay & Player Progress ---

  fun recordDeath() {
    val current = _playerSave.value
    val updated = current.copy(totalDeaths = current.totalDeaths + 1)
    persistPlayerSave(updated)
  }

  fun completeLevel(
    levelNumber: Int,
    elapsedMs: Long,
    deaths: Int,
    pickupCoins: Int,
  ): LevelCompletionSummary {
    val dev = _developerConfig.value
    val save = _playerSave.value
    val level = dev.levels.firstOrNull { it.number == levelNumber } ?: dev.levels.first()
    val economy = dev.shop.economy

    val stars = when {
      deaths <= 1 && elapsedMs <= level.timeParSeconds * 1000L -> 3
      deaths <= 4 -> 2
      else -> 1
    }

    val prevProgress = save.levelProgress[levelNumber]
    val isFirstClear = prevProgress == null || !prevProgress.completed

    val baseCoins = if (level.coinReward > 0) level.coinReward else economy.defaultLevelRewardCoins
    val firstBonus = if (isFirstClear) economy.firstClearBonusCoins else 0
    val starBonus = if (stars == 3) economy.noDeathStarBonusCoins else 0
    val scaledPickup = (pickupCoins * economy.coinPickupMultiplier).toInt()

    val newCompletedMap = save.levelProgress.toMutableMap()
    newCompletedMap[levelNumber] = LevelProgress(
      levelNumber = levelNumber,
      completed = true,
      bestTimeMs = minOf(prevProgress?.bestTimeMs ?: Long.MAX_VALUE, elapsedMs),
      minDeaths = minOf(prevProgress?.minDeaths ?: Int.MAX_VALUE, deaths),
      stars = maxOf(prevProgress?.stars ?: 0, stars),
      coinsCollectedCount = maxOf(prevProgress?.coinsCollectedCount ?: 0, pickupCoins),
    )

    val completedCount = newCompletedMap.values.count { it.completed }
    val milestoneBucket = (completedCount / 5) * 5
    val newMilestones = save.claimedMilestones.toMutableSet()
    val milestoneBonus =
      if (milestoneBucket >= 5 && milestoneBucket !in newMilestones) {
        newMilestones.add(milestoneBucket)
        economy.milestoneEvery5LevelsBonus
      } else {
        0
      }

    val totalAwarded = baseCoins + firstBonus + starBonus + scaledPickup + milestoneBonus
    val updatedSave =
      save.copy(
        coinsBalance = save.coinsBalance + totalAwarded,
        totalCoinsEarned = save.totalCoinsEarned + totalAwarded,
        unlockedLevelNumber = maxOf(save.unlockedLevelNumber, (levelNumber + 1).coerceAtMost(20)),
        levelProgress = newCompletedMap,
        claimedMilestones = newMilestones,
      )
    persistPlayerSave(updatedSave)

    return LevelCompletionSummary(
      levelNumber = levelNumber,
      levelName = level.name,
      timeMs = elapsedMs,
      deaths = deaths,
      stars = stars,
      baseCoins = baseCoins,
      bonusCoins = firstBonus + starBonus,
      pickupCoins = scaledPickup,
      milestoneBonus = milestoneBonus,
      totalCoinsAwarded = totalAwarded,
      hasNextLevel = levelNumber < 20,
    )
  }

  // --- Virtual Currency Shop & Customization ---

  fun purchaseVirtualItem(item: VirtualShopItem): Boolean {
    val save = _playerSave.value
    if (item.id in save.ownedShopItemIds) {
      equipVirtualItem(item)
      return true
    }
    if (!item.available || save.coinsBalance < item.priceCoins) {
      _statusBanner.value = "Need ${item.priceCoins} coins to unlock ${item.name}."
      return false
    }
    soundEngine.playCoin()
    val updated =
      equipOnSave(
        save.copy(
          coinsBalance = save.coinsBalance - item.priceCoins,
          ownedShopItemIds = save.ownedShopItemIds + item.id,
        ),
        item,
      )
    persistPlayerSave(updated)
    _statusBanner.value = "Purchased & equipped ${item.name}!"
    return true
  }

  fun equipVirtualItem(item: VirtualShopItem) {
    val save = _playerSave.value
    if (item.id !in save.ownedShopItemIds) return
    soundEngine.playClick()
    persistPlayerSave(equipOnSave(save, item))
  }

  private fun equipOnSave(save: PlayerSaveData, item: VirtualShopItem): PlayerSaveData =
    when (item.category) {
      ShopCategory.SKIN -> save.copy(equippedSkinId = item.id)
      ShopCategory.COLOR -> save.copy(equippedColorId = item.id)
      ShopCategory.BACKGROUND -> save.copy(equippedThemeId = item.id)
      ShopCategory.TRAIL -> save.copy(equippedTrailId = if (save.equippedTrailId == item.id) "" else item.id)
      ShopCategory.DEATH_EFFECT -> save.copy(equippedDeathEffectId = if (save.equippedDeathEffectId == item.id) "" else item.id)
      ShopCategory.SPECIAL_FX -> save.copy(equippedSpecialFxId = if (save.equippedSpecialFxId == item.id) "" else item.id)
    }

  // --- Real-Money Billing ---

  fun connectBilling() {
    billingManager.configure(
      _developerConfig.value.shop.realMoneyProducts,
      _developerConfig.value.gameSettings.billingVerificationEndpoint,
    )
    billingManager.connectAndQuery()
  }

  fun buyRealMoneyProduct(activity: Activity, product: RealMoneyProductConfig) {
    billingManager.launchPurchase(activity, product)
  }

  fun restoreRealMoneyPurchases() {
    billingManager.restorePurchases()
  }

  internal fun grantRealMoneyPurchase(productId: String, record: PurchaseRecord): Boolean {
    if (!record.verifiedServerSide || record.status != PurchaseStatus.PURCHASED) return false
    val product = _developerConfig.value.shop.realMoneyProducts.firstOrNull { it.productId == productId }
      ?: return false
    val save = _playerSave.value
    val alreadyRecorded = save.purchaseHistory.any { existing ->
      existing.status == PurchaseStatus.PURCHASED &&
        ((record.purchaseToken.isNotBlank() && existing.purchaseToken == record.purchaseToken) ||
          (record.orderId.isNotBlank() && existing.orderId == record.orderId))
    }
    if (alreadyRecorded) return false

    val updatedCoins = save.coinsBalance + product.coinGrant
    val updatedUnlocked = if (product.grantsPremiumUnlock) 20 else save.unlockedLevelNumber
    val updatedOwned = save.ownedShopItemIds + product.grantsSkinIds
    val updatedHistory = (listOf(record) + save.purchaseHistory.filterNot { it.orderId == record.orderId }).take(40)

    persistPlayerSave(
      save.copy(
        coinsBalance = updatedCoins,
        totalCoinsEarned = save.totalCoinsEarned + product.coinGrant,
        unlockedLevelNumber = updatedUnlocked,
        ownedShopItemIds = updatedOwned,
        premiumUnlocked = save.premiumUnlocked || product.grantsPremiumUnlock,
        adsRemoved = save.adsRemoved || product.grantsAdRemoval,
        purchaseHistory = updatedHistory,
      )
    )
    soundEngine.playWin()
    return true
  }

  private fun recordPurchaseStatus(record: PurchaseRecord) {
    val save = _playerSave.value
    val updatedHistory = (listOf(record) + save.purchaseHistory.filterNot { it.orderId == record.orderId }).take(40)
    persistPlayerSave(save.copy(purchaseHistory = updatedHistory))
  }

  // --- Player Settings ---

  fun updatePlayerSettings(settings: PlayerSettings) {
    val save = _playerSave.value.copy(playerSettings = settings)
    persistPlayerSave(save)
    soundEngine.updateSettings(
      musicVol = settings.musicVolume,
      sfxVol = settings.sfxVolume,
      vibrate = settings.vibrationEnabled,
      assetMap = _developerConfig.value.assets,
    )
  }

  fun resetPlayerProgress() {
    val fresh = PlayerSaveData(playerSettings = _playerSave.value.playerSettings)
    persistPlayerSave(fresh)
    _statusBanner.value = "Player save progress reset."
  }

  // --- Protected Developer Mode Auth & Application-Logic Authorization ---

  fun isOwnerProvisioned(): Boolean =
    repo.isOwnerProvisioned() && _developerConfig.value.adminSecurity.hasProvisionedCredential()

  fun hasAuthorizedDeveloperSession(): Boolean =
    isOwnerProvisioned() && _isDeveloperUnlocked.value && !adminSessionSecret.isNullOrEmpty()

  private fun issueAdminSessionSecret(): String {
    val bytes = ByteArray(24)
    SecureRandom().nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
  }

  private inline fun requireDeveloperAccess(block: () -> Unit): Boolean {
    if (!hasAuthorizedDeveloperSession()) {
      return false
    }
    block()
    return true
  }

  fun rotateOwnerPin(currentPin: String, newPin: String, hint: String): Boolean {
    if (!hasAuthorizedDeveloperSession()) return false
    if (!repo.isValidPin(newPin)) return false
    val currentSec = _developerConfig.value.adminSecurity
    if (!repo.verifyPin(currentPin, currentSec)) return false
    val sec = repo.createSaltedSecurity(newPin, hint)
    adminSessionSecret = issueAdminSessionSecret()
    updateDeveloperConfig(_developerConfig.value.copy(adminSecurity = sec))
    _statusBanner.value = "Owner PIN rotated for active installation."
    return true
  }

  fun authenticateAdminPin(pin: String): AuthResult {
    if (!isOwnerProvisioned()) {
      return AuthResult.NotProvisioned
    }
    val sec = _developerConfig.value.adminSecurity
    val now = System.currentTimeMillis()
    if (sec.lockoutUntilEpochMs > now) {
      val secs = ((sec.lockoutUntilEpochMs - now) / 1000L).coerceAtLeast(1L)
      return AuthResult.LockedOut(secs)
    }
    return if (repo.verifyPin(pin, sec)) {
      adminSessionSecret = issueAdminSessionSecret()
      _isDeveloperUnlocked.value = true
      updateDeveloperConfig(secReset(sec))
      AuthResult.Success
    } else {
      val attempts = sec.failedAttempts + 1
      val lockoutUntil = if (attempts >= 5) now + 30_000L else 0L
      val updatedSec = sec.copy(
        failedAttempts = if (attempts >= 5) 0 else attempts,
        lockoutUntilEpochMs = lockoutUntil,
      )
      updateDeveloperConfig(_developerConfig.value.copy(adminSecurity = updatedSec), bypassAuthCheck = true)
      if (lockoutUntil > 0L) AuthResult.LockedOut(30L)
      else AuthResult.Failed(5 - attempts)
    }
  }

  private fun secReset(sec: AdminSecurityConfig) =
    _developerConfig.value.copy(adminSecurity = sec.copy(failedAttempts = 0, lockoutUntilEpochMs = 0L))

  fun lockDeveloperMode() {
    adminSessionSecret = null
    _isDeveloperUnlocked.value = false
  }

  // --- Developer Mode Editors (Auto-saving & persistent, strictly gated) ---

  fun updateLevel(level: LevelConfig): Boolean = requireDeveloperAccess {
    val dev = _developerConfig.value
    val updatedLevels = dev.levels.map { if (it.number == level.number) level else it }
    updateDeveloperConfig(dev.copy(levels = updatedLevels))
  }

  fun duplicateLevelTo(sourceNumber: Int, targetNumber: Int): Boolean = requireDeveloperAccess {
    val dev = _developerConfig.value
    val src = dev.levels.firstOrNull { it.number == sourceNumber } ?: return@requireDeveloperAccess
    val targetExisting = dev.levels.firstOrNull { it.number == targetNumber } ?: return@requireDeveloperAccess
    val copy = src.copy(
      id = targetExisting.id,
      number = targetNumber,
      name = "${src.name} (Copy)",
      difficulty = targetExisting.difficulty,
    )
    updateLevel(copy)
    _statusBanner.value = "Copied Level $sourceNumber layout into Level $targetNumber."
  }

  fun resetSingleLevel(levelNumber: Int): Boolean = requireDeveloperAccess {
    val defaultLvl = DefaultLevels.createAll20Levels().firstOrNull { it.number == levelNumber } ?: return@requireDeveloperAccess
    updateLevel(defaultLvl)
    _statusBanner.value = "Level $levelNumber restored to default."
  }

  fun updatePhysics(physics: PhysicsConfig): Boolean = requireDeveloperAccess {
    updateDeveloperConfig(_developerConfig.value.copy(physics = physics))
  }

  fun updateCharacter(character: CharacterConfig): Boolean = requireDeveloperAccess {
    updateDeveloperConfig(_developerConfig.value.copy(character = character))
  }

  fun updateAssetEntry(entry: AssetEntry): Boolean = requireDeveloperAccess {
    val dev = _developerConfig.value
    val mutable = dev.assets.toMutableMap()
    mutable[entry.slot] = entry
    updateDeveloperConfig(dev.copy(assets = mutable))
    val ps = _playerSave.value.playerSettings
    soundEngine.updateSettings(ps.musicVolume, ps.sfxVolume, ps.vibrationEnabled, mutable)
  }

  fun importCustomAssetFromUri(slot: AssetSlot, uri: Uri): Boolean = requireDeveloperAccess {
    viewModelScope.launch {
      if (!hasAuthorizedDeveloperSession()) return@launch
      val copied = repo.copyUriToInternalAsset(uri, slot.name)
      if (copied != null) {
        val current = _developerConfig.value.assets[slot] ?: AssetEntry(slot)
        updateAssetEntry(current.copy(customFilePath = copied.first, originalFileName = copied.second))
        _statusBanner.value = "Updated ${slot.label} asset (${copied.second})."
      } else {
        _statusBanner.value = "Could not import selected file for ${slot.label}."
      }
    }
  }

  fun resetAssetSlot(slot: AssetSlot): Boolean = requireDeveloperAccess {
    val defaultEntry = DefaultConfigs.createDefaultAssets()[slot] ?: AssetEntry(slot)
    updateAssetEntry(defaultEntry)
    _statusBanner.value = "${slot.label} reset to default."
  }

  fun updateUiPage(page: UiPageConfig): Boolean = requireDeveloperAccess {
    val dev = _developerConfig.value
    val mutable = dev.ui.pages.toMutableMap()
    mutable[page.pageId] = page
    updateDeveloperConfig(dev.copy(ui = dev.ui.copy(pages = mutable)))
  }

  fun resetUiPage(pageId: UiPageId): Boolean = requireDeveloperAccess {
    val def = DefaultConfigs.createDefaultUiConfig().pages[pageId] ?: return@requireDeveloperAccess
    updateUiPage(def)
    _statusBanner.value = "${pageId.title} UI reset to default."
  }

  fun updateControls(controls: ControlConfig): Boolean = requireDeveloperAccess {
    updateDeveloperConfig(_developerConfig.value.copy(controls = controls))
  }

  fun resetControls(): Boolean = requireDeveloperAccess {
    updateControls(ControlConfig())
    _statusBanner.value = "Controls reset to default."
  }

  fun updateShopConfig(shop: ShopConfig): Boolean = requireDeveloperAccess {
    updateDeveloperConfig(_developerConfig.value.copy(shop = shop))
    billingManager.configure(shop.realMoneyProducts, _developerConfig.value.gameSettings.billingVerificationEndpoint)
  }

  fun isBillingVerificationConfigured(): Boolean =
    PlayBillingManager.isValidVerificationUrl(_developerConfig.value.gameSettings.billingVerificationEndpoint)

  fun updateGameSettings(settings: GameSettingsConfig): Boolean = requireDeveloperAccess {
    val trimmedUrl = settings.billingVerificationEndpoint.trim()
    if (trimmedUrl.isNotEmpty() && !PlayBillingManager.isValidVerificationUrl(trimmedUrl)) {
      _statusBanner.value = "Rejected verification URL: valid public HTTPS endpoint required."
      return@requireDeveloperAccess
    }
    val sanitized = settings.copy(billingVerificationEndpoint = trimmedUrl)
    updateDeveloperConfig(_developerConfig.value.copy(gameSettings = sanitized))
    billingManager.configure(_developerConfig.value.shop.realMoneyProducts, trimmedUrl)
  }

  // --- Backup, Restore, Import & Export ---

  fun manualSaveAll(): Boolean = requireDeveloperAccess {
    viewModelScope.launch {
      if (!hasAuthorizedDeveloperSession()) return@launch
      repo.saveDeveloperConfig(_developerConfig.value)
      repo.savePlayerSave(_playerSave.value)
      _statusBanner.value = "All configurations & save files written to disk."
    }
  }

  fun createBackup(label: String): Boolean = requireDeveloperAccess {
    viewModelScope.launch {
      if (!hasAuthorizedDeveloperSession()) return@launch
      _backups.value = repo.createBackup(label, _developerConfig.value)
      _statusBanner.value = "Backup '$label' saved."
    }
  }

  fun restoreBackup(backupId: String): Boolean = requireDeveloperAccess {
    val target = _backups.value.firstOrNull { it.id == backupId } ?: return@requireDeveloperAccess
    // Preserve current owner PIN security so restoring an old backup never locks owner out unexpectedly
    val preservedSecurity = _developerConfig.value.adminSecurity
    updateDeveloperConfig(target.developerConfig.copy(adminSecurity = preservedSecurity))
    _statusBanner.value = "Restored backup '${target.label}' (player progress preserved)."
  }

  fun deleteBackup(backupId: String): Boolean = requireDeveloperAccess {
    viewModelScope.launch {
      if (!hasAuthorizedDeveloperSession()) return@launch
      val updated = _backups.value.filterNot { it.id == backupId }
      _backups.value = updated
      repo.saveBackups(updated)
    }
  }

  fun exportConfigJson(includePlayerSave: Boolean): String {
    if (!hasAuthorizedDeveloperSession()) return ""
    return if (includePlayerSave) {
      repo.exportFullBundleJson(_developerConfig.value, _playerSave.value)
    } else {
      repo.exportDeveloperConfigJson(_developerConfig.value)
    }
  }

  fun importConfigJson(rawJson: String): Boolean = requireDeveloperAccess {
    val parsed = repo.parseImportedJson(rawJson)
    parsed.onSuccess { bundle ->
      val currentSec = _developerConfig.value.adminSecurity
      updateDeveloperConfig(bundle.developerConfig.copy(adminSecurity = currentSec))
      bundle.playerSaveData?.let { persistPlayerSave(it) }
      _statusBanner.value = "Configuration imported successfully."
    }.onFailure { err ->
      _statusBanner.value = "Invalid JSON configuration: ${err.message}"
    }
  }

  fun resetAllDeveloperDefaults(): Boolean = requireDeveloperAccess {
    val preservedSec = _developerConfig.value.adminSecurity
    updateDeveloperConfig(DefaultConfigs.createDefaultDeveloperConfig().copy(adminSecurity = preservedSec))
    _statusBanner.value = "All Developer configurations reset to default (player save untouched)."
  }

  private fun updateDeveloperConfig(config: DeveloperConfig, bypassAuthCheck: Boolean = false) {
    if (!bypassAuthCheck && !hasAuthorizedDeveloperSession()) return
    val secured = repo.enforceOwnerSecurity(config)
    _developerConfig.value = secured
    viewModelScope.launch {
      repo.saveDeveloperConfig(secured)
    }
  }

  private fun persistPlayerSave(saveData: PlayerSaveData) {
    _playerSave.value = saveData
    viewModelScope.launch {
      repo.savePlayerSave(saveData)
    }
  }

  override fun onCleared() {
    super.onCleared()
    soundEngine.release()
    billingManager.endConnection()
  }
}
