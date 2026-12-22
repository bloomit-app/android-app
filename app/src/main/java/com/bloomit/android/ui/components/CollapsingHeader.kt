package com.bloomit.android.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bloomit.android.ui.theme.AppTheme

/** Screen with a header that stays on top and shrinks while the content scrolls under it */

// header gets the collapse fraction (0 open, 1 closed) and the modifier that sets its height
@Composable
fun CollapsingHeaderLayout(
    collapsedHeight: Dp,
    header: @Composable (fraction: Float, heightModifier: Modifier) -> Unit,
    modifier: Modifier = Modifier,
    expandedHeight: Dp? = null,
    scrollState: ScrollState = rememberScrollState(),
    background: Color = AppTheme.colors.background,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    var measuredPx by remember { mutableIntStateOf(0) }
    val expandedPx = expandedHeight?.let { with(density) { it.toPx() } } ?: measuredPx.toFloat()
    val collapsedPx = with(density) { collapsedHeight.toPx() }
    val rangePx = (expandedPx - collapsedPx).coerceAtLeast(0f)
    val fraction by remember(rangePx) {
        derivedStateOf { if (rangePx <= 0f) 0f else (scrollState.value / rangePx).coerceIn(0f, 1f) }
    }

    Box(modifier = modifier.fillMaxSize().background(background)) {
        if (expandedPx > 0f) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
                Spacer(Modifier.height(with(density) { expandedPx.toDp() }))
                content()
            }
        }
        // The plain background hides the content in the rounded corners of the header
        Box(modifier = Modifier.fillMaxWidth().background(background)) {
            val heightModifier = if (expandedPx > 0f) {
                Modifier.height(with(density) { (expandedPx - rangePx * fraction).toDp() })
            } else {
                Modifier.onSizeChanged { measuredPx = it.height }
            }
            header(fraction, heightModifier)
        }
    }
}

// Height of a ScreenHeader once collapsed: status bar, one small title line and the curve
@Composable
fun collapsedScreenHeaderHeight(hasBack: Boolean): Dp {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    return statusBar + if (hasBack) 92.dp else 70.dp
}
