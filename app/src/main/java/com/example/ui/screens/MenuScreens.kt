package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.HiddenAccessTapTracker
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
  uiPage: UiPageConfig,
  assets: Map<AssetSlot, AssetEntry>,
  onFinished: () -> Unit,
) {
  var progress by remember { mutableFloatStateOf(0f) }
  LaunchedEffect(Unit) {
    repeat(20) {
      delay(45L)
      progress = (it + 1) / 20f
    }
    onFinished()
  }

  val infinite = rememberInfiniteTransition(label = "splash_runner")
  val hop by infinite.animateFloat(
    initialValue = 0f,
    targetValue = -18f,
    animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "hop",
  )

  EditablePageSurface(pageConfig = uiPage, assets = assets) {
    val wPx = constraints.maxWidth.toFloat()
    val hPx = constraints.maxHeight.toFloat()

    uiPage.elements.sortedBy { it.layerOrder }.forEach { el ->
      EditableUiElementBox(element = el, containerWidthPx = wPx, containerHeightPx = hPx)
    }

    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(bottom = 36.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Canvas(modifier = Modifier.size(44.dp, 44.dp)) {
        val yOff = hop
        drawRect(TrapObsidian, topLeft = Offset(12f, 12f + yOff), size = Size(20f, 16f))
        drawRect(TrapObsidian, topLeft = Offset(10f, 28f + yOff), size = Size(24f, 18f))
      }
      LinearProgressIndicator(
        progress = { progress },
        color = TrapObsidian,
        trackColor = TrapObsidian.copy(alpha = 0.25f),
        modifier = Modifier.width(220.dp).height(6.dp).clip(RoundedCornerShape(4.dp)),
      )
    }
  }
}

@Composable
fun MainMenuScreen(
  developerConfig: DeveloperConfig,
  playerSave: PlayerSaveData,
  onPlay: () -> Unit,
  onLevels: () -> Unit,
  onShop: () -> Unit,
  onCustomize: () -> Unit,
  onSettings: () -> Unit,
  onOpenHiddenOwnerAuth: () -> Unit,
) {
  val page = developerConfig.ui.pages[UiPageId.MAIN_MENU] ?: UiPageConfig(UiPageId.MAIN_MENU)
  val hiddenTapTracker = remember { HiddenAccessTapTracker(requiredTaps = 7, windowMs = 5_000L) }

  EditablePageSurface(pageConfig = page, assets = developerConfig.assets) {
    val wPx = constraints.maxWidth.toFloat()
    val hPx = constraints.maxHeight.toFloat()

    // Decorative minimalist spikes along the bottom edge
    Canvas(modifier = Modifier.fillMaxSize()) {
      val floorH = 26.dp.toPx()
      drawRect(color = TrapTerracottaDeep, topLeft = Offset(0f, size.height - floorH), size = Size(size.width, floorH))
      val spikeW = 22.dp.toPx()
      val spikeH = 14.dp.toPx()
      val path = Path()
      var sx = 40f
      while (sx < size.width - 40f) {
        if (((sx / spikeW).toInt() % 7) in 0..2) {
          path.moveTo(sx, size.height - floorH)
          path.lineTo(sx + spikeW * 0.5f, size.height - floorH - spikeH)
          path.lineTo(sx + spikeW, size.height - floorH)
          path.close()
        }
        sx += spikeW
      }
      drawPath(path, TrapCrimsonDark)
    }

    // Dynamic customizable UI elements from UI Editor
    page.elements.sortedBy { it.layerOrder }.forEach { el ->
      val action: (() -> Unit)? = when (el.id) {
        "title" -> {
          {
            if (hiddenTapTracker.registerTap()) {
              onOpenHiddenOwnerAuth()
            }
          }
        }
        "btn_play" -> onPlay
        "btn_levels" -> onLevels
        "btn_shop" -> onShop
        "btn_customize" -> onCustomize
        "btn_settings" -> onSettings
        else -> null
      }
      EditableUiElementBox(
        element = el,
        containerWidthPx = wPx,
        containerHeightPx = hPx,
        onClick = action,
        testTag = "menu_${el.id}",
        showRipple = el.id != "title",
      )
    }

    // Top Safe-Area Player Status Bar (Coins + Level Progress; zero admin UI exposure)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.Start,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(color = TrapObsidian, shape = RoundedCornerShape(10.dp)) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = TrapGold, modifier = Modifier.size(18.dp))
            Text("${playerSave.coinsBalance}", style = MaterialTheme.typography.labelLarge, color = TrapGold)
          }
        }
        Surface(color = TrapObsidian, shape = RoundedCornerShape(10.dp)) {
          Text(
            text = "LVL ${playerSave.unlockedLevelNumber}/20",
            style = MaterialTheme.typography.labelLarge,
            color = TrapCream,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }
    }
  }
}

