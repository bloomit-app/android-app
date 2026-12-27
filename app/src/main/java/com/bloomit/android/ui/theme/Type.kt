package com.bloomit.android.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// To use the font of the mockups, add its files to res/font and replace FontFamily.Default
private val AppFontFamily = FontFamily.Default

private fun style(weight: FontWeight, size: Int, lineHeight: Int, letterSpacing: Float = 0f) = TextStyle(
    fontFamily = AppFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
)

val AppTypography = Typography(
    // Streak counter
    displayLarge = style(FontWeight.Bold, 48, 52),
    displayMedium = style(FontWeight.Bold, 40, 44),
    displaySmall = style(FontWeight.Bold, 34, 40),
    // Screen titles in the headers
    headlineLarge = style(FontWeight.Bold, 32, 38),
    headlineMedium = style(FontWeight.SemiBold, 24, 30),
    headlineSmall = style(FontWeight.SemiBold, 20, 26),
    // Card titles and values
    titleLarge = style(FontWeight.Bold, 20, 24),
    titleMedium = style(FontWeight.SemiBold, 16, 22),
    titleSmall = style(FontWeight.SemiBold, 14, 18),
    bodyLarge = style(FontWeight.Normal, 16, 22),
    bodyMedium = style(FontWeight.Normal, 14, 20),
    bodySmall = style(FontWeight.Normal, 12, 16),
    // Buttons, navigation, chart axes
    labelLarge = style(FontWeight.SemiBold, 14, 18, 0.1f),
    labelMedium = style(FontWeight.Medium, 12, 16, 0.2f),
    labelSmall = style(FontWeight.Medium, 10, 14, 0.3f),
)
