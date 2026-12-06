package com.example.data

import com.example.model.*

object DefaultConfigs {

  fun createDefaultDeveloperConfig(): DeveloperConfig =
    DeveloperConfig(
      version = 1,
      levels = DefaultLevels.createAll20Levels(),
      character = CharacterConfig(),
      physics = PhysicsConfig(),
      assets = createDefaultAssets(),
      ui = createDefaultUiConfig(),
      controls = ControlConfig(),
      shop = createDefaultShopConfig(),
      gameSettings = GameSettingsConfig(),
      adminSecurity = AdminSecurityConfig(),
    )

  fun createDefaultAssets(): Map<AssetSlot, AssetEntry> =
    AssetSlot.entries.associateWithIndexed { index, slot ->
      AssetEntry(
        slot = slot,
        width = if (slot == AssetSlot.PLAYER) 28f else 64f,
        height = if (slot == AssetSlot.PLAYER) 38f else 64f,
        layerOrder = index,
      )
    }

  private inline fun <T, R> List<T>.associateWithIndexed(transform: (Int, T) -> R): Map<T, R> {
    val map = LinkedHashMap<T, R>(size)
    forEachIndexed { i, item -> map[item] = transform(i, item) }
    return map
  }

  fun createDefaultUiConfig(): UiConfig {
    val pages = mapOf(
      UiPageId.MAIN_MENU to UiPageConfig(
        pageId = UiPageId.MAIN_MENU,
        backgroundColorHex = "#DF8556",
        elements = listOf(
          UiElementConfig("title", "Title", "TRAPCRAFT", 0.50f, 0.19f, 360f, 64f, "#00000000", "#141416", "#00000000", 0f, 0f, 36f, "SILKSCREEN", 1f, 0f),
          UiElementConfig("subtitle", "Subtitle", "MINIMALIST TRAP PLATFORMER", 0.50f, 0.29f, 360f, 28f, "#00000000", "#6C1D09", "#00000000", 0f, 0f, 12f, "MONO", 1f, 0f),
          UiElementConfig("btn_play", "PLAY Button", "PLAY", 0.50f, 0.48f, 240f, 56f, "#141416", "#F2B705", "#F2B705", 2f, 12f, 18f, "SILKSCREEN", 1f, 6f, animationStyle = UiAnimStyle.PULSE),
          UiElementConfig("btn_levels", "LEVELS Button", "LEVELS", 0.34f, 0.66f, 165f, 48f, "#8E3818", "#FFF6E5", "#141416", 2f, 10f, 14f, "SILKSCREEN"),
          UiElementConfig("btn_shop", "SHOP Button", "SHOP", 0.66f, 0.66f, 165f, 48f, "#8E3818", "#FFF6E5", "#141416", 2f, 10f, 14f, "SILKSCREEN"),
          UiElementConfig("btn_customize", "CUSTOMIZE Button", "CUSTOMIZE", 0.34f, 0.82f, 165f, 48f, "#1E1E24", "#FFF6E5", "#F2B705", 1.5f, 10f, 13f, "SILKSCREEN"),
          UiElementConfig("btn_settings", "SETTINGS Button", "SETTINGS", 0.66f, 0.82f, 165f, 48f, "#1E1E24", "#FFF6E5", "#F2B705", 1.5f, 10f, 13f, "SILKSCREEN"),
        ),
      ),
      UiPageId.LEVEL_SELECT to UiPageConfig(
        pageId = UiPageId.LEVEL_SELECT,
        backgroundColorHex = "#141416",
        elements = listOf(
          UiElementConfig("header", "Header", "SELECT LEVEL (1–20)", 0.50f, 0.10f, 340f, 44f, "#00000000", "#F2B705", "#00000000", 0f, 0f, 22f, "SILKSCREEN"),
        ),
      ),
      UiPageId.PAUSE to UiPageConfig(
        pageId = UiPageId.PAUSE,
        backgroundColorHex = "#CC141416",
        elements = listOf(
          UiElementConfig("title", "Title", "PAUSED", 0.50f, 0.22f, 240f, 48f, "#00000000", "#F2B705", "#00000000", 0f, 0f, 26f, "SILKSCREEN"),
          UiElementConfig("btn_resume", "Resume", "RESUME", 0.50f, 0.44f, 210f, 48f, "#F2B705", "#141416", "#141416", 2f, 10f, 15f, "SILKSCREEN"),
          UiElementConfig("btn_restart", "Restart", "RESTART", 0.50f, 0.60f, 210f, 48f, "#2B2C34", "#FFF6E5", "#F2B705", 1.5f, 10f, 14f, "SILKSCREEN"),
          UiElementConfig("btn_menu", "Menu", "MAIN MENU", 0.50f, 0.76f, 210f, 48f, "#7A1200", "#FFF6E5", "#141416", 1.5f, 10f, 14f, "SILKSCREEN"),
        ),
      ),
      UiPageId.GAME_OVER to UiPageConfig(
        pageId = UiPageId.GAME_OVER,
        backgroundColorHex = "#D9141416",
        elements = listOf(
          UiElementConfig("title", "Title", "YOU DIED!", 0.50f, 0.24f, 280f, 52f, "#00000000", "#D63B1F", "#00000000", 0f, 0f, 28f, "SILKSCREEN"),
          UiElementConfig("btn_retry", "Retry", "RETRY", 0.50f, 0.52f, 220f, 52f, "#F2B705", "#141416", "#141416", 2f, 12f, 16f, "SILKSCREEN"),
          UiElementConfig("btn_menu", "Menu", "MAIN MENU", 0.50f, 0.72f, 220f, 46f, "#2B2C34", "#FFF6E5", "#FFF6E5", 1f, 10f, 13f, "SILKSCREEN"),
        ),
      ),
      UiPageId.LEVEL_COMPLETED to UiPageConfig(
        pageId = UiPageId.LEVEL_COMPLETED,
        backgroundColorHex = "#D9141416",
        elements = listOf(
          UiElementConfig("title", "Title", "LEVEL CLEARED!", 0.50f, 0.20f, 320f, 52f, "#00000000", "#F2B705", "#00000000", 0f, 0f, 26f, "SILKSCREEN"),
          UiElementConfig("btn_next", "Next", "NEXT LEVEL", 0.50f, 0.62f, 220f, 50f, "#F2B705", "#141416", "#141416", 2f, 12f, 15f, "SILKSCREEN"),
          UiElementConfig("btn_replay", "Replay", "REPLAY", 0.50f, 0.78f, 180f, 44f, "#2B2C34", "#FFF6E5", "#F2B705", 1f, 10f, 13f, "SILKSCREEN"),
        ),
      ),
      UiPageId.SHOP to UiPageConfig(
        pageId = UiPageId.SHOP,
        backgroundColorHex = "#141416",
        elements = listOf(
          UiElementConfig("header", "Header", "TRAPCRAFT SHOP", 0.50f, 0.10f, 320f, 44f, "#00000000", "#F2B705", "#00000000", 0f, 0f, 22f, "SILKSCREEN"),
        ),
      ),
      UiPageId.SETTINGS to UiPageConfig(
        pageId = UiPageId.SETTINGS,
        backgroundColorHex = "#141416",
        elements = listOf(
          UiElementConfig("header", "Header", "SETTINGS", 0.50f, 0.10f, 260f, 44f, "#00000000", "#F2B705", "#00000000", 0f, 0f, 22f, "SILKSCREEN"),
        ),
      ),
      UiPageId.GAMEPLAY_HUD to UiPageConfig(
        pageId = UiPageId.GAMEPLAY_HUD,
        backgroundColorHex = "#00000000",
        elements = listOf(
          UiElementConfig("hud_level", "Level Label", "LEVEL 1", 0.14f, 0.08f, 160f, 34f, "#88141416", "#FFF6E5", "#F2B705", 1f, 8f, 13f, "SILKSCREEN"),
          UiElementConfig("hud_deaths", "Death Counter", "DEATHS: 0", 0.34f, 0.08f, 130f, 34f, "#88141416", "#D63B1F", "#D63B1F", 1f, 8f, 12f, "MONO"),
          UiElementConfig("hud_coins", "Coin Counter", "COINS", 0.52f, 0.08f, 120f, 34f, "#88141416", "#FFD147", "#FFD147", 1f, 8f, 12f, "MONO"),
        ),
      ),
      UiPageId.LOADING to UiPageConfig(
        pageId = UiPageId.LOADING,
        backgroundColorHex = "#F2B705",
        elements = listOf(
          UiElementConfig("logo", "Splash Logo", "TRAPCRAFT", 0.50f, 0.42f, 340f, 64f, "#00000000", "#141416", "#00000000", 0f, 0f, 38f, "SILKSCREEN"),
          UiElementConfig("tagline", "Tagline", "EXPECT THE UNEXPECTED", 0.50f, 0.56f, 320f, 32f, "#00000000", "#7A1200", "#00000000", 0f, 0f, 13f, "MONO"),
        ),
      ),
      UiPageId.CUSTOMIZE to UiPageConfig(
        pageId = UiPageId.CUSTOMIZE,
        backgroundColorHex = "#141416",
        elements = listOf(
          UiElementConfig("header", "Header", "CHARACTER STUDIO", 0.50f, 0.10f, 340f, 44f, "#00000000", "#F2B705", "#00000000", 0f, 0f, 22f, "SILKSCREEN"),
        ),
      ),
    )
    return UiConfig(pages = pages)
  }

