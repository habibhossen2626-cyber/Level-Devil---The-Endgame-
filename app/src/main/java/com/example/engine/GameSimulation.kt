package com.example.engine

import com.example.model.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

data class PlayerInput(
  val moveX: Float = 0f,
  val jumpPressed: Boolean = false,
  val jumpHeld: Boolean = false,
)

enum class SimulationOutcome {
  PLAYING,
  DYING,
  GAME_OVER,
  COMPLETED,
}

data class RuntimeBlock(
  val config: LevelBlock,
  var x: Float = config.x,
  var y: Float = config.y,
  var dx: Float = 0f,
  var dy: Float = 0f,
  var isSolid: Boolean = config.kind != BlockKind.GRAVITY_ZONE,
  var isVisible: Boolean = config.visibleInitially,
  var triggered: Boolean = false,
  var triggerElapsedMs: Float = 0f,
  var fallVelocity: Float = 0f,
  var movePhase: Float = 0f,
  var shakeOffsetX: Float = 0f,
)

data class RuntimeTrap(
  val config: TrapConfig,
  var x: Float = config.x,
  var y: Float = config.y,
  var active: Boolean = config.kind != TrapKind.HIDDEN_SPIKE,
  var triggered: Boolean = false,
  var triggerElapsedMs: Float = 0f,
  var emergeProgress: Float = if (config.kind == TrapKind.HIDDEN_SPIKE && !config.visibleInitially) 0f else 1f,
  var movePhase: Float = 0f,
  var fireCooldownMs: Float = (config.fireIntervalMs * 0.6f),
  var rotationDeg: Float = 0f,
)

data class RuntimeProjectile(
  val id: String,
  var x: Float,
  var y: Float,
  val vx: Float,
  val vy: Float,
  val size: Float = 14f,
)

data class Particle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var size: Float,
  var lifeSec: Float,
  val maxLifeSec: Float,
  val colorHex: String,
  val isRing: Boolean = false,
)

data class TrailPoint(
  val x: Float,
  val y: Float,
  var alpha: Float = 0.65f,
)

sealed interface EngineSoundEvent {
  data object Jump : EngineSoundEvent
  data object Death : EngineSoundEvent
  data object Trap : EngineSoundEvent
  data object Coin : EngineSoundEvent
  data object Win : EngineSoundEvent
}

