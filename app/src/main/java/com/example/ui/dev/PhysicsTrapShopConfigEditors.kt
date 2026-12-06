package com.example.ui.dev

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// Section 6: Physics Editor
@Composable
fun PhysicsEditorSection(
  physics: PhysicsConfig,
  onUpdatePhysics: (PhysicsConfig) -> Unit,
) {
  var draft by remember(physics) { mutableStateOf(physics) }
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Card(colors = CardDefaults.cardColors(containerColor = TrapCharcoal), shape = RoundedCornerShape(14.dp)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("GAMEPLAY PHYSICS TUNING", style = MaterialTheme.typography.headlineMedium, color = TrapAmber)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          LabeledSlider("Gravity: ${draft.gravity.toInt()}", draft.gravity, 600f..3200f, Modifier.weight(1f)) {
            draft = draft.copy(gravity = it)
          }
          LabeledSlider("Move Speed: ${draft.moveSpeed.toInt()}", draft.moveSpeed, 140f..560f, Modifier.weight(1f)) {
            draft = draft.copy(moveSpeed = it)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          LabeledSlider("Jump Force: ${draft.jumpForce.toInt()}", draft.jumpForce, 360f..1000f, Modifier.weight(1f)) {
            draft = draft.copy(jumpForce = it)
          }
          LabeledSlider("Air Control: ${"%.2f".format(draft.airControl)}", draft.airControl, 0.2f..1.2f, Modifier.weight(1f)) {
            draft = draft.copy(airControl = it)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          LabeledSlider("Acceleration: ${draft.acceleration.toInt()}", draft.acceleration, 800f..5000f, Modifier.weight(1f)) {
            draft = draft.copy(acceleration = it)
          }
          LabeledSlider("Friction: ${draft.friction.toInt()}", draft.friction, 600f..4800f, Modifier.weight(1f)) {
            draft = draft.copy(friction = it)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          LabeledSlider("Max Fall Speed: ${draft.maxFallSpeed.toInt()}", draft.maxFallSpeed, 400f..1600f, Modifier.weight(1f)) {
            draft = draft.copy(maxFallSpeed = it)
          }
          LabeledSlider("Coyote Time: ${draft.coyoteTimeMs}ms", draft.coyoteTimeMs.toFloat(), 0f..220f, Modifier.weight(1f)) {
            draft = draft.copy(coyoteTimeMs = it.toInt())
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
          OutlinedButton(onClick = { draft = PhysicsConfig() }) { Text("DEFAULTS", color = TrapCream) }
          Button(
            onClick = { onUpdatePhysics(draft) },
            colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
            modifier = Modifier.height(46.dp).testTag("physics_save_button"),
          ) { Text("APPLY PHYSICS", style = MaterialTheme.typography.labelLarge) }
        }
      }
    }
  }
}

// Section 7: Dedicated Trap Editor
@Composable
fun TrapEditorSection(
  levels: List<LevelConfig>,
  onUpdateLevel: (LevelConfig) -> Unit,
) {
  var selectedLevelNum by remember { mutableIntStateOf(1) }
  val level = levels.firstOrNull { it.number == selectedLevelNum } ?: levels.first()
  var selectedTrapId by remember(selectedLevelNum) { mutableStateOf(level.traps.firstOrNull()?.id) }

  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      levels.forEach { lvl ->
        FilterChip(
          selected = lvl.number == selectedLevelNum,
          onClick = { selectedLevelNum = lvl.number },
          label = { Text("L${lvl.number}", style = MaterialTheme.typography.labelSmall) },
        )
      }
    }

    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      LazyColumn(modifier = Modifier.weight(0.35f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(level.traps, key = { it.id }) { trap ->
          Card(
            colors = CardDefaults.cardColors(containerColor = if (trap.id == selectedTrapId) TrapAmber else TrapCharcoal),
            onClick = { selectedTrapId = trap.id },
          ) {
            Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
              Text(
                trap.kind.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (trap.id == selectedTrapId) TrapObsidian else TrapCream,
              )
              Text(
                "Trigger: ${trap.triggerType.name} · (${trap.x.toInt()}, ${trap.y.toInt()})",
                style = MaterialTheme.typography.labelSmall,
                color = if (trap.id == selectedTrapId) TrapObsidian.copy(alpha = 0.75f) else TrapAmber,
              )
            }
          }
        }
      }

      val currentTrap = level.traps.firstOrNull { it.id == selectedTrapId }
      Card(
        colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
        modifier = Modifier.weight(0.65f).fillMaxHeight(),
      ) {
        if (currentTrap == null) {
          Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No traps in Level ${level.number} or none selected.", color = TrapCream)
          }
        } else {
          var draft by remember(currentTrap) { mutableStateOf(currentTrap) }
          Column(
            modifier = Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text("TRAP CONFIG: ${draft.id}", style = MaterialTheme.typography.headlineMedium, color = TrapAmber)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              LabeledSlider("Delay: ${draft.activationDelayMs}ms", draft.activationDelayMs.toFloat(), 0f..1500f, Modifier.weight(1f)) {
                draft = draft.copy(activationDelayMs = it.toInt())
              }
              LabeledSlider("Trigger Dist: ${draft.activationDistance.toInt()}px", draft.activationDistance, 30f..360f, Modifier.weight(1f)) {
                draft = draft.copy(activationDistance = it)
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              LabeledSlider("Move Speed: ${draft.moveSpeed.toInt()}", draft.moveSpeed, 40f..550f, Modifier.weight(1f)) {
                draft = draft.copy(moveSpeed = it)
              }
              LabeledSlider("Move Range: ${draft.moveRange.toInt()}", draft.moveRange, 20f..450f, Modifier.weight(1f)) {
                draft = draft.copy(moveRange = it)
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              LabeledSlider("Dir X: ${"%.1f".format(draft.moveDirX)}", draft.moveDirX, -1f..1f, Modifier.weight(1f)) {
                draft = draft.copy(moveDirX = it)
              }
              LabeledSlider("Dir Y: ${"%.1f".format(draft.moveDirY)}", draft.moveDirY, -1f..1f, Modifier.weight(1f)) {
                draft = draft.copy(moveDirY = it)
              }
            }

            Text("Trigger Type", style = MaterialTheme.typography.labelLarge, color = TrapAmber)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              TriggerType.entries.forEach { tt ->
                FilterChip(selected = draft.triggerType == tt, onClick = { draft = draft.copy(triggerType = tt) }, label = { Text(tt.name) })
              }
            }
            Text("Reset Behavior", style = MaterialTheme.typography.labelLarge, color = TrapAmber)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              ResetBehavior.entries.forEach { rb ->
                FilterChip(selected = draft.resetBehavior == rb, onClick = { draft = draft.copy(resetBehavior = rb) }, label = { Text(rb.name) })
              }
            }
            Text("Damage / Death Behavior", style = MaterialTheme.typography.labelLarge, color = TrapAmber)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              DamageBehavior.entries.forEach { db ->
                FilterChip(selected = draft.damageBehavior == db, onClick = { draft = draft.copy(damageBehavior = db) }, label = { Text(db.name) })
              }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = draft.visibleInitially, onCheckedChange = { draft = draft.copy(visibleInitially = it) })
                Spacer(Modifier.width(6.dp))
                Text("Initially Visible", color = TrapCream)
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = draft.collisionEnabled, onCheckedChange = { draft = draft.copy(collisionEnabled = it) })
                Spacer(Modifier.width(6.dp))
                Text("Collision Active", color = TrapCream)
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = draft.animationEnabled, onCheckedChange = { draft = draft.copy(animationEnabled = it) })
                Spacer(Modifier.width(6.dp))
                Text("Animated", color = TrapCream)
              }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
              Button(
                onClick = {
                  onUpdateLevel(level.copy(traps = level.traps.map { if (it.id == draft.id) draft else it }))
                },
                colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
                modifier = Modifier.height(46.dp).testTag("trap_editor_save"),
              ) { Text("SAVE TRAP", style = MaterialTheme.typography.labelLarge) }
            }
          }
        }
      }
    }
  }
}

