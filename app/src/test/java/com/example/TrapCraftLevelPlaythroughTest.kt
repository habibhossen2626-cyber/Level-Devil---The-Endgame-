package com.example

import com.example.data.DefaultConfigs
import com.example.data.DefaultLevels
import com.example.engine.GameSimulation
import com.example.engine.PlayerInput
import com.example.engine.SimulationOutcome
import com.example.model.DeveloperConfig
import com.example.model.LevelConfig
import com.example.viewmodel.HiddenAccessTapTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrapCraftLevelPlaythroughTest {

  @Test
  fun levels_1_through_5_are_all_completable_with_player_inputs() {
    val cfg = DefaultConfigs.createDefaultDeveloperConfig()
    val levels = DefaultLevels.createAll20Levels()

    // Level 1: Jump pit (x=506..620) & hidden spike (x=920..976)
    runScriptedPlaythrough(levels[0], cfg) { sim ->
      val shouldJump = sim.onGround && (sim.playerX in 460f..505f || sim.playerX in 865f..915f)
      PlayerInput(moveX = 1f, jumpPressed = shouldJump, jumpHeld = true)
    }

    // Level 2: Short-hop gap1 (356..470) before static spike (520..568), jump spike, then jump falling floor (640..810)
    runScriptedPlaythrough(levels[1], cfg) { sim ->
      val shouldJump = sim.onGround && (
        sim.playerX in 328f..355f ||
          sim.playerX in 478f..515f ||
          sim.playerX in 670f..748f
      )
      // Release jump mid-air over gap1 so short-hop lands safely on g2 before s1
      val holdJump = sim.playerX !in 356f..460f
      PlayerInput(moveX = 1f, jumpPressed = shouldJump, jumpHeld = holdJump)
    }

    // Level 3: Walk under ceiling trap (430..494), hop onto step1 (576) early to land before g2, hop g2 before t2 (880), clear t2 & t3 (1030..1074)
    runScriptedPlaythrough(levels[2], cfg) { sim ->
      val shouldJump = sim.onGround && (
        sim.playerX in 502f..522f ||
          sim.playerX in 635f..662f ||
          sim.playerX in 840f..865f ||
          sim.playerX in 950f..1006f
      )
      // Short-hop onto step1 and over t2 so player lands cleanly (~965) between t2 (932) and t3 (1030)
      val holdJump = sim.playerX !in 552f..625f && sim.playerX !in 858f..950f
      PlayerInput(moveX = 1f, jumpPressed = shouldJump, jumpHeld = holdJump)
    }

    // Level 4: Jump fake1 (396..536), jump fake2 (726..856), jump over pillar+wall spike (986..1050)
    runScriptedPlaythrough(levels[3], cfg) { sim ->
      val shouldJump = sim.onGround && (
        sim.playerX in 360f..390f ||
          sim.playerX in 690f..715f ||
          sim.playerX in 910f..932f
      )
      PlayerInput(moveX = 1f, jumpPressed = shouldJump, jumpHeld = true)
    }

    // Level 5: Ride mov1 across pit, jump over h1 on mid, ride mov2 to g2
    var landedMov1 = false
    var jumpedOffMov1 = false
    var landedMov2 = false
    var jumpedOffMov2 = false
    runScriptedPlaythrough(levels[4], cfg, maxFrames = 1400) { sim ->
      val mov1 = sim.blocks.first { it.config.id == "mov1" }
      val mov2 = sim.blocks.first { it.config.id == "mov2" }
      val onMov1 = sim.onGround && sim.playerX in (mov1.x - 10f)..(mov1.x + mov1.config.width) && sim.playerY in 515f..536f
      val onMov2 = sim.onGround && sim.playerX in (mov2.x - 10f)..(mov2.x + mov2.config.width) && sim.playerY in 495f..516f
      if (onMov1) landedMov1 = true
      if (onMov2) landedMov2 = true

      val moveX: Float
      val jump: Boolean
      when {
        !jumpedOffMov1 && sim.playerX < 310f && !landedMov1 -> {
          // Wait at g1 edge until mov1 turns right near its left stop, then jump onto it
          jump = sim.onGround && sim.playerX >= 235f && mov1.dx >= 0f && mov1.x in 315f..365f
          moveX = if (jump || !sim.onGround || sim.playerX < 245f) 1f else 0f
        }
        !jumpedOffMov1 -> {
          // Guide onto mov1 center, ride until right end (x >= 455), then leap to mid
          if (onMov1 && mov1.x >= 455f) {
            jumpedOffMov1 = true
            jump = true
            moveX = 1f
          } else {
            jump = false
            val centerDelta = (mov1.x + mov1.config.width * 0.5f) - (sim.playerX + 11f)
            moveX = (centerDelta / 14f).coerceIn(-1f, 1f)
          }
        }
        sim.playerX < 625f -> {
          moveX = 1f
          jump = false
        }
        !jumpedOffMov2 && sim.playerX in 625f..805f && !landedMov2 -> {
          val jumpH1 = sim.onGround && sim.playerX in 635f..668f
          val jumpToMov2 = sim.onGround && sim.playerX >= 730f && mov2.dx >= 0f && mov2.x in 815f..865f
          jump = jumpH1 || jumpToMov2
          moveX = if (jump || !sim.onGround || sim.playerX < 742f) 1f else 0f
        }
        !jumpedOffMov2 -> {
          if (onMov2 && mov2.x >= 925f) {
            jumpedOffMov2 = true
            jump = true
            moveX = 1f
          } else {
            jump = false
            val centerDelta = (mov2.x + mov2.config.width * 0.5f) - (sim.playerX + 11f)
            moveX = (centerDelta / 14f).coerceIn(-1f, 1f)
          }
        }
        else -> {
          moveX = 1f
          jump = false
        }
      }
      PlayerInput(moveX = moveX, jumpPressed = jump, jumpHeld = true)
    }
  }

  @Test
  fun hidden_access_tap_tracker_requires_7_taps_within_5_seconds() {
    val tracker = HiddenAccessTapTracker(requiredTaps = 7, windowMs = 5_000L)

    // 6 taps inside window must not unlock
    for (i in 0 until 6) {
      assertFalse(tracker.registerTap(nowMs = 1_000L + i * 200L))
    }
    // Wait 6 seconds -> old taps expire, 7th tap counts as 1st tap of new window
    assertFalse(tracker.registerTap(nowMs = 8_000L))
    // 6 more taps within 5 seconds -> reaches 7th tap and triggers!
    for (i in 1..5) {
      assertFalse(tracker.registerTap(nowMs = 8_000L + i * 150L))
    }
    assertTrue(tracker.registerTap(nowMs = 9_000L))
    // Tracker resets immediately after firing
    assertFalse(tracker.registerTap(nowMs = 9_100L))
  }

  private fun runScriptedPlaythrough(
    level: LevelConfig,
    cfg: DeveloperConfig,
    maxFrames: Int = 900,
    controller: (GameSimulation) -> PlayerInput,
  ) {
    val sim = GameSimulation(level, cfg.physics, cfg.character)
    var frame = 0
    while (sim.outcome == SimulationOutcome.PLAYING && frame < maxFrames) {
      sim.step(1f / 60f, controller(sim))
      frame++
    }
    assertEquals(
      "Level ${level.number} (${level.name}) failed to complete (outcome=${sim.outcome}, x=${sim.playerX}, y=${sim.playerY})",
      SimulationOutcome.COMPLETED,
      sim.outcome,
    )
  }
}
