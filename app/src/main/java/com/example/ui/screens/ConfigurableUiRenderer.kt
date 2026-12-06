package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.fontFamilyForKey
import com.example.ui.theme.parseHexColor
import java.io.File
import kotlin.math.roundToInt

@Composable
fun EditablePageSurface(
  pageConfig: UiPageConfig,
  assets: Map<AssetSlot, AssetEntry>,
  modifier: Modifier = Modifier,
  content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
  val bgColor = parseHexColor(pageConfig.backgroundColorHex)
  val customBgPath = assets[AssetSlot.MENU_GRAPHIC]?.customFilePath
  val bgBitmap = remember(customBgPath) {
    customBgPath?.let { path ->
      val f = File(path)
      if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull()
      else null
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize().background(bgColor)) {
    if (bgBitmap != null) {
      Image(
        bitmap = bgBitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .alpha(assets[AssetSlot.MENU_GRAPHIC]?.opacity ?: 1f),
      )
    }
    content()
  }
}

@Composable
fun EditableUiElementBox(
  element: UiElementConfig,
  containerWidthPx: Float,
  containerHeightPx: Float,
  onClick: (() -> Unit)? = null,
  testTag: String? = null,
  showRipple: Boolean = true,
) {
  if (!element.visible) return

  val density = LocalDensity.current
  val wPx = with(density) { element.widthDp.dp.toPx() }
  val hPx = with(density) { element.heightDp.dp.toPx() }
  val xPx = (element.xFraction * containerWidthPx - wPx * 0.5f).roundToInt()
  val yPx = (element.yFraction * containerHeightPx - hPx * 0.5f).roundToInt()

  val animScale =
    if (element.animationStyle == UiAnimStyle.PULSE) {
      val infinite = rememberInfiniteTransition(label = "ui_anim_${element.id}")
      val animated by infinite.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse",
      )
      animated
    } else {
      1f
    }

  val shape = RoundedCornerShape(element.cornerRadiusDp.dp)
  val bg = parseHexColor(element.bgColorHex, Color.Transparent)
  val textColor = parseHexColor(element.textColorHex, Color.White)
  val borderColor = parseHexColor(element.borderColorHex, Color.Transparent)

  val align = when (element.alignment) {
    UiAlignment.START -> Alignment.CenterStart
    UiAlignment.CENTER -> Alignment.Center
    UiAlignment.END -> Alignment.CenterEnd
  }
  val textAlign = when (element.alignment) {
    UiAlignment.START -> TextAlign.Start
    UiAlignment.CENTER -> TextAlign.Center
    UiAlignment.END -> TextAlign.End
  }

  Box(
    modifier = Modifier
      .offset { IntOffset(xPx, yPx) }
      .size(width = element.widthDp.dp, height = element.heightDp.dp)
      .graphicsLayer {
        scaleX = animScale
        scaleY = animScale
      }
      .alpha(element.opacity.coerceIn(0f, 1f))
      .then(if (element.shadowDp > 0f && bg.alpha > 0.1f) Modifier.shadow(element.shadowDp.dp, shape) else Modifier)
      .clip(shape)
      .background(bg)
      .then(
        if (element.borderWidthDp > 0f && borderColor.alpha > 0.05f) {
          Modifier.border(element.borderWidthDp.dp, borderColor, shape)
        } else Modifier
      )
      .then(
        when {
          onClick == null -> Modifier
          showRipple -> Modifier.clickable(onClick = onClick)
          else -> Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
          )
        }
      )
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
      .padding(horizontal = 10.dp),
    contentAlignment = align,
  ) {
    Text(
      text = element.text,
      color = textColor,
      fontSize = element.fontSizeSp.sp,
      fontFamily = fontFamilyForKey(element.fontFamilyKey),
      fontWeight = FontWeight.Bold,
      textAlign = textAlign,
      maxLines = 1,
    )
  }
}
