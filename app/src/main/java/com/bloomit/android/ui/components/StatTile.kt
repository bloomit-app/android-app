package com.bloomit.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme

/** Small colored tile with a label, a value and a unit */

// Without an icon the tile is more compact (history summaries)
@Composable
fun StatTile(
    label: String,
    value: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    unit: String? = null,
) {
    val dimens = AppTheme.dimens

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(containerColor, RoundedCornerShape(dimens.cardCorner))
            .padding(horizontal = dimens.spaceM, vertical = dimens.spaceM),
        verticalArrangement = Arrangement.spacedBy(dimens.spaceXxs),
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(34.dp),
            )
            Spacer(Modifier.height(dimens.spaceXs))
        }
        if (icon != null) {
            TileLabel(label)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimens.spaceXs),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = AppTheme.colors.textTitle,
                maxLines = 1,
            )
            if (unit != null) {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelLarge,
                    color = AppTheme.colors.textSecondary,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
        if (icon == null) {
            TileLabel(label)
        }
    }
}

@Composable
private fun TileLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = AppTheme.colors.textSecondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun StatTileRow(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceM),
        content = content,
    )
}

@Preview(showBackground = true)
@Composable
private fun StatTilePreview() {
    BloomItTheme {
        StatTileRow(modifier = Modifier.padding(16.dp)) {
            StatTile(
                icon = R.drawable.ic_flame,
                label = "Calories",
                value = "1280",
                unit = "Kcal",
                accentColor = AppTheme.colors.steps,
                containerColor = AppTheme.colors.stepsContainer,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "validated days",
                value = "6 / 7",
                accentColor = AppTheme.colors.primary,
                containerColor = AppTheme.colors.primaryContainer,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
