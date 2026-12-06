package com.example.ui.game

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.engine.GameSimulation
import com.example.engine.SimulationOutcome
import com.example.model.*
import com.example.ui.theme.parseHexColor
import java.io.File
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

@Composable
fun rememberAssetBitmaps(assets: Map<AssetSlot, AssetEntry>): Map<AssetSlot, ImageBitmap> {
  val pathsKey = assets.entries.joinToString("|") { "${it.key}:${it.value.customFilePath}" }
  return remember(pathsKey) {
    val map = mutableMapOf<AssetSlot, ImageBitmap>()
    assets.forEach { (slot, entry) ->
      if (!slot.isAudio && entry.customFilePath != null) {
        val f = File(entry.customFilePath)
        if (f.exists()) {
          runCatching {
            BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
          }.getOrNull()?.let { map[slot] = it }
        }
      }
    }
    map
  }
}

@Composable
fun GameWorldCanvas(
  simulation: GameSimulation,
  level: LevelConfig,
  character: CharacterConfig,
  assets: Map<AssetSlot, AssetEntry>,
  playerSave: PlayerSaveData,
  shopItems: List<VirtualShopItem>,
  frameTick: Long,
  graphicsQuality: GraphicsQuality,
  modifier: Modifier = Modifier,
) {
  val bitmaps = rememberAssetBitmaps(assets)

  // Resolve equipped cosmetics
  val equippedColor =
    shopItems.firstOrNull { it.id == playerSave.equippedColorId }?.previewHex
      ?: character.primaryColorHex
  val equippedTheme =
    shopItems.firstOrNull { it.id == playerSave.equippedThemeId }
  val activePalette =
    if (equippedTheme != null && equippedTheme.id != "theme_default") {
      level.palette.copy(
        backgroundHex = equippedTheme.previewHex,
        solidHex = equippedTheme.secondaryHex,
      )
    } else {
      level.palette
    }

  val bgColor = parseHexColor(activePalette.backgroundHex)
  val solidColor = parseHexColor(activePalette.solidHex)
  val accentColor = parseHexColor(activePalette.accentHex)
  val spikeColor = parseHexColor(activePalette.spikeHex)
  val doorFrameColor = parseHexColor(activePalette.doorFrameHex)
  val doorInnerColor = parseHexColor(activePalette.doorInnerHex)
  val playerColor = parseHexColor(equippedColor)

  Canvas(modifier = modifier.fillMaxSize()) {
    @Suppress("UNUSED_VARIABLE")
    val tick = frameTick

    val worldW = level.worldWidth
    val worldH = level.worldHeight
    val scale = min(size.width / worldW, size.height / worldH)
    val offsetX = (size.width - worldW * scale) * 0.5f
    val offsetY = (size.height - worldH * scale) * 0.5f

    val shakeX =
      if (simulation.screenShakeSec > 0f && graphicsQuality != GraphicsQuality.LOW) {
        sin(simulation.screenShakeSec * 90f) * 8f
      } else 0f
    val shakeY =
      if (simulation.screenShakeSec > 0f && graphicsQuality != GraphicsQuality.LOW) {
        sin(simulation.screenShakeSec * 70f) * 6f
      } else 0f

    // Letterbox border
    drawRect(color = Color(0xFF0E0E11))

    withTransform({
      translate(left = offsetX + shakeX, top = offsetY + shakeY)
      scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
      // 1. Background
      drawRect(color = bgColor, size = Size(worldW, worldH))
      drawCustomAssetIfPresent(
        entry = assets[AssetSlot.BACKGROUND],
        bitmap = bitmaps[AssetSlot.BACKGROUND],
        x = 0f, y = 0f, w = worldW, h = worldH,
      )

      // 2. Gravity Zones (behind blocks)
      for (b in simulation.blocks) {
        if (b.config.kind == BlockKind.GRAVITY_ZONE) {
          val zoneColor = if (b.config.gravityMultiplier < 0f) Color(0x3334D1BF) else Color(0x33F2B705)
          drawRect(color = zoneColor, topLeft = Offset(b.x, b.y), size = Size(b.config.width, b.config.height))
          drawRect(
            color = zoneColor.copy(alpha = 0.6f),
            topLeft = Offset(b.x, b.y),
            size = Size(b.config.width, b.config.height),
            style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
          )
        }
      }

      // 3. Exit Door (arched minimalist grey door matching screenshots)
      drawExitDoor(
        x = simulation.exitX,
        y = simulation.exitY,
        w = level.exitWidth,
        h = level.exitHeight,
        frameColor = doorFrameColor,
        innerColor = doorInnerColor,
        asset = assets[AssetSlot.EXIT_DOOR],
        bitmap = bitmaps[AssetSlot.EXIT_DOOR],
      )

      // 4. Checkpoints
      for (cp in level.checkpoints) {
        val active = cp.id in simulation.activatedCheckpoints
        val flagColor = if (active) Color(0xFFF2B705) else Color(0xFF9AA0A6)
        drawRect(color = Color(0xFF141416), topLeft = Offset(cp.x + 2f, cp.y), size = Size(4f, cp.height))
        drawRect(color = flagColor, topLeft = Offset(cp.x + 6f, cp.y + 2f), size = Size(18f, 14f))
      }

      // 5. Blocks (platforms, walls, falling floors, dashed platforms, bounce pads)
      for (b in simulation.blocks) {
        if (!b.isVisible || b.config.kind == BlockKind.GRAVITY_ZONE) continue
        val blockColor = b.config.colorHex?.let { parseHexColor(it) } ?: solidColor
        val bx = b.x + b.shakeOffsetX
        val by = b.y
        val bw = b.config.width
        val bh = b.config.height

        when (b.config.kind) {
          BlockKind.DISAPPEARING_DASHED -> {
            drawLine(
              color = blockColor,
              start = Offset(bx, by + bh * 0.4f),
              end = Offset(bx + bw, by + bh * 0.4f),
              strokeWidth = 6f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f)),
            )
          }
          BlockKind.BOUNCE_PAD -> {
            drawRect(color = blockColor, topLeft = Offset(bx, by + 6f), size = Size(bw, bh - 6f))
            drawRect(color = accentColor, topLeft = Offset(bx + 4f, by), size = Size(bw - 8f, 7f))
          }
          else -> {
            val slot = when {
              bw > bh * 3 -> AssetSlot.GROUND
              bh > bw * 1.5f -> AssetSlot.WALL
              else -> AssetSlot.PLATFORM
            }
            val customDrawn = drawCustomAssetIfPresent(
              entry = assets[slot],
              bitmap = bitmaps[slot],
              x = bx, y = by, w = bw, h = bh,
            )
            if (!customDrawn) {
              drawRect(color = blockColor, topLeft = Offset(bx, by), size = Size(bw, bh))
            }
          }
        }
      }

      // 6. Traps (Spikes, Concentric Square Saws, Cannons, Lasers)
      for (t in simulation.traps) {
        val tColor = t.config.colorHex?.let { parseHexColor(it) } ?: spikeColor
        when (t.config.kind) {
          TrapKind.STATIC_SPIKE, TrapKind.HIDDEN_SPIKE -> {
            if (t.emergeProgress > 0.05f) {
              val customDrawn = drawCustomAssetIfPresent(
                entry = assets[AssetSlot.SPIKE],
                bitmap = bitmaps[AssetSlot.SPIKE],
                x = t.x, y = t.y, w = t.config.width, h = t.config.height,
              )
              if (!customDrawn) {
                drawSpikes(
                  x = t.x,
                  y = t.y,
                  w = t.config.width,
                  h = t.config.height * t.emergeProgress,
                  direction = t.config.direction,
                  color = tColor,
                )
              }
            }
          }

          TrapKind.MOVING_SAW -> {
            val customDrawn = drawCustomAssetIfPresent(
              entry = assets[AssetSlot.TRAP],
              bitmap = bitmaps[AssetSlot.TRAP],
              x = t.x, y = t.y, w = t.config.width, h = t.config.height,
              extraRotation = t.rotationDeg,
            )
            if (!customDrawn) {
              drawConcentricSquareHazard(
                x = t.x, y = t.y, w = t.config.width, h = t.config.height,
                color = tColor, bgColor = bgColor, rotationDeg = t.rotationDeg,
              )
            }
          }

          TrapKind.FALLING_CRUSHER -> {
            drawRect(color = tColor, topLeft = Offset(t.x, t.y), size = Size(t.config.width, t.config.height))
          }

          TrapKind.PROJECTILE_CANNON -> {
            drawRect(color = doorFrameColor, topLeft = Offset(t.x, t.y), size = Size(t.config.width, t.config.height))
            val muzzleW = 10f
            val mx = if (t.config.direction == SpikeDirection.LEFT) t.x - muzzleW else t.x + t.config.width
            drawRect(color = tColor, topLeft = Offset(mx, t.y + t.config.height * 0.25f), size = Size(muzzleW, t.config.height * 0.5f))
          }

          TrapKind.LASER_BARRIER -> {
            val alpha = if (t.active) 0.9f else 0.18f
            drawRect(color = Color(0xFFD63B1F).copy(alpha = alpha), topLeft = Offset(t.x, t.y), size = Size(t.config.width, t.config.height))
          }
        }
      }

      // 7. Projectiles
      for (p in simulation.projectiles) {
        drawCircle(
          color = spikeColor,
          radius = p.size * 0.5f,
          center = Offset(p.x + p.size * 0.5f, p.y + p.size * 0.5f),
        )
      }

      // 8. Coins
      for (c in level.coins) {
        if (c.id !in simulation.collectedCoinIds) {
          drawCircle(color = Color(0xFFFFD147), radius = 10f, center = Offset(c.x, c.y))
          drawCircle(color = Color(0xFF141416), radius = 10f, center = Offset(c.x, c.y), style = Stroke(width = 2.5f))
          drawRect(color = Color(0xFF8A5300), topLeft = Offset(c.x - 2f, c.y - 4f), size = Size(4f, 8f))
        }
      }

      // 9. Trail
      if (playerSave.equippedTrailId.isNotBlank() && graphicsQuality != GraphicsQuality.LOW) {
        val trailColor = when (playerSave.equippedTrailId) {
          "trail_ember" -> Color(0xFFF2B705)
          "trail_prism" -> Color(0xFF34D1BF)
          else -> Color(0xFFFFF6E5)
        }
        for (tp in simulation.trail) {
          drawRect(
            color = trailColor.copy(alpha = tp.alpha.coerceIn(0f, 1f)),
            topLeft = Offset(tp.x - 4f, tp.y - 4f),
            size = Size(8f, 8f),
          )
        }
      }

      // 10. Player Character
      if (simulation.outcome != SimulationOutcome.DYING && simulation.outcome != SimulationOutcome.GAME_OVER) {
        drawPlayerCharacter(
          x = simulation.playerX,
          y = simulation.playerY,
          w = character.width,
          h = character.height,
          hitboxW = character.collisionWidth,
          hitboxH = character.collisionHeight,
          vx = simulation.playerVx,
          vy = simulation.playerVy,
          onGround = simulation.onGround,
          facingRight = simulation.facingRight,
          gravityDir = simulation.activeGravityDir,
          runAnimTime = simulation.runAnimTime,
          color = playerColor,
          skinId = playerSave.equippedSkinId,
          character = character,
          asset = assets[AssetSlot.PLAYER],
          bitmap = bitmaps[AssetSlot.PLAYER],
        )
      }

      // 11. Particles
      for (pt in simulation.particles) {
        val alpha = (pt.lifeSec / pt.maxLifeSec).coerceIn(0f, 1f)
        val pColor = parseHexColor(pt.colorHex).copy(alpha = alpha)
        if (pt.isRing) {
          drawCircle(color = pColor, radius = pt.size, center = Offset(pt.x, pt.y), style = Stroke(width = 4f))
        } else {
          drawRect(color = pColor, topLeft = Offset(pt.x, pt.y), size = Size(pt.size, pt.size))
        }
      }

      // 12. Special FX Overlay
      if (graphicsQuality == GraphicsQuality.HIGH) {
        when (playerSave.equippedSpecialFxId) {
          "fx_scanlines" -> {
            var y = 0f
            while (y < worldH) {
              drawLine(Color(0x18000000), Offset(0f, y), Offset(worldW, y), strokeWidth = 2f)
              y += 8f
            }
          }
          "fx_vignette" -> {
            drawRect(
              color = Color(0x40000000),
              topLeft = Offset.Zero,
              size = Size(worldW, worldH),
              style = Stroke(width = 64f),
            )
          }
        }
      }
    }
  }
}

