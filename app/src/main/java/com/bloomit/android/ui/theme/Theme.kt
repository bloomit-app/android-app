package com.bloomit.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Semantic colors of the app, read with AppTheme.colors */

@Immutable
data class AppColors(
    // Brand
    val primary: Color,
    val primaryDark: Color,
    val primaryDeep: Color,
    val primaryContainer: Color,
    val accent: Color,
    val onPrimary: Color,

    // Surfaces and text
    val background: Color,
    val surface: Color,
    val textTitle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val divider: Color,
    val track: Color,
    val navInactive: Color,
    val lockedCard: Color,

    // One color and one container per habit
    val steps: Color,
    val stepsContainer: Color,
    val hydration: Color,
    val hydrationContainer: Color,
    val hydrationBar: Color,
    val nutrition: Color,
    val nutritionContainer: Color,
    val sleep: Color,
    val sleepContainer: Color,
    val fasting: Color,
    val fastingContainer: Color,
    val breathing: Color,
    val breathingContainer: Color,

    // Premium
    val premium: Color,
    val premiumContainer: Color,
    val premiumText: Color,

    // Sky of the illustrations
    val skyTop: Color,
    val skyBottom: Color,
)

private val LightAppColors = AppColors(
    primary = Green500,
    primaryDark = Green600,
    primaryDeep = Green800,
    primaryContainer = Green100,
    accent = Green400,
    onPrimary = Color.White,

    background = Cream50,
    surface = Color.White,
    textTitle = Navy900,
    textPrimary = Gray900,
    textSecondary = Gray700,
    textMuted = Gray500,
    divider = Gray200,
    track = Gray300,
    navInactive = Gray700,
    lockedCard = Gray100,

    steps = Red500,
    stepsContainer = Red100,
    hydration = Teal500,
    hydrationContainer = Teal100,
    hydrationBar = Teal200,
    nutrition = Orange500,
    nutritionContainer = Orange100,
    sleep = Indigo500,
    sleepContainer = Indigo100,
    fasting = Amber500,
    fastingContainer = Amber100,
    breathing = Pink500,
    breathingContainer = Pink100,

    premium = Gold500,
    premiumContainer = Gold100,
    premiumText = Gold800,

    skyTop = Sky300,
    skyBottom = Sky100,
)

private val LocalAppColors = staticCompositionLocalOf { LightAppColors }
private val LocalAppDimens = staticCompositionLocalOf { AppDimens() }

object AppTheme {
    val colors: AppColors
        @Composable @ReadOnlyComposable get() = LocalAppColors.current

    val dimens: AppDimens
        @Composable @ReadOnlyComposable get() = LocalAppDimens.current
}

// The app has a single light look: the tree scenes draw their own day and night sky
@Composable
fun BloomItTheme(content: @Composable () -> Unit) {
    val colors = LightAppColors
    val materialColors = lightColorScheme(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        primaryContainer = colors.primaryContainer,
        onPrimaryContainer = colors.primaryDeep,
        secondary = colors.hydration,
        onSecondary = Color.White,
        tertiary = colors.premium,
        background = colors.background,
        onBackground = colors.textPrimary,
        surface = colors.surface,
        onSurface = colors.textPrimary,
        surfaceVariant = colors.lockedCard,
        onSurfaceVariant = colors.textSecondary,
        outline = colors.track,
        outlineVariant = colors.divider,
        error = colors.steps,
    )

    CompositionLocalProvider(
        LocalAppColors provides colors,
        LocalAppDimens provides AppDimens(),
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