// Section 8: Game Settings + Owner PIN Rotation
@Composable
fun GameSettingsAdminSection(
  settings: GameSettingsConfig,
  onUpdateSettings: (GameSettingsConfig) -> Unit,
  onRotateOwnerPin: (currentPin: String, newPin: String, hint: String) -> Boolean,
) {
  var draft by remember(settings) { mutableStateOf(settings) }
  var currentPin by remember { mutableStateOf("") }
  var newPin by remember { mutableStateOf("") }
  var newHint by remember { mutableStateOf("") }
  var pinMsg by remember { mutableStateOf<String?>(null) }
  var urlError by remember { mutableStateOf<String?>(null) }

  Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Card(colors = CardDefaults.cardColors(containerColor = TrapCharcoal), shape = RoundedCornerShape(14.dp)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("GLOBAL GAME SETTINGS", style = MaterialTheme.typography.headlineMedium, color = TrapAmber)
        LabeledSlider("Global Difficulty Speed Multiplier: ${"%.2f".format(draft.difficultyMultiplier)}x", draft.difficultyMultiplier, 0.6f..1.8f) {
          draft = draft.copy(difficultyMultiplier = it)
        }
        OutlinedTextField(
          value = draft.billingVerificationEndpoint,
          onValueChange = {
            draft = draft.copy(billingVerificationEndpoint = it)
            urlError = null
          },
          label = { Text("Google Play Server Verification URL (HTTPS required for production)") },
          singleLine = true,
          isError = urlError != null,
          modifier = Modifier.fillMaxWidth(),
        )
        urlError?.let { err ->
          Text(err, style = MaterialTheme.typography.labelSmall, color = TrapCrimson)
        }
        Button(
          onClick = {
            val trimmed = draft.billingVerificationEndpoint.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("https://", ignoreCase = true)) {
              urlError = "Verification URL must use https:// (or leave blank to block unverified IAP)."
            } else {
              onUpdateSettings(draft.copy(billingVerificationEndpoint = trimmed))
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
          modifier = Modifier.height(46.dp),
        ) { Text("SAVE GAME SETTINGS", style = MaterialTheme.typography.labelLarge) }
      }
    }

    Card(colors = CardDefaults.cardColors(containerColor = TrapCharcoal), shape = RoundedCornerShape(14.dp)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("DEVELOPER SECURITY (ROTATE ACTIVE PIN)", style = MaterialTheme.typography.titleLarge, color = TrapCyan)
        Text(
          "Rotates PIN on this installation only; reinstalling or clearing app data restores the build-provisioned owner credential.",
          style = MaterialTheme.typography.labelSmall,
          color = TrapCream.copy(alpha = 0.75f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = currentPin,
            onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) currentPin = it },
            label = { Text("Current Owner PIN") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = newPin,
            onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPin = it },
            label = { Text("New 4–8 Digit PIN") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = newHint,
            onValueChange = { newHint = it },
            label = { Text("Recovery Hint") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        pinMsg?.let { msg ->
          Text(msg, style = MaterialTheme.typography.labelSmall, color = TrapAmber)
        }
        Button(
          enabled = currentPin.length >= 4 && newPin.length >= 4,
          onClick = {
            if (onRotateOwnerPin(currentPin, newPin, newHint)) {
              currentPin = ""
              newPin = ""
              pinMsg = "PIN rotated successfully."
            } else {
              pinMsg = "Current PIN rejected or new PIN invalid."
            }
          },
        ) { Text("UPDATE OWNER PIN") }
      }
    }
  }
}

