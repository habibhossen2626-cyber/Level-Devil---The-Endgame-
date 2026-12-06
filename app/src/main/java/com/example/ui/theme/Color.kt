package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val TrapAmber = Color(0xFFF2B705)
val TrapAmberDark = Color(0xFFC47A00)
val TrapTerracotta = Color(0xFFDF8556)
val TrapTerracottaDeep = Color(0xFF8E3818)
val TrapCrimson = Color(0xFFD63B1F)
val TrapCrimsonDark = Color(0xFF7A1200)
val TrapObsidian = Color(0xFF141416)
val TrapCharcoal = Color(0xFF1E1E24)
val TrapSlate = Color(0xFF2B2C34)
val TrapCream = Color(0xFFFFF6E5)
val TrapSage = Color(0xFF4D934B)
val TrapGold = Color(0xFFFFD147)
val TrapCyan = Color(0xFF34D1BF)

fun parseHexColor(hex: String, fallback: Color = TrapObsidian): Color {
  return try {
    val clean = hex.trim().removePrefix("#")
    val value = clean.toLong(16)
    when (clean.length) {
      6 -> Color((0xFF000000L or value).toInt())
      8 -> Color(value.toInt())
      else -> fallback
    }
  } catch (_: Exception) {
    fallback
  }
}

fun Color.toHexString(includeAlpha: Boolean = false): String {
  val a = (alpha * 255).toInt().coerceIn(0, 255)
  val r = (red * 255).toInt().coerceIn(0, 255)
  val g = (green * 255).toInt().coerceIn(0, 255)
  val b = (blue * 255).toInt().coerceIn(0, 255)
  return if (includeAlpha) {
    String.format("#%02X%02X%02X%02X", a, r, g, b)
  } else {
    String.format("#%02X%02X%02X", r, g, b)
  }
}
