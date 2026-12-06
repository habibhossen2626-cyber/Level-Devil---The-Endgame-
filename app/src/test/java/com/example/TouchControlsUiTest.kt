package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.DefaultConfigs
import com.example.model.ControlConfig
import com.example.model.ControlLayoutMode
import com.example.ui.game.TouchControlsOverlay
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TouchControlsUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  private fun buildControlsForMode(mode: ControlLayoutMode): ControlConfig {
    val base = DefaultConfigs.createDefaultDeveloperConfig().controls
    return when (mode) {
      ControlLayoutMode.BUTTONS -> base.copy(layoutMode = ControlLayoutMode.BUTTONS)
      ControlLayoutMode.LEFT_HANDED -> base.copy(
        layoutMode = ControlLayoutMode.LEFT_HANDED,
        leftButton = base.leftButton.copy(xFraction = 0.75f),
        rightButton = base.rightButton.copy(xFraction = 0.88f),
        jumpButton = base.jumpButton.copy(xFraction = 0.12f),
      )
      ControlLayoutMode.JOYSTICK -> base.copy(
        layoutMode = ControlLayoutMode.JOYSTICK,
        joystick = base.joystick.copy(enabled = true),
      )
    }
  }

  private fun runAll3ModesOnCurrentScreenSize() {
    var activeMode by mutableStateOf(ControlLayoutMode.BUTTONS)
    var moveX by mutableFloatStateOf(0f)
    var jumpHeld by mutableStateOf(false)
    var rootWidthPx = 0f
    var rootHeightPx = 0f
    var densityPx = 1f

    composeRule.setContent {
      densityPx = LocalDensity.current.density
      val cfg = buildControlsForMode(activeMode)
      Box(
        modifier = Modifier
          .fillMaxSize()
          .onGloballyPositioned { coords ->
            val b = coords.boundsInRoot()
            rootWidthPx = b.width
            rootHeightPx = b.height
          },
      ) {
        key(activeMode) {
          TouchControlsOverlay(
            controls = cfg,
            onInputChanged = { mx, jmp ->
              moveX = mx
              jumpHeld = jmp
            },
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }

    listOf(
      ControlLayoutMode.BUTTONS,
      ControlLayoutMode.LEFT_HANDED,
      ControlLayoutMode.JOYSTICK,
    ).forEach { mode ->
      activeMode = mode
      moveX = 0f
      jumpHeld = false
      composeRule.waitForIdle()
      assertTrue("Container size must be positive", rootWidthPx > 0f && rootHeightPx > 0f)

      val cfg = buildControlsForMode(mode)
      val jumpBounds = composeRule.onNodeWithTag("control_jump").fetchSemanticsNode().boundsInRoot
      assertTrue("Jump left edge inside screen", jumpBounds.left >= -1f)
      assertTrue("Jump right edge inside screen", jumpBounds.right <= rootWidthPx + 1f)
      assertTrue("Jump top edge inside screen", jumpBounds.top >= -1f)
      assertTrue("Jump bottom edge inside screen", jumpBounds.bottom <= rootHeightPx + 1f)
      assertTrue("Jump touch target >= 48dp", jumpBounds.width / densityPx >= 48f)
      assertTrue("Jump height target >= 48dp", jumpBounds.height / densityPx >= 48f)

      if (mode == ControlLayoutMode.JOYSTICK) {
        composeRule.onNodeWithTag("control_joystick").assertExists()
        val radiusPx = cfg.joystick.sizeDp * densityPx * 0.5f
        val marginPx = 4f * densityPx
        val jMinX = (radiusPx + marginPx).coerceAtMost(rootWidthPx * 0.5f)
        val jMaxX = (rootWidthPx - radiusPx - marginPx).coerceAtLeast(jMinX)
        val jCenterX = (cfg.joystick.xFraction * rootWidthPx).coerceIn(jMinX, jMaxX)
        val jMinY = (radiusPx + marginPx).coerceAtMost(rootHeightPx * 0.5f)
        val jMaxY = (rootHeightPx - radiusPx - marginPx).coerceAtLeast(jMinY)
        val jCenterY = (cfg.joystick.yFraction * rootHeightPx).coerceIn(jMinY, jMaxY)

        composeRule.onNodeWithTag("touch_controls_overlay").performTouchInput {
          down(pointerId = 0, Offset((jCenterX + 26f * densityPx).coerceAtMost(rootWidthPx - 2f), jCenterY))
          down(pointerId = 1, jumpBounds.center)
        }
        composeRule.waitForIdle()
        assertTrue("Joystick drag right should emit positive moveX, got $moveX", moveX > 0.2f)
        assertTrue("Jump button press with joystick active should set jumpHeld=true", jumpHeld)

        composeRule.onNodeWithTag("touch_controls_overlay").performTouchInput {
          moveTo(pointerId = 0, Offset((jCenterX - 26f * densityPx).coerceAtLeast(2f), jCenterY))
        }
        composeRule.waitForIdle()
        assertTrue("Joystick drag left should emit negative moveX, got $moveX", moveX < -0.2f)

        composeRule.onRoot().performTouchInput {
          up(pointerId = 0)
          up(pointerId = 1)
        }
        composeRule.waitForIdle()
        assertEquals(0f, moveX, 0.01f)
        assertFalse(jumpHeld)
      } else {
        val leftBounds = composeRule.onNodeWithTag("control_left").fetchSemanticsNode().boundsInRoot
        val rightBounds = composeRule.onNodeWithTag("control_right").fetchSemanticsNode().boundsInRoot

        listOf(leftBounds, rightBounds).forEach { b ->
          assertTrue("Button left >= 0", b.left >= -1f)
          assertTrue("Button right <= width", b.right <= rootWidthPx + 1f)
          assertTrue("Button top >= 0", b.top >= -1f)
          assertTrue("Button bottom <= height", b.bottom <= rootHeightPx + 1f)
          assertTrue("Button width >= 48dp", b.width / densityPx >= 48f)
          assertTrue("Button height >= 48dp", b.height / densityPx >= 48f)
        }

        assertFalse("Left and Right must not overlap", leftBounds.overlaps(rightBounds))
        assertFalse("Left and Jump must not overlap", leftBounds.overlaps(jumpBounds))
        assertFalse("Right and Jump must not overlap", rightBounds.overlaps(jumpBounds))

        if (mode == ControlLayoutMode.LEFT_HANDED) {
          assertTrue(
            "Left-handed puts jump on left (${jumpBounds.center.x}) and D-pad on right (${leftBounds.center.x})",
            jumpBounds.center.x < leftBounds.center.x && leftBounds.center.x < rightBounds.center.x,
          )
        } else {
          assertTrue(
            "Standard puts left (${leftBounds.center.x}) < right (${rightBounds.center.x}) < jump (${jumpBounds.center.x})",
            leftBounds.center.x < rightBounds.center.x && rightBounds.center.x < jumpBounds.center.x,
          )
        }

        composeRule.onNodeWithTag("touch_controls_overlay").performTouchInput {
          down(pointerId = 0, rightBounds.center)
          down(pointerId = 1, jumpBounds.center)
        }
        composeRule.waitForIdle()
        assertEquals(1f, moveX, 0.01f)
        assertTrue(jumpHeld)

        composeRule.onRoot().performTouchInput {
          up(pointerId = 0)
          up(pointerId = 1)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("touch_controls_overlay").performTouchInput {
          down(pointerId = 2, leftBounds.center)
        }
        composeRule.waitForIdle()
        assertEquals(-1f, moveX, 0.01f)
        assertFalse(jumpHeld)
        composeRule.onRoot().performTouchInput {
          up(pointerId = 2)
        }
      }
    }
  }

  @Test
  @Config(qualifiers = "w568dp-h320dp-land")
  fun all_3_modes_fit_and_work_on_compact_phone_landscape() {
    runAll3ModesOnCurrentScreenSize()
  }

  @Test
  @Config(qualifiers = "w800dp-h400dp-land")
  fun all_3_modes_fit_and_work_on_standard_phone_landscape() {
    runAll3ModesOnCurrentScreenSize()
  }

  @Test
  @Config(qualifiers = "w960dp-h440dp-land")
  fun all_3_modes_fit_and_work_on_wide_phone_landscape() {
    runAll3ModesOnCurrentScreenSize()
  }

  @Test
  @Config(qualifiers = "w1280dp-h800dp-land")
  fun all_3_modes_fit_and_work_on_tablet_landscape() {
    runAll3ModesOnCurrentScreenSize()
  }
}
