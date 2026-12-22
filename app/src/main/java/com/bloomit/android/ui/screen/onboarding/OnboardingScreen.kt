package com.bloomit.android.ui.screen.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bloomit.android.R
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.ProfileQuestionType
import com.bloomit.android.data.model.ProfileQuestions
import com.bloomit.android.data.model.TreeHealth
import com.bloomit.android.data.model.TreeStage
import com.bloomit.android.ui.components.IconCircle
import com.bloomit.android.ui.components.PrimaryButton
import com.bloomit.android.ui.components.ScreenHeader
import com.bloomit.android.ui.components.SectionCard
import com.bloomit.android.ui.components.StatusBarIcons
import com.bloomit.android.ui.components.Stepper
import com.bloomit.android.ui.habit.style
import com.bloomit.android.ui.screen.profile.answerLabel
import com.bloomit.android.ui.screen.profile.icon
import com.bloomit.android.ui.screen.profile.placeholderRes
import com.bloomit.android.ui.screen.profile.titleRes
import com.bloomit.android.ui.screen.profilesetup.components.ProfileQuestionCard
import com.bloomit.android.ui.screen.profilesetup.components.ProfileSetupHeader
import com.bloomit.android.ui.theme.AppTheme
import com.bloomit.android.ui.theme.BloomItTheme
import com.bloomit.android.ui.tree.TreeArt
import com.bloomit.android.util.formatValueWithUnit

/** First launch: name, profile questions and daily goals before anything else, then the seed is planted */

// knownName comes from an account signed in before the setup, to fill the name field
@Composable
fun OnboardingScreen(
    onSignIn: () -> Unit,
    knownName: String = "",
    viewModel: OnboardingViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(knownName) { viewModel.prefillName(knownName) }
    StatusBarIcons(darkIcons = false)
    BackHandler(enabled = state.step > 0, onBack = viewModel::back)

    OnboardingContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onQuestionClick = viewModel::onQuestionClick,
        onOptionSelected = viewModel::onOptionSelected,
        onStepsGoalChange = viewModel::changeStepsGoal,
        onWaterGoalChange = viewModel::changeWaterGoal,
        onNext = viewModel::next,
        onFinish = viewModel::finish,
        onSignIn = onSignIn,
    )
}

