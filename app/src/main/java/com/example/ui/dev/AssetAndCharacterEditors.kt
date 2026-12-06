package com.example.ui.dev

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*
import java.io.File
import kotlin.math.sin

@Composable
fun AssetManagerEditor(
  assets: Map<AssetSlot, AssetEntry>,
  onUpdateAsset: (AssetEntry) -> Unit,
  onPickAssetFile: (AssetSlot, Uri) -> Unit,
  onResetAsset: (AssetSlot) -> Unit,
) {
  var selectedSlot by remember { mutableStateOf(AssetSlot.PLAYER) }
  val currentEntry = assets[selectedSlot] ?: AssetEntry(selectedSlot)
  var draft by remember(selectedSlot, currentEntry) { mutableStateOf(currentEntry) }
  var pendingPreviewUri by remember { mutableStateOf<Uri?>(null) }
  val context = LocalContext.current

  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) pendingPreviewUri = uri
    }

  val audioPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) onPickAssetFile(selectedSlot, uri)
    }

  Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    // Left Slot List
    LazyColumn(
      modifier = Modifier.weight(0.32f).fillMaxHeight(),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      items(AssetSlot.entries) { slot ->
        val entry = assets[slot]
        val isCustom = entry?.customFilePath != null
        Surface(
          color = if (slot == selectedSlot) TrapAmber else TrapCharcoal,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { selectedSlot = slot }
            .testTag("asset_slot_${slot.name}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = slot.label,
                style = MaterialTheme.typography.titleMedium,
                color = if (slot == selectedSlot) TrapObsidian else TrapCream,
                maxLines = 1,
              )
              Text(
                text = if (isCustom) (entry?.originalFileName ?: "Custom") else "Built-in Default",
                style = MaterialTheme.typography.labelSmall,
                color = if (slot == selectedSlot) TrapObsidian.copy(alpha = 0.75f) else TrapAmber,
                maxLines = 1,
              )
            }
            Icon(
              imageVector = if (slot.isAudio) Icons.Default.Audiotrack else Icons.Default.Image,
              contentDescription = null,
              tint = if (slot == selectedSlot) TrapObsidian else TrapCream,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    // Right Inspector + Preview
    Card(
      colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.weight(0.68f).fillMaxHeight(),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(selectedSlot.label, style = MaterialTheme.typography.headlineMedium, color = TrapAmber)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = {
                if (selectedSlot.isAudio) {
                  audioPicker.launch(arrayOf("audio/*"))
                } else {
                  photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
              modifier = Modifier.height(44.dp).testTag("asset_upload_button"),
            ) {
              Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (selectedSlot.isAudio) "PICK AUDIO" else "PICK IMAGE", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
              onClick = { onResetAsset(selectedSlot) },
              modifier = Modifier.height(44.dp).testTag("asset_reset_button"),
            ) {
              Text("RESET", color = TrapCrimson)
            }
          }
        }

        if (!selectedSlot.isAudio) {
          // Live Preview Box
          val customBmp = remember(draft.customFilePath) {
            draft.customFilePath?.let { path ->
              val f = File(path)
              if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull()
              else null
            }
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(120.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(TrapObsidian)
              .border(1.dp, TrapSlate, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
          ) {
            if (customBmp != null) {
              Image(
                bitmap = customBmp,
                contentDescription = "Asset preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                  .size(width = draft.width.coerceIn(24f, 110f).dp, height = draft.height.coerceIn(24f, 110f).dp)
                  .alpha(draft.opacity.coerceIn(0f, 1f)),
              )
            } else {
              Canvas(modifier = Modifier.size(90.dp)) {
                rotate(draft.rotationDeg) {
                  drawRect(
                    color = parseHexColor(draft.tintHex, TrapAmber).copy(alpha = draft.opacity),
                    topLeft = Offset(15f, 15f),
                    size = Size(60f * draft.scale.coerceIn(0.4f, 1.4f), 60f * draft.scale.coerceIn(0.4f, 1.4f)),
                  )
                }
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledSlider("Width: ${draft.width.toInt()}px", draft.width, 16f..256f, Modifier.weight(1f)) {
              draft = draft.copy(width = it)
            }
            LabeledSlider("Height: ${draft.height.toInt()}px", draft.height, 16f..256f, Modifier.weight(1f)) {
              draft = draft.copy(height = it)
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledSlider("Scale: ${"%.2f".format(draft.scale)}x", draft.scale, 0.25f..2.5f, Modifier.weight(1f)) {
              draft = draft.copy(scale = it)
            }
            LabeledSlider("Rotation: ${draft.rotationDeg.toInt()}°", draft.rotationDeg, -180f..180f, Modifier.weight(1f)) {
              draft = draft.copy(rotationDeg = it)
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledSlider("Offset X: ${draft.offsetX.toInt()}", draft.offsetX, -64f..64f, Modifier.weight(1f)) {
              draft = draft.copy(offsetX = it)
            }
            LabeledSlider("Offset Y: ${draft.offsetY.toInt()}", draft.offsetY, -64f..64f, Modifier.weight(1f)) {
              draft = draft.copy(offsetY = it)
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledSlider("Opacity: ${(draft.opacity * 100).toInt()}%", draft.opacity, 0.05f..1f, Modifier.weight(1f)) {
              draft = draft.copy(opacity = it)
            }
            LabeledSlider("Layer Order: ${draft.layerOrder}", draft.layerOrder.toFloat(), 0f..20f, Modifier.weight(1f)) {
              draft = draft.copy(layerOrder = it.toInt())
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = draft.tintHex,
              onValueChange = { draft = draft.copy(tintHex = it) },
              label = { Text("Tint Hex") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = draft.spriteCols.toString(),
              onValueChange = { draft = draft.copy(spriteCols = it.toIntOrNull()?.coerceIn(1, 16) ?: 1) },
              label = { Text("Sprite Cols") },
              singleLine = true,
              modifier = Modifier.width(100.dp),
            )
            OutlinedTextField(
              value = draft.spriteRows.toString(),
              onValueChange = { draft = draft.copy(spriteRows = it.toIntOrNull()?.coerceIn(1, 16) ?: 1) },
              label = { Text("Rows") },
              singleLine = true,
              modifier = Modifier.width(90.dp),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = draft.visible, onCheckedChange = { draft = draft.copy(visible = it) })
            Spacer(Modifier.width(8.dp))
            Text("Visible in Game", color = TrapCream)
          }
          Button(
            onClick = { onUpdateAsset(draft) },
            colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
            modifier = Modifier.height(46.dp).testTag("asset_apply_button"),
          ) {
            Text("APPLY CHANGES", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }

  // Confirmation + Image Preview Dialog before replacing asset
  pendingPreviewUri?.let { uri ->
    val previewBmp = remember(uri) {
      runCatching {
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
      }.getOrNull()
    }
    AlertDialog(
      onDismissRequest = { pendingPreviewUri = null },
      containerColor = TrapCharcoal,
      title = { Text("Confirm ${selectedSlot.label} Replacement", color = TrapAmber) },
      text = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Replacing the image preserves all physics collision boundaries and trap triggers.",
            style = MaterialTheme.typography.bodyMedium,
            color = TrapCream,
          )
          if (previewBmp != null) {
            Image(
              bitmap = previewBmp,
              contentDescription = "Selected asset preview",
              contentScale = ContentScale.Fit,
              modifier = Modifier.size(140.dp).clip(RoundedCornerShape(10.dp)).background(TrapObsidian),
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onPickAssetFile(selectedSlot, uri)
            pendingPreviewUri = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
        ) { Text("APPLY IMAGE") }
      },
      dismissButton = {
        TextButton(onClick = { pendingPreviewUri = null }) { Text("CANCEL", color = TrapCream) }
      },
    )
  }
}

@Composable
fun CharacterEditorSection(
  character: CharacterConfig,
  playerAsset: AssetEntry?,
  onUpdateCharacter: (CharacterConfig) -> Unit,
  onPickCharacterSprite: (Uri) -> Unit,
) {
  var draft by remember(character) { mutableStateOf(character) }
  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) onPickCharacterSprite(uri)
    }

  val infinite = rememberInfiniteTransition(label = "char_ed_preview")
  val phase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 6.28f,
    animationSpec = infiniteRepeatable(tween((1000f / draft.runAnimFps.coerceAtLeast(1f)).toInt() * 4, easing = LinearEasing)),
    label = "run",
  )

  Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    // Live Character + Hitbox Preview
    Card(
      colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.weight(0.36f).fillMaxHeight(),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("LIVE PREVIEW", style = MaterialTheme.typography.titleLarge, color = TrapAmber)
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(TrapTerracotta),
          contentAlignment = Alignment.Center,
        ) {
          val customBmp = remember(playerAsset?.customFilePath) {
            playerAsset?.customFilePath?.let { p ->
              val f = File(p)
              if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull()
              else null
            }
          }
          if (customBmp != null) {
            Image(
              bitmap = customBmp,
              contentDescription = "Custom character sprite",
              modifier = Modifier.size((draft.width * 2f).dp, (draft.height * 2f).dp),
            )
          } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val scale = 2.4f
              val cx = size.width * 0.5f
              val cy = size.height * 0.55f
              val w = draft.width * scale
              val h = draft.height * scale
              val hw = draft.collisionWidth * scale
              val hh = draft.collisionHeight * scale
              val col = parseHexColor(draft.primaryColorHex)

              drawRect(col, Offset(cx - w * 0.26f, cy - h * 0.5f), Size(w * 0.52f, h * 0.34f))
              drawRect(col, Offset(cx - w * 0.32f, cy - h * 0.16f), Size(w * 0.64f, h * 0.4f))
              val stride = sin(phase) * 7f
              drawRect(col, Offset(cx - w * 0.3f + stride, cy + h * 0.24f), Size(w * 0.22f, h * 0.26f))
              drawRect(col, Offset(cx + w * 0.08f - stride, cy + h * 0.24f), Size(w * 0.22f, h * 0.26f))

              // Collision hitbox outline
              drawRect(
                color = TrapCyan,
                topLeft = Offset(cx - hw * 0.5f, cy + h * 0.5f - hh),
                size = Size(hw, hh),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f),
              )
            }
          }
        }
        Text("Cyan outline = Collision Hitbox", style = MaterialTheme.typography.labelSmall, color = TrapCyan)
        Spacer(Modifier.height(6.dp))
        Button(
          onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
          colors = ButtonDefaults.buttonColors(containerColor = TrapSlate, contentColor = TrapCream),
          modifier = Modifier.fillMaxWidth().height(44.dp),
        ) {
          Text("UPLOAD CUSTOM SPRITE", style = MaterialTheme.typography.labelSmall)
        }
      }
    }

    // Properties
    Card(
      colors = CardDefaults.cardColors(containerColor = TrapCharcoal),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.weight(0.64f).fillMaxHeight(),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          LabeledSlider("Visual Width: ${draft.width.toInt()}", draft.width, 16f..64f, Modifier.weight(1f)) {
            draft = draft.copy(width = it)
          }
          LabeledSlider("Visual Height: ${draft.height.toInt()}", draft.height, 20f..80f, Modifier.weight(1f)) {
            draft = draft.copy(height = it)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          LabeledSlider("Hitbox Width: ${draft.collisionWidth.toInt()}", draft.collisionWidth, 12f..56f, Modifier.weight(1f)) {
            draft = draft.copy(collisionWidth = it)
          }
          LabeledSlider("Hitbox Height: ${draft.collisionHeight.toInt()}", draft.collisionHeight, 16f..72f, Modifier.weight(1f)) {
            draft = draft.copy(collisionHeight = it)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          LabeledSlider("Move Speed Mult: ${"%.2f".format(draft.speedMultiplier)}x", draft.speedMultiplier, 0.5f..2.0f, Modifier.weight(1f)) {
            draft = draft.copy(speedMultiplier = it)
          }
          LabeledSlider("Jump Height Mult: ${"%.2f".format(draft.jumpMultiplier)}x", draft.jumpMultiplier, 0.6f..1.8f, Modifier.weight(1f)) {
            draft = draft.copy(jumpMultiplier = it)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          LabeledSlider("Gravity Mult: ${"%.2f".format(draft.gravityMultiplier)}x", draft.gravityMultiplier, 0.5f..2.0f, Modifier.weight(1f)) {
            draft = draft.copy(gravityMultiplier = it)
          }
          LabeledSlider("Run Anim FPS: ${draft.runAnimFps.toInt()}", draft.runAnimFps, 4f..24f, Modifier.weight(1f)) {
            draft = draft.copy(runAnimFps = it)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = draft.primaryColorHex,
            onValueChange = { draft = draft.copy(primaryColorHex = it) },
            label = { Text("Character Color Hex") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = draft.animFrameCount.toString(),
            onValueChange = { draft = draft.copy(animFrameCount = it.toIntOrNull()?.coerceIn(1, 16) ?: 4) },
            label = { Text("Anim Frames") },
            singleLine = true,
            modifier = Modifier.width(120.dp),
          )
          OutlinedTextField(
            value = draft.deathParticleCount.toString(),
            onValueChange = { draft = draft.copy(deathParticleCount = it.toIntOrNull()?.coerceIn(4, 40) ?: 18) },
            label = { Text("Death Shards") },
            singleLine = true,
            modifier = Modifier.width(120.dp),
          )
        }

        Text("Jump Animation", style = MaterialTheme.typography.labelLarge, color = TrapAmber)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          JumpAnimStyle.entries.forEach { st ->
            FilterChip(
              selected = draft.jumpAnimStyle == st,
              onClick = { draft = draft.copy(jumpAnimStyle = st) },
              label = { Text(st.name.replace('_', ' '), style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        Text("Death Animation", style = MaterialTheme.typography.labelLarge, color = TrapAmber)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          DeathAnimStyle.entries.forEach { st ->
            FilterChip(
              selected = draft.deathAnimStyle == st,
              onClick = { draft = draft.copy(deathAnimStyle = st) },
              label = { Text(st.name.replace('_', ' '), style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          Button(
            onClick = { onUpdateCharacter(draft) },
            colors = ButtonDefaults.buttonColors(containerColor = TrapAmber, contentColor = TrapObsidian),
            modifier = Modifier.height(48.dp).testTag("character_apply_button"),
          ) {
            Text("SAVE CHARACTER", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }
}

@Composable
fun LabeledSlider(
  label: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  modifier: Modifier = Modifier,
  onValueChange: (Float) -> Unit,
) {
  Column(modifier = modifier) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = TrapCream)
    Slider(
      value = value.coerceIn(range.start, range.endInclusive),
      onValueChange = onValueChange,
      valueRange = range,
    )
  }
}