// Section 9: Economy Editor
@Composable
fun EconomyEditorSection(
  shopConfig: ShopConfig,
  onUpdateShopConfig: (ShopConfig) -> Unit,
) {
  var eco by remember(shopConfig.economy) { mutableStateOf(shopConfig.economy) }
  Card(colors = CardDefaults.cardColors(containerColor = TrapCharcoal), shape = RoundedCornerShape(14.dp)) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text("VIRTUAL ECONOMY & COIN REWARDS", style = MaterialTheme.typography.headlineMedium, color = TrapAmber)
      LabeledSlider("Default Level Reward: ${eco.defaultLevelRewardCoins} coins", eco.defaultLevelRewardCoins.toFloat(), 5f..150f) {
        eco = eco.copy(defaultLevelRewardCoins = it.toInt())
      }
      LabeledSlider("First-Clear Bonus: ${eco.firstClearBonusCoins} coins", eco.firstClearBonusCoins.toFloat(), 0f..150f) {
        eco = eco.copy(firstClearBonusCoins = it.toInt())
      }
      LabeledSlider("3-Star No-Death Bonus: ${eco.noDeathStarBonusCoins} coins", eco.noDeathStarBonusCoins.toFloat(), 0f..150f) {
        eco = eco.copy(noDeathStarBonusCoins = it.toInt())
      }
      LabeledSlider("5-Level Milestone Bonus: ${eco.milestoneEvery5LevelsBonus} coins", eco.milestoneEvery5LevelsBonus.toFloat(), 10f..300f) {
        eco = eco.copy(milestoneEvery5LevelsBonus = it.toInt())
      }
      LabeledSlider("In-Level Coin Multiplier: ${"%.2f".format(eco.coinPickupMultiplier)}x", eco.coinPickupMultiplier, 0.5f..5f) {
        eco = eco.copy(coinPickupMultiplier = it)
      }
      Button(
        onClick = { onUpdateShopConfig(shopConfig.copy(economy = eco)) },
        colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
        modifier = Modifier.height(48.dp).testTag("economy_save_button"),
      ) { Text("SAVE ECONOMY CONFIG", style = MaterialTheme.typography.labelLarge) }
    }
  }
}

