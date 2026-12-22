package com.bloomit.android.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme

/** Bottom navigation bar with rounded top corners */

@Immutable
data class BottomNavItem(
    val key: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
)

// When a tab changes (Premium to the Premium space) its icon and label are animated
@Composable
fun BottomNavBar(
    items: List<BottomNavItem>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = AppTheme.colors.primary,
) {
    val dimens = AppTheme.dimens

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = dimens.bottomBarCorner, topEnd = dimens.bottomBarCorner),
        color = AppTheme.colors.surface,
        shadowElevation = 16.dp,
    ) {
        Row(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(top = dimens.spaceM, bottom = dimens.spaceS, start = dimens.spaceS, end = dimens.spaceS),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            items.forEachIndexed { index, item ->
                NavItem(
                    item = item,
                    selected = index == selectedIndex,
                    accentColor = accentColor,
                    onClick = { onItemClick(index) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    item: BottomNavItem,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint by animateColorAsState(
        targetValue = if (selected) accentColor else AppTheme.colors.navInactive,
        label = "navTint",
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 32.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.6f),
        label = "navIndicator",
    )
    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 36.dp),
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = AppTheme.dimens.spaceXxs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = item,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = 0.45f), initialScale = 0.4f) + fadeIn()) togetherWith
                    (scaleOut(targetScale = 0.4f) + fadeOut())
            },
            contentAlignment = Alignment.Center,
            label = "navItem",
        ) { current ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(current.icon),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(current.label),
                    style = MaterialTheme.typography.labelMedium,
                    color = tint,
                    maxLines = 1,
                )
            }
        }
        Box(
            modifier = Modifier
                .padding(top = 3.dp)
                .width(indicatorWidth)
                .height(2.dp)
                .background(accentColor, RoundedCornerShape(1.dp)),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BottomNavBarPreview() {
    BloomItTheme {
        BottomNavBar(
            items = listOf(
                BottomNavItem("home", R.string.nav_home, R.drawable.ic_nav_home),
                BottomNavItem("stats", R.string.nav_stats, R.drawable.ic_nav_stats),
                BottomNavItem("premium", R.string.nav_premium, R.drawable.ic_nav_premium),
                BottomNavItem("profile", R.string.nav_profile, R.drawable.ic_nav_profile),
            ),
            selectedIndex = 0,
            onItemClick = {},
        )
    }
}
