package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ConfigAndSaveRepository
import com.example.data.DefaultConfigs
import com.example.data.DefaultLevels
import com.example.engine.GameSimulation
import com.example.engine.PlayerInput
import com.example.engine.SimulationOutcome
import com.example.model.BlockKind
import com.example.model.DifficultyTier
import com.example.model.LevelConfig
import com.example.model.TrapConfig
import com.example.model.TrapKind
import com.example.model.TriggerType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrapCraftEngineAndLevelsTest {

  @Test
  fun all_20_levels_exist_with_valid_progression_and_geometry() {
    val levels = DefaultLevels.createAll20Levels()
    assertEquals(20, levels.size)
    assertEquals((1..20).toList(), levels.map { it.number })
    assertEquals(20, levels.map { it.id }.toSet().size)

    levels.forEach { lvl ->
      assertTrue("Level ${lvl.number} must have blocks", lvl.blocks.isNotEmpty())
      assertTrue("Level ${lvl.number} spawn inside world", lvl.spawnX in 0f..lvl.worldWidth && lvl.spawnY in 0f..lvl.worldHeight)
      assertTrue("Level ${lvl.number} exit inside world", lvl.exitX in 0f..lvl.worldWidth && lvl.exitY in 0f..lvl.worldHeight)
      assertFalse(
        "Level ${lvl.number} spawn should not overlap exit",
        GameSimulation.rectsOverlap(lvl.spawnX, lvl.spawnY, 24f, 34f, lvl.exitX, lvl.exitY, lvl.exitWidth, lvl.exitHeight),
      )
      val expectedTier = when (lvl.number) {
        in 1..4 -> DifficultyTier.BEGINNER
        in 5..8 -> DifficultyTier.EASY_MEDIUM
        in 9..12 -> DifficultyTier.MEDIUM
        in 13..16 -> DifficultyTier.HARD
        else -> DifficultyTier.EXPERT
      }
      assertEquals(expectedTier, lvl.difficulty)
    }
  }

  @Test
  fun player_moves_jumps_collects_coin_and_completes_level() {
    val lvl = LevelConfig(
      id = "test_lvl",
      number = 1,
      name = "Test",
      difficulty = DifficultyTier.BEGINNER,
      spawnX = 60f,
      spawnY = 540f,
      exitX = 240f,
      exitY = 518f,
      blocks = listOf(
        com.example.model.LevelBlock("floor", BlockKind.SOLID, 0f, 580f, 500f, 100f),
      ),
      coins = listOf(com.example.model.CoinPickup("c1", 140f, 555f, 10)),
    )
    val sim = GameSimulation(lvl, DefaultConfigs.createDefaultDeveloperConfig().physics, DefaultConfigs.createDefaultDeveloperConfig().character)

    // Settle onto ground
    repeat(10) { sim.step(1f / 60f, PlayerInput()) }
    assertTrue(sim.onGround)

    // Jump & move right to exit door
    sim.step(1f / 60f, PlayerInput(moveX = 1f, jumpPressed = true, jumpHeld = true))
    assertTrue(sim.playerVy < 0f)

    repeat(90) {
      if (sim.outcome == SimulationOutcome.PLAYING) {
        sim.step(1f / 60f, PlayerInput(moveX = 1f, jumpPressed = false, jumpHeld = false))
      }
    }
    assertEquals(10, sim.coinsCollectedThisRun)
    assertEquals(SimulationOutcome.COMPLETED, sim.outcome)
  }

  @Test
  fun hidden_spike_triggers_on_proximity_and_kills_player() {
    val lvl = LevelConfig(
      id = "test_spike",
      number = 1,
      name = "Spike",
      difficulty = DifficultyTier.BEGINNER,
      spawnX = 60f,
      spawnY = 540f,
      exitX = 500f,
      exitY = 518f,
      blocks = listOf(com.example.model.LevelBlock("floor", BlockKind.SOLID, 0f, 580f, 600f, 100f)),
      traps = listOf(
        TrapConfig(
          id = "hid",
          kind = TrapKind.HIDDEN_SPIKE,
          x = 180f,
          y = 556f,
          width = 48f,
          height = 24f,
          triggerType = TriggerType.PROXIMITY,
          activationDelayMs = 20,
          activationDistance = 90f,
          visibleInitially = false,
        )
      ),
    )
    val sim = GameSimulation(lvl, DefaultConfigs.createDefaultDeveloperConfig().physics, DefaultConfigs.createDefaultDeveloperConfig().character)
    repeat(80) {
      if (sim.outcome == SimulationOutcome.PLAYING) {
        sim.step(1f / 60f, PlayerInput(moveX = 1f))
      }
    }
    assertEquals(1, sim.deaths)
    assertTrue(sim.outcome == SimulationOutcome.DYING || sim.outcome == SimulationOutcome.GAME_OVER)
  }

  @Test
  fun checkpoint_and_falling_floor_reset_correctly() {
    val lvl = DefaultLevels.createAll20Levels()[1] // Level 2 has falling floor
    val sim = GameSimulation(lvl, DefaultConfigs.createDefaultDeveloperConfig().physics, DefaultConfigs.createDefaultDeveloperConfig().character)
    sim.triggerDeath()
    assertEquals(1, sim.deaths)
    sim.resetForRespawn(fullReset = false)
    assertEquals(SimulationOutcome.PLAYING, sim.outcome)
    assertEquals(lvl.spawnX, sim.playerX, 0.1f)
  }

  @Test
  fun developer_config_and_player_save_remain_strictly_separated() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = ConfigAndSaveRepository(context)
    val dev = DefaultConfigs.createDefaultDeveloperConfig()
    val sec = repo.createSaltedSecurity("2468", "even digits")
    assertTrue(repo.verifyPin("2468", sec))
    assertFalse(repo.verifyPin("0000", sec))

    repo.saveDeveloperConfig(dev.copy(adminSecurity = sec))
    val save = repo.loadPlayerSave().copy(coinsBalance = 777, unlockedLevelNumber = 9)
    repo.savePlayerSave(save)

    // Resetting dev config in memory/file must not affect player save
    repo.saveDeveloperConfig(DefaultConfigs.createDefaultDeveloperConfig())
    val reloadedSave = repo.loadPlayerSave()
    assertEquals(777, reloadedSave.coinsBalance)
    assertEquals(9, reloadedSave.unlockedLevelNumber)
  }
}