// Section 10: Shop Editor
@Composable
fun ShopEditorSection(
  shopConfig: ShopConfig,
  onUpdateShopConfig: (ShopConfig) -> Unit,
) {
  var items by remember(shopConfig.virtualItems) { mutableStateOf(shopConfig.virtualItems) }
  var selectedId by remember { mutableStateOf(items.firstOrNull()?.id) }

  Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    Column(modifier = Modifier.weight(0.38f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Button(
        onClick = {
          val newItem = VirtualShopItem(
            id = "custom_${UUID.randomUUID().toString().take(5)}",
            name = "New Cosmetic",
            description = "Custom shop item",
            category = ShopCategory.SKIN,
            priceCoins = 100,
          )
          items = listOf(newItem) + items
          selectedId = newItem.id
          onUpdateShopConfig(shopConfig.copy(virtualItems = items))
        },
        colors = ButtonDefaults.buttonColors(containerColor = TrapCyan, contentColor = TrapObsidian),
        modifier = Modifier.fillMaxWidth().height(42.dp),
      ) {
        Icon(Icons.Default.Add, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("ADD SHOP ITEM", style = MaterialTheme.typography.labelSmall)
      }

      LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
        items(items, key = { it.id }) { item ->
          Card(
            colors = CardDefaults.cardColors(containerColor = if (item.id == selectedId) TrapAmber else TrapCharcoal),
            onClick = { selectedId = item.id },
          ) {
            Row(modifier = Modifier.padding(10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(item.name, color = if (item.id == selectedId) TrapObsidian else TrapCream, maxLines = 1)
              Text("${item.priceCoins}c", color = if (item.id == selectedId) TrapObsidian else TrapGold)
            }
          }
        }
      }
    }

    val current = items.firstOrNull { it.id == selectedId }
    Card(colors = CardDefaults.cardColors(containerColor = TrapCharcoal), modifier = Modifier.weight(0.62f).fillMaxHeight()) {
      if (current != null) {
        var draft by remember(current) { mutableStateOf(current) }
        Column(modifier = Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("EDIT ITEM: ${draft.id}", style = MaterialTheme.typography.titleLarge, color = TrapAmber)
          OutlinedTextField(value = draft.name, onValueChange = { draft = draft.copy(name = it) }, label = { Text("Item Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = draft.description, onValueChange = { draft = draft.copy(description = it) }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = draft.priceCoins.toString(),
              onValueChange = { draft = draft.copy(priceCoins = it.toIntOrNull() ?: 0) },
              label = { Text("Price (Coins)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(value = draft.previewHex, onValueChange = { draft = draft.copy(previewHex = it) }, label = { Text("Primary Hex") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = draft.secondaryHex, onValueChange = { draft = draft.copy(secondaryHex = it) }, label = { Text("Accent Hex") }, singleLine = true, modifier = Modifier.weight(1f))
          }
          Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ShopCategory.entries.forEach { cat ->
              FilterChip(selected = draft.category == cat, onClick = { draft = draft.copy(category = cat) }, label = { Text(cat.label) })
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Switch(checked = draft.available, onCheckedChange = { draft = draft.copy(available = it) })
              Spacer(Modifier.width(6.dp))
              Text("Available", color = TrapCream)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Switch(checked = draft.featured, onCheckedChange = { draft = draft.copy(featured = it) })
              Spacer(Modifier.width(6.dp))
              Text("Featured", color = TrapCream)
            }
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
            OutlinedButton(onClick = {
              items = items.filterNot { it.id == draft.id }
              selectedId = items.firstOrNull()?.id
              onUpdateShopConfig(shopConfig.copy(virtualItems = items))
            }) { Text("REMOVE", color = TrapCrimson) }
            Button(
              onClick = {
                items = items.map { if (it.id == draft.id) draft else it }
                onUpdateShopConfig(shopConfig.copy(virtualItems = items))
              },
              colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
              modifier = Modifier.testTag("shop_editor_save"),
            ) { Text("SAVE ITEM") }
          }
        }
      }
    }
  }
}

// Section 11: Configuration Manager (JSON inspect, Manual Save, Import/Export SAF, Reset Defaults)
@Composable
fun ConfigurationManagerSection(
  developerConfig: DeveloperConfig,
  onManualSave: () -> Unit,
  onExportJson: (includePlayerSave: Boolean) -> String,
  onImportJson: (String) -> Unit,
  onResetAllDefaults: () -> Unit,
) {
  val context = LocalContext.current
  var previewJson by remember(developerConfig) { mutableStateOf(onExportJson(false)) }
  var confirmReset by remember { mutableStateOf(false) }

  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
      uri?.let {
        runCatching {
          context.contentResolver.openOutputStream(it)?.bufferedWriter()?.use { w -> w.write(previewJson) }
        }
      }
    }

  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      uri?.let {
        runCatching {
          val text = context.contentResolver.openInputStream(it)?.bufferedReader()?.readText()
          if (text != null) onImportJson(text)
        }
      }
    }

  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Button(onClick = onManualSave, colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian)) {
        Text("MANUAL SAVE ALL")
      }
      Button(onClick = {
        previewJson = onExportJson(false)
        exportLauncher.launch("trapcraft_dev_config.json")
      }) { Text("EXPORT CONFIG JSON") }
      Button(onClick = {
        previewJson = onExportJson(true)
        exportLauncher.launch("trapcraft_full_bundle.json")
      }) { Text("EXPORT FULL BUNDLE") }
      OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) }) {
        Text("IMPORT JSON", color = TrapCyan)
      }
      OutlinedButton(onClick = { confirmReset = true }) {
        Text("RESET DEV DEFAULTS", color = TrapCrimson)
      }
    }

    Card(colors = CardDefaults.cardColors(containerColor = TrapObsidian), modifier = Modifier.weight(1f).fillMaxWidth().border(1.dp, TrapSlate, RoundedCornerShape(10.dp))) {
      Text(
        text = previewJson.take(4500) + if (previewJson.length > 4500) "\n... (${previewJson.length} chars total)" else "",
        style = MaterialTheme.typography.labelSmall,
        color = TrapCream.copy(alpha = 0.85f),
        modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
      )
    }
  }

  if (confirmReset) {
    AlertDialog(
      onDismissRequest = { confirmReset = false },
      title = { Text("Reset All Developer Configurations?") },
      text = { Text("Restores levels, assets, UI, controls, physics, and shop to defaults. Player save progress is preserved.") },
      confirmButton = {
        Button(onClick = { confirmReset = false; onResetAllDefaults() }, colors = ButtonDefaults.buttonColors(containerColor = TrapCrimson)) {
          Text("RESET ALL")
        }
      },
      dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("CANCEL") } },
    )
  }
}

