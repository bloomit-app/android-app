package com.bloomit.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme

/** Home card of a habit: icon, value, progress bar and optional plus button */

@Composable
fun MetricProgressCard(
    title: String,
    valueText: String,
    progress: Float,
    @DrawableRes icon: Int,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    done: Boolean = false,
    quickAddLabel: String? = null,
    onQuickAdd: (() -> Unit)? = null,
) {
    val dimens = AppTheme.dimens

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(dimens.cardCorner),
        colors = CardDefaults.cardColors(containerColor = AppTheme.colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier.height(dimens.metricCardHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(dimens.metricIconAreaWidth)
                    .fillMaxHeight()
                    .background(
                        color = containerColor,
                        shape = RoundedCornerShape(topEnd = 56.dp, bottomEnd = 56.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = done,
                    transitionSpec = { (scaleIn(initialScale = 0.5f) + fadeIn()) togetherWith fadeOut() },
                    label = "metricDone",
                ) { isDone ->
                    Box(
                        modifier = Modifier
                            .size(dimens.metricIconSize)
                            .clip(CircleShape)
                            .background(if (isDone) accentColor else accentColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isDone) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                        } else {
                            Icon(
                                painter = painterResource(icon),
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = dimens.spaceL, end = dimens.spaceS),
                verticalArrangement = Arrangement.spacedBy(dimens.spaceS),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = AppTheme.colors.textTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.labelMedium,
                        color = AppTheme.colors.textSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(start = dimens.spaceS),
                    )
                }
                ProgressBar(progress = progress, color = accentColor)
            }

            if (onQuickAdd != null) {
                FilledTonalIconButton(
                    onClick = onQuickAdd,
                    modifier = Modifier.size(36.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = accentColor.copy(alpha = 0.14f),
                        contentColor = accentColor,
                    ),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = quickAddLabel, modifier = Modifier.size(20.dp))
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = AppTheme.colors.textMuted,
                modifier = Modifier.padding(start = dimens.spaceXs, end = dimens.spaceS),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF7F8FA)
@Composable
private fun MetricProgressCardPreview() {
    BloomItTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricProgressCard(
                title = "Nombre de pas",
                valueText = "7 854 / 10 000",
                progress = 0.78f,
                icon = R.drawable.ic_footprints,
                accentColor = AppTheme.colors.steps,
                containerColor = AppTheme.colors.stepsContainer,
                onClick = {},
            )
            MetricProgressCard(
                title = "Litre d'eau",
                valueText = "0,8 L / 1,5 L",
                progress = 0.53f,
                icon = R.drawable.ic_water_drop,
                accentColor = AppTheme.colors.hydration,
                containerColor = AppTheme.colors.hydrationContainer,
                onClick = {},
                onQuickAdd = {},
            )
            MetricProgressCard(
                title = "Litre d'eau",
                valueText = "1,5 L / 1,5 L",
                progress = 1f,
                icon = R.drawable.ic_water_drop,
                accentColor = AppTheme.colors.hydration,
                containerColor = AppTheme.colors.hydrationContainer,
                onClick = {},
                done = true,
            )
        }
    }
}
