package com.example

import com.example.data.DefaultConfigs
import com.example.data.DefaultLevels
import com.example.engine.GameSimulation
import com.example.engine.PlayerInput
import com.example.engine.SimulationOutcome
import com.example.model.*
import org.junit.Assert.*
import org.junit.Test

class TrapCraftAll20LevelsTest {

  private fun runScriptedPlaythrough(
    level: LevelConfig,
    cfg: DeveloperConfig,
    maxFrames: Int = 2600,
    extraDiag: (() -> String)? = null,
    controller: (GameSimulation, Int) -> PlayerInput,
  ): GameSimulation {
    val sim = GameSimulation(level, cfg.physics, cfg.character)
    var frame = 0
    while (sim.outcome == SimulationOutcome.PLAYING && frame < maxFrames) {
      sim.step(1f / 60f, controller(sim, frame))
      frame++
    }
    assertEquals(
      "Level ${level.number} (${level.name}) failed to complete at frame=$frame (outcome=${sim.outcome}, x=${sim.playerX}, y=${sim.playerY}, vy=${sim.playerVy}, grav=${sim.activeGravityDir}, cp=${sim.activatedCheckpoints}, extra=${extraDiag?.invoke() ?: ""})",
      SimulationOutcome.COMPLETED,
      sim.outcome,
    )
    return sim
  }

  private fun cfg() = DefaultConfigs.createDefaultDeveloperConfig()
  private fun levels() = DefaultLevels.createAll20Levels()

