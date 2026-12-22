package com.bloomit.android.ui.screen.onboarding

import androidx.lifecycle.ViewModel
import com.bloomit.android.data.AppContainer
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.ProfileQuestionType
import com.bloomit.android.data.model.ProfileQuestions
import com.bloomit.android.data.repository.BloomItRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** First launch setup in 3 steps: name, questions and daily goals */

data class OnboardingUiState(
    val step: Int = 0,
    val name: String = "",
    val answers: Map<ProfileQuestionType, String> = emptyMap(),
    val expanded: ProfileQuestionType? = ProfileQuestionType.WALKER_TYPE,
    val stepsGoal: Float = ProfileQuestions.suggestedSteps(emptyMap()),
    val waterGoal: Float = ProfileQuestions.suggestedWater(emptyMap()),
    // True once a goal was changed by hand: suggestions stop replacing it
    val goalsEdited: Boolean = false,
) {
    val canContinue: Boolean get() = step != 0 || name.isNotBlank()

    companion object {
        const val STEP_COUNT = 3
    }
}

class OnboardingViewModel(
    private val repository: BloomItRepository = AppContainer.repository,
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    fun onNameChange(name: String) = _state.update { it.copy(name = name.take(MAX_NAME_LENGTH)) }

    fun prefillName(name: String) {
        if (name.isNotBlank() && _state.value.name.isBlank()) onNameChange(name)
    }

    fun next() = _state.update { it.copy(step = (it.step + 1).coerceAtMost(OnboardingUiState.STEP_COUNT - 1)) }

    fun back() = _state.update { it.copy(step = (it.step - 1).coerceAtLeast(0)) }

    fun onQuestionClick(type: ProfileQuestionType) =
        _state.update { it.copy(expanded = if (it.expanded == type) null else type) }

    // Saves the answer, opens the next question and updates the suggested goals
    fun onOptionSelected(type: ProfileQuestionType, option: String) = _state.update { current ->
        val answers = current.answers + (type to option)
        val nextQuestion = ProfileQuestionType.entries.firstOrNull { it !in answers }
        current.copy(
            answers = answers,
            expanded = nextQuestion,
            stepsGoal = if (current.goalsEdited) current.stepsGoal else ProfileQuestions.suggestedSteps(answers),
            waterGoal = if (current.goalsEdited) current.waterGoal else ProfileQuestions.suggestedWater(answers),
        )
    }

    fun changeStepsGoal(increase: Boolean) = _state.update {
        val step = Habit.STEPS.goalStep * if (increase) 1 else -1
        it.copy(stepsGoal = (it.stepsGoal + step).coerceIn(Habit.STEPS.minGoal, Habit.STEPS.maxGoal), goalsEdited = true)
    }

    fun changeWaterGoal(increase: Boolean) = _state.update {
        val step = Habit.WATER.goalStep * if (increase) 1 else -1
        it.copy(waterGoal = (it.waterGoal + step).coerceIn(Habit.WATER.minGoal, Habit.WATER.maxGoal), goalsEdited = true)
    }

    fun finish() {
        val current = _state.value
        repository.completeOnboarding(current.name, current.answers, current.stepsGoal, current.waterGoal)
    }

    private companion object {
        const val MAX_NAME_LENGTH = 24
    }
}
