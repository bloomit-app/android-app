package com.bloomit.android.ui.screen.wellness

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bloomit.android.R
import com.bloomit.android.data.model.Habit
import com.bloomit.android.ui.components.PillButton
import com.bloomit.android.ui.components.PrimaryButton
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.util.toClockString
import kotlinx.coroutines.delay

/** Guided breathing session of 5 minutes at 6 breaths per minute */

private const val BREATH_MILLIS = 5_000

@Composable
fun BreathingScreen(
    onSessionComplete: (minutes: Int) -> Unit,
    onClose: () -> Unit,
) {
    val accent = AppTheme.colors.breathing
    val haptic = LocalHapticFeedback.current
    val totalSeconds = Habit.BREATHING_SESSION_MINUTES * 60
    var remaining by rememberSaveable { mutableIntStateOf(totalSeconds) }
    var running by rememberSaveable { mutableStateOf(true) }
    var finished by rememberSaveable { mutableStateOf(false) }
    var inhale by remember { mutableStateOf(true) }
    val breath = remember { Animatable(0.55f) }

    fun finish() {
        if (finished) return
        finished = true
        running = false
        val minutes = (totalSeconds - remaining) / 60
        if (minutes > 0) onSessionComplete(minutes)
    }

    BackHandler(enabled = !finished) { finish(); onClose() }

    LaunchedEffect(running, finished) {
        while (running && !finished) {
            inhale = true
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            breath.animateTo(1f, tween(BREATH_MILLIS, easing = FastOutSlowInEasing))
            inhale = false
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            breath.animateTo(0.55f, tween(BREATH_MILLIS, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(running, finished) {
        while (running && !finished && remaining > 0) {
            delay(1_000)
            remaining--
        }
        if (remaining == 0) finish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFFBE4EF), Color(0xFFEDE6FB)))),
    ) {
        IconButton(
            onClick = { finish(); onClose() },
            modifier = Modifier
                .statusBarsPadding()
                .padding(8.dp),
        ) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = AppTheme.colors.textTitle)
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceM),
        ) {
            Text(
                text = stringResource(R.string.habit_breathing_category),
                style = MaterialTheme.typography.headlineMedium,
                color = AppTheme.colors.textTitle,
            )
            Text(
                text = stringResource(R.string.breathing_rhythm),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary,
            )
            Spacer(Modifier.height(16.dp))

            Box(modifier = Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(260.dp)
                        .scale(breath.value)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                )
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .scale(breath.value)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.35f)),
                )
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = when {
                            finished -> R.string.breathing_done_short
                            !running -> R.string.breathing_paused
                            inhale -> R.string.breathing_inhale
                            else -> R.string.breathing_exhale
                        },
                        transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(400)) },
                        label = "breathingPhase",
                    ) { textRes ->
                        Text(
                            text = stringResource(textRes),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            if (finished) {
                Text(
                    text = stringResource(R.string.breathing_done, (totalSeconds - remaining) / 60),
                    style = MaterialTheme.typography.titleMedium,
                    color = AppTheme.colors.textTitle,
                    textAlign = TextAlign.Center,
                )
                PrimaryButton(text = stringResource(R.string.action_back), onClick = onClose, containerColor = accent, icon = null)
            } else {
                Text(
                    text = remaining.toClockString(),
                    style = MaterialTheme.typography.displayMedium,
                    color = AppTheme.colors.textTitle,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceM)) {
                    PillButton(
                        text = stringResource(if (running) R.string.breathing_pause else R.string.breathing_resume),
                        onClick = { running = !running },
                        color = accent,
                        icon = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    )
                    PillButton(
                        text = stringResource(R.string.breathing_finish),
                        onClick = ::finish,
                        color = accent,
                        icon = null,
                        filled = true,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 780)
@Composable
private fun BreathingScreenPreview() {
    BloomItTheme { BreathingScreen(onSessionComplete = {}, onClose = {}) }
}