// Section 12: Backup and Restore
@Composable
fun BackupRestoreSection(
  backups: List<ConfigBackupEntry>,
  onCreateBackup: (String) -> Unit,
  onRestoreBackup: (String) -> Unit,
  onDeleteBackup: (String) -> Unit,
) {
  var label by remember { mutableStateOf("") }
  val fmt = remember { SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault()) }

  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
      OutlinedTextField(
        value = label,
        onValueChange = { label = it },
        label = { Text("Backup Snapshot Name") },
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
      Button(
        onClick = {
          onCreateBackup(label.ifBlank { "Snapshot ${backups.size + 1}" })
          label = ""
        },
        colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
        modifier = Modifier.height(52.dp).testTag("create_backup_button"),
      ) { Text("CREATE BACKUP", style = MaterialTheme.typography.labelLarge) }
    }

    if (backups.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("No snapshots yet. Create a backup before major edits.", color = TrapCream.copy(alpha = 0.7f))
      }
    } else {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        items(backups, key = { it.id }) { bk ->
          Card(colors = CardDefaults.cardColors(containerColor = TrapCharcoal)) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(bk.label, style = MaterialTheme.typography.titleMedium, color = TrapCream)
                Text("Saved: ${fmt.format(Date(bk.createdAtMs))} · ${bk.developerConfig.levels.size} levels", style = MaterialTheme.typography.labelSmall, color = TrapAmber)
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { onRestoreBackup(bk.id) },
                  colors = ButtonDefaults.buttonColors(containerColor = TrapCyan, contentColor = TrapObsidian),
                ) { Text("RESTORE", style = MaterialTheme.typography.labelSmall) }
                IconButton(onClick = { onDeleteBackup(bk.id) }) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete backup", tint = TrapCrimson)
                }
              }
            }
          }
        }
      }
    }
  }
}
