package com.example.ui.dev

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.TrapCraftViewModel

enum class DevSection(val title: String, val icon: ImageVector) {
  ASSET_MANAGER("1. Asset Manager", Icons.Default.Image),
  LEVEL_EDITOR("2. Level Editor", Icons.Default.GridOn),
  UI_EDITOR("3. UI Editor", Icons.Default.DashboardCustomize),
  CONTROL_EDITOR("4. Control Editor", Icons.Default.Gamepad),
  CHARACTER_EDITOR("5. Character Editor", Icons.Default.Person),
  PHYSICS_EDITOR("6. Physics Editor", Icons.Default.Speed),
  TRAP_EDITOR("7. Trap Editor", Icons.Default.Warning),
  GAME_SETTINGS("8. Game Settings", Icons.Default.Tune),
  ECONOMY_EDITOR("9. Economy Editor", Icons.Default.MonetizationOn),
  SHOP_EDITOR("10. Shop Editor", Icons.Default.Store),
  CONFIG_MANAGER("11. Config Manager", Icons.Default.Code),
  BACKUP_RESTORE("12. Backup & Restore", Icons.Default.Backup),
}

@Composable
fun DeveloperHubScreen(
  viewModel: TrapCraftViewModel,
  initialSection: DevSection = DevSection.LEVEL_EDITOR,
  initialLevelNumber: Int = 1,
  onTestLevel: (LevelConfig) -> Unit,
  onExit: () -> Unit,
) {
  BackHandler(onBack = onExit)

  val isUnlocked by viewModel.isDeveloperUnlocked.collectAsState()
  if (!isUnlocked || !viewModel.hasAuthorizedDeveloperSession()) {
    LaunchedEffect(Unit) { onExit() }
    Box(modifier = Modifier.fillMaxSize().background(TrapObsidian))
    return
  }

  val devConfig by viewModel.developerConfig.collectAsState()
  val backups by viewModel.backups.collectAsState()
  var activeSection by remember(initialSection) { mutableStateOf(initialSection) }

  Row(
    modifier = Modifier
      .fillMaxSize()
      .background(TrapObsidian)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(10.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Left Sidebar Navigation (all 12 mandatory sections)
    Card(
      colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.width(215.dp).fillMaxHeight(),
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(onClick = onExit, modifier = Modifier.size(42.dp).testTag("dev_hub_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TrapCream)
          }
          Text("DEV STUDIO", style = MaterialTheme.typography.titleMedium, color = TrapAmber)
          IconButton(
            onClick = {
              viewModel.lockDeveloperMode()
              onExit()
            },
            modifier = Modifier.size(42.dp).testTag("dev_hub_lock_button"),
          ) {
            Icon(Icons.Default.Lock, contentDescription = "Lock Developer Mode", tint = TrapCrimson)
          }
        }

        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier.weight(1f).testTag("dev_sidebar_list"),
        ) {
          items(DevSection.entries) { section ->
            val selected = section == activeSection
            Surface(
              color = if (selected) TrapAmber else TrapSlate.copy(alpha = 0.45f),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clickable { activeSection = section }
                .testTag("dev_nav_${section.name}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = section.icon,
                  contentDescription = null,
                  tint = if (selected) TrapObsidian else TrapAmber,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = section.title,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (selected) TrapObsidian else TrapCream,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }

    // Main Editor Workspace
    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
      when (activeSection) {
        DevSection.ASSET_MANAGER -> AssetManagerEditor(
          assets = devConfig.assets,
          onUpdateAsset = viewModel::updateAssetEntry,
          onPickAssetFile = viewModel::importCustomAssetFromUri,
          onResetAsset = viewModel::resetAssetSlot,
        )
        DevSection.LEVEL_EDITOR -> VisualLevelEditor(
          levels = devConfig.levels,
          initialLevelNumber = initialLevelNumber,
          onSaveLevel = {
            viewModel.updateLevel(it)
            viewModel.showBanner("Level ${it.number} saved & published.")
          },
          onDuplicateLevelTo = viewModel::duplicateLevelTo,
          onResetLevel = viewModel::resetSingleLevel,
          onTestLevel = onTestLevel,
        )
        DevSection.UI_EDITOR -> VisualUiEditorSection(
          uiConfig = devConfig.ui,
          onUpdatePage = {
            viewModel.updateUiPage(it)
            viewModel.showBanner("${it.pageId.title} UI saved.")
          },
          onResetPage = viewModel::resetUiPage,
        )
        DevSection.CONTROL_EDITOR -> ControlEditorSection(
          controls = devConfig.controls,
          onUpdateControls = {
            viewModel.updateControls(it)
            viewModel.showBanner("Control layout saved.")
          },
          onResetControls = viewModel::resetControls,
        )
        DevSection.CHARACTER_EDITOR -> CharacterEditorSection(
          character = devConfig.character,
          playerAsset = devConfig.assets[AssetSlot.PLAYER],
          onUpdateCharacter = {
            viewModel.updateCharacter(it)
            viewModel.showBanner("Character config saved.")
          },
          onPickCharacterSprite = { uri -> viewModel.importCustomAssetFromUri(AssetSlot.PLAYER, uri) },
        )
        DevSection.PHYSICS_EDITOR -> PhysicsEditorSection(
          physics = devConfig.physics,
          onUpdatePhysics = {
            viewModel.updatePhysics(it)
            viewModel.showBanner("Physics updated.")
          },
        )
        DevSection.TRAP_EDITOR -> TrapEditorSection(
          levels = devConfig.levels,
          onUpdateLevel = {
            viewModel.updateLevel(it)
            viewModel.showBanner("Trap configuration saved.")
          },
        )
        DevSection.GAME_SETTINGS -> GameSettingsAdminSection(
          settings = devConfig.gameSettings,
          onUpdateSettings = {
            viewModel.updateGameSettings(it)
            viewModel.showBanner("Game settings updated.")
          },
          onRotateOwnerPin = viewModel::rotateOwnerPin,
        )
        DevSection.ECONOMY_EDITOR -> EconomyEditorSection(
          shopConfig = devConfig.shop,
          onUpdateShopConfig = {
            viewModel.updateShopConfig(it)
            viewModel.showBanner("Economy rewards saved.")
          },
        )
        DevSection.SHOP_EDITOR -> ShopEditorSection(
          shopConfig = devConfig.shop,
          onUpdateShopConfig = {
            viewModel.updateShopConfig(it)
            viewModel.showBanner("Shop catalog updated.")
          },
        )
        DevSection.CONFIG_MANAGER -> ConfigurationManagerSection(
          developerConfig = devConfig,
          onManualSave = viewModel::manualSaveAll,
          onExportJson = viewModel::exportConfigJson,
          onImportJson = viewModel::importConfigJson,
          onResetAllDefaults = viewModel::resetAllDeveloperDefaults,
        )
        DevSection.BACKUP_RESTORE -> BackupRestoreSection(
          backups = backups,
          onCreateBackup = viewModel::createBackup,
          onRestoreBackup = viewModel::restoreBackup,
          onDeleteBackup = viewModel::deleteBackup,
        )
      }
    }
  }
}