private fun DrawScope.drawCustomAssetIfPresent(
  entry: AssetEntry?,
  bitmap: ImageBitmap?,
  x: Float,
  y: Float,
  w: Float,
  h: Float,
  extraRotation: Float = 0f,
): Boolean {
  if (entry == null || !entry.visible || bitmap == null) return false
  val drawW = w * entry.scale
  val drawH = h * entry.scale
  val cx = x + w * 0.5f + entry.offsetX
  val cy = y + h * 0.5f + entry.offsetY
  withTransform({
    rotate(degrees = entry.rotationDeg + extraRotation, pivot = Offset(cx, cy))
  }) {
    drawImage(
      image = bitmap,
      srcOffset = IntOffset.Zero,
      srcSize = IntSize(bitmap.width / entry.spriteCols.coerceAtLeast(1), bitmap.height / entry.spriteRows.coerceAtLeast(1)),
      dstOffset = IntOffset((cx - drawW * 0.5f).toInt(), (cy - drawH * 0.5f).toInt()),
      dstSize = IntSize(drawW.toInt().coerceAtLeast(1), drawH.toInt().coerceAtLeast(1)),
      alpha = entry.opacity.coerceIn(0f, 1f),
    )
  }
  return true
}

private fun DrawScope.drawExitDoor(
  x: Float,
  y: Float,
  w: Float,
  h: Float,
  frameColor: Color,
  innerColor: Color,
  asset: AssetEntry?,
  bitmap: ImageBitmap?,
) {
  if (drawCustomAssetIfPresent(asset, bitmap, x, y, w, h)) return
  drawRoundRect(
    color = frameColor,
    topLeft = Offset(x, y),
    size = Size(w, h),
    cornerRadius = CornerRadius(w * 0.35f, w * 0.35f),
  )
  drawRoundRect(
    color = innerColor,
    topLeft = Offset(x + 5f, y + 5f),
    size = Size(w - 10f, h - 5f),
    cornerRadius = CornerRadius((w - 10f) * 0.32f, (w - 10f) * 0.32f),
  )
}

