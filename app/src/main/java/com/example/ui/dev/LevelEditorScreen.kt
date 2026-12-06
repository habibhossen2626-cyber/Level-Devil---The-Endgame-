package com.example.ui.dev

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

private sealed interface EditorSelection {
  data class Block(val id: String) : EditorSelection
  data class Trap(val id: String) : EditorSelection
  data class Coin(val id: String) : EditorSelection
  data class Checkpoint(val id: String) : EditorSelection
  data object Spawn : EditorSelection
  data object Exit : EditorSelection
}

@Composable
fun VisualLevelEditor(
  levels: List<LevelConfig>,
  initialLevelNumber: Int,
  onSaveLevel: (LevelConfig) -> Unit,
  onDuplicateLevelTo: (Int, Int) -> Unit,
  onResetLevel: (Int) -> Unit,
  onTestLevel: (LevelConfig) -> Unit,
) {
  var selectedLevelNum by remember(initialLevelNumber) { mutableIntStateOf(initialLevelNumber) }
  val sourceLevel = levels.firstOrNull { it.number == selectedLevelNum } ?: levels.first()
  var draft by remember(selectedLevelNum, sourceLevel) { mutableStateOf(sourceLevel) }

  val undoStack = remember(selectedLevelNum) { mutableStateListOf<LevelConfig>() }
  val redoStack = remember(selectedLevelNum) { mutableStateListOf<LevelConfig>() }
  var selection by remember(selectedLevelNum) { mutableStateOf<EditorSelection?>(null) }
  var clipboardBlock by remember { mutableStateOf<LevelBlock?>(null) }
  var clipboardTrap by remember { mutableStateOf<TrapConfig?>(null) }

  var snapToGrid by remember { mutableStateOf(true) }
  var zoom by remember { mutableFloatStateOf(1f) }
  var panOffset by remember { mutableStateOf(Offset.Zero) }
  var panMode by remember { mutableStateOf(false) }
  var duplicateTargetNum by remember { mutableIntStateOf((selectedLevelNum % 20) + 1) }
  var showDuplicateDialog by remember { mutableStateOf(false) }

  fun pushChange(next: LevelConfig) {
    undoStack.add(draft)
    if (undoStack.size > 25) undoStack.removeAt(0)
    redoStack.clear()
    draft = next
  }

  fun snap(v: Float): Float = if (snapToGrid) (v / 20f).roundToInt() * 20f else v

  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    // Top Toolbar
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Level Selector Dropdown / Stepper
      Surface(color = TrapCharcoal, shape = RoundedCornerShape(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = {
            selectedLevelNum = if (selectedLevelNum <= 1) 20 else selectedLevelNum - 1
          }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous level", tint = TrapCream)
          }
          Text("LVL ${draft.number}: ${draft.name}", style = MaterialTheme.typography.labelLarge, color = TrapAmber)
          IconButton(onClick = {
            selectedLevelNum = if (selectedLevelNum >= 20) 1 else selectedLevelNum + 1
          }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Next level", tint = TrapCream)
          }
        }
      }

      IconButton(
        enabled = undoStack.isNotEmpty(),
        onClick = {
          if (undoStack.isNotEmpty()) {
            redoStack.add(draft)
            draft = undoStack.removeAt(undoStack.lastIndex)
          }
        },
        modifier = Modifier.size(42.dp).testTag("level_editor_undo"),
      ) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = TrapCream) }

      IconButton(
        enabled = redoStack.isNotEmpty(),
        onClick = {
          if (redoStack.isNotEmpty()) {
            undoStack.add(draft)
            draft = redoStack.removeAt(redoStack.lastIndex)
          }
        },
        modifier = Modifier.size(42.dp).testTag("level_editor_redo"),
      ) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = TrapCream) }

      FilterChip(selected = snapToGrid, onClick = { snapToGrid = !snapToGrid }, label = { Text("Grid 20px") })
      FilterChip(selected = panMode, onClick = { panMode = !panMode }, label = { Text(if (panMode) "Pan Mode" else "Drag Objects") })

      IconButton(onClick = { zoom = (zoom - 0.2f).coerceAtLeast(0.6f) }, modifier = Modifier.size(38.dp)) {
        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = TrapCream)
      }
      Text("${(zoom * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TrapCream)
      IconButton(onClick = { zoom = (zoom + 0.2f).coerceAtMost(2.2f) }, modifier = Modifier.size(38.dp)) {
        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = TrapCream)
      }
      TextButton(onClick = { zoom = 1f; panOffset = Offset.Zero }) { Text("Reset View", color = TrapCream) }

      Button(
        onClick = {
          onSaveLevel(draft)
          onTestLevel(draft)
        },
        colors = ButtonDefaults.buttonColors(containerColor = TrapCyan, contentColor = TrapObsidian),
        modifier = Modifier.height(42.dp).testTag("level_editor_test_button"),
      ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("TEST LEVEL", style = MaterialTheme.typography.labelLarge)
      }

      Button(
        onClick = { onSaveLevel(draft) },
        colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
        modifier = Modifier.height(42.dp).testTag("level_editor_save_button"),
      ) {
        Text("SAVE & PUBLISH", style = MaterialTheme.typography.labelLarge)
      }

      OutlinedButton(onClick = { showDuplicateDialog = true }, modifier = Modifier.height(42.dp)) {
        Text("DUPLICATE", style = MaterialTheme.typography.labelSmall, color = TrapCream)
      }
      OutlinedButton(onClick = { onResetLevel(draft.number) }, modifier = Modifier.height(42.dp)) {
        Text("RESET", style = MaterialTheme.typography.labelSmall, color = TrapCrimson)
      }
    }

    // Object Creation Strip
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      val uid = { UUID.randomUUID().toString().take(6) }
      AddChip("+ Platform") {
        val b = LevelBlock("blk_${uid()}", BlockKind.SOLID, 540f, 360f, 140f, 28f)
        pushChange(draft.copy(blocks = draft.blocks + b))
        selection = EditorSelection.Block(b.id)
      }
      AddChip("+ Falling") {
        val b = LevelBlock("fall_${uid()}", BlockKind.FALLING_FLOOR, 540f, 400f, 120f, 28f, triggerType = TriggerType.PRESSURE)
        pushChange(draft.copy(blocks = draft.blocks + b))
        selection = EditorSelection.Block(b.id)
      }
      AddChip("+ Dashed") {
        val b = LevelBlock("dash_${uid()}", BlockKind.DISAPPEARING_DASHED, 540f, 320f, 130f, 18f)
        pushChange(draft.copy(blocks = draft.blocks + b))
        selection = EditorSelection.Block(b.id)
      }
      AddChip("+ Moving Plat") {
        val b = LevelBlock("mov_${uid()}", BlockKind.MOVING_PLATFORM, 500f, 340f, 120f, 24f, moveRange = 140f)
        pushChange(draft.copy(blocks = draft.blocks + b))
        selection = EditorSelection.Block(b.id)
      }
      AddChip("+ Sudden Wall") {
        val b = LevelBlock("wall_${uid()}", BlockKind.SUDDEN_WALL, 600f, 200f, 36f, 160f, triggerType = TriggerType.PROXIMITY, moveDirX = 0f, moveDirY = 1f, moveRange = 160f)
        pushChange(draft.copy(blocks = draft.blocks + b))
        selection = EditorSelection.Block(b.id)
      }
      AddChip("+ Fake Floor") {
        val b = LevelBlock("fake_${uid()}", BlockKind.FAKE_SAFE_PATH, 540f, 520f, 120f, 32f)
        pushChange(draft.copy(blocks = draft.blocks + b))
        selection = EditorSelection.Block(b.id)
      }
      AddChip("+ Gravity Zone") {
        val b = LevelBlock("grav_${uid()}", BlockKind.GRAVITY_ZONE, 520f, 220f, 160f, 240f, gravityMultiplier = -1f)
        pushChange(draft.copy(blocks = draft.blocks + b))
        selection = EditorSelection.Block(b.id)
      }
      AddChip("+ Spike") {
        val t = TrapConfig("spk_${uid()}", TrapKind.STATIC_SPIKE, 600f, 556f, 48f, 24f)
        pushChange(draft.copy(traps = draft.traps + t))
        selection = EditorSelection.Trap(t.id)
      }
      AddChip("+ Hidden Spike") {
        val t = TrapConfig("hid_${uid()}", TrapKind.HIDDEN_SPIKE, 600f, 556f, 48f, 24f, triggerType = TriggerType.PROXIMITY, visibleInitially = false)
        pushChange(draft.copy(traps = draft.traps + t))
        selection = EditorSelection.Trap(t.id)
      }
      AddChip("+ Moving Saw") {
        val t = TrapConfig("saw_${uid()}", TrapKind.MOVING_SAW, 600f, 340f, 42f, 42f, triggerType = TriggerType.TIMER, moveRange = 140f)
        pushChange(draft.copy(traps = draft.traps + t))
        selection = EditorSelection.Trap(t.id)
      }
      AddChip("+ Cannon") {
        val t = TrapConfig("can_${uid()}", TrapKind.PROJECTILE_CANNON, 1140f, 480f, 38f, 30f, SpikeDirection.LEFT, TriggerType.TIMER)
        pushChange(draft.copy(traps = draft.traps + t))
        selection = EditorSelection.Trap(t.id)
      }
      AddChip("+ Coin") {
        val c = CoinPickup("coin_${uid()}", 640f, 360f, 10)
        pushChange(draft.copy(coins = draft.coins + c))
        selection = EditorSelection.Coin(c.id)
      }
      AddChip("+ Checkpoint") {
        val cp = CheckpointData("cp_${uid()}", 620f, 536f)
        pushChange(draft.copy(checkpoints = draft.checkpoints + cp))
        selection = EditorSelection.Checkpoint(cp.id)
      }
    }

    // Main Split: Left Interactive Canvas, Right Property Inspector
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      BoxWithConstraints(
        modifier = Modifier
          .weight(0.62f)
          .fillMaxHeight()
          .clip(RoundedCornerShape(12.dp))
          .background(Color(0xFF0E0E11))
          .border(2.dp, TrapAmber, RoundedCornerShape(12.dp)),
      ) {
        val viewW = constraints.maxWidth.toFloat()
        val viewH = constraints.maxHeight.toFloat()
        val baseScale = min(viewW / draft.worldWidth, viewH / draft.worldHeight)
        val totalScale = baseScale * zoom
        val originX = (viewW - draft.worldWidth * totalScale) * 0.5f + panOffset.x
        val originY = (viewH - draft.worldHeight * totalScale) * 0.5f + panOffset.y

        fun screenToWorld(pos: Offset): Offset =
          Offset((pos.x - originX) / totalScale, (pos.y - originY) / totalScale)

        Canvas(
          modifier = Modifier
            .fillMaxSize()
            .pointerInput(draft, zoom, panOffset, panMode, snapToGrid) {
              detectTapGestures { tap ->
                val w = screenToWorld(tap)
                selection = hitTestSelection(draft, w.x, w.y)
              }
            }
            .pointerInput(draft, zoom, panOffset, panMode, snapToGrid, selection) {
              detectDragGestures(
                onDragStart = { start ->
                  if (!panMode) {
                    val w = screenToWorld(start)
                    selection = hitTestSelection(draft, w.x, w.y) ?: selection
                    undoStack.add(draft)
                  }
                },
                onDrag = { change, dragAmount ->
                  change.consume()
                  if (panMode) {
                    panOffset += dragAmount
                  } else {
                    val dx = dragAmount.x / totalScale
                    val dy = dragAmount.y / totalScale
                    draft = moveSelected(draft, selection, dx, dy)
                  }
                },
                onDragEnd = {
                  if (!panMode && snapToGrid) {
                    draft = snapSelected(draft, selection, ::snap)
                  }
                },
              )
            }
        ) {
          val bg = parseHexColor(draft.palette.backgroundHex)
          val solid = parseHexColor(draft.palette.solidHex)
          val spike = parseHexColor(draft.palette.spikeHex)

          withTransform({
            translate(originX, originY)
            scale(totalScale, totalScale, Offset.Zero)
          }) {
            drawRect(bg, Offset.Zero, Size(draft.worldWidth, draft.worldHeight))

            if (snapToGrid) {
              var gx = 0f
              while (gx <= draft.worldWidth) {
                drawLine(Color(0x1EFFFFFF), Offset(gx, 0f), Offset(gx, draft.worldHeight), 1f)
                gx += 40f
              }
              var gy = 0f
              while (gy <= draft.worldHeight) {
                drawLine(Color(0x1EFFFFFF), Offset(0f, gy), Offset(draft.worldWidth, gy), 1f)
                gy += 40f
              }
            }

            // Blocks
            for (b in draft.blocks) {
              val col = b.colorHex?.let { parseHexColor(it) } ?: solid
              val sel = (selection as? EditorSelection.Block)?.id == b.id
              when (b.kind) {
                BlockKind.GRAVITY_ZONE -> {
                  drawRect(Color(0x3334D1BF), Offset(b.x, b.y), Size(b.width, b.height))
                  drawRect(Color(0xFF34D1BF), Offset(b.x, b.y), Size(b.width, b.height), style = Stroke(2f))
                }
                BlockKind.DISAPPEARING_DASHED -> {
                  drawRect(col.copy(alpha = 0.55f), Offset(b.x, b.y), Size(b.width, b.height), style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))))
                }
                else -> {
                  drawRect(col, Offset(b.x, b.y), Size(b.width, b.height))
                }
              }
              if (sel) {
                drawRect(TrapAmber, Offset(b.x - 2f, b.y - 2f), Size(b.width + 4f, b.height + 4f), style = Stroke(3f))
              }
            }

            // Traps
            for (t in draft.traps) {
              val col = t.colorHex?.let { parseHexColor(it) } ?: spike
              val alpha = if (t.kind == TrapKind.HIDDEN_SPIKE) 0.55f else 1f
              drawRect(col.copy(alpha = alpha), Offset(t.x, t.y), Size(t.width, t.height))
              if ((selection as? EditorSelection.Trap)?.id == t.id) {
                drawRect(TrapCyan, Offset(t.x - 2f, t.y - 2f), Size(t.width + 4f, t.height + 4f), style = Stroke(3f))
              }
            }

            // Coins
            for (c in draft.coins) {
              drawCircle(TrapGold, 11f, Offset(c.x, c.y))
              if ((selection as? EditorSelection.Coin)?.id == c.id) {
                drawCircle(Color.White, 15f, Offset(c.x, c.y), style = Stroke(2.5f))
              }
            }

            // Checkpoints
            for (cp in draft.checkpoints) {
              drawRect(TrapAmber, Offset(cp.x, cp.y), Size(cp.width, cp.height))
              if ((selection as? EditorSelection.Checkpoint)?.id == cp.id) {
                drawRect(Color.White, Offset(cp.x - 2f, cp.y - 2f), Size(cp.width + 4f, cp.height + 4f), style = Stroke(2.5f))
              }
            }

            // Spawn & Exit
            drawRect(Color(0xFF111111), Offset(draft.spawnX, draft.spawnY), Size(28f, 38f))
            if (selection == EditorSelection.Spawn) {
              drawRect(TrapCyan, Offset(draft.spawnX - 3f, draft.spawnY - 3f), Size(34f, 44f), style = Stroke(3f))
            }
            drawRect(parseHexColor(draft.palette.doorInnerHex), Offset(draft.exitX, draft.exitY), Size(draft.exitWidth, draft.exitHeight))
            drawRect(parseHexColor(draft.palette.doorFrameHex), Offset(draft.exitX, draft.exitY), Size(draft.exitWidth, draft.exitHeight), style = Stroke(4f))
            if (selection == EditorSelection.Exit) {
              drawRect(TrapAmber, Offset(draft.exitX - 3f, draft.exitY - 3f), Size(draft.exitWidth + 6f, draft.exitHeight + 6f), style = Stroke(3f))
            }
          }
        }
      }

      // Property Inspector Panel
      Card(
        colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(0.38f).fillMaxHeight(),
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("PROPERTY INSPECTOR", style = MaterialTheme.typography.titleMedium, color = TrapAmber)

          when (val sel = selection) {
            null -> {
              Text("Tap any object on canvas to edit, or edit level metadata:", style = MaterialTheme.typography.bodyMedium, color = TrapCream.copy(alpha = 0.75f))
              OutlinedTextField(
                value = draft.name,
                onValueChange = { draft = draft.copy(name = it) },
                label = { Text("Level Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              OutlinedTextField(
                value = draft.coinReward.toString(),
                onValueChange = { draft = draft.copy(coinReward = it.toIntOrNull() ?: 25) },
                label = { Text("Completion Coin Reward") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              OutlinedTextField(
                value = draft.palette.backgroundHex,
                onValueChange = { draft = draft.copy(palette = draft.palette.copy(backgroundHex = it)) },
                label = { Text("Background Hex") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              OutlinedTextField(
                value = draft.palette.solidHex,
                onValueChange = { draft = draft.copy(palette = draft.palette.copy(solidHex = it)) },
                label = { Text("Platform Hex") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              if (clipboardBlock != null || clipboardTrap != null) {
                Button(
                  onClick = {
                    val idSuffix = UUID.randomUUID().toString().take(5)
                    clipboardBlock?.let { cb ->
                      val pasted = cb.copy(id = "blk_$idSuffix", x = cb.x + 30f, y = cb.y - 20f)
                      pushChange(draft.copy(blocks = draft.blocks + pasted))
                      selection = EditorSelection.Block(pasted.id)
                    }
                    clipboardTrap?.let { ct ->
                      val pasted = ct.copy(id = "trp_$idSuffix", x = ct.x + 30f, y = ct.y - 20f)
                      pushChange(draft.copy(traps = draft.traps + pasted))
                      selection = EditorSelection.Trap(pasted.id)
                    }
                  },
                  modifier = Modifier.fillMaxWidth(),
                ) { Text("PASTE COPIED OBJECT") }
              }
            }

            is EditorSelection.Block -> {
              val block = draft.blocks.firstOrNull { it.id == sel.id }
              if (block != null) {
                Text("Block: ${block.kind.name}", style = MaterialTheme.typography.labelLarge, color = TrapCyan)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Button(onClick = {
                    clipboardBlock = block
                    clipboardTrap = null
                  }, modifier = Modifier.weight(1f)) { Text("COPY", style = MaterialTheme.typography.labelSmall) }
                  Button(onClick = {
                    val dup = block.copy(id = "blk_${UUID.randomUUID().toString().take(5)}", x = block.x + 30f, y = block.y - 30f)
                    pushChange(draft.copy(blocks = draft.blocks + dup))
                    selection = EditorSelection.Block(dup.id)
                  }, modifier = Modifier.weight(1f)) { Text("DUP", style = MaterialTheme.typography.labelSmall) }
                  Button(
                    onClick = {
                      pushChange(draft.copy(blocks = draft.blocks.filterNot { it.id == block.id }))
                      selection = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TrapCrimson),
                    modifier = Modifier.weight(1f),
                  ) { Text("DEL", style = MaterialTheme.typography.labelSmall) }
                }

                LabeledSlider("Width: ${block.width.toInt()}", block.width, 16f..600f) { v ->
                  draft = draft.copy(blocks = draft.blocks.map { if (it.id == block.id) it.copy(width = v) else it })
                }
                LabeledSlider("Height: ${block.height.toInt()}", block.height, 12f..400f) { v ->
                  draft = draft.copy(blocks = draft.blocks.map { if (it.id == block.id) it.copy(height = v) else it })
                }
                if (block.kind == BlockKind.MOVING_PLATFORM || block.kind == BlockKind.SUDDEN_WALL) {
                  LabeledSlider("Move Speed: ${block.moveSpeed.toInt()}", block.moveSpeed, 40f..650f) { v ->
                    draft = draft.copy(blocks = draft.blocks.map { if (it.id == block.id) it.copy(moveSpeed = v) else it })
                  }
                  LabeledSlider("Move Range: ${block.moveRange.toInt()}", block.moveRange, 20f..400f) { v ->
                    draft = draft.copy(blocks = draft.blocks.map { if (it.id == block.id) it.copy(moveRange = v) else it })
                  }
                }
                OutlinedTextField(
                  value = block.colorHex ?: "",
                  onValueChange = { c ->
                    draft = draft.copy(blocks = draft.blocks.map { if (it.id == block.id) it.copy(colorHex = c.ifBlank { null }) else it })
                  },
                  label = { Text("Override Color Hex (blank = palette)") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }

            is EditorSelection.Trap -> {
              val trap = draft.traps.firstOrNull { it.id == sel.id }
              if (trap != null) {
                Text("Trap: ${trap.kind.name}", style = MaterialTheme.typography.labelLarge, color = TrapCrimson)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Button(onClick = {
                    clipboardTrap = trap
                    clipboardBlock = null
                  }, modifier = Modifier.weight(1f)) { Text("COPY", style = MaterialTheme.typography.labelSmall) }
                  Button(onClick = {
                    val dup = trap.copy(id = "trp_${UUID.randomUUID().toString().take(5)}", x = trap.x + 30f)
                    pushChange(draft.copy(traps = draft.traps + dup))
                    selection = EditorSelection.Trap(dup.id)
                  }, modifier = Modifier.weight(1f)) { Text("DUP", style = MaterialTheme.typography.labelSmall) }
                  Button(
                    onClick = {
                      pushChange(draft.copy(traps = draft.traps.filterNot { it.id == trap.id }))
                      selection = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TrapCrimson),
                    modifier = Modifier.weight(1f),
                  ) { Text("DEL", style = MaterialTheme.typography.labelSmall) }
                }

                LabeledSlider("Width: ${trap.width.toInt()}", trap.width, 16f..300f) { v ->
                  draft = draft.copy(traps = draft.traps.map { if (it.id == trap.id) it.copy(width = v) else it })
                }
                LabeledSlider("Height: ${trap.height.toInt()}", trap.height, 16f..240f) { v ->
                  draft = draft.copy(traps = draft.traps.map { if (it.id == trap.id) it.copy(height = v) else it })
                }
                LabeledSlider("Delay: ${trap.activationDelayMs}ms", trap.activationDelayMs.toFloat(), 0f..1000f) { v ->
                  draft = draft.copy(traps = draft.traps.map { if (it.id == trap.id) it.copy(activationDelayMs = v.toInt()) else it })
                }
                LabeledSlider("Distance: ${trap.activationDistance.toInt()}px", trap.activationDistance, 40f..320f) { v ->
                  draft = draft.copy(traps = draft.traps.map { if (it.id == trap.id) it.copy(activationDistance = v) else it })
                }
                LabeledSlider("Speed: ${trap.moveSpeed.toInt()}", trap.moveSpeed, 50f..480f) { v ->
                  draft = draft.copy(traps = draft.traps.map { if (it.id == trap.id) it.copy(moveSpeed = v) else it })
                }
                Text("Trigger Type", style = MaterialTheme.typography.labelSmall, color = TrapAmber)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  TriggerType.entries.forEach { tt ->
                    FilterChip(
                      selected = trap.triggerType == tt,
                      onClick = { draft = draft.copy(traps = draft.traps.map { if (it.id == trap.id) it.copy(triggerType = tt) else it }) },
                      label = { Text(tt.name, style = MaterialTheme.typography.labelSmall) },
                    )
                  }
                }
                Text("Direction", style = MaterialTheme.typography.labelSmall, color = TrapAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  SpikeDirection.entries.forEach { dir ->
                    FilterChip(
                      selected = trap.direction == dir,
                      onClick = { draft = draft.copy(traps = draft.traps.map { if (it.id == trap.id) it.copy(direction = dir) else it }) },
                      label = { Text(dir.name, style = MaterialTheme.typography.labelSmall) },
                    )
                  }
                }
              }
            }

            is EditorSelection.Coin -> {
              val c = draft.coins.firstOrNull { it.id == sel.id }
              if (c != null) {
                Text("Coin Pickup", style = MaterialTheme.typography.labelLarge, color = TrapGold)
                LabeledSlider("Value: ${c.value}", c.value.toFloat(), 5f..100f) { v ->
                  draft = draft.copy(coins = draft.coins.map { if (it.id == c.id) it.copy(value = v.toInt()) else it })
                }
                Button(
                  onClick = {
                    pushChange(draft.copy(coins = draft.coins.filterNot { it.id == c.id }))
                    selection = null
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = TrapCrimson),
                ) { Text("DELETE COIN") }
              }
            }

            is EditorSelection.Checkpoint -> {
              val cp = draft.checkpoints.firstOrNull { it.id == sel.id }
              if (cp != null) {
                Text("Checkpoint (${cp.x.toInt()}, ${cp.y.toInt()})", color = TrapAmber)
                Button(
                  onClick = {
                    pushChange(draft.copy(checkpoints = draft.checkpoints.filterNot { it.id == cp.id }))
                    selection = null
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = TrapCrimson),
                ) { Text("DELETE CHECKPOINT") }
              }
            }

            EditorSelection.Spawn -> Text("Player Spawn: (${draft.spawnX.toInt()}, ${draft.spawnY.toInt()}) — Drag on canvas to reposition.", color = TrapCyan)
            EditorSelection.Exit -> Text("Exit Door: (${draft.exitX.toInt()}, ${draft.exitY.toInt()}) — Drag on canvas to reposition.", color = TrapAmber)
          }
        }
      }
    }
  }

  if (showDuplicateDialog) {
    AlertDialog(
      onDismissRequest = { showDuplicateDialog = false },
      containerColor = TrapCharcoal,
      title = { Text("Duplicate Level ${draft.number} Into:", color = TrapAmber) },
      text = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          IconButton(onClick = { duplicateTargetNum = if (duplicateTargetNum <= 1) 20 else duplicateTargetNum - 1 }) {
            Icon(Icons.Default.Remove, contentDescription = null, tint = TrapCream)
          }
          Text("Level $duplicateTargetNum", style = MaterialTheme.typography.headlineMedium, color = TrapCream)
          IconButton(onClick = { duplicateTargetNum = if (duplicateTargetNum >= 20) 1 else duplicateTargetNum + 1 }) {
            Icon(Icons.Default.Add, contentDescription = null, tint = TrapCream)
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          onDuplicateLevelTo(draft.number, duplicateTargetNum)
          showDuplicateDialog = false
          selectedLevelNum = duplicateTargetNum
        }) { Text("COPY LAYOUT") }
      },
      dismissButton = { TextButton(onClick = { showDuplicateDialog = false }) { Text("CANCEL") } },
    )
  }
}

@Composable
private fun AddChip(label: String, onClick: () -> Unit) {
  AssistChip(onClick = onClick, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
}

private fun hitTestSelection(level: LevelConfig, wx: Float, wy: Float): EditorSelection? {
  if (wx in level.spawnX..(level.spawnX + 32f) && wy in level.spawnY..(level.spawnY + 42f)) {
    return EditorSelection.Spawn
  }
  if (wx in level.exitX..(level.exitX + level.exitWidth) && wy in level.exitY..(level.exitY + level.exitHeight)) {
    return EditorSelection.Exit
  }
  level.coins.firstOrNull { wx in (it.x - 16f)..(it.x + 16f) && wy in (it.y - 16f)..(it.y + 16f) }?.let {
    return EditorSelection.Coin(it.id)
  }
  level.checkpoints.firstOrNull { wx in it.x..(it.x + it.width) && wy in it.y..(it.y + it.height) }?.let {
    return EditorSelection.Checkpoint(it.id)
  }
  level.traps.lastOrNull { wx in it.x..(it.x + it.width) && wy in it.y..(it.y + it.height) }?.let {
    return EditorSelection.Trap(it.id)
  }
  level.blocks.lastOrNull { wx in it.x..(it.x + it.width) && wy in it.y..(it.y + it.height) }?.let {
    return EditorSelection.Block(it.id)
  }
  return null
}

private fun moveSelected(level: LevelConfig, sel: EditorSelection?, dx: Float, dy: Float): LevelConfig =
  when (sel) {
    is EditorSelection.Block -> level.copy(blocks = level.blocks.map { if (it.id == sel.id) it.copy(x = it.x + dx, y = it.y + dy) else it })
    is EditorSelection.Trap -> level.copy(traps = level.traps.map { if (it.id == sel.id) it.copy(x = it.x + dx, y = it.y + dy) else it })
    is EditorSelection.Coin -> level.copy(coins = level.coins.map { if (it.id == sel.id) it.copy(x = it.x + dx, y = it.y + dy) else it })
    is EditorSelection.Checkpoint -> level.copy(checkpoints = level.checkpoints.map { if (it.id == sel.id) it.copy(x = it.x + dx, y = it.y + dy) else it })
    EditorSelection.Spawn -> level.copy(spawnX = level.spawnX + dx, spawnY = level.spawnY + dy)
    EditorSelection.Exit -> level.copy(exitX = level.exitX + dx, exitY = level.exitY + dy)
    null -> level
  }

private fun snapSelected(level: LevelConfig, sel: EditorSelection?, snap: (Float) -> Float): LevelConfig =
  when (sel) {
    is EditorSelection.Block -> level.copy(blocks = level.blocks.map { if (it.id == sel.id) it.copy(x = snap(it.x), y = snap(it.y)) else it })
    is EditorSelection.Trap -> level.copy(traps = level.traps.map { if (it.id == sel.id) it.copy(x = snap(it.x), y = snap(it.y)) else it })
    is EditorSelection.Coin -> level.copy(coins = level.coins.map { if (it.id == sel.id) it.copy(x = snap(it.x), y = snap(it.y)) else it })
    is EditorSelection.Checkpoint -> level.copy(checkpoints = level.checkpoints.map { if (it.id == sel.id) it.copy(x = snap(it.x), y = snap(it.y)) else it })
    EditorSelection.Spawn -> level.copy(spawnX = snap(level.spawnX), spawnY = snap(level.spawnY))
    EditorSelection.Exit -> level.copy(exitX = snap(level.exitX), exitY = snap(level.exitY))
    null -> level
  }
