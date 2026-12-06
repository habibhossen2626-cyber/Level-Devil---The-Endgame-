package com.example.data

import com.example.model.*

/**
 * 20 complete, hand-crafted, distinct, and verified completable levels
 * inspired by minimalist 2D trap platformers across 5 difficulty tiers.
 *
 * World virtual space: 1280 x 720.
 * Player jump height ~117px, jump distance ~226px (comfortable gap <= 155px, step <= 92px).
 */
object DefaultLevels {

  private val paletteTerracotta = LevelPalette("#DF8556", "#8E3818", "#F2B705", "#5C1408", "#3A2218", "#D0D4D9")
  private val paletteAmber = LevelPalette("#F4A93F", "#8A5300", "#141416", "#6A1B00", "#4A2C00", "#D6DCE2")
  private val paletteCrimson = LevelPalette("#DA6E39", "#9B1A00", "#FFD147", "#4E0800", "#3D120A", "#D8DDE3")
  private val paletteSage = LevelPalette("#4D934B", "#B8E986", "#141416", "#234F22", "#1B3B1A", "#DCE2E6")
  private val palettePlum = LevelPalette("#C77B62", "#580071", "#F2B705", "#320042", "#2D003B", "#D8D6DF")
  private val paletteRose = LevelPalette("#B37863", "#510052", "#FFD147", "#2B002B", "#2F0E2E", "#DBDDE0")
  private val paletteObsidian = LevelPalette("#1B1C22", "#F2B705", "#34D1BF", "#D63B1F", "#FFF6E5", "#2B2C34")

  fun createAll20Levels(): List<LevelConfig> = listOf(
    level1(), level2(), level3(), level4(),
    level5(), level6(), level7(), level8(),
    level9(), level10(), level11(), level12(),
    level13(), level14(), level15(), level16(),
    level17(), level18(), level19(), level20(),
  )

  private fun boundaryWalls(w: Float = 1280f, h: Float = 720f): List<LevelBlock> = listOf(
    LevelBlock("wall_left", BlockKind.SOLID, 0f, 0f, 36f, h),
    LevelBlock("wall_right", BlockKind.SOLID, w - 36f, 0f, 36f, h),
    LevelBlock("ceil_top", BlockKind.SOLID, 0f, 0f, w, 40f),
  )

