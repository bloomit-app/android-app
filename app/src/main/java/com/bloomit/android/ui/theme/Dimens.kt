package com.bloomit.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Shared spacing and sizes, read with AppTheme.dimens */

@Immutable
data class AppDimens(
    val spaceXxs: Dp = 2.dp,
    val spaceXs: Dp = 4.dp,
    val spaceS: Dp = 8.dp,
    val spaceM: Dp = 12.dp,
    val spaceL: Dp = 16.dp,
    val spaceXl: Dp = 24.dp,
    val spaceXxl: Dp = 32.dp,

    val screenPadding: Dp = 16.dp,
    val cardCorner: Dp = 16.dp,
    val bottomBarCorner: Dp = 24.dp,

    val headerIconSize: Dp = 76.dp,
    val headerContentPaddingBottom: Dp = 34.dp,
    val setupHeaderHeight: Dp = 300.dp,

    val metricCardHeight: Dp = 92.dp,
    val metricIconAreaWidth: Dp = 92.dp,
    val metricIconSize: Dp = 56.dp,
    val progressBarHeight: Dp = 8.dp,

    val iconSmall: Dp = 18.dp,
    val iconMedium: Dp = 24.dp,
    val iconLarge: Dp = 32.dp,
    val iconCircle: Dp = 44.dp,

    val chartHeight: Dp = 140.dp,
    val chartAxisWidth: Dp = 36.dp,
    val buttonHeight: Dp = 52.dp,
)