  @Test
  fun level_06_dashed_hop_completable() {
    val lvl = levels()[5]
    var landedDash1 = false
    var prevSaw2X = 830f
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2400) { sim, _ ->
      val saw1 = sim.traps.first { it.config.id == "saw1" }
      val saw2 = sim.traps.first { it.config.id == "saw2" }
      val saw2GoingRight = saw2.x >= prevSaw2X
      prevSaw2X = saw2.x
      val dash4 = sim.blocks.first { it.config.id == "dash4" }

      if (sim.onGround && sim.playerX in 236f..390f && sim.playerY in 515f..536f) {
        landedDash1 = true
      }

      val onStartWait = sim.onGround && sim.playerX in 180f..222f && saw1.y > 445f
      val waitDash1 = landedDash1 && sim.onGround && sim.playerX in 260f..355f && sim.playerY in 515f..536f && saw1.y < 485f
      // Leave mid_top near the end of dash4's OFF window (1450..1850ms of 2200ms) so dash4 turns SOLID right before we land ~1.3s later
      val dash4CycleMs = (sim.elapsedTimeSec * 1000f) % 2200f
      val onMidWait = sim.onGround && sim.playerX in 610f..695f && sim.playerY in 335f..355f &&
        (!saw2GoingRight || saw2.x < 850f || saw2.x > 910f || dash4CycleMs !in 1450f..1850f)

      val jump = sim.onGround && !onStartWait && !waitDash1 && !onMidWait && (
        sim.playerX in 185f..222f ||
          sim.playerX in 310f..365f ||
          sim.playerX in 545f..592f ||
          sim.playerX in 670f..699f ||
          sim.playerX in 850f..902f ||
          sim.playerX in 920f..1058f
      )
      val jumpHeld = !(sim.playerX < 310f && !landedDash1)
      val moveX = if (onStartWait || waitDash1 || onMidWait) 0f else 1f
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = jumpHeld)
    }
  }

  @Test
  fun level_07_closing_corridor_completable() {
    val lvl = levels()[6]
    var wallTriggered = false
    var jumpedFromStepLow = false
    var reachedEscape = false
    var reachedHighBridge = false
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2400) { sim, _ ->
      val wall = sim.blocks.first { it.config.id == "sudden_wall" }
      if (wall.triggered) wallTriggered = true
      if (sim.playerY > 455f) reachedEscape = false
      if (sim.onGround && sim.playerX in 470f..610f && sim.playerY in 388f..405f) {
        reachedEscape = true
      }
      if (sim.onGround && sim.playerY in 300f..320f && sim.playerX in 635f..840f) {
        reachedHighBridge = true
      }

      val moveX: Float
      val jump: Boolean
      when {
        !wallTriggered -> {
          jump = sim.onGround && (sim.playerX in 295f..325f || sim.playerX in 605f..628f)
          moveX = 1f
        }
        reachedHighBridge || sim.playerY < 370f -> {
          jump = sim.onGround && (sim.playerX in 790f..835f || sim.playerX in 935f..976f)
          moveX = 1f
        }
        reachedEscape -> {
          jump = sim.onGround && sim.playerX in 570f..608f
          moveX = 1f
        }
        sim.playerY in 478f..495f -> {
          jump = sim.onGround && sim.playerX in 688f..708f
          if (jump) jumpedFromStepLow = true
          moveX = if (sim.onGround && sim.playerX < 692f) 1f else -1f
        }
        jumpedFromStepLow && !sim.onGround && sim.playerY < 500f -> {
          jump = false
          moveX = -1f
        }
        else -> {
          jumpedFromStepLow = false
          jump = sim.onGround && sim.playerX in 605f..628f
          moveX = 1f
        }
      }
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = true)
    }
  }

  @Test
  fun level_08_saw_patrol_completable() {
    val lvl = levels()[7]
    var clearedSaw1 = false
    var prevSaw2Y = 350f
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2400) { sim, _ ->
      val saw1 = sim.traps.first { it.config.id == "saw1" }
      val saw2 = sim.traps.first { it.config.id == "saw2" }
      val saw2GoingUp = saw2.y <= prevSaw2Y
      prevSaw2Y = saw2.y
      val saw3 = sim.traps.first { it.config.id == "saw3" }

      if (sim.onGround && sim.playerX > 290f) clearedSaw1 = true

      val waitSaw1 = sim.onGround && !clearedSaw1 && sim.playerX in 185f..215f && saw1.x < 330f
      // Hold right inside jump zone (382..414) until saw2 is moving UP past 430..488
      val waitSaw2 = sim.onGround && clearedSaw1 && sim.playerX in 375f..414f && sim.playerY > 520f &&
        (!saw2GoingUp || saw2.y !in 430f..488f)
      val waitForSaw3 = sim.onGround && sim.playerX in 780f..825f && sim.playerY in 395f..415f && saw3.y in 380f..530f

      val jump = sim.onGround && !waitSaw1 && !waitSaw2 && !waitForSaw3 && (
        (!clearedSaw1 && sim.playerX in 185f..220f) ||
          (clearedSaw1 && sim.playerX in 375f..414f) ||
          sim.playerX in 570f..606f ||
          sim.playerX in 785f..826f ||
          sim.playerX in 990f..1026f
      )
      val lvl8JumpHeld = sim.playerX !in 780f..940f
      val moveX = when {
        waitSaw1 || waitForSaw3 -> 0f
        !clearedSaw1 && !sim.onGround && sim.playerX > 345f -> -0.35f
        waitSaw2 -> if (sim.playerX > 386f) -1f else 0f
        !sim.onGround && sim.playerX in 895f..975f -> 0.25f
        sim.playerX > lvl.exitX + 18f -> -1f
        else -> 1f
      }
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = lvl8JumpHeld)
    }
  }

  @Test
  fun level_09_five_pipes_completable() {
    val lvl = levels()[8]
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 1400) { sim, _ ->
      val onTop = sim.playerY < 270f
      val jumpTop = onTop && sim.onGround && (sim.playerX in 475f..508f || sim.playerX in 700f..736f)
      val jumpEnd = !onTop && sim.onGround && sim.playerX in 1010f..1038f
      val moveX = when {
        onTop -> 1f
        sim.playerX > lvl.exitX + 20f -> -1f
        else -> 1f
      }
      PlayerInput(moveX = moveX, jumpPressed = jumpTop || jumpEnd, jumpHeld = true)
    }
  }

  @Test
  fun level_10_tunnel_vision_completable() {
    val lvl = levels()[9]
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2400) { sim, _ ->
      val topSaw = sim.traps.first { it.config.id == "top_saw" }
      val waitForTopSaw = sim.onGround && sim.playerY in 595f..615f && sim.playerX in 820f..890f && topSaw.x > 740f
      val jumpTunnel = sim.onGround && sim.playerY > 560f && (
        sim.playerX in 455f..488f ||
          sim.playerX in 675f..708f ||
          sim.playerX in 865f..905f
      )
      val moveX = if (waitForTopSaw) 0f else 1f
      PlayerInput(moveX = moveX, jumpPressed = jumpTunnel, jumpHeld = true)
    }
  }

  @Test
  fun level_11_shifting_door_completable() {
    val lvl = levels()[10]
    var shifted = false
    var jumpedToBalcony = false
    var prevMovY = 530f
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 3200) { sim, _ ->
      if (sim.triggeredEvents.isNotEmpty()) shifted = true
      val mov = sim.blocks.first { it.config.id == "mov_mid" }
      val movGoingDown = mov.y >= prevMovY
      prevMovY = mov.y
      val sawTop = sim.traps.first { it.config.id == "saw_top" }
      val onMov = sim.onGround && sim.playerX in (mov.x - 10f)..(mov.x + mov.config.width) && sim.playerY < 540f && sim.playerY > 340f

      val moveX: Float
      val jump: Boolean
      when {
        !shifted && sim.playerX < 475f -> {
          jump = sim.onGround && sim.playerX in 415f..452f && mov.y >= 490f
          moveX = if (jump || !sim.onGround || sim.playerX < 425f) 1f else 0f
        }
        !shifted && onMov -> {
          jump = sim.onGround && mov.y >= 480f
          moveX = 1f
        }
        !shifted -> {
          jump = false
          moveX = if (sim.playerX < 980f) 1f else 0f
        }
        !jumpedToBalcony && !onMov && sim.playerX >= 690f -> {
          val waitAt750 = sim.onGround && sim.playerX in 735f..780f && (!movGoingDown || mov.y < 445f || mov.y > 495f)
          jump = sim.onGround && !waitAt750 && sim.playerX in 696f..730f
          moveX = if (waitAt750) 0f else -1f
        }
        !jumpedToBalcony && !onMov && sim.playerX in 480f..690f -> {
          jump = false
          val delta = (mov.x + mov.config.width * 0.5f) - (sim.playerX + 11f)
          moveX = (delta / 16f).coerceIn(-1f, 1f)
        }
        !jumpedToBalcony && onMov -> {
          if (mov.y <= 415f && sim.playerX >= 585f && sawTop.x > 840f) {
            jumpedToBalcony = true
            jump = true
            moveX = 1f
          } else {
            jump = false
            val targetX = mov.x + mov.config.width - 24f
            val delta = targetX - (sim.playerX + 11f)
            moveX = (delta / 10f).coerceIn(-1f, 1f)
          }
        }
        jumpedToBalcony && sim.playerX < 765f -> {
          jump = false
          moveX = 1f
        }
        else -> {
          jump = sim.onGround && sim.playerX in 770f..830f && sawTop.x < 860f
          moveX = if (sim.playerX < 845f) 1f else -1f
        }
      }
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = true)
    }
  }

  @Test
  fun level_12_cannon_alley_completable() {
    val lvl = levels()[11]
    var landedOnMid = false
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2000) { sim, _ ->
      val nearbyBullet = sim.projectiles.any { it.x > sim.playerX && it.x - sim.playerX < 130f && it.y in (sim.playerY - 24f)..(sim.playerY + 42f) }
      val onDash = sim.onGround && sim.playerX in 540f..680f
      val onMidEarly = sim.playerX in 720f..752f && sim.playerY in 440f..450f
      if (sim.onGround && sim.playerX in 720f..795f) landedOnMid = true
      val jump = sim.onGround && (
        sim.playerX in 445f..475f ||
          (onDash && sim.playerX in 550f..676f) ||
          sim.playerX in 750f..794f ||
          sim.playerX in 895f..928f ||
          (!onDash && nearbyBullet)
      )
      val dodgeOnMid = onMidEarly && !sim.onGround
      val moveX = when {
        !landedOnMid && !sim.onGround && !onDash && sim.playerX in 740f..805f && sim.playerY < 448f -> -1f
        dodgeOnMid -> 0f
        else -> 1f
      }
      val jumpHeld = !dodgeOnMid
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = jumpHeld)
    }
  }

  @Test
  fun level_13_upside_down_completable() {
    val lvl = levels()[12]
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2000) { sim, _ ->
      val onFloor = sim.activeGravityDir > 0f
      val onCeil = sim.activeGravityDir < 0f
      val jump = sim.onGround && (
        (onFloor && sim.playerX in 260f..292f) ||
          (onCeil && sim.playerX in 460f..496f) ||
          (onCeil && sim.playerX in 675f..716f)
      )
      PlayerInput(moveX = 1f, jumpPressed = jump, jumpHeld = true)
    }
  }

  @Test
  fun level_14_crumble_gauntlet_completable() {
    val lvl = levels()[13]
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2200) { sim, _ ->
      val saw1 = sim.traps.first { it.config.id == "saw1" }
      val saw2 = sim.traps.first { it.config.id == "saw2" }
      val waitSaw1 = sim.onGround && sim.playerX in 140f..192f && saw1.y < 515f
      val waitSaw2 = sim.onGround && sim.playerX in 660f..704f && saw2.y < 490f
      val jump = sim.onGround && !waitSaw1 && !waitSaw2 && (
        sim.playerX in 165f..194f ||
          sim.playerX in 265f..336f ||
          sim.playerX in 435f..496f ||
          sim.playerX in 585f..628f ||
          sim.playerX in 675f..708f ||
          sim.playerX in 775f..866f ||
          sim.playerX in 935f..1026f
      )
      val jumpHeld = !(sim.playerX in 160f..255f || sim.playerX in 435f..565f)
      val moveX = when {
        waitSaw1 || waitSaw2 -> 0f
        sim.playerX > lvl.exitX + 14f -> -1f
        !sim.onGround && sim.playerX in 565f..615f -> 0f
        else -> 1f
      }
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = jumpHeld)
    }
  }

  @Test
  fun level_15_mirage_hall_completable() {
    val lvl = levels()[14]
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2200) { sim, _ ->
      val sudden = sim.blocks.first { it.config.id == "sudden_w" }
      val waitSuddenOnRealC = sim.onGround && sim.playerX in 710f..745f && sudden.y < 365f
      val jump = sim.onGround && !waitSuddenOnRealC && (
        sim.playerX in 202f..234f ||
          sim.playerX in 348f..382f ||
          sim.playerX in 460f..490f ||
          sim.playerX in 542f..576f ||
          sim.playerX in 715f..754f ||
          sim.playerX in 830f..862f ||
          sim.playerX in 915f..948f ||
          sim.playerX in 1020f..1052f
      )
      val jumpHeld = sim.playerX !in 715f..825f
      val moveX = if (waitSuddenOnRealC) 0f else 1f
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = jumpHeld)
    }
  }

  @Test
  fun level_16_clockwork_shaft_completable() {
    val lvl = levels()[15]
    var jumpedToElev1 = false
    var jumpedOffElev1 = false
    var jumpedToElev2 = false
    var jumpedOffElev2 = false
    var prevElev1Y = 560f
    var prevElev2Y = 310f
    var prevSaw1X = 560f
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2800) { sim, _ ->
      val elev1 = sim.blocks.first { it.config.id == "elev1" }
      val elev1GoingDown = elev1.y >= prevElev1Y
      prevElev1Y = elev1.y
      val elev2 = sim.blocks.first { it.config.id == "elev2" }
      val elev2GoingDown = elev2.y >= prevElev2Y
      prevElev2Y = elev2.y
      val saw1 = sim.traps.first { it.config.id == "saw1" }
      val saw1GoingRight = saw1.x >= prevSaw1X
      prevSaw1X = saw1.x
      val bulletNear = sim.projectiles.any { it.x > sim.playerX && it.x - sim.playerX < 120f && it.y in (sim.playerY - 15f)..(sim.playerY + 40f) }

      val onElev1 = sim.onGround && sim.playerX in (elev1.x - 8f)..(elev1.x + elev1.config.width) && sim.playerY > 330f && sim.playerX < 460f
      val onElev2 = sim.onGround && sim.playerX in (elev2.x - 8f)..(elev2.x + elev2.config.width) && sim.playerX > 870f && sim.playerX < 1030f

      val moveX: Float
      val jump: Boolean
      when {
        !jumpedOffElev1 && !onElev1 && sim.playerX < 460f -> {
          if (!jumpedToElev1) {
            val waitOnStart = sim.onGround && sim.playerX in 180f..218f && (!elev1GoingDown || elev1.y < 430f || elev1.y > 495f)
            jump = sim.onGround && !waitOnStart && sim.playerX in 225f..255f
            if (jump) jumpedToElev1 = true
            moveX = if (waitOnStart) 0f else 1f
          } else {
            jump = false
            val targetX = elev1.x + elev1.config.width * 0.5f - 11f
            moveX = if (sim.playerX < 340f) 1f else ((targetX - sim.playerX) / 14f).coerceIn(-1f, 1f)
          }
        }
        !jumpedOffElev1 && onElev1 -> {
          if (elev1.y <= 405f && saw1.x > 610f) {
            jumpedOffElev1 = true
            jump = true
            moveX = 1f
          } else {
            jump = false
            val delta = (elev1.x + elev1.config.width * 0.5f) - (sim.playerX + 11f)
            moveX = (delta / 12f).coerceIn(-1f, 1f)
          }
        }
        sim.playerX < 500f && jumpedOffElev1 -> {
          jump = false
          moveX = 1f
        }
        sim.playerX in 495f..665f -> {
          val dash1CycleMs = (sim.elapsedTimeSec * 1000f) % 1900f
          val dashWindowReady = dash1CycleMs < 420f || dash1CycleMs > 1550f
          val sawSafe = !saw1GoingRight && saw1.x < 630f
          val waitDash = !dashWindowReady || !sawSafe || bulletNear
          jump = sim.onGround && !waitDash && sim.playerX in 625f..656f
          moveX = when {
            sim.onGround && sim.playerX < 625f -> 1f
            sim.onGround && waitDash -> 0f
            else -> 1f
          }
        }
        !jumpedOffElev2 && !onElev2 && sim.playerX in 665f..950f -> {
          if (!jumpedToElev2) {
            val waitElev2 = sim.onGround && sim.playerX in 795f..825f && (elev2.y < 285f || !elev2GoingDown)
            jump = sim.onGround && !waitElev2 && sim.playerX in 805f..836f
            if (jump) jumpedToElev2 = true
            moveX = if (waitElev2) 0f else 1f
          } else {
            jump = false
            val targetX = elev2.x + elev2.config.width * 0.5f - 11f
            moveX = if (sim.playerX < 905f) 1f else ((targetX - sim.playerX) / 14f).coerceIn(-1f, 1f)
          }
        }
        !jumpedOffElev2 && onElev2 -> {
          if (elev2.y <= 245f && !bulletNear) {
            jumpedOffElev2 = true
            jump = true
            moveX = 1f
          } else {
            jump = false
            val delta = (elev2.x + elev2.config.width * 0.5f) - (sim.playerX + 11f)
            moveX = (delta / 12f).coerceIn(-1f, 1f)
          }
        }
        else -> {
          jump = sim.onGround && bulletNear
          moveX = if (sim.playerX > lvl.exitX + 18f) -1f else 1f
        }
      }
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = true)
    }
  }

  @Test
  fun level_17_twin_towers_completable() {
    val lvl = levels()[16]
    var hitBounce = false
    var hitLedge1 = false
    var hitLedge2 = false
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2400) { sim, _ ->
      if (sim.playerVy < -680f) hitBounce = true
      if (sim.onGround && sim.playerX in 110f..220f && sim.playerY in 370f..395f) hitLedge1 = true
      if (sim.onGround && sim.playerX in 210f..315f && sim.playerY in 265f..290f) hitLedge2 = true
      val sawMid = sim.traps.first { it.config.id == "saw_mid" }

      val moveX: Float
      val jump: Boolean
      when {
        !hitLedge1 && !hitBounce -> {
          jump = sim.onGround && sim.playerX in 155f..186f
          moveX = if (sim.playerX > 225f) -0.4f else 1f
        }
        !hitLedge1 && hitBounce -> {
          jump = false
          moveX = if (sim.playerX > 155f) -1f else 0f
        }
        hitLedge1 && !hitLedge2 -> {
          jump = sim.onGround && sim.playerX in 148f..178f
          moveX = if (!sim.onGround && sim.playerX > 250f) 0f else 1f
        }
        sim.playerX < 365f -> {
          jump = sim.onGround && sim.playerX in 235f..282f
          moveX = 1f
        }
        sim.playerX in 390f..630f && sim.playerY in 195f..220f -> {
          jump = sim.onGround && (sim.playerX in 590f..626f || sawMid.x in (sim.playerX - 10f)..(sim.playerX + 85f))
          moveX = 1f
        }
        else -> {
          jump = sim.onGround && (
            (sim.playerX in 790f..818f && sim.activeGravityDir > 0f) ||
              (sim.playerX in 1070f..1084f && sim.activeGravityDir > 0f)
          )
          moveX = 1f
        }
      }
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = true)
    }
  }

  @Test
  fun level_18_devils_conveyor_completable() {
    val lvl = levels()[17]
    var jumpedToMov1 = false
    var jumpedOffMov1 = false
    var prevSaw2Y = 385f
    var prevMov1X = 705f
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2600) { sim, _ ->
      val saw1 = sim.traps.first { it.config.id == "saw1" }
      val saw2 = sim.traps.first { it.config.id == "saw2" }
      val saw2GoingUp = saw2.y <= prevSaw2Y
      prevSaw2Y = saw2.y
      val mov1 = sim.blocks.first { it.config.id == "mov1" }
      val mov1GoingRight = mov1.x >= prevMov1X
      prevMov1X = mov1.x
      val bulletNear = sim.projectiles.any { it.x > sim.playerX && it.x - sim.playerX < 130f && it.y in (sim.playerY - 16f)..(sim.playerY + 40f) }

      val onMov1 = sim.onGround && sim.playerX in (mov1.x - 8f)..(mov1.x + mov1.config.width) && sim.playerY in 475f..500f
      val moveX: Float
      val jump: Boolean
      when {
        sim.playerX < 535f -> {
          val waitSaw1 = sim.onGround && sim.playerX in 180f..212f && saw1.x < 390f
          jump = sim.onGround && !waitSaw1 && (
            sim.playerX in 185f..214f ||
              sim.playerX in 265f..346f ||
              sim.playerX in 405f..486f
          )
          moveX = if (waitSaw1) 0f else 1f
        }
        !jumpedOffMov1 && !onMov1 && sim.playerX < 840f -> {
          if (!jumpedToMov1 && sim.playerX <= 665f) {
            val waitMov = sim.playerX in 625f..662f && (mov1.x > 745f || !mov1GoingRight)
            jump = sim.onGround && (bulletNear || (!waitMov && sim.playerX in 635f..662f))
            if (jump && sim.playerX in 635f..662f) jumpedToMov1 = true
            moveX = if (waitMov) 0f else 1f
          } else {
            jumpedToMov1 = true
            jump = false
            val targetX = (mov1.x + 10f).coerceAtMost(770f)
            moveX = when {
              sim.playerX > targetX + 6f -> -1f
              sim.playerX < targetX - 6f -> 1f
              else -> 0f
            }
          }
        }
        !jumpedOffMov1 && onMov1 -> {
          val saw2Clear = (saw2GoingUp && saw2.y in 395f..470f) || (!saw2GoingUp && saw2.y < 405f)
          val crossingNow = saw2Clear && !bulletNear
          val maxMovRight = mov1.x + mov1.config.width - 24f
          if (sim.playerX >= 855f) {
            jumpedOffMov1 = true
            jump = true
            moveX = 1f
          } else if (crossingNow || (sim.playerX >= 785f && saw2.y < 435f)) {
            jump = false
            // Track mov1's right edge so we never walk off before mov1 reaches x=855 past saw2
            val targetX = minOf(maxMovRight, 865f)
            val delta = targetX - sim.playerX
            moveX = when {
              delta > 6f -> 1f
              delta < -6f -> -1f
              else -> 0f
            }
          } else {
            jump = sim.onGround && bulletNear && sim.playerX < 775f
            val holdX = minOf(mov1.x + 8f, 765f)
            val delta = holdX - sim.playerX
            moveX = when {
              delta > 6f -> 1f
              delta < -6f -> -1f
              else -> 0f
            }
          }
        }
        else -> {
          jump = sim.onGround && (bulletNear || sim.playerX in 985f..1066f)
          moveX = if (sim.playerX > lvl.exitX + 18f) -1f else 1f
        }
      }
      val jumpHeld = !(sim.playerX in 535f..665f && bulletNear)
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = jumpHeld)
    }
  }

  @Test
  fun level_19_labyrinth_of_lies_completable() {
    val lvl = levels()[18]
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2400) { sim, _ ->
      val sawFast = sim.traps.first { it.config.id == "saw_fast" }
      val sudden = sim.blocks.first { it.config.id == "sudden_gate" }
      val bulletNear = sim.projectiles.any { it.x > sim.playerX && it.x - sim.playerX < 130f && it.y in (sim.playerY - 16f)..(sim.playerY + 40f) }

      val moveX: Float
      val jump: Boolean
      when {
        sim.playerX < 250f -> {
          jump = sim.onGround && (sim.playerX in 158f..188f || sim.playerX in 260f..292f)
          moveX = 1f
        }
        sim.playerX in 250f..410f && sim.playerY > 400f -> {
          val waitSaw = sim.onGround && sim.playerX in 330f..358f && sawFast.y > 345f
          jump = sim.onGround && !waitSaw && sim.playerX in 325f..358f
          moveX = if (waitSaw) 0f else 1f
        }
        sim.playerX in 410f..590f -> {
          jump = sim.onGround && sim.playerX in 505f..536f
          moveX = 1f
        }
        sim.playerX in 595f..735f && sim.activeGravityDir > 0f -> {
          val waitSudden = sim.onGround && !sudden.triggered
          jump = sim.onGround && sudden.y >= 355f && sim.playerX in 695f..722f
          moveX = if (waitSudden && sim.playerX > 690f) 0f else 1f
        }
        else -> {
          jump = sim.onGround && bulletNear
          moveX = 1f
        }
      }
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = true)
    }
  }

  @Test
  fun level_20_the_final_trial_completable() {
    val lvl = levels()[19]
    var jumpedOffMovF = false
    runScriptedPlaythrough(lvl, cfg(), maxFrames = 2600) { sim, _ ->
      val sawA = sim.traps.first { it.config.id == "saw_a" }
      val sawB = sim.traps.first { it.config.id == "saw_b" }
      val movFinal = sim.blocks.first { it.config.id == "mov_final" }
      val bulletNear = sim.projectiles.any { it.x > sim.playerX && it.x - sim.playerX < 130f && it.y in (sim.playerY - 16f)..(sim.playerY + 40f) }

      val onMov = sim.onGround && sim.playerX in (movFinal.x - 8f)..(movFinal.x + movFinal.config.width) && sim.playerX > 920f && sim.playerX < 1050f

      val moveX: Float
      val jump: Boolean
      when {
        sim.playerX < 235f -> {
          val waitSawA = sim.onGround && sim.playerX in 170f..208f && sawA.y < 515f
          jump = sim.onGround && !waitSawA && sim.playerX in 175f..208f
          moveX = if (waitSawA) 0f else 1f
        }
        sim.playerX in 240f..340f -> {
          jump = sim.onGround && sim.playerX in 242f..332f
          moveX = 1f
        }
        sim.playerX in 380f..505f -> {
          jump = sim.onGround && sim.playerX in 405f..496f
          moveX = 1f
        }
        sim.playerX in 540f..675f && sim.activeGravityDir > 0f -> {
          jump = sim.onGround && sim.playerX in 542f..595f
          val brakeOntoCpPlat = "cp1" !in sim.activatedCheckpoints && !sim.onGround && sim.playerX > 485f && sim.playerY < 435f && sim.playerVy > 0f
          moveX = if (brakeOntoCpPlat) -1f else 1f
        }
        sim.activeGravityDir < 0f -> {
          val waitSawB = sim.onGround && sim.playerX in 705f..755f && sawB.x > 820f
          val waitSawBExit = sim.playerX in 825f..878f && sawB.x > 810f
          jump = sim.onGround && !waitSawB && !waitSawBExit && sim.playerX in 750f..795f && sawB.x in (sim.playerX - 10f)..(sim.playerX + 75f)
          moveX = when {
            waitSawB -> if (sim.playerX > 735f) -0.5f else 0f
            waitSawBExit -> if (sim.playerX > 845f) -1f else 0f
            else -> 1f
          }
        }
        !jumpedOffMovF && !onMov && sim.playerX in 880f..1015f -> {
          jump = false
          val holdBackBeforeSawB = sim.playerY < 160f && sawB.x > 815f
          moveX = when {
            holdBackBeforeSawB -> -1f
            sim.playerX < 945f -> 1f
            else -> {
              val delta = (movFinal.x + movFinal.config.width * 0.5f) - (sim.playerX + 11f)
              (delta / 18f).coerceIn(-1f, 1f)
            }
          }
        }
        !jumpedOffMovF && onMov -> {
          if (movFinal.y <= 255f && !bulletNear) {
            jumpedOffMovF = true
            jump = true
            moveX = 1f
          } else {
            jump = false
            val delta = (movFinal.x + movFinal.config.width * 0.5f) - (sim.playerX + 11f)
            moveX = (delta / 12f).coerceIn(-1f, 1f)
          }
        }
        else -> {
          jump = sim.onGround && (sim.playerX in 1068f..1090f || bulletNear)
          moveX = if (sim.playerX > lvl.exitX + 18f) -1f else 1f
        }
      }
      val jumpHeld = sim.playerX !in 0f..235f && sim.activeGravityDir > 0f
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = jumpHeld)
    }
  }

  @Test
  fun all_trap_kinds_checkpoints_and_respawn_behaviors_verified() {
    val cfg = cfg()

    // 1. FALLING_CRUSHER triggers when player passes underneath and kills player
    val crusherLvl = LevelConfig(
      id = "t_crusher", number = 1, name = "Crusher", difficulty = DifficultyTier.BEGINNER,
      spawnX = 50f, spawnY = 540f, exitX = 500f, exitY = 518f,
      blocks = listOf(LevelBlock("f", BlockKind.SOLID, 0f, 580f, 600f, 100f)),
      traps = listOf(TrapConfig("cr", TrapKind.FALLING_CRUSHER, 180f, 200f, 50f, 50f, activationDelayMs = 20, activationDistance = 70f, moveSpeed = 300f)),
    )
    val crSim = GameSimulation(crusherLvl, cfg.physics, cfg.character)
    repeat(160) {
      if (crSim.outcome == SimulationOutcome.PLAYING) {
        val mx = if (crSim.playerX < 195f) 1f else 0f
        crSim.step(1f / 60f, PlayerInput(moveX = mx))
      }
    }
    assertTrue("Falling crusher must trigger and kill player underneath", crSim.deaths >= 1)

    // 2. LASER_BARRIER cycles active/inactive on timer
    val laserLvl = LevelConfig(
      id = "t_laser", number = 1, name = "Laser", difficulty = DifficultyTier.BEGINNER,
      spawnX = 50f, spawnY = 540f, exitX = 500f, exitY = 518f,
      blocks = listOf(LevelBlock("f", BlockKind.SOLID, 0f, 580f, 600f, 100f)),
      traps = listOf(TrapConfig("ls", TrapKind.LASER_BARRIER, 160f, 450f, 16f, 130f, fireIntervalMs = 1000)),
    )
    val lsSim = GameSimulation(laserLvl, cfg.physics, cfg.character)
    repeat(30) { lsSim.step(1f / 60f, PlayerInput(moveX = 1f)) }
    assertTrue("Active laser must kill player on contact", lsSim.deaths >= 1)
    lsSim.resetForRespawn(fullReset = true)
    repeat(40) { lsSim.step(1f / 60f, PlayerInput(moveX = 0f)) }
    assertFalse("Laser should cycle inactive in off window", lsSim.traps.first().active)

    // 3. DISAPPEARING_DASHED collapses after landing and respawns on cycle
    val dashLvl = LevelConfig(
      id = "t_dash", number = 1, name = "Dash", difficulty = DifficultyTier.BEGINNER,
      spawnX = 60f, spawnY = 520f, exitX = 500f, exitY = 518f,
      blocks = listOf(
        LevelBlock("d", BlockKind.DISAPPEARING_DASHED, 40f, 560f, 160f, 20f, triggerType = TriggerType.COLLISION, activationDelayMs = 150, cyclePeriodMs = 700),
      ),
    )
    val dSim = GameSimulation(dashLvl, cfg.physics, cfg.character)
    repeat(15) { dSim.step(1f / 60f, PlayerInput()) }
    assertFalse("Dashed platform should turn non-solid after activationDelayMs", dSim.blocks.first().isSolid)

    // 4. CHECKPOINT preserves respawn position across death & respawn, fullReset restores initial spawn
    val cpLvl = LevelConfig(
      id = "t_cp", number = 1, name = "CP", difficulty = DifficultyTier.BEGINNER,
      spawnX = 50f, spawnY = 540f, exitX = 550f, exitY = 518f,
      blocks = listOf(LevelBlock("f", BlockKind.SOLID, 0f, 580f, 650f, 100f)),
      checkpoints = listOf(CheckpointData("cp1", 260f, 536f)),
    )
    val cpSim = GameSimulation(cpLvl, cfg.physics, cfg.character)
    repeat(50) { cpSim.step(1f / 60f, PlayerInput(moveX = 1f)) }
    assertTrue("Checkpoint cp1 should activate when reached", "cp1" in cpSim.activatedCheckpoints)
    cpSim.triggerDeath()
    repeat(30) { cpSim.step(1f / 60f, PlayerInput()) }
    assertEquals(SimulationOutcome.GAME_OVER, cpSim.outcome)
    cpSim.resetForRespawn(fullReset = false)
    assertEquals(260f, cpSim.playerX, 1f)
    assertEquals(1, cpSim.deaths)
    cpSim.resetForRespawn(fullReset = true)
    assertEquals(50f, cpSim.playerX, 1f)
    assertEquals(0, cpSim.deaths)
    assertTrue(cpSim.activatedCheckpoints.isEmpty())
  }
}
