package com.example.model

import kotlinx.serialization.Serializable

@Serializable
enum class DifficultyTier(val label: String) {
  BEGINNER("Beginner"),
  EASY_MEDIUM("Easy / Medium"),
  MEDIUM("Medium"),
  HARD("Hard"),
  EXPERT("Expert"),
}

@Serializable
data class LevelPalette(
  val backgroundHex: String = "#DF8556",
  val solidHex: String = "#8E3818",
  val accentHex: String = "#F2B705",
  val spikeHex: String = "#6C1D09",
  val doorFrameHex: String = "#3A2218",
  val doorInnerHex: String = "#D0D4D9",
)

@Serializable
enum class BlockKind {
  SOLID,
  FALLING_FLOOR,
  DISAPPEARING_DASHED,
  SUDDEN_WALL,
  MOVING_PLATFORM,
  FAKE_SAFE_PATH,
  BOUNCE_PAD,
  GRAVITY_ZONE,
}

@Serializable
data class LevelBlock(
  val id: String,
  val kind: BlockKind = BlockKind.SOLID,
  val x: Float,
  val y: Float,
  val width: Float,
  val height: Float,
  val colorHex: String? = null,
  val assetId: String? = null,
  val triggerType: TriggerType = TriggerType.COLLISION,
  val activationDelayMs: Int = 250,
  val activationDistance: Float = 96f,
  val moveSpeed: Float = 140f,
  val moveDirX: Float = 1f,
  val moveDirY: Float = 0f,
  val moveRange: Float = 160f,
  val cyclePeriodMs: Int = 2200,
  val bounceVelocity: Float = 660f,
  val gravityMultiplier: Float = -1f,
  val visibleInitially: Boolean = true,
  val resetBehavior: ResetBehavior = ResetBehavior.RESET_ON_DEATH,
)

@Serializable
enum class TrapKind {
  STATIC_SPIKE,
  HIDDEN_SPIKE,
  MOVING_SAW,
  FALLING_CRUSHER,
  PROJECTILE_CANNON,
  LASER_BARRIER,
}

@Serializable
enum class TriggerType {
  PROXIMITY,
  COLLISION,
  TIMER,
  PRESSURE,
  LEVEL_EVENT,
  MANUAL,
}

@Serializable
enum class SpikeDirection {
  UP,
  DOWN,
  LEFT,
  RIGHT,
}

@Serializable
enum class ResetBehavior {
  RESET_ON_DEATH,
  STAY_TRIGGERED,
  AUTO_CYCLE,
}

@Serializable
enum class DamageBehavior {
  INSTANT_DEATH,
  KNOCKBACK,
  TELEPORT_START,
}

@Serializable
data class TrapConfig(
  val id: String,
  val kind: TrapKind = TrapKind.STATIC_SPIKE,
  val x: Float,
  val y: Float,
  val width: Float = 40f,
  val height: Float = 24f,
  val direction: SpikeDirection = SpikeDirection.UP,
  val triggerType: TriggerType = TriggerType.COLLISION,
  val activationDelayMs: Int = 120,
  val activationDistance: Float = 110f,
  val moveSpeed: Float = 180f,
  val moveDirX: Float = 1f,
  val moveDirY: Float = 0f,
  val moveRange: Float = 180f,
  val fireIntervalMs: Int = 1600,
  val visibleInitially: Boolean = true,
  val collisionEnabled: Boolean = true,
  val animationEnabled: Boolean = true,
  val resetBehavior: ResetBehavior = ResetBehavior.RESET_ON_DEATH,
  val damageBehavior: DamageBehavior = DamageBehavior.INSTANT_DEATH,
  val colorHex: String? = null,
  val assetId: String? = null,
  val triggerGroupId: String? = null,
)

@Serializable
data class CoinPickup(
  val id: String,
  val x: Float,
  val y: Float,
  val value: Int = 5,
)

@Serializable
data class CheckpointData(
  val id: String,
  val x: Float,
  val y: Float,
  val width: Float = 26f,
  val height: Float = 44f,
)

@Serializable
data class LevelTriggerEvent(
  val id: String,
  val triggerX: Float,
  val triggerY: Float,
  val triggerWidth: Float,
  val triggerHeight: Float,
  val targetGroupId: String,
  val shiftExitX: Float = 0f,
  val shiftExitY: Float = 0f,
)

