package com.bloomit.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.bloomit.android.R
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.ui.theme.CurvedBottomShape
import kotlin.math.roundToInt

/** Colored header with a curved bottom: title, subtitle, icon and an optional back button */

// collapseFraction goes from 0 (open) to 1 (folded while the screen scrolls)
@Composable
fun ScreenHeader(
    title: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    containerColor: Color = AppTheme.colors.primary,
    onBack: (() -> Unit)? = null,
    collapseFraction: Float = 0f,
) {
    val dimens = AppTheme.dimens
    val onColor = AppTheme.colors.onPrimary
    val fraction = collapseFraction.coerceIn(0f, 1f)
    val openTop = if (onBack != null) dimens.spaceXs else dimens.spaceM

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(CurvedBottomShape)
            .background(containerColor),
    ) {
        Row(
            modifier = Modifier
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                .statusBarsPadding()
                .padding(
                    start = dimens.screenPadding,
                    end = dimens.screenPadding,
                    top = lerp(openTop, dimens.spaceXs, fraction),
                    bottom = lerp(dimens.headerContentPaddingBottom, 22.dp, fraction),
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.spaceM),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(36.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.22f),
                            contentColor = onColor,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                AutoShrinkText(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = onColor,
                    modifier = Modifier.scaleFromStart(1f - fraction * 0.4f),
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = onColor.copy(alpha = 0.95f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fold(1f - fraction * 1.6f),
                    )
                }
            }
            val iconSize = lerp(dimens.headerIconSize, 44.dp, fraction)
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(iconSize * 0.46f),
                )
            }
        }
    }
}

// Scales the content from its top left corner and gives back the space it no longer uses
private fun Modifier.scaleFromStart(scale: Float): Modifier = this
    .graphicsLayer {
        scaleX = scale
        scaleY = scale
        transformOrigin = TransformOrigin(0f, 0f)
    }
    .layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, (placeable.height * scale).roundToInt()) { placeable.placeRelative(0, 0) }
    }

// Fades the content and folds its height, visibility goes from 1 (shown) to 0 (hidden)
private fun Modifier.fold(visibility: Float): Modifier {
    val value = visibility.coerceIn(0f, 1f)
    return this
        .graphicsLayer { alpha = value }
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, (placeable.height * value).roundToInt()) { placeable.placeRelative(0, 0) }
        }
}

// One line text that gets smaller instead of being cut (long titles on small screens)
@Composable
fun AutoShrinkText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minFontSizeSp: Float = 22f,
) {
    var currentStyle by remember(text, style) { mutableStateOf(style) }
    var ready by remember(text, style) { mutableStateOf(false) }
    Text(
        text = text,
        style = currentStyle,
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        onTextLayout = { result ->
            if (result.hasVisualOverflow && currentStyle.fontSize.value > minFontSizeSp) {
                currentStyle = currentStyle.copy(
                    fontSize = (currentStyle.fontSize.value * 0.92f).sp,
                    lineHeight = (currentStyle.fontSize.value * 0.92f * 1.1f).sp,
                )
            } else {
                ready = true
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun ScreenHeaderPreview() {
    BloomItTheme {
        ScreenHeader(title = "Statistiques", icon = R.drawable.ic_nav_stats)
    }
}

@Preview(name = "Sub screen", showBackground = true)
@Composable
private fun ScreenHeaderBackPreview() {
    BloomItTheme {
        ScreenHeader(
            title = "Statistiques",
            subtitle = "Hydratation",
            icon = R.drawable.ic_water_drop,
            containerColor = AppTheme.colors.hydration,
            onBack = {},
        )
    }
}
