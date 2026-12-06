package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val TrapDarkColorScheme =
  darkColorScheme(
    primary = TrapAmber,
    onPrimary = TrapObsidian,
    primaryContainer = TrapAmberDark,
    onPrimaryContainer = TrapCream,
    secondary = TrapTerracotta,
    onSecondary = TrapObsidian,
    secondaryContainer = TrapTerracottaDeep,
    onSecondaryContainer = TrapCream,
    tertiary = TrapCyan,
    onTertiary = TrapObsidian,
    background = TrapObsidian,
    onBackground = TrapCream,
    surface = TrapCharcoal,
    onSurface = TrapCream,
    surfaceVariant = TrapSlate,
    onSurfaceVariant = ColorTokens.MutedText,
    error = TrapCrimson,
    onError = TrapCream,
  )

private val TrapLightColorScheme =
  lightColorScheme(
    primary = TrapAmberDark,
    onPrimary = TrapCream,
    primaryContainer = TrapAmber,
    onPrimaryContainer = TrapObsidian,
    secondary = TrapTerracottaDeep,
    onSecondary = TrapCream,
    tertiary = TrapSage,
    onTertiary = TrapCream,
    background = TrapCream,
    onBackground = TrapObsidian,
    surface = ColorTokens.WarmPaper,
    onSurface = TrapObsidian,
    error = TrapCrimson,
    onError = TrapCream,
  )

private object ColorTokens {
  val MutedText = androidx.compose.ui.graphics.Color(0xFFD2C7B8)
  val WarmPaper = androidx.compose.ui.graphics.Color(0xFFF6E8D2)
}

@Composable
fun TrapCraftTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) TrapDarkColorScheme else TrapLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = TrapCraftTypography,
    content = content,
  )
}