@Serializable
data class LevelConfig(
  val id: String,
  val number: Int,
  val name: String,
  val subtitle: String = "",
  val difficulty: DifficultyTier,
  val worldWidth: Float = 1280f,
  val worldHeight: Float = 720f,
  val spawnX: Float = 84f,
  val spawnY: Float = 540f,
  val exitX: Float = 1150f,
  val exitY: Float = 528f,
  val exitWidth: Float = 44f,
  val exitHeight: Float = 62f,
  val gravityScale: Float = 1f,
  val timeParSeconds: Int = 35,
  val coinReward: Int = 25,
  val palette: LevelPalette = LevelPalette(),
  val blocks: List<LevelBlock> = emptyList(),
  val traps: List<TrapConfig> = emptyList(),
  val coins: List<CoinPickup> = emptyList(),
  val checkpoints: List<CheckpointData> = emptyList(),
  val events: List<LevelTriggerEvent> = emptyList(),
)

@Serializable
enum class JumpAnimStyle {
  SQUASH_STRETCH,
  SPIN_FLIP,
  RIGID_PIXEL,
}

@Serializable
enum class DeathAnimStyle {
  PIXEL_BURST,
  SHOCKWAVE_RING,
  PIXEL_IMPLOSION,
}

@Serializable
data class CharacterConfig(
  val width: Float = 28f,
  val height: Float = 38f,
  val collisionWidth: Float = 22f,
  val collisionHeight: Float = 34f,
  val primaryColorHex: String = "#111111",
  val accentColorHex: String = "#F2B705",
  val customSpriteAssetId: String = "PLAYER",
  val animFrameCount: Int = 4,
  val runAnimFps: Float = 12f,
  val jumpAnimStyle: JumpAnimStyle = JumpAnimStyle.SQUASH_STRETCH,
  val deathAnimStyle: DeathAnimStyle = DeathAnimStyle.PIXEL_BURST,
  val deathParticleCount: Int = 18,
  val speedMultiplier: Float = 1f,
  val jumpMultiplier: Float = 1f,
  val gravityMultiplier: Float = 1f,
)

@Serializable
data class PhysicsConfig(
  val gravity: Float = 1750f,
  val moveSpeed: Float = 310f,
  val jumpForce: Float = 640f,
  val airControl: Float = 0.85f,
  val acceleration: Float = 2600f,
  val friction: Float = 2400f,
  val maxFallSpeed: Float = 980f,
  val coyoteTimeMs: Int = 95,
  val jumpBufferMs: Int = 110,
)

@Serializable
enum class AssetSlot(val label: String, val isAudio: Boolean = false) {
  PLAYER("Player Character"),
  BACKGROUND("Background"),
  GROUND("Ground"),
  PLATFORM("Platforms"),
  WALL("Walls"),
  SPIKE("Spikes"),
  TRAP("Traps"),
  EXIT_DOOR("Exit Door"),
  OBSTACLE("Obstacles"),
  BUTTON("UI Buttons"),
  ICON("Icons"),
  SHOP_ITEM("Shop Items"),
  MENU_GRAPHIC("Menu Graphics"),
  PARTICLE("Particle Effects"),
  AUDIO_BGM("Background Music", isAudio = true),
  AUDIO_JUMP("Jump Sound", isAudio = true),
  AUDIO_DEATH("Death Sound", isAudio = true),
  AUDIO_TRAP("Trap Sound", isAudio = true),
  AUDIO_COIN("Coin Sound", isAudio = true),
  AUDIO_WIN("Level Complete Sound", isAudio = true),
  AUDIO_CLICK("Button Sound", isAudio = true),
}

@Serializable
data class AssetEntry(
  val slot: AssetSlot,
  val customFilePath: String? = null,
  val originalFileName: String? = null,
  val width: Float = 64f,
  val height: Float = 64f,
  val offsetX: Float = 0f,
  val offsetY: Float = 0f,
  val scale: Float = 1f,
  val rotationDeg: Float = 0f,
  val opacity: Float = 1f,
  val tintHex: String = "#FFFFFF",
  val visible: Boolean = true,
  val layerOrder: Int = 0,
  val spriteCols: Int = 1,
  val spriteRows: Int = 1,
)