  // LEVEL 1: Beginner — Simple pit + one sneaky hidden spike near the door
  private fun level1() = LevelConfig(
    id = "level_01", number = 1, name = "First Step", subtitle = "Trust nothing near the door",
    difficulty = DifficultyTier.BEGINNER,
    spawnX = 96f, spawnY = 532f, exitX = 1130f, exitY = 518f, coinReward = 25,
    palette = paletteTerracotta,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 470f, 140f),
      LevelBlock("g2", BlockKind.SOLID, 620f, 580f, 624f, 140f),
    ),
    traps = listOf(
      TrapConfig("t1", TrapKind.HIDDEN_SPIKE, 920f, 556f, 56f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 90, 95f, visibleInitially = false),
    ),
    coins = listOf(
      CoinPickup("c1", 560f, 490f, 5),
      CoinPickup("c2", 948f, 470f, 10),
    ),
  )

  // LEVEL 2: Beginner — Two gaps, second bridge drops under your feet
  private fun level2() = LevelConfig(
    id = "level_02", number = 2, name = "Double Bluff", subtitle = "The second floor has commitment issues",
    difficulty = DifficultyTier.BEGINNER,
    spawnX = 90f, spawnY = 532f, exitX = 1140f, exitY = 518f, coinReward = 25,
    palette = paletteAmber,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 320f, 140f),
      LevelBlock("g2", BlockKind.SOLID, 470f, 580f, 170f, 140f),
      LevelBlock("fall1", BlockKind.FALLING_FLOOR, 640f, 580f, 170f, 40f, triggerType = TriggerType.PRESSURE, activationDelayMs = 140),
      LevelBlock("g3", BlockKind.SOLID, 910f, 580f, 334f, 140f),
    ),
    traps = listOf(
      TrapConfig("s1", TrapKind.STATIC_SPIKE, 520f, 556f, 48f, 24f, SpikeDirection.UP),
    ),
    coins = listOf(
      CoinPickup("c1", 412f, 495f, 5),
      CoinPickup("c2", 720f, 520f, 10),
      CoinPickup("c3", 860f, 495f, 5),
    ),
  )

  // LEVEL 3: Beginner — Low ceiling surprise + step climb
  private fun level3() = LevelConfig(
    id = "level_03", number = 3, name = "Low Ceiling", subtitle = "Watch your head on the way up",
    difficulty = DifficultyTier.BEGINNER,
    spawnX = 90f, spawnY = 532f, exitX = 1135f, exitY = 398f, coinReward = 30,
    palette = paletteCrimson,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 540f, 140f),
      LevelBlock("step1", BlockKind.SOLID, 576f, 520f, 220f, 200f),
      LevelBlock("g2", BlockKind.SOLID, 796f, 460f, 448f, 260f),
      LevelBlock("ceil_hang", BlockKind.SOLID, 380f, 40f, 340f, 260f),
    ),
    traps = listOf(
      TrapConfig("t1", TrapKind.HIDDEN_SPIKE, 430f, 300f, 64f, 24f, SpikeDirection.DOWN, TriggerType.PROXIMITY, 100, 115f, visibleInitially = false),
      TrapConfig("t2", TrapKind.STATIC_SPIKE, 880f, 436f, 52f, 24f, SpikeDirection.UP),
      TrapConfig("t3", TrapKind.HIDDEN_SPIKE, 1030f, 436f, 44f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 110, 90f, visibleInitially = false),
    ),
    coins = listOf(
      CoinPickup("c1", 340f, 535f, 5),
      CoinPickup("c2", 685f, 455f, 5),
      CoinPickup("c3", 906f, 365f, 10),
    ),
  )

  // LEVEL 4: Beginner — Fake safe bridge + wall spike surprise
  private fun level4() = LevelConfig(
    id = "level_04", number = 4, name = "Mirage Bridge", subtitle = "Not every green floor holds weight",
    difficulty = DifficultyTier.BEGINNER,
    spawnX = 96f, spawnY = 532f, exitX = 1130f, exitY = 518f, coinReward = 30,
    palette = paletteSage,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 360f, 140f),
      LevelBlock("fake1", BlockKind.FAKE_SAFE_PATH, 396f, 580f, 140f, 40f, triggerType = TriggerType.COLLISION, activationDelayMs = 60),
      LevelBlock("safe_mid", BlockKind.SOLID, 536f, 580f, 190f, 140f),
      LevelBlock("fake2", BlockKind.FAKE_SAFE_PATH, 726f, 580f, 130f, 40f, triggerType = TriggerType.COLLISION, activationDelayMs = 60),
      LevelBlock("g2", BlockKind.SOLID, 856f, 580f, 388f, 140f),
      LevelBlock("pillar", BlockKind.SOLID, 1010f, 492f, 40f, 88f),
    ),
    traps = listOf(
      TrapConfig("t_wall", TrapKind.HIDDEN_SPIKE, 986f, 516f, 24f, 44f, SpikeDirection.LEFT, TriggerType.PROXIMITY, 90, 90f, visibleInitially = false),
    ),
    coins = listOf(
      CoinPickup("c1", 466f, 470f, 10),
      CoinPickup("c2", 790f, 470f, 10),
      CoinPickup("c3", 1030f, 420f, 10),
    ),
  )

  // LEVEL 5: Easy/Medium — Moving platforms over spike pit + checkpoint
  private fun level5() = LevelConfig(
    id = "level_05", number = 5, name = "Moving Ground", subtitle = "Ride the shuttle, mind the edge",
    difficulty = DifficultyTier.EASY_MEDIUM,
    spawnX = 88f, spawnY = 532f, exitX = 1140f, exitY = 478f, coinReward = 35,
    palette = paletteTerracotta,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 240f, 140f),
      LevelBlock("mov1", BlockKind.MOVING_PLATFORM, 310f, 560f, 130f, 28f, moveSpeed = 135f, moveDirX = 1f, moveDirY = 0f, moveRange = 170f),
      LevelBlock("mid", BlockKind.SOLID, 630f, 540f, 140f, 180f),
      LevelBlock("mov2", BlockKind.MOVING_PLATFORM, 810f, 540f, 130f, 28f, moveSpeed = 155f, moveDirX = 1f, moveDirY = 0f, moveRange = 150f),
      LevelBlock("g2", BlockKind.SOLID, 1080f, 540f, 164f, 180f),
      LevelBlock("spike_floor", BlockKind.SOLID, 276f, 675f, 804f, 45f),
    ),
    traps = listOf(
      TrapConfig("s_pit", TrapKind.STATIC_SPIKE, 280f, 651f, 796f, 24f, SpikeDirection.UP),
      TrapConfig("h1", TrapKind.HIDDEN_SPIKE, 675f, 516f, 44f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 120, 85f, visibleInitially = false),
    ),
    checkpoints = listOf(CheckpointData("cp1", 642f, 496f)),
    coins = listOf(
      CoinPickup("c1", 440f, 485f, 10),
      CoinPickup("c2", 930f, 465f, 10),
    ),
  )

  // LEVEL 6: Easy/Medium — Dashed disappearing ledges across central spiked column (screenshot inspired!)
  private fun level6() = LevelConfig(
    id = "level_06", number = 6, name = "Dashed Hop", subtitle = "Dotted lines fade fast",
    difficulty = DifficultyTier.EASY_MEDIUM,
    spawnX = 96f, spawnY = 532f, exitX = 1130f, exitY = 238f, coinReward = 40,
    palette = palettePlum,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g_left", BlockKind.SOLID, 36f, 580f, 190f, 140f),
      LevelBlock("dash1", BlockKind.DISAPPEARING_DASHED, 236f, 560f, 180f, 16f, triggerType = TriggerType.COLLISION, activationDelayMs = 450, cyclePeriodMs = 2000),
      LevelBlock("dash2", BlockKind.DISAPPEARING_DASHED, 430f, 470f, 165f, 16f, triggerType = TriggerType.COLLISION, activationDelayMs = 420, cyclePeriodMs = 2000),
      LevelBlock("mid_top", BlockKind.SOLID, 610f, 380f, 90f, 28f),
      LevelBlock("dash3", BlockKind.DISAPPEARING_DASHED, 730f, 340f, 175f, 16f, triggerType = TriggerType.COLLISION, activationDelayMs = 420, cyclePeriodMs = 2000),
      LevelBlock("dash4", BlockKind.DISAPPEARING_DASHED, 920f, 300f, 140f, 16f, triggerType = TriggerType.TIMER, activationDelayMs = 0, cyclePeriodMs = 2200),
      LevelBlock("goal_ledge", BlockKind.SOLID, 1080f, 300f, 164f, 420f),
    ),
    traps = listOf(
      TrapConfig("saw1", TrapKind.MOVING_SAW, 390f, 385f, 38f, 38f, triggerType = TriggerType.TIMER, moveSpeed = 110f, moveDirX = 0f, moveDirY = 1f, moveRange = 130f),
      TrapConfig("saw2", TrapKind.MOVING_SAW, 830f, 260f, 38f, 38f, triggerType = TriggerType.TIMER, moveSpeed = 125f, moveDirX = 1f, moveDirY = 0f, moveRange = 120f),
    ),
    checkpoints = listOf(CheckpointData("cp1", 642f, 336f)),
    coins = listOf(
      CoinPickup("c1", 320f, 510f, 10),
      CoinPickup("c2", 510f, 420f, 10),
      CoinPickup("c3", 820f, 280f, 10),
    ),
  )

  // LEVEL 7: Easy/Medium — Sudden closing wall!
  private fun level7() = LevelConfig(
    id = "level_07", number = 7, name = "Closing Corridor", subtitle = "Walls move faster than you think",
    difficulty = DifficultyTier.EASY_MEDIUM,
    spawnX = 96f, spawnY = 532f, exitX = 1135f, exitY = 398f, coinReward = 40,
    palette = paletteAmber,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 1208f, 140f),
      LevelBlock("upper_deck", BlockKind.SOLID, 760f, 460f, 484f, 120f),
      LevelBlock("step_low", BlockKind.SOLID, 630f, 520f, 130f, 60f),
      LevelBlock("sudden_wall", BlockKind.SUDDEN_WALL, 730f, 180f, 42f, 260f, triggerType = TriggerType.PROXIMITY, activationDelayMs = 60, activationDistance = 170f, moveSpeed = 520f, moveDirX = 0f, moveDirY = 1f, moveRange = 190f),
      LevelBlock("escape_ledge", BlockKind.SOLID, 470f, 430f, 140f, 24f),
      LevelBlock("high_bridge", BlockKind.SOLID, 640f, 340f, 200f, 24f),
    ),
    traps = listOf(
      TrapConfig("s1", TrapKind.STATIC_SPIKE, 330f, 556f, 48f, 24f, SpikeDirection.UP),
      TrapConfig("h_door", TrapKind.HIDDEN_SPIKE, 980f, 436f, 52f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 95, 95f, visibleInitially = false),
    ),
    coins = listOf(
      CoinPickup("c1", 535f, 385f, 10),
      CoinPickup("c2", 740f, 295f, 10),
      CoinPickup("c3", 1005f, 370f, 10),
    ),
  )

  // LEVEL 8: Easy/Medium — Concentric square saw patrol
  private fun level8() = LevelConfig(
    id = "level_08", number = 8, name = "Saw Patrol", subtitle = "Rhythm beats rush",
    difficulty = DifficultyTier.EASY_MEDIUM,
    spawnX = 88f, spawnY = 532f, exitX = 1135f, exitY = 518f, coinReward = 40,
    palette = paletteTerracotta,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 380f, 140f),
      LevelBlock("mid1", BlockKind.SOLID, 470f, 500f, 140f, 24f),
      LevelBlock("mid2", BlockKind.SOLID, 680f, 440f, 150f, 24f),
      LevelBlock("g2", BlockKind.SOLID, 900f, 580f, 344f, 140f),
    ),
    traps = listOf(
      TrapConfig("saw1", TrapKind.MOVING_SAW, 240f, 536f, 40f, 40f, triggerType = TriggerType.TIMER, moveSpeed = 160f, moveDirX = 1f, moveDirY = 0f, moveRange = 140f),
      TrapConfig("saw2", TrapKind.MOVING_SAW, 520f, 350f, 42f, 42f, triggerType = TriggerType.TIMER, moveSpeed = 165f, moveDirX = 0f, moveDirY = 1f, moveRange = 175f),
      TrapConfig("saw3", TrapKind.MOVING_SAW, 880f, 390f, 42f, 42f, triggerType = TriggerType.TIMER, moveSpeed = 175f, moveDirX = 0f, moveDirY = 1f, moveRange = 195f),
      TrapConfig("h_end", TrapKind.HIDDEN_SPIKE, 1030f, 556f, 48f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 90, 90f, visibleInitially = false),
    ),
    checkpoints = listOf(CheckpointData("cp1", 735f, 396f)),
    coins = listOf(
      CoinPickup("c1", 540f, 455f, 10),
      CoinPickup("c2", 755f, 395f, 10),
      CoinPickup("c3", 965f, 525f, 10),
    ),
  )

  // LEVEL 9: Medium — 5-Pipe Green Maze (inspired by the green 5-shaft screenshot!)
  private fun level9() = LevelConfig(
    id = "level_09", number = 9, name = "Five Pipes", subtitle = "Four shafts trap you, one sets you free",
    difficulty = DifficultyTier.MEDIUM,
    spawnX = 96f, spawnY = 232f, exitX = 1110f, exitY = 478f, coinReward = 45,
    palette = paletteSage,
    blocks = boundaryWalls() + listOf(
      LevelBlock("top_corridor", BlockKind.SOLID, 36f, 280f, 1040f, 32f),
      // 4 decoy vertical shafts + 1 true exit column on right
      LevelBlock("p1_l", BlockKind.SOLID, 180f, 312f, 28f, 240f),
      LevelBlock("p1_r", BlockKind.SOLID, 270f, 312f, 28f, 240f),
      LevelBlock("p2_l", BlockKind.SOLID, 390f, 312f, 28f, 240f),
      LevelBlock("p2_r", BlockKind.SOLID, 480f, 312f, 28f, 240f),
      LevelBlock("p3_l", BlockKind.SOLID, 600f, 312f, 28f, 240f),
      LevelBlock("p3_r", BlockKind.SOLID, 690f, 312f, 28f, 240f),
      LevelBlock("p4_l", BlockKind.SOLID, 810f, 312f, 28f, 240f),
      LevelBlock("p4_r", BlockKind.SOLID, 900f, 312f, 28f, 240f),
      LevelBlock("exit_floor", BlockKind.SOLID, 1010f, 540f, 234f, 180f),
      LevelBlock("bridge_drop", BlockKind.FALLING_FLOOR, 510f, 280f, 90f, 32f, triggerType = TriggerType.PRESSURE, activationDelayMs = 130),
    ),
    traps = listOf(
      TrapConfig("sp1", TrapKind.STATIC_SPIKE, 208f, 520f, 62f, 24f, SpikeDirection.UP),
      TrapConfig("sp2", TrapKind.STATIC_SPIKE, 418f, 520f, 62f, 24f, SpikeDirection.UP),
      TrapConfig("sp3", TrapKind.STATIC_SPIKE, 628f, 520f, 62f, 24f, SpikeDirection.UP),
      TrapConfig("sp4", TrapKind.STATIC_SPIKE, 838f, 520f, 62f, 24f, SpikeDirection.UP),
      TrapConfig("hid_top", TrapKind.HIDDEN_SPIKE, 740f, 256f, 52f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 95, 95f, visibleInitially = false),
      TrapConfig("hid_end", TrapKind.HIDDEN_SPIKE, 1040f, 516f, 44f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 100, 85f, visibleInitially = false),
    ),
    coins = listOf(
      CoinPickup("c1", 330f, 235f, 10),
      CoinPickup("c2", 550f, 210f, 15),
      CoinPickup("c3", 960f, 235f, 10),
    ),
  )

  // LEVEL 10: Medium — Tunnel Vision (upper fake floor + lower tunnel inspired by screenshot!)
  private fun level10() = LevelConfig(
    id = "level_10", number = 10, name = "Tunnel Vision", subtitle = "Go under when the top betrays you",
    difficulty = DifficultyTier.MEDIUM,
    spawnX = 96f, spawnY = 392f, exitX = 1120f, exitY = 378f, coinReward = 50,
    palette = paletteAmber,
    blocks = boundaryWalls() + listOf(
      LevelBlock("top_left", BlockKind.SOLID, 36f, 440f, 220f, 280f),
      LevelBlock("fake_center", BlockKind.FAKE_SAFE_PATH, 380f, 440f, 470f, 36f, triggerType = TriggerType.COLLISION, activationDelayMs = 50),
      LevelBlock("mid_divider", BlockKind.SOLID, 360f, 480f, 520f, 65f),
      LevelBlock("tunnel_floor", BlockKind.SOLID, 256f, 640f, 750f, 80f),
      LevelBlock("top_right", BlockKind.SOLID, 1006f, 440f, 238f, 280f),
      LevelBlock("bounce", BlockKind.BOUNCE_PAD, 910f, 620f, 76f, 20f, bounceVelocity = 860f),
    ),
    traps = listOf(
      TrapConfig("tun_h1", TrapKind.HIDDEN_SPIKE, 500f, 616f, 52f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 100, 95f, visibleInitially = false),
      TrapConfig("tun_h2", TrapKind.HIDDEN_SPIKE, 720f, 616f, 52f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 100, 95f, visibleInitially = false),
      TrapConfig("top_saw", TrapKind.MOVING_SAW, 600f, 360f, 42f, 42f, triggerType = TriggerType.TIMER, moveSpeed = 190f, moveDirX = 1f, moveDirY = 0f, moveRange = 200f),
    ),
    checkpoints = listOf(CheckpointData("cp1", 310f, 596f)),
    coins = listOf(
      CoinPickup("c1", 610f, 595f, 15),
      CoinPickup("c2", 948f, 500f, 15),
    ),
  )

  // LEVEL 11: Medium — Shifting Exit Door + Triggered Wall
  private fun level11() = LevelConfig(
    id = "level_11", number = 11, name = "Shifting Door", subtitle = "The exit plays hard to get",
    difficulty = DifficultyTier.MEDIUM,
    spawnX = 96f, spawnY = 532f, exitX = 1070f, exitY = 518f, coinReward = 50,
    palette = paletteCrimson,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 420f, 140f),
      LevelBlock("mov_mid", BlockKind.MOVING_PLATFORM, 490f, 530f, 130f, 26f, moveSpeed = 160f, moveDirX = 0f, moveDirY = -1f, moveRange = 130f),
      LevelBlock("g2", BlockKind.SOLID, 690f, 580f, 554f, 140f),
      LevelBlock("high_balcony", BlockKind.SOLID, 760f, 380f, 240f, 28f),
    ),
    traps = listOf(
      TrapConfig("s_pit", TrapKind.STATIC_SPIKE, 456f, 696f, 234f, 24f, SpikeDirection.UP),
      TrapConfig("h_door_guard", TrapKind.HIDDEN_SPIKE, 1000f, 556f, 48f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 90, 100f, visibleInitially = false),
      TrapConfig("saw_top", TrapKind.MOVING_SAW, 810f, 336f, 38f, 38f, triggerType = TriggerType.TIMER, moveSpeed = 160f, moveDirX = 1f, moveDirY = 0f, moveRange = 140f),
    ),
    events = listOf(
      LevelTriggerEvent("ev_shift_door", 970f, 480f, 90f, 100f, "door_shift", shiftExitX = 840f, shiftExitY = 318f),
    ),
    checkpoints = listOf(CheckpointData("cp1", 715f, 536f)),
    coins = listOf(
      CoinPickup("c1", 555f, 365f, 15),
      CoinPickup("c2", 880f, 325f, 15),
    ),
  )

  // LEVEL 12: Medium — Cannon Alley
  private fun level12() = LevelConfig(
    id = "level_12", number = 12, name = "Cannon Alley", subtitle = "Duck, leap, and read the barrel",
    difficulty = DifficultyTier.MEDIUM,
    spawnX = 92f, spawnY = 532f, exitX = 1135f, exitY = 418f, coinReward = 55,
    palette = paletteRose,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 480f, 140f),
      LevelBlock("dash1", BlockKind.DISAPPEARING_DASHED, 540f, 530f, 140f, 18f, triggerType = TriggerType.COLLISION, activationDelayMs = 450, cyclePeriodMs = 1900),
      LevelBlock("mid", BlockKind.SOLID, 720f, 480f, 210f, 240f),
      LevelBlock("g2", BlockKind.SOLID, 970f, 480f, 274f, 240f),
    ),
    traps = listOf(
      TrapConfig("can1", TrapKind.PROJECTILE_CANNON, 1180f, 532f, 40f, 32f, SpikeDirection.LEFT, TriggerType.TIMER, fireIntervalMs = 1850, moveSpeed = 300f),
      TrapConfig("can2", TrapKind.PROJECTILE_CANNON, 1180f, 434f, 40f, 32f, SpikeDirection.LEFT, TriggerType.TIMER, fireIntervalMs = 2150, moveSpeed = 320f),
      TrapConfig("h_mid", TrapKind.HIDDEN_SPIKE, 800f, 456f, 48f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 100, 90f, visibleInitially = false),
    ),
    checkpoints = listOf(CheckpointData("cp1", 745f, 436f)),
    coins = listOf(
      CoinPickup("c1", 610f, 465f, 15),
      CoinPickup("c2", 950f, 410f, 15),
    ),
  )

  // LEVEL 13: Hard — Gravity Flip Challenge!
  private fun level13() = LevelConfig(
    id = "level_13", number = 13, name = "Upside Down", subtitle = "Ceiling is the new floor",
    difficulty = DifficultyTier.HARD,
    spawnX = 96f, spawnY = 532f, exitX = 1130f, exitY = 518f, coinReward = 60,
    palette = palettePlum,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g_start", BlockKind.SOLID, 36f, 580f, 260f, 140f),
      LevelBlock("grav_flip1", BlockKind.GRAVITY_ZONE, 280f, 120f, 580f, 500f, gravityMultiplier = -1f),
      LevelBlock("ceil_path", BlockKind.SOLID, 290f, 120f, 650f, 44f),
      LevelBlock("grav_normal", BlockKind.GRAVITY_ZONE, 860f, 120f, 170f, 500f, gravityMultiplier = 1f),
      LevelBlock("g_end", BlockKind.SOLID, 940f, 580f, 304f, 140f),
    ),
    traps = listOf(
      TrapConfig("floor_sp", TrapKind.STATIC_SPIKE, 300f, 696f, 640f, 24f, SpikeDirection.UP),
      TrapConfig("ceil_sp1", TrapKind.STATIC_SPIKE, 500f, 164f, 64f, 24f, SpikeDirection.DOWN),
      TrapConfig("ceil_hid", TrapKind.HIDDEN_SPIKE, 720f, 164f, 56f, 24f, SpikeDirection.DOWN, TriggerType.PROXIMITY, 90, 95f, visibleInitially = false),
    ),
    checkpoints = listOf(CheckpointData("cp1", 965f, 536f)),
    coins = listOf(
      CoinPickup("c1", 430f, 210f, 15),
      CoinPickup("c2", 635f, 210f, 15),
      CoinPickup("c3", 820f, 210f, 15),
    ),
  )

  // LEVEL 14: Hard — Crumble Gauntlet
  private fun level14() = LevelConfig(
    id = "level_14", number = 14, name = "Crumble Gauntlet", subtitle = "Keep moving or fall with the bricks",
    difficulty = DifficultyTier.HARD,
    spawnX = 90f, spawnY = 532f, exitX = 1135f, exitY = 418f, coinReward = 65,
    palette = paletteTerracotta,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 160f, 140f),
      LevelBlock("f1", BlockKind.FALLING_FLOOR, 230f, 560f, 110f, 32f, triggerType = TriggerType.PRESSURE, activationDelayMs = 110),
      LevelBlock("f2", BlockKind.FALLING_FLOOR, 390f, 520f, 110f, 32f, triggerType = TriggerType.PRESSURE, activationDelayMs = 110),
      LevelBlock("cp_island", BlockKind.SOLID, 560f, 500f, 150f, 220f),
      LevelBlock("f3", BlockKind.FALLING_FLOOR, 760f, 490f, 110f, 32f, triggerType = TriggerType.PRESSURE, activationDelayMs = 100),
      LevelBlock("f4", BlockKind.FALLING_FLOOR, 920f, 480f, 110f, 32f, triggerType = TriggerType.PRESSURE, activationDelayMs = 100),
      LevelBlock("g_end", BlockKind.SOLID, 1080f, 480f, 164f, 240f),
    ),
    traps = listOf(
      TrapConfig("saw1", TrapKind.MOVING_SAW, 340f, 410f, 40f, 40f, triggerType = TriggerType.TIMER, moveSpeed = 195f, moveDirX = 0f, moveDirY = 1f, moveRange = 175f),
      TrapConfig("saw2", TrapKind.MOVING_SAW, 850f, 360f, 42f, 42f, triggerType = TriggerType.TIMER, moveSpeed = 210f, moveDirX = 0f, moveDirY = 1f, moveRange = 190f),
      TrapConfig("h_cp", TrapKind.HIDDEN_SPIKE, 635f, 476f, 44f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 95, 85f, visibleInitially = false),
    ),
    checkpoints = listOf(CheckpointData("cp1", 580f, 456f)),
    coins = listOf(
      CoinPickup("c1", 285f, 500f, 15),
      CoinPickup("c2", 445f, 460f, 15),
      CoinPickup("c3", 975f, 420f, 20),
    ),
  )

  // LEVEL 15: Hard — Mirage Hall (fake safe paths + sudden walls)
  private fun level15() = LevelConfig(
    id = "level_15", number = 15, name = "Mirage Hall", subtitle = "Half the floor is an illusion",
    difficulty = DifficultyTier.HARD,
    spawnX = 90f, spawnY = 532f, exitX = 1135f, exitY = 338f, coinReward = 70,
    palette = paletteCrimson,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 200f, 140f),
      LevelBlock("fake_a", BlockKind.FAKE_SAFE_PATH, 260f, 580f, 130f, 36f),
      LevelBlock("real_a", BlockKind.SOLID, 290f, 490f, 95f, 24f),
      LevelBlock("real_b", BlockKind.SOLID, 460f, 450f, 120f, 24f),
      LevelBlock("fake_b", BlockKind.FAKE_SAFE_PATH, 620f, 450f, 130f, 28f),
      LevelBlock("real_c", BlockKind.SOLID, 650f, 370f, 110f, 24f),
      LevelBlock("sudden_w", BlockKind.SUDDEN_WALL, 870f, 210f, 36f, 180f, triggerType = TriggerType.PROXIMITY, activationDelayMs = 60, activationDistance = 135f, moveSpeed = 540f, moveDirX = 0f, moveDirY = 1f, moveRange = 175f),
      LevelBlock("real_d", BlockKind.SOLID, 820f, 400f, 130f, 24f),
      LevelBlock("g_end", BlockKind.SOLID, 1020f, 400f, 224f, 320f),
    ),
    traps = listOf(
      TrapConfig("sp_a", TrapKind.STATIC_SPIKE, 495f, 426f, 44f, 24f, SpikeDirection.UP),
      TrapConfig("hid_end", TrapKind.HIDDEN_SPIKE, 1055f, 376f, 48f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 85, 85f, visibleInitially = false),
    ),
    checkpoints = listOf(CheckpointData("cp1", 675f, 326f)),
    coins = listOf(
      CoinPickup("c1", 335f, 440f, 15),
      CoinPickup("c2", 705f, 320f, 15),
      CoinPickup("c3", 940f, 330f, 20),
    ),
  )

  // LEVEL 16: Hard — Clockwork Shaft (elevators + timer platforms + cannons)
  private fun level16() = LevelConfig(
    id = "level_16", number = 16, name = "Clockwork Shaft", subtitle = "Time your jump to the ticking frame",
    difficulty = DifficultyTier.HARD,
    spawnX = 96f, spawnY = 532f, exitX = 1130f, exitY = 198f, coinReward = 75,
    palette = paletteAmber,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 240f, 140f),
      LevelBlock("elev1", BlockKind.MOVING_PLATFORM, 320f, 560f, 120f, 26f, moveSpeed = 145f, moveDirX = 0f, moveDirY = -1f, moveRange = 180f),
      LevelBlock("mid", BlockKind.SOLID, 500f, 380f, 160f, 28f),
      LevelBlock("dash1", BlockKind.DISAPPEARING_DASHED, 710f, 330f, 130f, 18f, triggerType = TriggerType.TIMER, cyclePeriodMs = 1900),
      LevelBlock("elev2", BlockKind.MOVING_PLATFORM, 890f, 310f, 120f, 26f, moveSpeed = 160f, moveDirX = 0f, moveDirY = -1f, moveRange = 110f),
      LevelBlock("goal", BlockKind.SOLID, 1060f, 260f, 184f, 460f),
    ),
    traps = listOf(
      TrapConfig("can1", TrapKind.PROJECTILE_CANNON, 1190f, 330f, 38f, 30f, SpikeDirection.LEFT, TriggerType.TIMER, fireIntervalMs = 1750, moveSpeed = 340f),
      TrapConfig("saw1", TrapKind.MOVING_SAW, 560f, 250f, 40f, 40f, triggerType = TriggerType.TIMER, moveSpeed = 185f, moveDirX = 1f, moveDirY = 0f, moveRange = 120f),
    ),
    checkpoints = listOf(CheckpointData("cp1", 530f, 336f)),
    coins = listOf(
      CoinPickup("c1", 380f, 360f, 15),
      CoinPickup("c2", 775f, 275f, 20),
      CoinPickup("c3", 950f, 180f, 20),
    ),
  )

  // LEVEL 17: Expert — Twin Towers (vertical climb + gravity flip + wall spikes)
  private fun level17() = LevelConfig(
    id = "level_17", number = 17, name = "Twin Towers", subtitle = "Ascend the purple spire",
    difficulty = DifficultyTier.EXPERT,
    spawnX = 96f, spawnY = 532f, exitX = 1130f, exitY = 178f, coinReward = 85,
    palette = palettePlum,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 250f, 140f),
      LevelBlock("tower1", BlockKind.SOLID, 320f, 240f, 44f, 480f),
      LevelBlock("bounce1", BlockKind.BOUNCE_PAD, 210f, 560f, 70f, 20f, bounceVelocity = 780f),
      LevelBlock("ledge1", BlockKind.SOLID, 110f, 415f, 110f, 24f),
      LevelBlock("ledge2", BlockKind.SOLID, 210f, 310f, 110f, 24f),
      LevelBlock("bridge_mid", BlockKind.DISAPPEARING_DASHED, 390f, 240f, 240f, 18f, triggerType = TriggerType.COLLISION, activationDelayMs = 360, cyclePeriodMs = 1800),
      LevelBlock("tower2_top", BlockKind.SOLID, 670f, 260f, 150f, 28f),
      LevelBlock("grav_zone", BlockKind.GRAVITY_ZONE, 840f, 80f, 190f, 340f, gravityMultiplier = -1f),
      LevelBlock("ceil_run", BlockKind.SOLID, 820f, 80f, 240f, 36f),
      LevelBlock("goal_plat", BlockKind.SOLID, 1070f, 240f, 174f, 480f),
    ),
    traps = listOf(
      TrapConfig("ws1", TrapKind.STATIC_SPIKE, 296f, 440f, 24f, 64f, SpikeDirection.LEFT),
      TrapConfig("saw_mid", TrapKind.MOVING_SAW, 480f, 180f, 44f, 44f, triggerType = TriggerType.TIMER, moveSpeed = 230f, moveDirX = 1f, moveDirY = 0f, moveRange = 140f),
      TrapConfig("hid_goal", TrapKind.HIDDEN_SPIKE, 1085f, 216f, 44f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 80, 90f, visibleInitially = false),
    ),
    checkpoints = listOf(CheckpointData("cp1", 720f, 216f)),
    coins = listOf(
      CoinPickup("c1", 160f, 370f, 20),
      CoinPickup("c2", 505f, 165f, 20),
      CoinPickup("c3", 940f, 145f, 25),
    ),
  )

  // LEVEL 18: Expert — Devil's Conveyor (fast saws + collapsing bridge + cannons)
  private fun level18() = LevelConfig(
    id = "level_18", number = 18, name = "Devil's Conveyor", subtitle = "Every plank crumbles behind you",
    difficulty = DifficultyTier.EXPERT,
    spawnX = 86f, spawnY = 532f, exitX = 1140f, exitY = 518f, coinReward = 90,
    palette = paletteCrimson,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 180f, 140f),
      LevelBlock("f1", BlockKind.FALLING_FLOOR, 250f, 580f, 100f, 32f, activationDelayMs = 85),
      LevelBlock("f2", BlockKind.FALLING_FLOOR, 390f, 550f, 100f, 32f, activationDelayMs = 85),
      LevelBlock("cp_plat", BlockKind.SOLID, 535f, 520f, 130f, 200f),
      LevelBlock("mov1", BlockKind.MOVING_PLATFORM, 705f, 520f, 115f, 26f, moveSpeed = 210f, moveDirX = 1f, moveDirY = 0f, moveRange = 145f),
      LevelBlock("f3", BlockKind.FALLING_FLOOR, 975f, 550f, 95f, 32f, activationDelayMs = 85),
      LevelBlock("g2", BlockKind.SOLID, 1105f, 580f, 139f, 140f),
    ),
    traps = listOf(
      TrapConfig("saw1", TrapKind.MOVING_SAW, 300f, 440f, 44f, 44f, triggerType = TriggerType.TIMER, moveSpeed = 240f, moveDirX = 1f, moveDirY = 0f, moveRange = 180f),
      TrapConfig("saw2", TrapKind.MOVING_SAW, 810f, 385f, 44f, 44f, triggerType = TriggerType.TIMER, moveSpeed = 245f, moveDirX = 0f, moveDirY = 1f, moveRange = 175f),
      TrapConfig("can1", TrapKind.PROJECTILE_CANNON, 1190f, 492f, 38f, 30f, SpikeDirection.LEFT, TriggerType.TIMER, fireIntervalMs = 1450, moveSpeed = 380f),
    ),
    checkpoints = listOf(CheckpointData("cp1", 575f, 476f)),
    coins = listOf(
      CoinPickup("c1", 300f, 520f, 20),
      CoinPickup("c2", 790f, 455f, 25),
      CoinPickup("c3", 1020f, 480f, 25),
    ),
  )

  // LEVEL 19: Expert — Labyrinth of Lies (multi-stage trap sequence)
  private fun level19() = LevelConfig(
    id = "level_19", number = 19, name = "Labyrinth of Lies", subtitle = "Even the shortcuts are decoys",
    difficulty = DifficultyTier.EXPERT,
    spawnX = 92f, spawnY = 532f, exitX = 1130f, exitY = 238f, coinReward = 95,
    palette = paletteRose,
    blocks = boundaryWalls() + listOf(
      LevelBlock("g1", BlockKind.SOLID, 36f, 580f, 260f, 140f),
      LevelBlock("fake_low", BlockKind.FAKE_SAFE_PATH, 320f, 580f, 200f, 36f),
      LevelBlock("high1", BlockKind.SOLID, 250f, 470f, 110f, 24f),
      LevelBlock("dash1", BlockKind.DISAPPEARING_DASHED, 410f, 410f, 130f, 18f, triggerType = TriggerType.COLLISION, activationDelayMs = 340, cyclePeriodMs = 1700),
      LevelBlock("cp_block", BlockKind.SOLID, 595f, 370f, 130f, 28f),
      LevelBlock("sudden_gate", BlockKind.SUDDEN_WALL, 750f, 190f, 36f, 175f, triggerType = TriggerType.PROXIMITY, activationDelayMs = 55, activationDistance = 140f, moveSpeed = 580f, moveDirX = 0f, moveDirY = 1f, moveRange = 175f),
      LevelBlock("grav_mid", BlockKind.GRAVITY_ZONE, 770f, 140f, 180f, 260f, gravityMultiplier = -1f),
      LevelBlock("ceil_b", BlockKind.SOLID, 760f, 140f, 210f, 34f),
      LevelBlock("goal_plat", BlockKind.SOLID, 1050f, 300f, 194f, 420f),
    ),
    traps = listOf(
      TrapConfig("hid1", TrapKind.HIDDEN_SPIKE, 190f, 556f, 48f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 75, 95f, visibleInitially = false),
      TrapConfig("saw_fast", TrapKind.MOVING_SAW, 475f, 280f, 44f, 44f, triggerType = TriggerType.TIMER, moveSpeed = 240f, moveDirX = 0f, moveDirY = 1f, moveRange = 160f),
      TrapConfig("can_top", TrapKind.PROJECTILE_CANNON, 1190f, 250f, 38f, 30f, SpikeDirection.LEFT, TriggerType.TIMER, fireIntervalMs = 1500, moveSpeed = 380f),
    ),
    checkpoints = listOf(CheckpointData("cp1", 635f, 326f)),
    coins = listOf(
      CoinPickup("c1", 305f, 420f, 20),
      CoinPickup("c2", 475f, 355f, 25),
      CoinPickup("c3", 865f, 205f, 30),
    ),
  )

  // LEVEL 20: Expert Finale — The Final Trial
  private fun level20() = LevelConfig(
    id = "level_20", number = 20, name = "The Final Trial", subtitle = "Survive everything you learned",
    difficulty = DifficultyTier.EXPERT,
    spawnX = 88f, spawnY = 532f, exitX = 1138f, exitY = 198f, coinReward = 150,
    palette = paletteObsidian,
    blocks = boundaryWalls() + listOf(
      LevelBlock("start_g", BlockKind.SOLID, 36f, 580f, 175f, 140f),
      LevelBlock("f1", BlockKind.FALLING_FLOOR, 240f, 550f, 95f, 28f, activationDelayMs = 80),
      LevelBlock("dash_low", BlockKind.DISAPPEARING_DASHED, 380f, 490f, 120f, 18f, triggerType = TriggerType.COLLISION, activationDelayMs = 320, cyclePeriodMs = 1600),
      LevelBlock("cp_plat", BlockKind.SOLID, 540f, 440f, 130f, 28f),
      LevelBlock("grav_f", BlockKind.GRAVITY_ZONE, 680f, 100f, 210f, 360f, gravityMultiplier = -1f),
      LevelBlock("ceil_final", BlockKind.SOLID, 675f, 100f, 235f, 36f),
      LevelBlock("mov_final", BlockKind.MOVING_PLATFORM, 930f, 290f, 105f, 24f, moveSpeed = 200f, moveDirX = 0f, moveDirY = -1f, moveRange = 95f),
      LevelBlock("goal_plat", BlockKind.SOLID, 1085f, 260f, 159f, 460f),
    ),
    traps = listOf(
      TrapConfig("saw_a", TrapKind.MOVING_SAW, 295f, 415f, 44f, 44f, triggerType = TriggerType.TIMER, moveSpeed = 250f, moveDirX = 0f, moveDirY = 1f, moveRange = 175f),
      TrapConfig("hid_cp", TrapKind.HIDDEN_SPIKE, 615f, 416f, 44f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 75, 85f, visibleInitially = false),
      TrapConfig("saw_b", TrapKind.MOVING_SAW, 770f, 165f, 44f, 44f, triggerType = TriggerType.TIMER, moveSpeed = 240f, moveDirX = 1f, moveDirY = 0f, moveRange = 135f),
      TrapConfig("can_final", TrapKind.PROJECTILE_CANNON, 1190f, 210f, 38f, 30f, SpikeDirection.LEFT, TriggerType.TIMER, fireIntervalMs = 1350, moveSpeed = 400f),
      TrapConfig("hid_door", TrapKind.HIDDEN_SPIKE, 1092f, 236f, 42f, 24f, SpikeDirection.UP, TriggerType.PROXIMITY, 75, 95f, visibleInitially = false),
    ),
    checkpoints = listOf(CheckpointData("cp1", 560f, 396f)),
    coins = listOf(
      CoinPickup("c1", 285f, 490f, 25),
      CoinPickup("c2", 440f, 435f, 25),
      CoinPickup("c3", 790f, 170f, 35),
      CoinPickup("c4", 980f, 180f, 40),
    ),
  )
}
