package com.bloomit.android.ui.screen.premium

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.PremiumPlan
import com.bloomit.android.data.repository.BloomItActions
import com.bloomit.android.data.repository.NoOpActions
import com.bloomit.android.data.repository.PreviewData
import com.bloomit.android.ui.components.IconCircle
import com.bloomit.android.ui.components.PrimaryButton
import com.bloomit.android.ui.components.CollapsingHeaderLayout
import com.bloomit.android.ui.components.ScreenHeader
import com.bloomit.android.ui.components.collapsedScreenHeaderHeight
import com.bloomit.android.ui.screen.wellness.DuoHandlers
import com.bloomit.android.ui.screen.wellness.WellnessScreen
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme

/** Third tab: the Premium offer, replaced by the Premium space with an animation once bought */

@Composable
fun PremiumTabPage(
    state: AppState,
    actions: BloomItActions,
    duo: DuoHandlers,
    prices: Map<PremiumPlan, String>,
    busy: Boolean,
    onPurchase: (PremiumPlan) -> Unit,
    onRestore: () -> Unit,
    onOpenHabit: (Habit) -> Unit,
    onStartBreathing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = state.isPremium,
        transitionSpec = {
            if (targetState) {
                (fadeIn(tween(450, delayMillis = 300)) + scaleIn(tween(450, delayMillis = 300), initialScale = 0.94f)) togetherWith
                    (fadeOut(tween(350)) + scaleOut(tween(350), targetScale = 0.86f) + slideOutVertically(tween(350)) { it / 6 })
            } else {
                fadeIn(tween(300)) togetherWith fadeOut(tween(300))
            }
        },
        modifier = modifier.fillMaxSize(),
        label = "premiumTab",
    ) { premium ->
        if (premium) {
            WellnessScreen(
                state = state,
                actions = actions,
                duo = duo,
                busy = busy,
                onOpenHabit = onOpenHabit,
                onStartBreathing = onStartBreathing,
            )
        } else {
            PremiumScreen(
                signedIn = state.isSignedIn,
                prices = prices,
                busy = busy,
                onPurchase = onPurchase,
                onRestore = onRestore,
            )
        }
    }
}

private data class Benefit(@DrawableRes val icon: Int, @StringRes val text: Int)

private val Benefits = listOf(
    Benefit(R.drawable.ic_cloud, R.string.premium_benefit_cloud),
    Benefit(R.drawable.ic_calendar, R.string.premium_benefit_history),
    Benefit(R.drawable.ic_seedling, R.string.premium_benefit_habits),
    Benefit(R.drawable.ic_tree, R.string.premium_benefit_species),
    Benefit(R.drawable.ic_heart, R.string.premium_benefit_health),
    Benefit(R.drawable.ic_duo, R.string.premium_benefit_duo),
)

// prices come from Google Play, the fixed ones are shown until they are loaded
@Composable
fun PremiumScreen(
    signedIn: Boolean,
    prices: Map<PremiumPlan, String>,
    busy: Boolean,
    onPurchase: (PremiumPlan) -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    var plan by rememberSaveable { mutableStateOf(PremiumPlan.YEARLY) }

    CollapsingHeaderLayout(
        collapsedHeight = collapsedScreenHeaderHeight(hasBack = false),
        modifier = modifier,
        background = colors.background,
        header = { fraction, heightModifier ->
            ScreenHeader(
                title = stringResource(R.string.premium_title),
                subtitle = stringResource(R.string.premium_subtitle),
                icon = R.drawable.ic_nav_premium,
                collapseFraction = fraction,
                modifier = heightModifier,
            )
        },
    ) {

        Column(
            modifier = Modifier.padding(horizontal = dimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(dimens.spaceS),
        ) {
            Benefits.forEach { benefit ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimens.spaceM),
                    modifier = Modifier.padding(horizontal = dimens.spaceS),
                ) {
                    IconCircle(
                        icon = benefit.icon,
                        tint = colors.primaryDark,
                        background = colors.primaryContainer,
                        size = 38.dp,
                    )
                    Text(
                        text = stringResource(benefit.text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textTitle,
                    )
                }
            }

            Spacer(Modifier.height(dimens.spaceS))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(dimens.spaceM),
            ) {
                PlanCard(
                    title = stringResource(R.string.premium_monthly),
                    price = prices[PremiumPlan.MONTHLY] ?: stringResource(R.string.premium_monthly_price),
                    detail = stringResource(R.string.premium_monthly_detail),
                    selected = plan == PremiumPlan.MONTHLY,
                    onClick = { plan = PremiumPlan.MONTHLY },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                PlanCard(
                    title = stringResource(R.string.premium_yearly),
                    price = prices[PremiumPlan.YEARLY] ?: stringResource(R.string.premium_yearly_price),
                    detail = stringResource(R.string.premium_yearly_detail),
                    badge = stringResource(R.string.premium_yearly_badge),
                    selected = plan == PremiumPlan.YEARLY,
                    onClick = { plan = PremiumPlan.YEARLY },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }

            Spacer(Modifier.height(dimens.spaceXs))
            PrimaryButton(
                text = stringResource(if (signedIn) R.string.premium_cta else R.string.premium_cta_sign_in),
                onClick = { onPurchase(plan) },
                enabled = !busy,
                icon = null,
            )
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                TextButton(onClick = onRestore, enabled = signedIn && !busy) {
                    Text(
                        text = stringResource(R.string.premium_restore),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
                Text(
                    text = stringResource(R.string.premium_no_commitment),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(dimens.spaceS))
                Text(
                    text = stringResource(R.string.premium_free_recap),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(dimens.spaceL))
        }
    }
}

@Composable
private fun PlanCard(
    title: String,
    price: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
) {
    val colors = AppTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(AppTheme.dimens.cardCorner),
        color = if (selected) colors.primaryContainer else colors.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.track),
    ) {
        Column(modifier = Modifier.padding(AppTheme.dimens.spaceM)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            Text(text = price, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = colors.textTitle)
            Text(text = detail, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            if (badge != null) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .background(colors.premiumContainer, RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.premiumText,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun PremiumScreenPreview() {
    BloomItTheme { PremiumScreen(signedIn = true, prices = emptyMap(), busy = false, onPurchase = {}, onRestore = {}) }
}

@Preview(name = "Free tab", showBackground = true, heightDp = 820)
@Composable
private fun PremiumTabPagePreview() {
    BloomItTheme {
        PremiumTabPage(
            state = PreviewData.previewState,
            actions = NoOpActions,
            duo = DuoHandlers.None,
            prices = emptyMap(),
            busy = false,
            onPurchase = {},
            onRestore = {},
            onOpenHabit = {},
            onStartBreathing = {},
        )
    }
}
