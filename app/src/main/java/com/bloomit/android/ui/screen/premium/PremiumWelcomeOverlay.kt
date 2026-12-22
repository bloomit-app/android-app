package com.bloomit.android.ui.screen.premium

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.data.model.TreeHealth
import com.bloomit.android.data.model.TreeSpecies
import com.bloomit.android.data.model.TreeStage
import com.bloomit.android.ui.components.LeafConfetti
import com.bloomit.android.ui.components.PrimaryButton
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.tree.TreeArt

/** Welcome animation after buying Premium */

// Shown again for each new trigger value above 0
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun PremiumWelcomeOverlay(trigger: Int, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(trigger) { if (trigger > 0) visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(250)),
        exit = fadeOut(tween(250)),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { visible = false },
                ),
            contentAlignment = Alignment.Center,
        ) {
            LeafConfetti(
                trigger = trigger,
                modifier = Modifier.fillMaxSize(),
                colors = listOf(Color(0xFFF7B9D0), Color(0xFFFFFFFF), Color(0xFFF6C94C), Color(0xFF92C548)),
                count = 60,
                durationMillis = 3_200,
            )
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = AppTheme.colors.surface,
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .animateEnterExit(
                        enter = scaleIn(spring(dampingRatio = 0.5f), initialScale = 0.6f),
                        exit = scaleOut(targetScale = 0.8f),
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceS),
                ) {
                    TreeArt(
                        stage = TreeStage.BLOOMING,
                        health = TreeHealth.HEALTHY,
                        species = TreeSpecies.CHERRY,
                        modifier = Modifier.height(130.dp),
                    )
                    Text(
                        text = stringResource(R.string.premium_welcome_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = AppTheme.colors.textTitle,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.premium_welcome_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    PrimaryButton(
                        text = stringResource(R.string.premium_welcome_cta),
                        onClick = { visible = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = AppTheme.dimens.spaceS),
                    )
                }
            }
        }
    }
}