  fun createDefaultShopConfig(): ShopConfig =
    ShopConfig(
      virtualItems = listOf(
        // Skins
        VirtualShopItem("skin_classic", "Shadow Runner", "Classic minimalist black silhouette", ShopCategory.SKIN, 0, "#111111", "#F2B705", featured = false),
        VirtualShopItem("skin_horned", "Devil Horned", "Mischievous horned silhouette", ShopCategory.SKIN, 80, "#141416", "#D63B1F", featured = true),
        VirtualShopItem("skin_visor", "Cyber Visor", "Glowing neon visor pixel runner", ShopCategory.SKIN, 140, "#181C24", "#34D1BF", featured = true),
        VirtualShopItem("skin_crown", "Gold Crowned", "Royal trap survivor silhouette", ShopCategory.SKIN, 220, "#141416", "#FFD147"),
        // Colors
        VirtualShopItem("color_obsidian", "Ink Black", "High-contrast void black", ShopCategory.COLOR, 0, "#111111", "#FFF6E5"),
        VirtualShopItem("color_crimson", "Crimson Fury", "Deep red devil silhouette", ShopCategory.COLOR, 60, "#8B0000", "#FFD147"),
        VirtualShopItem("color_cyan", "Neon Mint", "Electric cyber turquoise", ShopCategory.COLOR, 90, "#00B4A6", "#141416"),
        VirtualShopItem("color_ivory", "Ghost Ivory", "Crisp bone white silhouette", ShopCategory.COLOR, 110, "#F5EFE6", "#141416"),
        // Background themes
        VirtualShopItem("theme_default", "Level Native", "Use each level's signature palette", ShopCategory.BACKGROUND, 0, "#DF8556", "#8E3818"),
        VirtualShopItem("theme_midnight", "Midnight Grid", "Obsidian & amber blueprint theme", ShopCategory.BACKGROUND, 120, "#12131A", "#F2B705"),
        VirtualShopItem("theme_matcha", "Matcha Dusk", "Deep forest & lime minimalist theme", ShopCategory.BACKGROUND, 120, "#2E5B3A", "#B8E986"),
        VirtualShopItem("theme_plum", "Plum Twilight", "Warm salmon & deep violet theme", ShopCategory.BACKGROUND, 150, "#B37863", "#580071"),
        // Trails
        VirtualShopItem("trail_dots", "Dust Steps", "Crisp pixel dust trail on dash", ShopCategory.TRAIL, 75, "#FFF6E5", "#141416", featured = true),
        VirtualShopItem("trail_ember", "Ember Sparks", "Warm amber & crimson sparks", ShopCategory.TRAIL, 130, "#F2B705", "#D63B1F"),
        VirtualShopItem("trail_prism", "Cyber Ghost", "Afterimage echo blocks", ShopCategory.TRAIL, 180, "#34D1BF", "#141416"),
        // Death FX
        VirtualShopItem("death_ring", "Shockwave Ring", "Expanding geometric impact ring", ShopCategory.DEATH_EFFECT, 90, "#D63B1F", "#F2B705"),
        VirtualShopItem("death_confetti", "Gold Shatter", "Golden geometric shard burst", ShopCategory.DEATH_EFFECT, 140, "#FFD147", "#FFF6E5"),
        // Special FX
        VirtualShopItem("fx_scanlines", "Retro Scanlines", "Subtle arcade CRT scanline overlay", ShopCategory.SPECIAL_FX, 160, "#141416", "#34D1BF"),
        VirtualShopItem("fx_vignette", "Dramatic Spotlight", "Atmospheric edge contrast vignette", ShopCategory.SPECIAL_FX, 160, "#141416", "#F2B705"),
      ),
      realMoneyProducts = listOf(
        RealMoneyProductConfig(
          productId = "coin_pack_500",
          title = "500 Gold Coins",
          description = "Instant coin pouch for skins, trails, and themes.",
          fallbackPriceLabel = "$0.99",
          isConsumable = true,
          coinGrant = 500,
          featured = false,
        ),
        RealMoneyProductConfig(
          productId = "coin_pack_2000",
          title = "2,000 Gold Coins",
          description = "Best value treasure chest of virtual coins.",
          fallbackPriceLabel = "$2.99",
          isConsumable = true,
          coinGrant = 2000,
          featured = true,
        ),
        RealMoneyProductConfig(
          productId = "premium_skin_bundle",
          title = "Devil Cosmetic Bundle",
          description = "Unlocks Cyber Visor, Gold Crowned, Ember Sparks & Gold Shatter.",
          fallbackPriceLabel = "$3.99",
          isConsumable = false,
          grantsSkinIds = listOf("skin_visor", "skin_crown", "trail_ember", "death_confetti"),
          featured = true,
        ),
        RealMoneyProductConfig(
          productId = "premium_unlock_all",
          title = "Permanent Premium Unlock",
          description = "Unlocks all 20 levels immediately, removes ads, and grants 1,000 coins.",
          fallbackPriceLabel = "$4.99",
          isConsumable = false,
          coinGrant = 1000,
          grantsPremiumUnlock = true,
          grantsAdRemoval = true,
          featured = true,
        ),
        RealMoneyProductConfig(
          productId = "remove_ads_forever",
          title = "Remove Ads",
          description = "Clean, uninterrupted minimalist gameplay forever.",
          fallbackPriceLabel = "$1.99",
          isConsumable = false,
          grantsAdRemoval = true,
          featured = false,
        ),
      ),
      economy = EconomyConfig(),
    )
}
