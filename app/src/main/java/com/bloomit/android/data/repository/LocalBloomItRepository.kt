package com.bloomit.android.data.repository

import com.bloomit.android.data.DayRules
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.ProfileQuestionType
import com.bloomit.android.data.model.TreeDecor
import com.bloomit.android.data.model.TreeSpecies
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** App state kept on the phone, with every change marked for the next cloud sync */

class LocalBloomItRepository(
    private val storage: KeyValueStorage,
    private val clock: () -> Long = System::currentTimeMillis,
) : BloomItRepository {

    private val lock = Any()

    private val _state = MutableStateFlow(
        DayRules.rollover(
            storage.read(KEY_STATE)?.let(AppStateCodec::decode) ?: AppState(),
            currentEpochDay(),
        ),
    )
    override val state: StateFlow<AppState> = _state.asStateFlow()

    private fun currentEpochDay(): Long = DayRules.epochDay(clock())

    // Steps and widgets write from background threads, so changes are serialized
    override fun edit(transform: (AppState) -> AppState) {
        synchronized(lock) {
            val updated = transform(_state.value)
            if (updated != _state.value) {
                _state.value = updated
                storage.write(KEY_STATE, AppStateCodec.encode(updated))
            }
        }
    }

    private fun editToday(transform: (AppState) -> AppState) = edit { state ->
        transform(state).let { it.copy(dirtyDays = it.dirtyDays + it.todayEpochDay) }
    }

    private fun editSettings(transform: (AppState) -> AppState) = edit { state ->
        transform(state).copy(settingsDirty = true)
    }

    override fun refreshDay() = edit { DayRules.rollover(it, currentEpochDay()) }

    override fun completeOnboarding(
        name: String,
        answers: Map<ProfileQuestionType, String>,
        stepsGoal: Float,
        waterGoal: Float,
    ) = editSettings {
        it.copy(
            onboardingDone = true,
            userName = name.trim(),
            profileAnswers = answers,
            goals = it.goals + mapOf(Habit.STEPS to stepsGoal, Habit.WATER to waterGoal),
            todayEpochDay = currentEpochDay(),
        )
    }

    override fun updateProfile(name: String, answers: Map<ProfileQuestionType, String>) = editSettings {
        it.copy(userName = name.trim().ifEmpty { it.userName }, profileAnswers = answers)
    }

    override fun setGoal(habit: Habit, goal: Float) = edit {
        it.copy(goals = it.goals + (habit to goal.coerceIn(habit.minGoal, habit.maxGoal)), settingsDirty = true)
            .let { state -> state.copy(dirtyDays = state.dirtyDays + state.todayEpochDay) }
    }

    override fun setHabitActive(habit: Habit, active: Boolean): Boolean {
        val current = _state.value
        if (active && !current.isAvailable(habit)) return false
        val updated = if (active) current.activeHabits + habit else current.activeHabits - habit
        if (updated.none { current.isAvailable(it) }) return false
        editSettings { it.copy(activeHabits = updated) }
        return true
    }

    override fun addToHabit(habit: Habit, amount: Float) = editToday { DayRules.add(it, habit, amount) }

    override fun setHabitValue(habit: Habit, value: Float) = editToday {
        it.copy(today = it.today + (habit to value.coerceAtLeast(0f)))
    }

    override fun recordMeasuredValue(habit: Habit, value: Float) {
        refreshDay()
        if (value <= _state.value.todayValue(habit)) return
        editToday { it.copy(today = it.today + (habit to value)) }
    }

    override fun startFasting() = edit { it.copy(fastingStartedAt = clock()) }

    override fun stopFasting() = editToday { state ->
        val startedAt = state.fastingStartedAt ?: return@editToday state
        val hours = DayRules.fastingHours(startedAt, clock())
        state.copy(
            fastingStartedAt = null,
            today = state.today + (Habit.FASTING to maxOf(state.todayValue(Habit.FASTING), hours)),
        )
    }

    override fun setSpecies(species: TreeSpecies) = editSettings { it.copy(species = species) }

    override fun setDecor(decor: TreeDecor) = editSettings { it.copy(decor = decor) }

    override fun setHealthConnectEnabled(enabled: Boolean) = edit { it.copy(healthConnectEnabled = enabled) }

    private companion object {
        const val KEY_STATE = "state"
    }
}