@Composable
fun LevelSelectionScreen(
  levels: List<LevelConfig>,
  playerSave: PlayerSaveData,
  onSelectLevel: (Int) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  var selectedTier by remember { mutableStateOf<DifficultyTier?>(null) }
  val filtered = remember(levels, selectedTier) {
    if (selectedTier == null) levels else levels.filter { it.difficulty == selectedTier }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(TrapObsidian)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 16.dp, vertical = 10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("levels_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TrapCream)
        }
        Text("SELECT LEVEL (20)", style = MaterialTheme.typography.headlineLarge, color = TrapAmber)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
          selected = selectedTier == null,
          onClick = { selectedTier = null },
          label = { Text("All", style = MaterialTheme.typography.labelSmall) },
        )
        DifficultyTier.entries.forEach { tier ->
          FilterChip(
            selected = selectedTier == tier,
            onClick = { selectedTier = if (selectedTier == tier) null else tier },
            label = { Text(tier.label, style = MaterialTheme.typography.labelSmall) },
          )
        }
      }
    }

    Spacer(Modifier.height(8.dp))

    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 165.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      items(filtered, key = { it.id }) { lvl ->
        val unlocked =
          lvl.number <= playerSave.unlockedLevelNumber || playerSave.premiumUnlocked
        val prog = playerSave.levelProgress[lvl.number]
        val paletteBg = parseHexColor(lvl.palette.backgroundHex)
        val paletteSolid = parseHexColor(lvl.palette.solidHex)

        Card(
          colors = CardDefaults.cardColors(
            containerColor = if (unlocked) TrapCharcoal else TrapObsidian,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .border(
              width = 2.dp,
              color = if (prog?.completed == true) TrapAmber else if (unlocked) paletteBg else TrapSlate,
              shape = RoundedCornerShape(14.dp),
            )
            .clickable(enabled = unlocked) { onSelectLevel(lvl.number) }
            .testTag("level_card_${lvl.number}"),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(color = paletteBg, shape = RoundedCornerShape(6.dp)) {
                Text(
                  text = "#${lvl.number}",
                  style = MaterialTheme.typography.labelLarge,
                  color = paletteSolid,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
              if (!unlocked) {
                Icon(Icons.Default.Lock, contentDescription = "Locked", tint = TrapSlate, modifier = Modifier.size(18.dp))
              } else {
                Row {
                  repeat(3) { i ->
                    Icon(
                      Icons.Default.Star,
                      contentDescription = null,
                      tint = if (i < (prog?.stars ?: 0)) TrapGold else TrapSlate,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
            Text(lvl.name, style = MaterialTheme.typography.titleMedium, color = TrapCream, maxLines = 1)
            Text(lvl.difficulty.label, style = MaterialTheme.typography.labelSmall, color = TrapAmber)
          }
        }
      }
    }
  }
}

@Composable
fun CharacterCustomizationScreen(
  developerConfig: DeveloperConfig,
  playerSave: PlayerSaveData,
  onEquipItem: (VirtualShopItem) -> Unit,
  onOpenShop: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  var selectedCat by remember { mutableStateOf(ShopCategory.SKIN) }
  val ownedItems = remember(developerConfig.shop.virtualItems, playerSave.ownedShopItemIds, selectedCat) {
    developerConfig.shop.virtualItems.filter { it.category == selectedCat }
  }
  val equippedColor =
    developerConfig.shop.virtualItems.firstOrNull { it.id == playerSave.equippedColorId }?.previewHex
      ?: developerConfig.character.primaryColorHex

  val infinite = rememberInfiniteTransition(label = "preview_anim")
  val walkPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 6.28f,
    animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing)),
    label = "walk",
  )

  Row(
    modifier = Modifier
      .fillMaxSize()
      .background(TrapObsidian)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(16.dp),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Left Live Character Preview Pane
    Card(
      colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.weight(0.38f).fillMaxHeight().border(2.dp, TrapAmber, RoundedCornerShape(16.dp)),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("customize_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TrapCream)
          }
          Text("CUSTOMIZE", style = MaterialTheme.typography.headlineMedium, color = TrapAmber)
        }

        val themeItem = developerConfig.shop.virtualItems.firstOrNull { it.id == playerSave.equippedThemeId }
        val previewBg = parseHexColor(themeItem?.previewHex ?: "#DF8556")
        val previewSolid = parseHexColor(themeItem?.secondaryHex ?: "#8E3818")
        val charColor = parseHexColor(equippedColor)

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(previewBg),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(previewSolid, topLeft = Offset(0f, size.height - 34f), size = Size(size.width, 34f))
            val cx = size.width * 0.5f
            val baseY = size.height - 34f
            val h = 68f
            val w = 48f
            drawRect(charColor, topLeft = Offset(cx - w * 0.28f, baseY - h), size = Size(w * 0.56f, h * 0.34f))
            drawRect(charColor, topLeft = Offset(cx - w * 0.34f, baseY - h * 0.66f), size = Size(w * 0.68f, h * 0.38f))
            val stride = sin(walkPhase) * 9f
            drawRect(charColor, topLeft = Offset(cx - w * 0.32f + stride, baseY - h * 0.28f), size = Size(w * 0.22f, h * 0.28f))
            drawRect(charColor, topLeft = Offset(cx + w * 0.10f - stride, baseY - h * 0.28f), size = Size(w * 0.22f, h * 0.28f))
            when (playerSave.equippedSkinId) {
              "skin_horned" -> {
                drawRect(TrapCrimson, topLeft = Offset(cx - 16f, baseY - h - 10f), size = Size(8f, 10f))
                drawRect(TrapCrimson, topLeft = Offset(cx + 8f, baseY - h - 10f), size = Size(8f, 10f))
              }
              "skin_visor" -> drawRect(TrapCyan, topLeft = Offset(cx - 2f, baseY - h + 7f), size = Size(16f, 6f))
              "skin_crown" -> drawRect(TrapGold, topLeft = Offset(cx - 13f, baseY - h - 9f), size = Size(26f, 9f))
            }
          }
        }

        Spacer(Modifier.height(10.dp))
        Button(
          onClick = onOpenShop,
          colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("customize_shop_button"),
        ) {
          Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("GET MORE IN SHOP", style = MaterialTheme.typography.labelLarge)
        }
      }
    }

    // Right Category + Item Picker
    Column(modifier = Modifier.weight(0.62f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ShopCategory.entries.forEach { cat ->
          FilterChip(
            selected = selectedCat == cat,
            onClick = { selectedCat = cat },
            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
          )
        }
      }

      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        items(ownedItems, key = { it.id }) { item ->
          val owned = item.id in playerSave.ownedShopItemIds
          val equipped = item.id == playerSave.equippedSkinId ||
            item.id == playerSave.equippedColorId ||
            item.id == playerSave.equippedThemeId ||
            item.id == playerSave.equippedTrailId ||
            item.id == playerSave.equippedDeathEffectId ||
            item.id == playerSave.equippedSpecialFxId

          Card(
            colors = CardDefaults.cardColors(containerColor = if (equipped) TrapSlate else TrapCharcoal),
            modifier = Modifier
              .fillMaxWidth()
              .border(1.5.dp, if (equipped) TrapAmber else Color.Transparent, RoundedCornerShape(12.dp)),
          ) {
            Row(
              modifier = Modifier.padding(12.dp).fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(parseHexColor(item.previewHex))
                    .border(2.dp, parseHexColor(item.secondaryHex), RoundedCornerShape(8.dp)),
                )
                Column {
                  Text(item.name, style = MaterialTheme.typography.titleMedium, color = TrapCream)
                  Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TrapCream.copy(alpha = 0.7f))
                }
              }

              if (owned) {
                Button(
                  onClick = { onEquipItem(item) },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (equipped) TrapAmber else TrapSlate,
                    contentColor = if (equipped) TrapObsidian else TrapCream,
                  ),
                  modifier = Modifier.height(42.dp),
                ) {
                  Text(if (equipped) "EQUIPPED" else "EQUIP", style = MaterialTheme.typography.labelLarge)
                }
              } else {
                OutlinedButton(onClick = onOpenShop, modifier = Modifier.height(42.dp)) {
                  Text("${item.priceCoins} COINS", style = MaterialTheme.typography.labelSmall, color = TrapGold)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun PlayerSettingsScreen(
  settings: PlayerSettings,
  onUpdateSettings: (PlayerSettings) -> Unit,
  onResetProgress: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  var confirmReset by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(TrapObsidian)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(16.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("settings_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TrapCream)
      }
      Text("SETTINGS", style = MaterialTheme.typography.headlineLarge, color = TrapAmber)
    }

    Spacer(Modifier.height(10.dp))

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
    ) {
      item {
        SettingsCard("Audio & Haptics") {
          Text("Music Volume: ${(settings.musicVolume * 100).toInt()}%", color = TrapCream)
          Slider(
            value = settings.musicVolume,
            onValueChange = { onUpdateSettings(settings.copy(musicVolume = it)) },
          )
          Text("SFX Volume: ${(settings.sfxVolume * 100).toInt()}%", color = TrapCream)
          Slider(
            value = settings.sfxVolume,
            onValueChange = { onUpdateSettings(settings.copy(sfxVolume = it)) },
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Vibration Feedback", color = TrapCream)
            Switch(
              checked = settings.vibrationEnabled,
              onCheckedChange = { onUpdateSettings(settings.copy(vibrationEnabled = it)) },
            )
          }
        }
      }

      item {
        SettingsCard("Performance & Display") {
          Text("Graphics Quality", color = TrapCream)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GraphicsQuality.entries.forEach { q ->
              FilterChip(
                selected = settings.graphicsQuality == q,
                onClick = { onUpdateSettings(settings.copy(graphicsQuality = q)) },
                label = { Text(q.label) },
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          Text("Target Frame Rate", color = TrapCream)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30, 60).forEach { fps ->
              FilterChip(
                selected = settings.targetFps == fps,
                onClick = { onUpdateSettings(settings.copy(targetFps = fps)) },
                label = { Text("$fps FPS") },
              )
            }
          }
        }
      }

      item {
        SettingsCard("Controls & Language") {
          Text("Control Layout", color = TrapCream)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = settings.controlLayoutOverride == null,
              onClick = { onUpdateSettings(settings.copy(controlLayoutOverride = null)) },
              label = { Text("Default") },
            )
            ControlLayoutMode.entries.forEach { mode ->
              FilterChip(
                selected = settings.controlLayoutOverride == mode,
                onClick = { onUpdateSettings(settings.copy(controlLayoutOverride = mode)) },
                label = { Text(mode.label) },
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          Text("Language", color = TrapCream)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("EN" to "English", "ES" to "Español", "FR" to "Français", "BN" to "বাংলা").forEach { (code, name) ->
              FilterChip(
                selected = settings.language == code,
                onClick = { onUpdateSettings(settings.copy(language = code)) },
                label = { Text(name) },
              )
            }
          }
        }
      }

      item {
        SettingsCard("Save Data") {
          Button(
            onClick = { confirmReset = true },
            colors = ButtonDefaults.buttonColors(containerColor = TrapCrimsonDark, contentColor = TrapCream),
            modifier = Modifier.height(48.dp).testTag("reset_player_save_button"),
          ) {
            Text("RESET PLAYER PROGRESS", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }

  if (confirmReset) {
    AlertDialog(
      onDismissRequest = { confirmReset = false },
      title = { Text("Reset Player Progress?") },
      text = { Text("This resets unlocked levels and coin balance. Developer configurations and custom levels are kept.") },
      confirmButton = {
        Button(
          onClick = {
            confirmReset = false
            onResetProgress()
          },
          colors = ButtonDefaults.buttonColors(containerColor = TrapCrimson),
        ) { Text("RESET") }
      },
      dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("CANCEL") } },
    )
  }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
  Card(colors = CardDefaults.cardColors(containerColor = TrapCharcoal), shape = RoundedCornerShape(14.dp)) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(title, style = MaterialTheme.typography.titleLarge, color = TrapAmber)
      content()
    }
  }
}