@Serializable
enum class UiPageId(val title: String) {
  MAIN_MENU("Main Menu"),
  LEVEL_SELECT("Level Selection"),
  PAUSE("Pause Screen"),
  GAME_OVER("Game Over"),
  LEVEL_COMPLETED("Level Completed"),
  SHOP("Shop"),
  SETTINGS("Settings"),
  GAMEPLAY_HUD("Gameplay HUD"),
  LOADING("Loading Screen"),
  CUSTOMIZE("Customization"),
}

@Serializable
enum class UiAnimStyle {
  NONE,
  PULSE,
  SLIDE_IN,
  BOUNCE,
}

@Serializable
enum class UiAlignment {
  START,
  CENTER,
  END,
}

@Serializable
data class UiElementConfig(
  val id: String,
  val label: String,
  val text: String,
  val xFraction: Float,
  val yFraction: Float,
  val widthDp: Float = 180f,
  val heightDp: Float = 52f,
  val bgColorHex: String = "#1E1E24",
  val textColorHex: String = "#FFF6E5",
  val borderColorHex: String = "#F2B705",
  val borderWidthDp: Float = 2f,
  val cornerRadiusDp: Float = 12f,
  val fontSizeSp: Float = 15f,
  val fontFamilyKey: String = "SILKSCREEN",
  val opacity: Float = 1f,
  val shadowDp: Float = 4f,
  val alignment: UiAlignment = UiAlignment.CENTER,
  val visible: Boolean = true,
  val layerOrder: Int = 1,
  val animationStyle: UiAnimStyle = UiAnimStyle.NONE,
  val assetId: String? = null,
)

@Serializable
data class UiPageConfig(
  val pageId: UiPageId,
  val backgroundColorHex: String = "#141416",
  val backgroundAssetId: String? = null,
  val widthFraction: Float = 1f,
  val heightFraction: Float = 1f,
  val elements: List<UiElementConfig> = emptyList(),
)

@Serializable
data class UiConfig(
  val pages: Map<UiPageId, UiPageConfig> = emptyMap(),
)

@Serializable
enum class ControlLayoutMode(val label: String) {
  BUTTONS("Classic Buttons"),
  JOYSTICK("Virtual Joystick"),
  LEFT_HANDED("Left-Handed"),
}

@Serializable
data class ControlButtonConfig(
  val id: String,
  val label: String,
  val enabled: Boolean = true,
  val xFraction: Float,
  val yFraction: Float,
  val sizeDp: Float = 68f,
  val colorHex: String = "#FFF6E5",
  val alpha: Float = 0.35f,
  val customAssetPath: String? = null,
)

@Serializable
data class JoystickConfig(
  val enabled: Boolean = false,
  val xFraction: Float = 0.14f,
  val yFraction: Float = 0.78f,
  val sizeDp: Float = 128f,
  val colorHex: String = "#FFF6E5",
  val alpha: Float = 0.35f,
  val deadzone: Float = 0.18f,
)

@Serializable
data class ControlConfig(
  val layoutMode: ControlLayoutMode = ControlLayoutMode.BUTTONS,
  val jumpSensitivity: Float = 1.0f,
  val buttonSpacingDp: Float = 18f,
  val leftButton: ControlButtonConfig =
    ControlButtonConfig("left", "LEFT", true, 0.08f, 0.80f, 68f),
  val rightButton: ControlButtonConfig =
    ControlButtonConfig("right", "RIGHT", true, 0.21f, 0.80f, 68f),
  val jumpButton: ControlButtonConfig =
    ControlButtonConfig("jump", "JUMP", true, 0.88f, 0.80f, 74f),
  val joystick: JoystickConfig = JoystickConfig(),
)

@Serializable
enum class ShopCategory(val label: String) {
  SKIN("Skins"),
  COLOR("Colors"),
  BACKGROUND("Themes"),
  TRAIL("Trails"),
  DEATH_EFFECT("Death FX"),
  SPECIAL_FX("Special FX"),
}

@Serializable
data class VirtualShopItem(
  val id: String,
  val name: String,
  val description: String,
  val category: ShopCategory,
  val priceCoins: Int,
  val previewHex: String = "#111111",
  val secondaryHex: String = "#F2B705",
  val assetPath: String? = null,
  val available: Boolean = true,
  val featured: Boolean = false,
)

@Serializable
data class RealMoneyProductConfig(
  val productId: String,
  val title: String,
  val description: String,
  val fallbackPriceLabel: String,
  val isConsumable: Boolean,
  val coinGrant: Int = 0,
  val grantsPremiumUnlock: Boolean = false,
  val grantsAdRemoval: Boolean = false,
  val grantsSkinIds: List<String> = emptyList(),
  val featured: Boolean = false,
)