private fun DrawScope.drawSpikes(
  x: Float,
  y: Float,
  w: Float,
  h: Float,
  direction: SpikeDirection,
  color: Color,
) {
  val toothCount = when (direction) {
    SpikeDirection.UP, SpikeDirection.DOWN -> (w / 14f).toInt().coerceAtLeast(1)
    SpikeDirection.LEFT, SpikeDirection.RIGHT -> (h / 14f).toInt().coerceAtLeast(1)
  }
  val path = Path()
  when (direction) {
    SpikeDirection.UP -> {
      val step = w / toothCount
      for (i in 0 until toothCount) {
        val sx = x + i * step
        path.moveTo(sx, y + h)
        path.lineTo(sx + step * 0.5f, y)
        path.lineTo(sx + step, y + h)
        path.close()
      }
    }
    SpikeDirection.DOWN -> {
      val step = w / toothCount
      for (i in 0 until toothCount) {
        val sx = x + i * step
        path.moveTo(sx, y)
        path.lineTo(sx + step * 0.5f, y + h)
        path.lineTo(sx + step, y)
        path.close()
      }
    }
    SpikeDirection.LEFT -> {
      val step = h / toothCount
      for (i in 0 until toothCount) {
        val sy = y + i * step
        path.moveTo(x + w, sy)
        path.lineTo(x, sy + step * 0.5f)
        path.lineTo(x + w, sy + step)
        path.close()
      }
    }
    SpikeDirection.RIGHT -> {
      val step = h / toothCount
      for (i in 0 until toothCount) {
        val sy = y + i * step
        path.moveTo(x, sy)
        path.lineTo(x + w, sy + step * 0.5f)
        path.lineTo(x, sy + step)
        path.close()
      }
    }
  }
  drawPath(path = path, color = color)
}

