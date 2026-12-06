package com.example.ui.game

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.engine.EngineSoundEvent
import com.example.engine.GameSimulation
import com.example.engine.PlayerInput
import com.example.engine.SimulationOutcome
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.LevelCompletionSummary
import java.io.File
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.isActive

@Composable
fun GameplayScreen(
  level: LevelConfig,
  developerConfig: DeveloperConfig,
  playerSave: PlayerSaveData,
  soundEngine: SoundEngine,
  isTestMode: Boolean,
  onDeathRecorded: () -> Unit,
  onLevelCompleted: (timeMs: Long, deaths: Int, pickupCoins: Int) -> LevelCompletionSummary,
  onNextLevel: (Int) -> Unit,
  onExitToMenu: () -> Unit,
) {
  val effectiveLayout =
    playerSave.playerSettings.controlLayoutOverride ?: developerConfig.controls.layoutMode
  val controls = remember(developerConfig.controls, effectiveLayout) {
    if (effectiveLayout == ControlLayoutMode.LEFT_HANDED) {
      developerConfig.controls.copy(
        layoutMode = ControlLayoutMode.LEFT_HANDED,
        leftButton = developerConfig.controls.leftButton.copy(xFraction = 0.75f),
        rightButton = developerConfig.controls.rightButton.copy(xFraction = 0.88f),
        jumpButton = developerConfig.controls.jumpButton.copy(xFraction = 0.12f),
      )
    } else if (effectiveLayout == ControlLayoutMode.JOYSTICK) {
      developerConfig.controls.copy(
        layoutMode = ControlLayoutMode.JOYSTICK,
        joystick = developerConfig.controls.joystick.copy(enabled = true),
      )
    } else {
      developerConfig.controls
    }
  }

  val equippedColorHex =
    developerConfig.shop.virtualItems
      .firstOrNull { it.id == playerSave.equippedColorId }
      ?.previewHex ?: developerConfig.character.primaryColorHex

  val simulation =
    remember(
      level,
      developerConfig.physics,
      developerConfig.character,
      developerConfig.gameSettings.difficultyMultiplier,
      equippedColorHex,
      playerSave.equippedDeathEffectId,
    ) {
      GameSimulation(
        level = level,
        physics = developerConfig.physics,
        character = developerConfig.character,
        difficultyMultiplier = developerConfig.gameSettings.difficultyMultiplier,
        playerColorHex = equippedColorHex,
        deathEffectId = playerSave.equippedDeathEffectId,
      )
    }

  var paused by remember { mutableStateOf(false) }
  var completionSummary by remember(level.id) { mutableStateOf<LevelCompletionSummary?>(null) }
  var frameTick by remember { mutableLongStateOf(0L) }
  var deathLoggedThisAttempt by remember { mutableStateOf(false) }

  // Multi-touch input state
  var moveX by remember { mutableFloatStateOf(0f) }
  var jumpHeld by remember { mutableStateOf(false) }

  BackHandler {
    if (isTestMode) {
      onExitToMenu()
    } else {
      paused = !paused
    }
  }

  // 60 FPS / 30 FPS deterministic physics loop
  val targetFps = playerSave.playerSettings.targetFps.coerceIn(30, 60)
  val minFrameNs = 1_000_000_000L / targetFps

  LaunchedEffect(simulation, paused, targetFps) {
    var lastNs = 0L
    while (isActive) {
      withFrameNanos { nowNs ->
        if (lastNs == 0L) {
          lastNs = nowNs - minFrameNs
        }
        if (!paused && completionSummary == null) {
          val deltaNs = nowNs - lastNs
          if (deltaNs >= minFrameNs - 1_500_000L) {
            val dt = (deltaNs / 1_000_000_000f).coerceIn(0.001f, 0.035f)
            lastNs = nowNs
            simulation.step(dt, PlayerInput(moveX = moveX, jumpPressed = jumpHeld, jumpHeld = jumpHeld))

            // Drain sound events
            while (simulation.soundEvents.isNotEmpty()) {
              when (simulation.soundEvents.removeAt(0)) {
                EngineSoundEvent.Jump -> soundEngine.playJump()
                EngineSoundEvent.Death -> soundEngine.playDeath()
                EngineSoundEvent.Trap -> soundEngine.playTrap()
                EngineSoundEvent.Coin -> soundEngine.playCoin()
                EngineSoundEvent.Win -> soundEngine.playWin()
              }
            }

            if ((simulation.outcome == SimulationOutcome.DYING || simulation.outcome == SimulationOutcome.GAME_OVER) &&
              !deathLoggedThisAttempt
            ) {
              deathLoggedThisAttempt = true
              onDeathRecorded()
            }

            if (simulation.outcome == SimulationOutcome.COMPLETED && completionSummary == null) {
              completionSummary =
                onLevelCompleted(
                  (simulation.elapsedTimeSec * 1000L).toLong(),
                  simulation.deaths,
                  simulation.coinsCollectedThisRun,
                )
            }
            frameTick++
          }
        } else {
          lastNs = nowNs
        }
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color(0xFF0E0E11))) {
    // 1. Live 2D World Canvas
    GameWorldCanvas(
      simulation = simulation,
      level = level,
      character = developerConfig.character,
      assets = developerConfig.assets,
      playerSave = playerSave,
      shopItems = developerConfig.shop.virtualItems,
      frameTick = frameTick,
      graphicsQuality = playerSave.playerSettings.graphicsQuality,
      modifier = Modifier.fillMaxSize(),
    )

    // 2. Multi-touch Controls Overlay (underneath HUD so HUD buttons always stay clickable)
    if (!paused && simulation.outcome == SimulationOutcome.PLAYING && completionSummary == null) {
      TouchControlsOverlay(
        controls = controls,
        onInputChanged = { mx, jmp ->
          moveX = mx
          jumpHeld = jmp
        },
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
      )
    }

    // 3. Top Safe-Area HUD
    val hudPage = developerConfig.ui.pages[UiPageId.GAMEPLAY_HUD]
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = Color(0xBB141416),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.border(1.5.dp, TrapAmber, RoundedCornerShape(8.dp)),
        ) {
          Text(
            text = if (isTestMode) "TEST: LVL ${level.number}" else "LVL ${level.number} · ${level.name.uppercase()}",
            style = MaterialTheme.typography.labelLarge,
            color = TrapCream,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
        Surface(
          color = Color(0xBB141416),
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = "DEATHS: ${simulation.deaths}",
            style = MaterialTheme.typography.labelSmall,
            color = TrapCrimson,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
          )
        }
        Surface(
          color = Color(0xBB141416),
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = "COINS: ${playerSave.coinsBalance + simulation.coinsCollectedThisRun}",
            style = MaterialTheme.typography.labelSmall,
            color = TrapGold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
          )
        }
        if (hudPage != null && hudPage.elements.isNotEmpty() && simulation.activatedCheckpoints.isNotEmpty()) {
          Surface(color = TrapAmber, shape = RoundedCornerShape(8.dp)) {
            Text(
              text = "CP ACTIVE",
              style = MaterialTheme.typography.labelSmall,
              color = TrapObsidian,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
          }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledIconButton(
          onClick = {
            soundEngine.playClick()
            deathLoggedThisAttempt = false
            simulation.resetForRespawn(fullReset = false)
          },
          colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xCC1E1E24)),
          modifier = Modifier.size(48.dp).testTag("hud_restart_button"),
        ) {
          Icon(Icons.Default.Refresh, contentDescription = "Restart level", tint = TrapCream)
        }

        if (isTestMode) {
          Button(
            onClick = {
              soundEngine.playClick()
              onExitToMenu()
            },
            colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
            modifier = Modifier.height(48.dp).testTag("exit_test_button"),
          ) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("EDITOR", style = MaterialTheme.typography.labelLarge)
          }
        } else {
          FilledIconButton(
            onClick = {
              soundEngine.playClick()
              paused = true
            },
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xCC1E1E24)),
            modifier = Modifier.size(48.dp).testTag("hud_pause_button"),
          ) {
            Icon(Icons.Default.Pause, contentDescription = "Pause game", tint = TrapAmber)
          }
        }
      }
    }

    // 4. Pause Overlay
    if (paused) {
      val pauseUi = developerConfig.ui.pages[UiPageId.PAUSE]
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(parseHexColor(pauseUi?.backgroundColorHex ?: "#CC141416"))
          .clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
      ) {
        Card(
          colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .widthIn(max = 360.dp)
            .border(2.dp, TrapAmber, RoundedCornerShape(18.dp)),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = pauseUi?.elements?.firstOrNull { it.id == "title" }?.text ?: "PAUSED",
              style = MaterialTheme.typography.headlineLarge,
              color = TrapAmber,
            )
            Text("Level ${level.number}: ${level.name}", style = MaterialTheme.typography.bodyMedium, color = TrapCream)
            Button(
              onClick = {
                soundEngine.playClick()
                paused = false
              },
              colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_resume_button"),
            ) {
              Text("RESUME", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
              onClick = {
                soundEngine.playClick()
                paused = false
                deathLoggedThisAttempt = false
                simulation.resetForRespawn(fullReset = true)
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_restart_button"),
            ) {
              Text("RESTART LEVEL", style = MaterialTheme.typography.labelLarge, color = TrapCream)
            }
            Button(
              onClick = {
                soundEngine.playClick()
                onExitToMenu()
              },
              colors = ButtonDefaults.buttonColors(containerColor = TrapCrimsonDark, contentColor = TrapCream),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_menu_button"),
            ) {
              Text("MAIN MENU", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }

    // 5. Game Over Overlay
    if (simulation.outcome == SimulationOutcome.GAME_OVER) {
      val goUi = developerConfig.ui.pages[UiPageId.GAME_OVER]
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(parseHexColor(goUi?.backgroundColorHex ?: "#D9141416")),
        contentAlignment = Alignment.Center,
      ) {
        Card(
          colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .widthIn(max = 360.dp)
            .border(2.dp, TrapCrimson, RoundedCornerShape(18.dp)),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = goUi?.elements?.firstOrNull { it.id == "title" }?.text ?: "YOU DIED!",
              style = MaterialTheme.typography.headlineLarge,
              color = TrapCrimson,
            )
            Text(
              text = if (simulation.activatedCheckpoints.isNotEmpty()) {
                "Checkpoint active · Deaths: ${simulation.deaths}"
              } else {
                "Expect the unexpected · Deaths: ${simulation.deaths}"
              },
              style = MaterialTheme.typography.bodyMedium,
              color = TrapCream,
            )
            Button(
              onClick = {
                soundEngine.playClick()
                deathLoggedThisAttempt = false
                simulation.resetForRespawn(fullReset = false)
              },
              colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("gameover_retry_button"),
            ) {
              Icon(Icons.Default.Refresh, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(
                if (simulation.activatedCheckpoints.isNotEmpty()) "RESPAWN AT CHECKPOINT" else "RETRY",
                style = MaterialTheme.typography.labelLarge,
              )
            }
            OutlinedButton(
              onClick = {
                soundEngine.playClick()
                onExitToMenu()
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gameover_menu_button"),
            ) {
              Text(if (isTestMode) "BACK TO EDITOR" else "MAIN MENU", style = MaterialTheme.typography.labelLarge, color = TrapCream)
            }
          }
        }
      }
    }

    // 6. Level Completed Overlay
    completionSummary?.let { summary ->
      val winUi = developerConfig.ui.pages[UiPageId.LEVEL_COMPLETED]
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(parseHexColor(winUi?.backgroundColorHex ?: "#D9141416")),
        contentAlignment = Alignment.Center,
      ) {
        Card(
          colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier
            .widthIn(max = 420.dp)
            .border(2.dp, TrapAmber, RoundedCornerShape(20.dp)),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = winUi?.elements?.firstOrNull { it.id == "title" }?.text ?: "LEVEL CLEARED!",
              style = MaterialTheme.typography.headlineLarge,
              color = TrapAmber,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              repeat(3) { idx ->
                Icon(
                  imageVector = Icons.Default.Star,
                  contentDescription = null,
                  tint = if (idx < summary.stars) TrapGold else TrapSlate,
                  modifier = Modifier.size(34.dp),
                )
              }
            }
            Text(
              text = "Time: ${"%.1f".format(summary.timeMs / 1000f)}s · Deaths: ${summary.deaths}",
              style = MaterialTheme.typography.bodyLarge,
              color = TrapCream,
            )
            if (!isTestMode) {
              Surface(color = TrapSlate, shape = RoundedCornerShape(10.dp)) {
                Text(
                  text = "+${summary.totalCoinsAwarded} COINS EARNED",
                  style = MaterialTheme.typography.labelLarge,
                  color = TrapGold,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
              }
            }
            Spacer(Modifier.height(4.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = {
                  soundEngine.playClick()
                  completionSummary = null
                  deathLoggedThisAttempt = false
                  simulation.resetForRespawn(fullReset = true)
                },
                modifier = Modifier.weight(1f).height(48.dp).testTag("win_replay_button"),
              ) {
                Text("REPLAY", style = MaterialTheme.typography.labelLarge, color = TrapCream)
              }
              if (!isTestMode && summary.hasNextLevel) {
                Button(
                  onClick = {
                    soundEngine.playClick()
                    onNextLevel(summary.levelNumber + 1)
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("win_next_button"),
                ) {
                  Text("NEXT", style = MaterialTheme.typography.labelLarge)
                }
              } else {
                Button(
                  onClick = {
                    soundEngine.playClick()
                    onExitToMenu()
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("win_done_button"),
                ) {
                  Text(if (isTestMode) "EDITOR" else "MENU", style = MaterialTheme.typography.labelLarge)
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
fun TouchControlsOverlay(
  controls: ControlConfig,
  onInputChanged: (moveX: Float, jumpHeld: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activePointers = remember { mutableStateMapOf<PointerId, Offset>() }

  val leftBitmap = rememberCustomControlBitmap(controls.leftButton.customAssetPath)
  val rightBitmap = rememberCustomControlBitmap(controls.rightButton.customAssetPath)
  val jumpBitmap = rememberCustomControlBitmap(controls.jumpButton.customAssetPath)

  BoxWithConstraints(
    modifier = modifier.testTag("touch_controls_overlay").pointerInput(controls) {
      awaitPointerEventScope {
        while (true) {
          val event = awaitPointerEvent()
          event.changes.forEach { change ->
            if (change.pressed) {
              activePointers[change.id] = change.position
            } else {
              activePointers.remove(change.id)
            }
          }

          val w = size.width.toFloat().coerceAtLeast(1f)
          val h = size.height.toFloat().coerceAtLeast(1f)
          var moveX = 0f
          var jump = false

          val useJoystick = controls.layoutMode == ControlLayoutMode.JOYSTICK || controls.joystick.enabled
          if (useJoystick) {
            val radiusPx = (controls.joystick.sizeDp * density) * 0.5f
            val center = clampedJoystickCenter(controls.joystick, w, h, radiusPx, 4f * density)
            val jr = radiusPx * 1.1f
            activePointers.values.forEach { pos ->
              val dx = pos.x - center.x
              val dy = pos.y - center.y
              if (hypot(dx, dy) <= jr * 1.45f) {
                val norm = (dx / jr).coerceIn(-1f, 1f)
                if (kotlin.math.abs(norm) > controls.joystick.deadzone) {
                  moveX = norm
                }
              }
            }
          } else {
            activePointers.values.forEach { pos ->
              if (controls.leftButton.enabled &&
                isInsideButton(pos, controls.leftButton, w, h, density)
              ) {
                moveX -= 1f
              }
              if (controls.rightButton.enabled &&
                isInsideButton(pos, controls.rightButton, w, h, density)
              ) {
                moveX += 1f
              }
            }
          }

          if (controls.jumpButton.enabled) {
            val jumpRadiusScale = 1.0f + (controls.jumpSensitivity - 1f) * 0.35f
            activePointers.values.forEach { pos ->
              if (isInsideButton(pos, controls.jumpButton, w, h, density, jumpRadiusScale)) {
                jump = true
              }
            }
          }

          onInputChanged(moveX.coerceIn(-1f, 1f), jump)
        }
      }
    }
  ) {
    val wPx = constraints.maxWidth.toFloat()
    val hPx = constraints.maxHeight.toFloat()

    val useJoystick = controls.layoutMode == ControlLayoutMode.JOYSTICK || controls.joystick.enabled
    if (useJoystick) {
      val jColor = parseHexColor(controls.joystick.colorHex).copy(alpha = controls.joystick.alpha)
      val jSizeDp = controls.joystick.sizeDp.dp
      Canvas(modifier = Modifier.fillMaxSize().testTag("control_joystick")) {
        val r = jSizeDp.toPx() * 0.5f
        val center = clampedJoystickCenter(controls.joystick, size.width, size.height, r, 4.dp.toPx())
        drawCircle(color = jColor, radius = r, center = center, style = Stroke(width = 4f))
        drawCircle(color = jColor.copy(alpha = (controls.joystick.alpha + 0.15f).coerceAtMost(0.9f)), radius = r * 0.38f, center = center)
      }
    } else {
      if (controls.leftButton.enabled) {
        ControlPadButton(
          config = controls.leftButton,
          bitmap = leftBitmap,
          containerWidthPx = wPx,
          containerHeightPx = hPx,
          icon = Icons.AutoMirrored.Filled.ArrowBack,
          contentDesc = "Move left",
        )
      }
      if (controls.rightButton.enabled) {
        ControlPadButton(
          config = controls.rightButton,
          bitmap = rightBitmap,
          containerWidthPx = wPx,
          containerHeightPx = hPx,
          icon = Icons.AutoMirrored.Filled.ArrowForward,
          contentDesc = "Move right",
        )
      }
    }

    if (controls.jumpButton.enabled) {
      ControlPadButton(
        config = controls.jumpButton,
        bitmap = jumpBitmap,
        containerWidthPx = wPx,
        containerHeightPx = hPx,
        icon = Icons.Default.KeyboardArrowUp,
        contentDesc = "Jump",
      )
    }
  }
}

private fun clampedButtonTopLeft(
  btn: ControlButtonConfig,
  w: Float,
  h: Float,
  sizePx: Float,
  marginPx: Float,
): Offset {
  val rawX = btn.xFraction * w - sizePx * 0.5f
  val rawY = btn.yFraction * h - sizePx * 0.5f
  val minX = marginPx
  val minY = marginPx
  val maxX = (w - sizePx - marginPx).coerceAtLeast(minX)
  val maxY = (h - sizePx - marginPx).coerceAtLeast(minY)
  return Offset(
    x = rawX.coerceIn(minX.coerceAtMost(maxX), maxX),
    y = rawY.coerceIn(minY.coerceAtMost(maxY), maxY),
  )
}

private fun clampedJoystickCenter(
  joystick: JoystickConfig,
  w: Float,
  h: Float,
  radiusPx: Float,
  marginPx: Float,
): Offset {
  val minX = (radiusPx + marginPx).coerceAtMost(w * 0.5f)
  val maxX = (w - radiusPx - marginPx).coerceAtLeast(minX)
  val minY = (radiusPx + marginPx).coerceAtMost(h * 0.5f)
  val maxY = (h - radiusPx - marginPx).coerceAtLeast(minY)
  return Offset(
    x = (joystick.xFraction * w).coerceIn(minX, maxX),
    y = (joystick.yFraction * h).coerceIn(minY, maxY),
  )
}

private fun isInsideButton(
  pos: Offset,
  btn: ControlButtonConfig,
  w: Float,
  h: Float,
  density: Float,
  scaleMult: Float = 1f,
): Boolean {
  val sizePx = btn.sizeDp * density
  val topLeft = clampedButtonTopLeft(btn, w, h, sizePx, 4f * density)
  val cx = topLeft.x + sizePx * 0.5f
  val cy = topLeft.y + sizePx * 0.5f
  val half = (sizePx * 0.65f) * scaleMult
  return kotlin.math.abs(pos.x - cx) <= half && kotlin.math.abs(pos.y - cy) <= half
}

@Composable
private fun rememberCustomControlBitmap(path: String?): ImageBitmap? {
  return remember(path) {
    if (path.isNullOrBlank()) null
    else runCatching {
      val f = File(path)
      if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
    }.getOrNull()
  }
}

@Composable
private fun ControlPadButton(
  config: ControlButtonConfig,
  bitmap: ImageBitmap?,
  containerWidthPx: Float,
  containerHeightPx: Float,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDesc: String,
) {
  val density = androidx.compose.ui.platform.LocalDensity.current
  val sizePx = with(density) { config.sizeDp.dp.toPx() }
  val marginPx = with(density) { 4.dp.toPx() }
  val topLeft = clampedButtonTopLeft(config, containerWidthPx, containerHeightPx, sizePx, marginPx)
  val xPx = topLeft.x.roundToInt()
  val yPx = topLeft.y.roundToInt()
  val tint = parseHexColor(config.colorHex)

  Box(
    modifier = Modifier
      .offset { IntOffset(xPx, yPx) }
      .size(config.sizeDp.dp)
      .testTag("control_${config.id}")
      .alpha(config.alpha.coerceIn(0.15f, 1f))
      .clip(RoundedCornerShape(14.dp))
      .background(tint.copy(alpha = 0.16f))
      .border(2.5.dp, tint, RoundedCornerShape(14.dp)),
    contentAlignment = Alignment.Center,
  ) {
    if (bitmap != null) {
      Image(
        bitmap = bitmap,
        contentDescription = contentDesc,
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize().padding(6.dp),
      )
    } else {
      Icon(
        imageVector = icon,
        contentDescription = contentDesc,
        tint = tint,
        modifier = Modifier.size((config.sizeDp * 0.52f).dp),
      )
    }
  }
}