@Serializable
data class EconomyConfig(
  val defaultLevelRewardCoins: Int = 25,
  val firstClearBonusCoins: Int = 20,
  val noDeathStarBonusCoins: Int = 15,
  val milestoneEvery5LevelsBonus: Int = 75,
  val coinPickupMultiplier: Float = 1f,
)

@Serializable
data class ShopConfig(
  val virtualItems: List<VirtualShopItem> = emptyList(),
  val realMoneyProducts: List<RealMoneyProductConfig> = emptyList(),
  val economy: EconomyConfig = EconomyConfig(),
)

@Serializable
enum class GraphicsQuality(val label: String) {
  LOW("Low"),
  MEDIUM("Medium"),
  HIGH("High"),
}

@Serializable
data class GameSettingsConfig(
  val difficultyMultiplier: Float = 1.0f,
  val defaultGraphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
  val defaultTargetFps: Int = 60,
  val defaultLanguage: String = "EN",
  val billingVerificationEndpoint: String = "",
)

@Serializable
data class AdminSecurityConfig(
  val pinHash: String = "",
  val pinSalt: String = "",
  val recoveryHint: String = "",
  val failedAttempts: Int = 0,
  val lockoutUntilEpochMs: Long = 0L,
)

@Serializable
data class DeveloperConfig(
  val version: Int = 1,
  val levels: List<LevelConfig> = emptyList(),
  val character: CharacterConfig = CharacterConfig(),
  val physics: PhysicsConfig = PhysicsConfig(),
  val assets: Map<AssetSlot, AssetEntry> = emptyMap(),
  val ui: UiConfig = UiConfig(),
  val controls: ControlConfig = ControlConfig(),
  val shop: ShopConfig = ShopConfig(),
  val gameSettings: GameSettingsConfig = GameSettingsConfig(),
  val adminSecurity: AdminSecurityConfig = AdminSecurityConfig(),
)

@Serializable
data class LevelProgress(
  val levelNumber: Int,
  val completed: Boolean = false,
  val bestTimeMs: Long = Long.MAX_VALUE,
  val minDeaths: Int = Int.MAX_VALUE,
  val stars: Int = 0,
  val coinsCollectedCount: Int = 0,
)

@Serializable
enum class PurchaseStatus {
  PURCHASED,
  PENDING,
  CANCELED,
  REFUNDED,
}

@Serializable
data class PurchaseRecord(
  val orderId: String,
  val productId: String,
  val purchaseToken: String,
  val status: PurchaseStatus,
  val verifiedServerSide: Boolean = false,
  val timestampMs: Long = 0L,
)

@Serializable
data class PlayerSettings(
  val musicVolume: Float = 0.6f,
  val sfxVolume: Float = 0.85f,
  val vibrationEnabled: Boolean = true,
  val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
  val targetFps: Int = 60,
  val language: String = "EN",
  val controlLayoutOverride: ControlLayoutMode? = null,
)

@Serializable
data class PlayerSaveData(
  val coinsBalance: Int = 60,
  val totalCoinsEarned: Int = 60,
  val totalDeaths: Int = 0,
  val unlockedLevelNumber: Int = 1,
  val levelProgress: Map<Int, LevelProgress> = emptyMap(),
  val ownedShopItemIds: Set<String> = setOf("skin_classic", "color_obsidian", "theme_default"),
  val equippedSkinId: String = "skin_classic",
  val equippedColorId: String = "color_obsidian",
  val equippedThemeId: String = "theme_default",
  val equippedTrailId: String = "",
  val equippedDeathEffectId: String = "",
  val equippedSpecialFxId: String = "",
  val premiumUnlocked: Boolean = false,
  val adsRemoved: Boolean = false,
  val claimedMilestones: Set<Int> = emptySet(),
  val purchaseHistory: List<PurchaseRecord> = emptyList(),
  val playerSettings: PlayerSettings = PlayerSettings(),
)

@Serializable
data class ConfigBackupEntry(
  val id: String,
  val label: String,
  val createdAtMs: Long,
  val developerConfig: DeveloperConfig,
)

@Serializable
data class FullExportBundle(
  val exportedAtMs: Long,
  val developerConfig: DeveloperConfig,
  val playerSaveData: PlayerSaveData? = null,
)
