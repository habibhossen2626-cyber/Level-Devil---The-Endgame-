package com.example.ui.dev

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ConfigAndSaveRepository
import com.example.model.*
import com.example.ui.theme.*
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun VisualUiEditorSection(
  uiConfig: UiConfig,
  onUpdatePage: (UiPageConfig) -> Unit,
  onResetPage: (UiPageId) -> Unit,
) {
  var selectedPageId by remember { mutableStateOf(UiPageId.MAIN_MENU) }
  val sourcePage = uiConfig.pages[selectedPageId] ?: UiPageConfig(selectedPageId)
  var draft by remember(selectedPageId, sourcePage) { mutableStateOf(sourcePage) }
  var selectedElemId by remember(selectedPageId) { mutableStateOf(draft.elements.firstOrNull()?.id) }
  var tabletAspect by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    // Top Screen Tabs
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      UiPageId.entries.forEach { pid ->
        FilterChip(
          selected = selectedPageId == pid,
          onClick = { selectedPageId = pid },
          label = { Text(pid.title, style = MaterialTheme.typography.labelSmall) },
        )
      }
      FilterChip(
        selected = tabletAspect,
        onClick = { tabletAspect = !tabletAspect },
        label = { Text(if (tabletAspect) "Tablet Preview" else "Phone Preview", style = MaterialTheme.typography.labelSmall) },
      )
      Button(
        onClick = { onUpdatePage(draft) },
        colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
        modifier = Modifier.height(40.dp).testTag("ui_editor_save"),
      ) { Text("SAVE UI", style = MaterialTheme.typography.labelSmall) }
      OutlinedButton(onClick = { onResetPage(selectedPageId) }, modifier = Modifier.height(40.dp)) {
        Text("RESET", style = MaterialTheme.typography.labelSmall, color = TrapCrimson)
      }
    }

    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      // Live Drag-and-Drop Screen Preview
      Box(
        modifier = Modifier
          .weight(0.56f)
          .fillMaxHeight()
          .clip(RoundedCornerShape(12.dp))
          .background(Color(0xFF0E0E11))
          .padding(10.dp),
        contentAlignment = Alignment.Center,
      ) {
        BoxWithConstraints(
          modifier = Modifier
            .fillMaxWidth(draft.widthFraction.coerceIn(0.4f, 1f))
            .fillMaxHeight(draft.heightFraction.coerceIn(0.4f, 1f))
            .aspectRatio(if (tabletAspect) 4f / 3f else 16f / 9f, matchHeightConstraintsFirst = true)
            .clip(RoundedCornerShape(10.dp))
            .background(parseHexColor(draft.backgroundColorHex))
            .border(2.dp, TrapAmber, RoundedCornerShape(10.dp)),
        ) {
          val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
          val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

          draft.elements.sortedBy { it.layerOrder }.forEach { el ->
            val isSelected = el.id == selectedElemId
            val boxW = (el.widthDp * 0.65f).dp
            val boxH = (el.heightDp * 0.65f).dp
            val density = androidx.compose.ui.platform.LocalDensity.current
            val bwPx = with(density) { boxW.toPx() }
            val bhPx = with(density) { boxH.toPx() }
            val xPx = (el.xFraction * wPx - bwPx * 0.5f).roundToInt()
            val yPx = (el.yFraction * hPx - bhPx * 0.5f).roundToInt()

            Box(
              modifier = Modifier
                .offset { IntOffset(xPx, yPx) }
                .size(boxW, boxH)
                .alpha(if (el.visible) el.opacity else 0.25f)
                .clip(RoundedCornerShape(el.cornerRadiusDp.dp))
                .background(parseHexColor(el.bgColorHex, Color.Transparent))
                .border(
                  width = if (isSelected) 2.5.dp else el.borderWidthDp.dp,
                  color = if (isSelected) TrapCyan else parseHexColor(el.borderColorHex, Color.Transparent),
                  shape = RoundedCornerShape(el.cornerRadiusDp.dp),
                )
                .pointerInput(el.id, wPx, hPx) {
                  detectTapGestures { selectedElemId = el.id }
                }
                .pointerInput(el.id, wPx, hPx) {
                  detectDragGestures(
                    onDragStart = { selectedElemId = el.id },
                    onDrag = { change, drag ->
                      change.consume()
                      draft = draft.copy(
                        elements = draft.elements.map { item ->
                          if (item.id == el.id) {
                            item.copy(
                              xFraction = (item.xFraction + drag.x / wPx).coerceIn(0.05f, 0.95f),
                              yFraction = (item.yFraction + drag.y / hPx).coerceIn(0.05f, 0.95f),
                            )
                          } else item
                        }
                      )
                    },
                  )
                },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = el.text,
                color = parseHexColor(el.textColorHex, Color.White),
                fontSize = (el.fontSizeSp * 0.65f).sp,
                fontFamily = fontFamilyForKey(el.fontFamilyKey),
                maxLines = 1,
              )
            }
          }
        }
      }

      // Right Inspector
      Card(
        colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(0.44f).fillMaxHeight(),
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("PAGE & ELEMENT", style = MaterialTheme.typography.titleMedium, color = TrapAmber)
            TextButton(onClick = {
              val newEl = UiElementConfig(
                id = "el_${UUID.randomUUID().toString().take(5)}",
                label = "Custom Label",
                text = "CUSTOM TEXT",
                xFraction = 0.5f,
                yFraction = 0.5f,
              )
              draft = draft.copy(elements = draft.elements + newEl)
              selectedElemId = newEl.id
            }) { Text("+ ADD LABEL", color = TrapCyan) }
          }

          OutlinedTextField(
            value = draft.backgroundColorHex,
            onValueChange = { draft = draft.copy(backgroundColorHex = it) },
            label = { Text("Page Background Hex") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledSlider("Page W: ${(draft.widthFraction * 100).toInt()}%", draft.widthFraction, 0.5f..1f, Modifier.weight(1f)) {
              draft = draft.copy(widthFraction = it)
            }
            LabeledSlider("Page H: ${(draft.heightFraction * 100).toInt()}%", draft.heightFraction, 0.5f..1f, Modifier.weight(1f)) {
              draft = draft.copy(heightFraction = it)
            }
          }

          HorizontalDivider(color = TrapSlate)

          val elem = draft.elements.firstOrNull { it.id == selectedElemId }
          if (elem == null) {
            Text("Tap an element in the preview to edit its text, colors, size, font, corners, opacity, and visibility.", color = TrapCream.copy(alpha = 0.7f))
          } else {
            fun updateEl(transform: (UiElementConfig) -> UiElementConfig) {
              draft = draft.copy(elements = draft.elements.map { if (it.id == elem.id) transform(it) else it })
            }

            Text("Selected: ${elem.label}", style = MaterialTheme.typography.labelLarge, color = TrapCyan)
            OutlinedTextField(
              value = elem.text,
              onValueChange = { txt -> updateEl { it.copy(text = txt) } },
              label = { Text("Text") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = elem.bgColorHex,
                onValueChange = { c -> updateEl { it.copy(bgColorHex = c) } },
                label = { Text("Bg Hex") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = elem.textColorHex,
                onValueChange = { c -> updateEl { it.copy(textColorHex = c) } },
                label = { Text("Text Hex") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = elem.borderColorHex,
                onValueChange = { c -> updateEl { it.copy(borderColorHex = c) } },
                label = { Text("Border Hex") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              LabeledSlider("W: ${elem.widthDp.toInt()}dp", elem.widthDp, 60f..420f, Modifier.weight(1f)) { v ->
                updateEl { it.copy(widthDp = v) }
              }
              LabeledSlider("H: ${elem.heightDp.toInt()}dp", elem.heightDp, 24f..120f, Modifier.weight(1f)) { v ->
                updateEl { it.copy(heightDp = v) }
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              LabeledSlider("Font: ${elem.fontSizeSp.toInt()}sp", elem.fontSizeSp, 10f..44f, Modifier.weight(1f)) { v ->
                updateEl { it.copy(fontSizeSp = v) }
              }
              LabeledSlider("Radius: ${elem.cornerRadiusDp.toInt()}dp", elem.cornerRadiusDp, 0f..32f, Modifier.weight(1f)) { v ->
                updateEl { it.copy(cornerRadiusDp = v) }
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              LabeledSlider("Opacity: ${(elem.opacity * 100).toInt()}%", elem.opacity, 0.1f..1f, Modifier.weight(1f)) { v ->
                updateEl { it.copy(opacity = v) }
              }
              LabeledSlider("Shadow: ${elem.shadowDp.toInt()}dp", elem.shadowDp, 0f..16f, Modifier.weight(1f)) { v ->
                updateEl { it.copy(shadowDp = v) }
              }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf("SILKSCREEN", "SPACE_GROTESK", "MONO").forEach { fk ->
                FilterChip(
                  selected = elem.fontFamilyKey == fk,
                  onClick = { updateEl { it.copy(fontFamilyKey = fk) } },
                  label = { Text(fk.take(5), style = MaterialTheme.typography.labelSmall) },
                )
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              UiAnimStyle.entries.forEach { anim ->
                FilterChip(
                  selected = elem.animationStyle == anim,
                  onClick = { updateEl { it.copy(animationStyle = anim) } },
                  label = { Text(anim.name, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = elem.visible, onCheckedChange = { vis -> updateEl { it.copy(visible = vis) } })
                Spacer(Modifier.width(6.dp))
                Text("Visible", color = TrapCream)
              }
              LabeledSlider("Layer: ${elem.layerOrder}", elem.layerOrder.toFloat(), 0f..15f, Modifier.width(140.dp)) { v ->
                updateEl { it.copy(layerOrder = v.toInt()) }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ControlEditorSection(
  controls: ControlConfig,
  onUpdateControls: (ControlConfig) -> Unit,
  onResetControls: () -> Unit,
) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val repo = remember(context) { ConfigAndSaveRepository(context) }
  val scope = rememberCoroutineScope()
  var draft by remember(controls) { mutableStateOf(controls) }
  var selectedTarget by remember { mutableStateOf("left") } // left, right, jump, joystick

  val imgPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          val copied = repo.copyUriToInternalAsset(uri, "ctrl_$selectedTarget")
          if (copied != null) {
            draft = when (selectedTarget) {
              "left" -> draft.copy(leftButton = draft.leftButton.copy(customAssetPath = copied.first))
              "right" -> draft.copy(rightButton = draft.rightButton.copy(customAssetPath = copied.first))
              "jump" -> draft.copy(jumpButton = draft.jumpButton.copy(customAssetPath = copied.first))
              else -> draft
            }
          }
        }
      }
    }

  Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    // Live Interactive Control Preview (Drag buttons directly!)
    BoxWithConstraints(
      modifier = Modifier
        .weight(0.54f)
        .fillMaxHeight()
        .clip(RoundedCornerShape(12.dp))
        .background(TrapTerracotta)
        .border(2.dp, TrapAmber, RoundedCornerShape(12.dp)),
    ) {
      val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
      val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

      Text(
        "LIVE GAMEPLAY CONTROL PREVIEW (DRAG TO REPOSITION)",
        style = MaterialTheme.typography.labelSmall,
        color = TrapObsidian,
        modifier = Modifier.align(Alignment.TopCenter).padding(8.dp),
      )

      if (draft.layoutMode == ControlLayoutMode.JOYSTICK || draft.joystick.enabled) {
        DraggablePreviewControl(
          label = "JOYSTICK",
          xFrac = draft.joystick.xFraction,
          yFrac = draft.joystick.yFraction,
          sizeDp = draft.joystick.sizeDp * 0.7f,
          colorHex = draft.joystick.colorHex,
          alpha = draft.joystick.alpha,
          selected = selectedTarget == "joystick",
          wPx = wPx,
          hPx = hPx,
          onSelect = { selectedTarget = "joystick" },
          onDrag = { dx, dy ->
            draft = draft.copy(
              joystick = draft.joystick.copy(
                xFraction = (draft.joystick.xFraction + dx / wPx).coerceIn(0.06f, 0.94f),
                yFraction = (draft.joystick.yFraction + dy / hPx).coerceIn(0.18f, 0.92f),
              )
            )
          },
        )
      } else {
        if (draft.leftButton.enabled) {
          DraggablePreviewControl(
            label = "LEFT",
            xFrac = draft.leftButton.xFraction,
            yFrac = draft.leftButton.yFraction,
            sizeDp = draft.leftButton.sizeDp * 0.75f,
            colorHex = draft.leftButton.colorHex,
            alpha = draft.leftButton.alpha,
            selected = selectedTarget == "left",
            wPx = wPx,
            hPx = hPx,
            onSelect = { selectedTarget = "left" },
            onDrag = { dx, dy ->
              draft = draft.copy(
                leftButton = draft.leftButton.copy(
                  xFraction = (draft.leftButton.xFraction + dx / wPx).coerceIn(0.06f, 0.94f),
                  yFraction = (draft.leftButton.yFraction + dy / hPx).coerceIn(0.18f, 0.92f),
                )
              )
            },
          )
        }
        if (draft.rightButton.enabled) {
          DraggablePreviewControl(
            label = "RIGHT",
            xFrac = draft.rightButton.xFraction,
            yFrac = draft.rightButton.yFraction,
            sizeDp = draft.rightButton.sizeDp * 0.75f,
            colorHex = draft.rightButton.colorHex,
            alpha = draft.rightButton.alpha,
            selected = selectedTarget == "right",
            wPx = wPx,
            hPx = hPx,
            onSelect = { selectedTarget = "right" },
            onDrag = { dx, dy ->
              draft = draft.copy(
                rightButton = draft.rightButton.copy(
                  xFraction = (draft.rightButton.xFraction + dx / wPx).coerceIn(0.06f, 0.94f),
                  yFraction = (draft.rightButton.yFraction + dy / hPx).coerceIn(0.18f, 0.92f),
                )
              )
            },
          )
        }
      }

      if (draft.jumpButton.enabled) {
        DraggablePreviewControl(
          label = "JUMP",
          xFrac = draft.jumpButton.xFraction,
          yFrac = draft.jumpButton.yFraction,
          sizeDp = draft.jumpButton.sizeDp * 0.75f,
          colorHex = draft.jumpButton.colorHex,
          alpha = draft.jumpButton.alpha,
          selected = selectedTarget == "jump",
          wPx = wPx,
          hPx = hPx,
          onSelect = { selectedTarget = "jump" },
          onDrag = { dx, dy ->
            draft = draft.copy(
              jumpButton = draft.jumpButton.copy(
                xFraction = (draft.jumpButton.xFraction + dx / wPx).coerceIn(0.06f, 0.94f),
                yFraction = (draft.jumpButton.yFraction + dy / hPx).coerceIn(0.18f, 0.92f),
              )
            )
          },
        )
      }
    }

    // Control Properties
    Card(
      colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.weight(0.46f).fillMaxHeight(),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text("LAYOUT & SENSITIVITY", style = MaterialTheme.typography.titleMedium, color = TrapAmber)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          ControlLayoutMode.entries.forEach { mode ->
            FilterChip(
              selected = draft.layoutMode == mode,
              onClick = {
                draft = draft.copy(
                  layoutMode = mode,
                  joystick = draft.joystick.copy(enabled = mode == ControlLayoutMode.JOYSTICK),
                )
              },
              label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        LabeledSlider("Jump Sensitivity: ${"%.2f".format(draft.jumpSensitivity)}x", draft.jumpSensitivity, 0.6f..1.6f) {
          draft = draft.copy(jumpSensitivity = it)
        }
        LabeledSlider("Button Spacing: ${draft.buttonSpacingDp.toInt()}dp", draft.buttonSpacingDp, 4f..48f) {
          val spacingFrac = it / 600f
          draft = draft.copy(
            buttonSpacingDp = it,
            rightButton = draft.rightButton.copy(xFraction = (draft.leftButton.xFraction + 0.08f + spacingFrac).coerceAtMost(0.6f)),
          )
        }

        HorizontalDivider(color = TrapSlate)

        Text("EDIT BUTTON", style = MaterialTheme.typography.titleMedium, color = TrapCyan)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("left" to "Left", "right" to "Right", "jump" to "Jump", "joystick" to "Joystick").forEach { (id, lbl) ->
            FilterChip(
              selected = selectedTarget == id,
              onClick = { selectedTarget = id },
              label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        val currentBtn = when (selectedTarget) {
          "left" -> draft.leftButton
          "right" -> draft.rightButton
          "jump" -> draft.jumpButton
          else -> null
        }

        if (currentBtn != null) {
          fun updateBtn(fn: (ControlButtonConfig) -> ControlButtonConfig) {
            draft = when (selectedTarget) {
              "left" -> draft.copy(leftButton = fn(draft.leftButton))
              "right" -> draft.copy(rightButton = fn(draft.rightButton))
              "jump" -> draft.copy(jumpButton = fn(draft.jumpButton))
              else -> draft
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Enabled", color = TrapCream)
            Switch(checked = currentBtn.enabled, onCheckedChange = { e -> updateBtn { it.copy(enabled = e) } })
          }
          LabeledSlider("Size: ${currentBtn.sizeDp.toInt()}dp", currentBtn.sizeDp, 44f..110f) { s ->
            updateBtn { it.copy(sizeDp = s) }
          }
          LabeledSlider("Opacity: ${(currentBtn.alpha * 100).toInt()}%", currentBtn.alpha, 0.15f..1f) { a ->
            updateBtn { it.copy(alpha = a) }
          }
          OutlinedTextField(
            value = currentBtn.colorHex,
            onValueChange = { c -> updateBtn { it.copy(colorHex = c) } },
            label = { Text("Color Hex") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedButton(
            onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth(),
          ) { Text("PICK CUSTOM BUTTON IMAGE", style = MaterialTheme.typography.labelSmall) }
        } else {
          LabeledSlider("Joystick Size: ${draft.joystick.sizeDp.toInt()}dp", draft.joystick.sizeDp, 80f..180f) { s ->
            draft = draft.copy(joystick = draft.joystick.copy(sizeDp = s))
          }
          LabeledSlider("Joystick Alpha: ${(draft.joystick.alpha * 100).toInt()}%", draft.joystick.alpha, 0.15f..1f) { a ->
            draft = draft.copy(joystick = draft.joystick.copy(alpha = a))
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = onResetControls, modifier = Modifier.weight(1f).height(46.dp)) {
            Text("RESET", color = TrapCrimson)
          }
          Button(
            onClick = { onUpdateControls(draft) },
            colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
            modifier = Modifier.weight(1f).height(46.dp).testTag("control_editor_save"),
          ) { Text("SAVE CONTROLS", style = MaterialTheme.typography.labelSmall) }
        }
      }
    }
  }
}

@Composable
private fun DraggablePreviewControl(
  label: String,
  xFrac: Float,
  yFrac: Float,
  sizeDp: Float,
  colorHex: String,
  alpha: Float,
  selected: Boolean,
  wPx: Float,
  hPx: Float,
  onSelect: () -> Unit,
  onDrag: (Float, Float) -> Unit,
) {
  val density = androidx.compose.ui.platform.LocalDensity.current
  val sizePx = with(density) { sizeDp.dp.toPx() }
  val xPx = (xFrac * wPx - sizePx * 0.5f).roundToInt()
  val yPx = (yFrac * hPx - sizePx * 0.5f).roundToInt()
  val col = parseHexColor(colorHex)

  Box(
    modifier = Modifier
      .offset { IntOffset(xPx, yPx) }
      .size(sizeDp.dp)
      .alpha(alpha.coerceIn(0.2f, 1f))
      .clip(RoundedCornerShape(12.dp))
      .background(col.copy(alpha = 0.25f))
      .border(if (selected) 3.dp else 2.dp, if (selected) TrapCyan else col, RoundedCornerShape(12.dp))
      .pointerInput(label) {
        detectTapGestures { onSelect() }
      }
      .pointerInput(label, wPx, hPx) {
        detectDragGestures(
          onDragStart = { onSelect() },
          onDrag = { change, drag ->
            change.consume()
            onDrag(drag.x, drag.y)
          },
        )
      },
    contentAlignment = Alignment.Center,
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = col)
  }
}