class GameSimulation(
  private val level: LevelConfig,
  private val physics: PhysicsConfig,
  private val character: CharacterConfig,
  private val difficultyMultiplier: Float = 1.0f,
  private val playerColorHex: String = character.primaryColorHex,
  private val deathEffectId: String = "",
) {
  var outcome: SimulationOutcome = SimulationOutcome.PLAYING
    private set

  var playerX: Float = level.spawnX
  var playerY: Float = level.spawnY
  var playerVx: Float = 0f
  var playerVy: Float = 0f
  var facingRight: Boolean = true
  var onGround: Boolean = false
  var activeGravityDir: Float = level.gravityScale.sign.let { if (it == 0f) 1f else it }

  var respawnX: Float = level.spawnX
  var respawnY: Float = level.spawnY
  val activatedCheckpoints = mutableSetOf<String>()
  val collectedCoinIds = mutableSetOf<String>()
  val triggeredEvents = mutableSetOf<String>()

  var exitX: Float = level.exitX
  var exitY: Float = level.exitY
  private var targetExitX: Float = level.exitX
  private var targetExitY: Float = level.exitY

  var deaths: Int = 0
  var elapsedTimeSec: Float = 0f
  var coinsCollectedThisRun: Int = 0
  var screenShakeSec: Float = 0f
  var deathTimerSec: Float = 0f
  var runAnimTime: Float = 0f

  private var coyoteTimerSec: Float = 0f
  private var jumpBufferTimerSec: Float = 0f
  private var prevJumpPressed: Boolean = false
  private var trailCooldownSec: Float = 0f
  private var projectileCounter: Int = 0

  val blocks = level.blocks.map { RuntimeBlock(it) }.toMutableList()
  val traps = level.traps.map { RuntimeTrap(it) }.toMutableList()
  val projectiles = mutableListOf<RuntimeProjectile>()
  val particles = mutableListOf<Particle>()
  val trail = mutableListOf<TrailPoint>()
  val soundEvents = mutableListOf<EngineSoundEvent>()

  private val hitboxW: Float = character.collisionWidth.coerceAtLeast(10f)
  private val hitboxH: Float = character.collisionHeight.coerceAtLeast(14f)

  fun resetForRespawn(fullReset: Boolean = false) {
    if (fullReset) {
      respawnX = level.spawnX
      respawnY = level.spawnY
      activatedCheckpoints.clear()
      collectedCoinIds.clear()
      coinsCollectedThisRun = 0
      elapsedTimeSec = 0f
      deaths = 0
    }
    playerX = respawnX
    playerY = respawnY
    playerVx = 0f
    playerVy = 0f
    onGround = false
    activeGravityDir = level.gravityScale.sign.let { if (it == 0f) 1f else it }
    coyoteTimerSec = 0f
    jumpBufferTimerSec = 0f
    deathTimerSec = 0f
    screenShakeSec = 0f
    exitX = level.exitX
    exitY = level.exitY
    targetExitX = level.exitX
    targetExitY = level.exitY
    triggeredEvents.clear()
    projectiles.clear()
    particles.clear()
    trail.clear()

    blocks.forEach { b ->
      if (b.config.resetBehavior == ResetBehavior.RESET_ON_DEATH || fullReset) {
        b.x = b.config.x
        b.y = b.config.y
        b.dx = 0f
        b.dy = 0f
        b.isSolid = b.config.kind != BlockKind.GRAVITY_ZONE
        b.isVisible = b.config.visibleInitially
        b.triggered = false
        b.triggerElapsedMs = 0f
        b.fallVelocity = 0f
        b.movePhase = 0f
        b.shakeOffsetX = 0f
      }
    }
    traps.forEach { t ->
      if (t.config.resetBehavior == ResetBehavior.RESET_ON_DEATH || fullReset) {
        t.x = t.config.x
        t.y = t.config.y
        t.active = t.config.kind != TrapKind.HIDDEN_SPIKE
        t.triggered = false
        t.triggerElapsedMs = 0f
        t.emergeProgress = if (t.config.kind == TrapKind.HIDDEN_SPIKE && !t.config.visibleInitially) 0f else 1f
        t.movePhase = 0f
        t.fireCooldownMs = t.config.fireIntervalMs * 0.6f
      }
    }
    outcome = SimulationOutcome.PLAYING
  }

  fun step(dt: Float, input: PlayerInput) {
    val clampedDt = dt.coerceIn(0.001f, 0.035f)
    updateParticles(clampedDt)
    updateTrail(clampedDt)

    if (screenShakeSec > 0f) {
      screenShakeSec = (screenShakeSec - clampedDt).coerceAtLeast(0f)
    }

    if (outcome == SimulationOutcome.DYING) {
      deathTimerSec += clampedDt
      if (deathTimerSec >= 0.45f) {
        outcome = SimulationOutcome.GAME_OVER
      }
      return
    }
    if (outcome != SimulationOutcome.PLAYING) return

    elapsedTimeSec += clampedDt

    // Smooth exit shift if an event moved the door
    exitX += (targetExitX - exitX) * min(1f, clampedDt * 8f)
    exitY += (targetExitY - exitY) * min(1f, clampedDt * 8f)

    updateBlocks(clampedDt)
    updatePlayerMovement(clampedDt, input)
    updateTrapsAndProjectiles(clampedDt)
    checkPickupsAndEvents()
    checkExitReached()
  }

  private fun updateBlocks(dt: Float) {
    for (b in blocks) {
      b.dx = 0f
      b.dy = 0f
      when (b.config.kind) {
        BlockKind.MOVING_PLATFORM -> {
          val speed = b.config.moveSpeed * difficultyMultiplier
          val range = b.config.moveRange.coerceAtLeast(1f)
          val prevX = b.x
          val prevY = b.y
          b.movePhase += (speed * dt) / range
          val t = ((1f - cos(b.movePhase * PI.toFloat())) * 0.5f)
          b.x = b.config.x + b.config.moveDirX * range * t
          b.y = b.config.y + b.config.moveDirY * range * t
          b.dx = b.x - prevX
          b.dy = b.y - prevY
        }

        BlockKind.FALLING_FLOOR -> {
          if (b.triggered) {
            b.triggerElapsedMs += dt * 1000f
            if (b.triggerElapsedMs < b.config.activationDelayMs) {
              b.shakeOffsetX = if (((b.triggerElapsedMs / 35f).toInt() % 2) == 0) 3f else -3f
            } else {
              b.shakeOffsetX = 0f
              b.isSolid = false
              b.fallVelocity += 1150f * dt
              b.y += b.fallVelocity * dt
              if (b.y > level.worldHeight + 120f) b.isVisible = false
            }
          }
        }

        BlockKind.DISAPPEARING_DASHED -> {
          if (b.config.triggerType == TriggerType.TIMER) {
            b.triggerElapsedMs += dt * 1000f
            val period = b.config.cyclePeriodMs.coerceAtLeast(600)
            val cyclePos = b.triggerElapsedMs % period
            val solidNow = cyclePos < period * 0.58f
            b.isSolid = solidNow
            b.isVisible = solidNow
          } else if (b.triggered) {
            b.triggerElapsedMs += dt * 1000f
            if (b.triggerElapsedMs >= b.config.activationDelayMs) {
              val resetWindow = b.config.activationDelayMs + b.config.cyclePeriodMs
              if (b.triggerElapsedMs < resetWindow) {
                b.isSolid = false
                b.isVisible = false
              } else {
                b.triggered = false
                b.triggerElapsedMs = 0f
                b.isSolid = true
                b.isVisible = true
              }
            }
          }
        }

        BlockKind.SUDDEN_WALL -> {
          val dist = distancePlayerToRect(b.x, b.y, b.config.width, b.config.height)
          if (!b.triggered && b.config.triggerType == TriggerType.PROXIMITY && dist <= b.config.activationDistance) {
            b.triggered = true
            soundEvents.add(EngineSoundEvent.Trap)
          }
          if (b.triggered) {
            b.triggerElapsedMs += dt * 1000f
            if (b.triggerElapsedMs >= b.config.activationDelayMs) {
              val targetX = b.config.x + b.config.moveDirX * b.config.moveRange
              val targetY = b.config.y + b.config.moveDirY * b.config.moveRange
              val prevX = b.x
              val prevY = b.y
              val stepDist = b.config.moveSpeed * dt
              val remX = targetX - b.x
              val remY = targetY - b.y
              val rem = hypot(remX, remY)
              if (rem <= stepDist) {
                b.x = targetX
                b.y = targetY
              } else if (rem > 0.01f) {
                b.x += (remX / rem) * stepDist
                b.y += (remY / rem) * stepDist
              }
              b.dx = b.x - prevX
              b.dy = b.y - prevY
            }
          }
        }

        else -> {}
      }
    }
  }

  private fun updatePlayerMovement(dt: Float, input: PlayerInput) {
    // Check gravity zones
    var targetGrav = level.gravityScale.sign.let { if (it == 0f) 1f else it }
    for (b in blocks) {
      if (b.config.kind == BlockKind.GRAVITY_ZONE &&
        rectsOverlap(playerX, playerY, hitboxW, hitboxH, b.x, b.y, b.config.width, b.config.height)
      ) {
        targetGrav = b.config.gravityMultiplier.sign.let { if (it == 0f) -1f else it }
      }
    }
    if (targetGrav != activeGravityDir) {
      activeGravityDir = targetGrav
      onGround = false
    }

    val maxSpeed = physics.moveSpeed * character.speedMultiplier
    val accel = if (onGround) physics.acceleration else physics.acceleration * physics.airControl
    val decel = if (onGround) physics.friction else physics.friction * 0.45f

    if (abs(input.moveX) > 0.05f) {
      facingRight = input.moveX > 0f
      playerVx += input.moveX * accel * dt
      playerVx = playerVx.coerceIn(-maxSpeed, maxSpeed)
      runAnimTime += dt * character.runAnimFps
    } else {
      val drop = decel * dt
      playerVx = when {
        abs(playerVx) <= drop -> 0f
        playerVx > 0f -> playerVx - drop
        else -> playerVx + drop
      }
    }

    if (onGround) {
      coyoteTimerSec = physics.coyoteTimeMs / 1000f
    } else {
      coyoteTimerSec = (coyoteTimerSec - dt).coerceAtLeast(0f)
    }

    val freshJump = input.jumpPressed && !prevJumpPressed
    prevJumpPressed = input.jumpPressed
    if (freshJump) {
      jumpBufferTimerSec = physics.jumpBufferMs / 1000f
    } else {
      jumpBufferTimerSec = (jumpBufferTimerSec - dt).coerceAtLeast(0f)
    }

    if (jumpBufferTimerSec > 0f && coyoteTimerSec > 0f) {
      val jumpVel = physics.jumpForce * character.jumpMultiplier
      playerVy = -jumpVel * activeGravityDir
      onGround = false
      coyoteTimerSec = 0f
      jumpBufferTimerSec = 0f
      soundEvents.add(EngineSoundEvent.Jump)
    }

    // Variable jump height cut when button released early
    if (!input.jumpHeld && playerVy * activeGravityDir < 0f) {
      playerVy *= 0.88f
    }

    // Apply gravity
    val g = physics.gravity * character.gravityMultiplier * activeGravityDir
    playerVy += g * dt
    val maxFall = physics.maxFallSpeed
    if (activeGravityDir > 0f) {
      playerVy = min(playerVy, maxFall)
    } else {
      playerVy = max(playerVy, -maxFall)
    }

    // Sub-step motion to prevent tunneling on low-end phones
    val steps = 2
    val subDt = dt / steps
    onGround = false
    repeat(steps) {
      // Horizontal
      playerX += playerVx * subDt
      resolveHorizontalCollisions()

      // Vertical
      playerY += playerVy * subDt
      resolveVerticalCollisions()
    }

    // Spawn trail points when moving fast
    trailCooldownSec -= dt
    if ((abs(playerVx) > 80f || !onGround) && trailCooldownSec <= 0f) {
      trail.add(TrailPoint(playerX + hitboxW * 0.5f, playerY + hitboxH * 0.5f))
      trailCooldownSec = 0.035f
    }

    // Out-of-bounds death
    if (playerY > level.worldHeight + 60f || playerY < -120f) {
      triggerDeath()
    }
  }

  private fun resolveHorizontalCollisions() {
    for (b in blocks) {
      if (!b.isSolid) continue
      if (rectsOverlap(playerX, playerY, hitboxW, hitboxH, b.x, b.y, b.config.width, b.config.height)) {
        if (b.config.kind == BlockKind.FAKE_SAFE_PATH) {
          triggerFakeFloor(b)
          continue
        }
        val overlapLeft = (playerX + hitboxW) - b.x
        val overlapRight = (b.x + b.config.width) - playerX
        val overlapTop = (playerY + hitboxH) - b.y
        val overlapBottom = (b.y + b.config.height) - playerY
        // If vertical penetration is smaller (e.g. a rising platform lifting into the player's feet),
        // let vertical resolution place the player on top instead of ejecting sideways off the edge.
        if (min(overlapTop, overlapBottom) < min(overlapLeft, overlapRight)) {
          continue
        }
        if (overlapLeft < overlapRight) {
          playerX = b.x - hitboxW
        } else {
          playerX = b.x + b.config.width
        }
        playerVx = 0f
      }
    }
  }

  private fun resolveVerticalCollisions() {
    for (b in blocks) {
      if (!b.isSolid) continue
      if (rectsOverlap(playerX, playerY, hitboxW, hitboxH, b.x, b.y, b.config.width, b.config.height)) {
        if (b.config.kind == BlockKind.FAKE_SAFE_PATH) {
          triggerFakeFloor(b)
          continue
        }
        val overlapTop = (playerY + hitboxH) - b.y
        val overlapBottom = (b.y + b.config.height) - playerY

        if (overlapTop <= overlapBottom) {
          playerY = b.y - hitboxH
          if (playerVy > 0f) playerVy = 0f
          if (activeGravityDir > 0f) {
            onGround = true
            onLandedOnBlock(b)
          }
        } else {
          playerY = b.y + b.config.height
          if (playerVy < 0f) playerVy = 0f
          if (activeGravityDir < 0f) {
            onGround = true
            onLandedOnBlock(b)
          }
        }
      }
    }
  }

  private fun onLandedOnBlock(b: RuntimeBlock) {
    when (b.config.kind) {
      BlockKind.FALLING_FLOOR, BlockKind.DISAPPEARING_DASHED -> {
        if (!b.triggered && b.config.triggerType != TriggerType.TIMER) {
          b.triggered = true
          b.triggerElapsedMs = 0f
          soundEvents.add(EngineSoundEvent.Trap)
        }
      }
      BlockKind.MOVING_PLATFORM -> {
        playerX += b.dx
        playerY += b.dy
      }
      BlockKind.BOUNCE_PAD -> {
        playerVy = -b.config.bounceVelocity * activeGravityDir
        onGround = false
        soundEvents.add(EngineSoundEvent.Jump)
      }
      else -> {}
    }
  }

  private fun triggerFakeFloor(b: RuntimeBlock) {
    b.isSolid = false
    b.isVisible = false
    soundEvents.add(EngineSoundEvent.Trap)
    repeat(8) {
      particles.add(
        Particle(
          x = b.x + Random.nextFloat() * b.config.width,
          y = b.y + Random.nextFloat() * b.config.height,
          vx = (Random.nextFloat() - 0.5f) * 140f,
          vy = -Random.nextFloat() * 90f,
          size = 7f,
          lifeSec = 0.35f,
          maxLifeSec = 0.35f,
          colorHex = level.palette.solidHex,
        )
      )
    }
  }

  private fun updateTrapsAndProjectiles(dt: Float) {
    for (t in traps) {
      when (t.config.kind) {
        TrapKind.HIDDEN_SPIKE -> {
          val dist = distancePlayerToRect(t.x, t.y, t.config.width, t.config.height)
          if (!t.triggered && t.config.triggerType == TriggerType.PROXIMITY && dist <= t.config.activationDistance) {
            t.triggered = true
            soundEvents.add(EngineSoundEvent.Trap)
          }
          if (t.triggered) {
            t.triggerElapsedMs += dt * 1000f
            if (t.triggerElapsedMs >= t.config.activationDelayMs) {
              t.emergeProgress = min(1f, t.emergeProgress + dt * 9f)
              t.active = t.emergeProgress >= 0.3f
            }
          }
        }

        TrapKind.MOVING_SAW -> {
          val speed = t.config.moveSpeed * difficultyMultiplier
          val range = t.config.moveRange.coerceAtLeast(1f)
          t.movePhase += (speed * dt) / range
          val wave = (1f - cos(t.movePhase * PI.toFloat())) * 0.5f
          t.x = t.config.x + t.config.moveDirX * range * wave
          t.y = t.config.y + t.config.moveDirY * range * wave
          t.rotationDeg = (t.rotationDeg + dt * 260f) % 360f
        }

        TrapKind.FALLING_CRUSHER -> {
          val horizDist = abs((playerX + hitboxW * 0.5f) - (t.x + t.config.width * 0.5f))
          if (!t.triggered && horizDist <= t.config.activationDistance && playerY > t.y) {
            t.triggered = true
            soundEvents.add(EngineSoundEvent.Trap)
          }
          if (t.triggered) {
            t.triggerElapsedMs += dt * 1000f
            if (t.triggerElapsedMs >= t.config.activationDelayMs) {
              t.y += t.config.moveSpeed * 2.2f * dt
            }
          }
        }

        TrapKind.PROJECTILE_CANNON -> {
          t.fireCooldownMs -= dt * 1000f
          if (t.fireCooldownMs <= 0f) {
            t.fireCooldownMs = (t.config.fireIntervalMs / difficultyMultiplier).coerceAtLeast(500f)
            val spd = t.config.moveSpeed * difficultyMultiplier
            val (vx, vy) = when (t.config.direction) {
              SpikeDirection.LEFT -> -spd to 0f
              SpikeDirection.RIGHT -> spd to 0f
              SpikeDirection.UP -> 0f to -spd
              SpikeDirection.DOWN -> 0f to spd
            }
            projectiles.add(
              RuntimeProjectile(
                id = "proj_${projectileCounter++}",
                x = t.x + t.config.width * 0.5f - 7f,
                y = t.y + t.config.height * 0.5f - 7f,
                vx = vx,
                vy = vy,
              )
            )
          }
        }

        TrapKind.LASER_BARRIER -> {
          t.triggerElapsedMs += dt * 1000f
          val cycle = t.config.fireIntervalMs.coerceAtLeast(700)
          t.active = (t.triggerElapsedMs % cycle) < (cycle * 0.55f)
        }

        TrapKind.STATIC_SPIKE -> {
          t.active = true
        }
      }

      if (t.active && t.config.collisionEnabled && t.config.kind != TrapKind.PROJECTILE_CANNON) {
        // Forgiving 3px inner hitbox so visual touches feel fair
        val pad = 3f
        if (rectsOverlap(
            playerX + pad, playerY + pad, (hitboxW - pad * 2f).coerceAtLeast(4f), (hitboxH - pad * 2f).coerceAtLeast(4f),
            t.x + pad, t.y + pad, (t.config.width - pad * 2f).coerceAtLeast(4f), (t.config.height - pad * 2f).coerceAtLeast(4f),
          )
        ) {
          applyTrapDamage(t.config.damageBehavior)
          return
        }
      }
    }

    // Update projectiles
    val iter = projectiles.iterator()
    while (iter.hasNext()) {
      val p = iter.next()
      p.x += p.vx * dt
      p.y += p.vy * dt
      if (p.x < -40f || p.x > level.worldWidth + 40f || p.y < -40f || p.y > level.worldHeight + 40f) {
        iter.remove()
        continue
      }
      if (rectsOverlap(playerX, playerY, hitboxW, hitboxH, p.x, p.y, p.size, p.size)) {
        iter.remove()
        triggerDeath()
        return
      }
      // Remove on hitting solid walls
      if (blocks.any { it.isSolid && it.config.kind == BlockKind.SOLID && rectsOverlap(p.x, p.y, p.size, p.size, it.x, it.y, it.config.width, it.config.height) }) {
        iter.remove()
      }
    }
  }

  private fun applyTrapDamage(behavior: DamageBehavior) {
    when (behavior) {
      DamageBehavior.INSTANT_DEATH -> triggerDeath()
      DamageBehavior.KNOCKBACK -> {
        playerVy = -420f * activeGravityDir
        playerVx = if (facingRight) -280f else 280f
        soundEvents.add(EngineSoundEvent.Trap)
      }
      DamageBehavior.TELEPORT_START -> {
        playerX = respawnX
        playerY = respawnY
        playerVx = 0f
        playerVy = 0f
        soundEvents.add(EngineSoundEvent.Trap)
      }
    }
  }

  private fun checkPickupsAndEvents() {
    for (c in level.coins) {
      if (c.id !in collectedCoinIds &&
        rectsOverlap(playerX, playerY, hitboxW, hitboxH, c.x - 14f, c.y - 14f, 28f, 28f)
      ) {
        collectedCoinIds.add(c.id)
        coinsCollectedThisRun += c.value
        soundEvents.add(EngineSoundEvent.Coin)
        repeat(6) {
          particles.add(
            Particle(
              x = c.x, y = c.y,
              vx = (Random.nextFloat() - 0.5f) * 160f,
              vy = (Random.nextFloat() - 0.5f) * 160f - 40f,
              size = 5f,
              lifeSec = 0.35f,
              maxLifeSec = 0.35f,
              colorHex = "#FFD147",
            )
          )
        }
      }
    }

    for (cp in level.checkpoints) {
      if (cp.id !in activatedCheckpoints &&
        rectsOverlap(playerX, playerY, hitboxW, hitboxH, cp.x, cp.y, cp.width, cp.height)
      ) {
        activatedCheckpoints.add(cp.id)
        respawnX = cp.x
        respawnY = cp.y + cp.height - hitboxH - 2f
        soundEvents.add(EngineSoundEvent.Coin)
      }
    }

    for (ev in level.events) {
      if (ev.id !in triggeredEvents &&
        rectsOverlap(playerX, playerY, hitboxW, hitboxH, ev.triggerX, ev.triggerY, ev.triggerWidth, ev.triggerHeight)
      ) {
        triggeredEvents.add(ev.id)
        if (ev.shiftExitX != 0f || ev.shiftExitY != 0f) {
          targetExitX = ev.shiftExitX
          targetExitY = ev.shiftExitY
          soundEvents.add(EngineSoundEvent.Trap)
        }
      }
    }
  }

  private fun checkExitReached() {
    if (rectsOverlap(playerX, playerY, hitboxW, hitboxH, exitX, exitY, level.exitWidth, level.exitHeight)) {
      outcome = SimulationOutcome.COMPLETED
      soundEvents.add(EngineSoundEvent.Win)
    }
  }

  fun triggerDeath() {
    if (outcome != SimulationOutcome.PLAYING) return
    deaths++
    outcome = SimulationOutcome.DYING
    deathTimerSec = 0f
    screenShakeSec = 0.25f
    soundEvents.add(EngineSoundEvent.Death)

    val cx = playerX + hitboxW * 0.5f
    val cy = playerY + hitboxH * 0.5f
    val count = character.deathParticleCount.coerceIn(6, 40)
    val style = when (deathEffectId) {
      "death_ring" -> DeathAnimStyle.SHOCKWAVE_RING
      "death_confetti" -> DeathAnimStyle.PIXEL_BURST
      else -> character.deathAnimStyle
    }
    if (style == DeathAnimStyle.SHOCKWAVE_RING) {
      particles.add(Particle(cx, cy, 0f, 0f, 12f, 0.42f, 0.42f, "#D63B1F", isRing = true))
    }
    repeat(count) { i ->
      val angle = (2.0 * PI * i / count) + (Random.nextFloat() * 0.35f)
      val speed = 120f + Random.nextFloat() * 230f
      val color = if (deathEffectId == "death_confetti" && i % 2 == 0) "#FFD147" else playerColorHex
      particles.add(
        Particle(
          x = cx,
          y = cy,
          vx = (cos(angle) * speed).toFloat(),
          vy = (sin(angle) * speed).toFloat() - 70f,
          size = 5f + Random.nextFloat() * 5f,
          lifeSec = 0.45f,
          maxLifeSec = 0.45f,
          colorHex = color,
        )
      )
    }
  }

  private fun updateParticles(dt: Float) {
    val iter = particles.iterator()
    while (iter.hasNext()) {
      val p = iter.next()
      p.lifeSec -= dt
      if (p.lifeSec <= 0f) {
        iter.remove()
      } else if (p.isRing) {
        p.size += dt * 260f
      } else {
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.vy += 650f * dt
      }
    }
  }

  private fun updateTrail(dt: Float) {
    val iter = trail.iterator()
    while (iter.hasNext()) {
      val t = iter.next()
      t.alpha -= dt * 2.5f
      if (t.alpha <= 0f) iter.remove()
    }
  }

  private fun distancePlayerToRect(rx: Float, ry: Float, rw: Float, rh: Float): Float {
    val px = playerX + hitboxW * 0.5f
    val py = playerY + hitboxH * 0.5f
    val cx = px.coerceIn(rx, rx + rw)
    val cy = py.coerceIn(ry, ry + rh)
    return hypot(px - cx, py - cy)
  }

  companion object {
    fun rectsOverlap(
      ax: Float, ay: Float, aw: Float, ah: Float,
      bx: Float, by: Float, bw: Float, bh: Float,
    ): Boolean = ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by
  }
}