@Composable
private fun OnboardingContent(
    state: OnboardingUiState,
    onNameChange: (String) -> Unit,
    onQuestionClick: (ProfileQuestionType) -> Unit,
    onOptionSelected: (ProfileQuestionType, String) -> Unit,
    onStepsGoalChange: (Boolean) -> Unit,
    onWaterGoalChange: (Boolean) -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
    onSignIn: () -> Unit,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    val isLast = state.step == OnboardingUiState.STEP_COUNT - 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding(),
    ) {
        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally(tween(320)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(320))) togetherWith
                    (slideOutHorizontally(tween(320)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(200)))
            },
            modifier = Modifier.weight(1f),
            label = "onboardingStep",
        ) { step ->
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                when (step) {
                    0 -> WelcomeStep(name = state.name, onNameChange = onNameChange, onDone = { if (state.canContinue) onNext() })
                    1 -> QuestionsStep(state, onQuestionClick, onOptionSelected)
                    else -> GoalsStep(state, onStepsGoalChange, onWaterGoalChange)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = dimens.spaceXl, vertical = dimens.spaceS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dimens.spaceS),
        ) {
            StepDots(current = state.step, count = OnboardingUiState.STEP_COUNT)
            PrimaryButton(
                text = stringResource(
                    when (state.step) {
                        0 -> R.string.onboarding_start
                        1 -> R.string.setup_continue
                        else -> R.string.onboarding_plant
                    },
                ),
                onClick = if (isLast) onFinish else onNext,
                enabled = state.canContinue,
            )
            if (state.step == 0) {
                TextButton(onClick = onSignIn) {
                    Text(
                        text = stringResource(R.string.onboarding_have_account),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primaryDark,
                    )
                }
            }
            if (state.step == 1) {
                TextButton(onClick = onNext) {
                    Text(
                        text = stringResource(R.string.setup_later),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(name: String, onNameChange: (String) -> Unit, onDone: () -> Unit) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    val focusManager = LocalFocusManager.current

    ProfileSetupHeader(
        title = stringResource(R.string.onboarding_welcome_title),
        subtitle = stringResource(R.string.onboarding_welcome_subtitle),
    )
    Column(
        modifier = Modifier.padding(horizontal = dimens.screenPadding, vertical = dimens.spaceL),
        verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
    ) {
        Text(
            text = stringResource(R.string.onboarding_name_question),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textTitle,
        )
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            placeholder = { Text(stringResource(R.string.onboarding_name_placeholder)) },
            singleLine = true,
            shape = RoundedCornerShape(dimens.cardCorner),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                focusManager.clearFocus()
                onDone()
            }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.track,
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                cursorColor = colors.primary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimens.spaceS)) {
            Icon(
                painter = painterResource(R.drawable.ic_lock),
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(R.string.onboarding_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )
        }
    }
}

@Composable
private fun QuestionsStep(
    state: OnboardingUiState,
    onQuestionClick: (ProfileQuestionType) -> Unit,
    onOptionSelected: (ProfileQuestionType, String) -> Unit,
) {
    val dimens = AppTheme.dimens
    ScreenHeader(
        title = stringResource(R.string.onboarding_questions_title),
        subtitle = stringResource(R.string.onboarding_questions_subtitle, state.name.trim()),
        icon = R.drawable.ic_nav_profile,
    )
    Column(
        modifier = Modifier.padding(dimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
    ) {
        ProfileQuestions.all.forEach { question ->
            val answer = state.answers[question.type]
            ProfileQuestionCard(
                title = stringResource(question.type.titleRes()),
                subtitle = answer?.let { answerLabel(it) } ?: stringResource(question.type.placeholderRes()),
                icon = question.type.icon(),
                expanded = state.expanded == question.type,
                options = question.options,
                selectedOption = answer,
                onHeaderClick = { onQuestionClick(question.type) },
                onOptionClick = { onOptionSelected(question.type, it) },
            )
        }
    }
}

@Composable
private fun GoalsStep(
    state: OnboardingUiState,
    onStepsGoalChange: (Boolean) -> Unit,
    onWaterGoalChange: (Boolean) -> Unit,
) {
    val colors = AppTheme.colors
    val dimens = AppTheme.dimens
    ScreenHeader(
        title = stringResource(R.string.onboarding_goals_title),
        subtitle = stringResource(R.string.onboarding_goals_subtitle),
        icon = R.drawable.ic_target,
    )
    Column(
        modifier = Modifier.padding(dimens.screenPadding),
        verticalArrangement = Arrangement.spacedBy(dimens.spaceM),
    ) {
        GoalCard(Habit.STEPS, state.stepsGoal, onStepsGoalChange)
        GoalCard(Habit.WATER, state.waterGoal, onWaterGoalChange)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(colors.skyTop, colors.skyBottom)),
                    RoundedCornerShape(dimens.cardCorner),
                )
                .padding(dimens.spaceM),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.spaceM),
        ) {
            TreeArt(stage = TreeStage.SEED, health = TreeHealth.HEALTHY, modifier = Modifier.height(84.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.onboarding_seed_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textTitle,
                )
                Text(
                    text = stringResource(R.string.onboarding_seed_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun GoalCard(habit: Habit, goal: Float, onChange: (Boolean) -> Unit) {
    val style = habit.style()
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.dimens.spaceM)) {
            IconCircle(icon = style.icon, tint = style.color, background = style.container)
            Text(
                text = stringResource(style.category),
                style = MaterialTheme.typography.titleMedium,
                color = AppTheme.colors.textTitle,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(AppTheme.dimens.spaceS))
        Stepper(
            valueText = habit.formatValueWithUnit(goal),
            onDecrease = { onChange(false) },
            onIncrease = { onChange(true) },
            color = style.color,
            canDecrease = goal > habit.minGoal,
            canIncrease = goal < habit.maxGoal,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun StepDots(current: Int, count: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { index ->
            val width by animateDpAsState(if (index == current) 22.dp else 8.dp, label = "dot")
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .background(
                        if (index <= current) AppTheme.colors.primary else AppTheme.colors.track,
                        RoundedCornerShape(50),
                    ),
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 780)
@Composable
private fun OnboardingWelcomePreview() {
    BloomItTheme {
        OnboardingContent(OnboardingUiState(name = "Lea"), {}, {}, { _, _ -> }, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Questions", showBackground = true, heightDp = 900)
@Composable
private fun OnboardingQuestionsPreview() {
    BloomItTheme {
        OnboardingContent(OnboardingUiState(step = 1, name = "Lea"), {}, {}, { _, _ -> }, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Goals", showBackground = true, heightDp = 780)
@Composable
private fun OnboardingGoalsPreview() {
    BloomItTheme {
        OnboardingContent(OnboardingUiState(step = 2, name = "Lea"), {}, {}, { _, _ -> }, {}, {}, {}, {}, {})
    }
}