private fun DrawScope.drawConcentricSquareHazard(
  x: Float,
  y: Float,
  w: Float,
  h: Float,
  color: Color,
  bgColor: Color,
  rotationDeg: Float,
) {
  val cx = x + w * 0.5f
  val cy = y + h * 0.5f
  rotate(degrees = rotationDeg, pivot = Offset(cx, cy)) {
    drawRect(color = color, topLeft = Offset(x, y), size = Size(w, h))
    drawRect(color = bgColor, topLeft = Offset(x + 5f, y + 5f), size = Size(w - 10f, h - 10f), style = Stroke(width = 3f))
    drawRect(color = bgColor, topLeft = Offset(x + 12f, y + 12f), size = Size(w - 24f, h - 24f), style = Stroke(width = 2.5f))
  }
}

private fun DrawScope.drawPlayerCharacter(
  x: Float,
  y: Float,
  w: Float,
  h: Float,
  hitboxW: Float,
  hitboxH: Float,
  vx: Float,
  vy: Float,
  onGround: Boolean,
  facingRight: Boolean,
  gravityDir: Float,
  runAnimTime: Float,
  color: Color,
  skinId: String,
  character: CharacterConfig,
  asset: AssetEntry?,
  bitmap: ImageBitmap?,
) {
  val drawX = x - (w - hitboxW) * 0.5f
  val drawY = y - (h - hitboxH)
  val cx = drawX + w * 0.5f
  val cy = drawY + h * 0.5f

  if (bitmap != null && asset != null && asset.visible) {
    val cols = asset.spriteCols.coerceAtLeast(1)
    val rows = asset.spriteRows.coerceAtLeast(1)
    val frame = if (abs(vx) > 20f) (runAnimTime.toInt() % cols) else 0
    val fw = bitmap.width / cols
    val fh = bitmap.height / rows
    withTransform({
      if (gravityDir < 0f) scale(1f, -1f, Offset(cx, cy))
      if (!facingRight) scale(-1f, 1f, Offset(cx, cy))
    }) {
      drawImage(
        image = bitmap,
        srcOffset = IntOffset(frame * fw, 0),
        srcSize = IntSize(fw, fh),
        dstOffset = IntOffset(drawX.toInt(), drawY.toInt()),
        dstSize = IntSize(w.toInt(), h.toInt()),
        alpha = asset.opacity.coerceIn(0f, 1f),
      )
    }
    return
  }

  val stretchY =
    if (!onGround && character.jumpAnimStyle == JumpAnimStyle.SQUASH_STRETCH) {
      (1f + (abs(vy) / 1400f).coerceAtMost(0.18f))
    } else 1f
  val squashX = 1f / stretchY

  withTransform({
    if (gravityDir < 0f) scale(1f, -1f, Offset(cx, cy))
    scale(squashX, stretchY, Offset(cx, drawY + h))
  }) {
    // Minimalist blocky pixel runner silhouette (head + torso + animated legs)
    val headW = w * 0.52f
    val headH = h * 0.34f
    val headX = drawX + (w - headW) * 0.5f
    drawRect(color = color, topLeft = Offset(headX, drawY), size = Size(headW, headH))

    val torsoW = w * 0.64f
    val torsoH = h * 0.40f
    val torsoX = drawX + (w - torsoW) * 0.5f
    val torsoY = drawY + headH
    drawRect(color = color, topLeft = Offset(torsoX, torsoY), size = Size(torsoW, torsoH))

    // Skin accessories
    when (skinId) {
      "skin_horned" -> {
        val hornColor = Color(0xFFD63B1F)
        drawRect(color = hornColor, topLeft = Offset(headX - 2f, drawY - 6f), size = Size(5f, 7f))
        drawRect(color = hornColor, topLeft = Offset(headX + headW - 3f, drawY - 6f), size = Size(5f, 7f))
      }
      "skin_visor" -> {
        val visorX = if (facingRight) headX + headW * 0.35f else headX + 1f
        drawRect(color = Color(0xFF34D1BF), topLeft = Offset(visorX, drawY + 4f), size = Size(headW * 0.6f, 4f))
      }
      "skin_crown" -> {
        val crownColor = Color(0xFFFFD147)
        drawRect(color = crownColor, topLeft = Offset(headX, drawY - 6f), size = Size(headW, 6f))
      }
    }

    // Animated legs
    val stride = if (!onGround) 4f else if (abs(vx) > 20f) sin(runAnimTime) * 5f else 0f
    val legW = w * 0.24f
    val legH = h * 0.28f
    val legY = torsoY + torsoH - 1f
    drawRect(color = color, topLeft = Offset(torsoX + stride, legY), size = Size(legW, legH))
    drawRect(color = color, topLeft = Offset(torsoX + torsoW - legW - stride, legY), size = Size(legW, legH))
  }
}
