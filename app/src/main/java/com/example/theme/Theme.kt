package com.example.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val UberLightColorScheme =
  lightColorScheme(
    primary = UberColors.Black,
    onPrimary = UberColors.White,
    primaryContainer = UberColors.SelectedRow,
    onPrimaryContainer = UberColors.Black,
    secondary = UberColors.UberBlue,
    onSecondary = UberColors.White,
    secondaryContainer = UberColors.SelectedRow,
    onSecondaryContainer = UberColors.Black,
    tertiary = UberColors.EcoGreen,
    onTertiary = UberColors.White,
    background = UberColors.White,
    onBackground = UberColors.Black,
    surface = UberColors.White,
    onSurface = UberColors.Black,
    surfaceVariant = UberColors.SelectedRow,
    onSurfaceVariant = UberColors.SecondaryText,
    outline = UberColors.Divider,
    outlineVariant = UberColors.ChipBorder,
  )

val UberShapes =
  Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun UberTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = UberLightColorScheme,
    typography = UberTypography,
    shapes = UberShapes,
    content = content,
  )
}
