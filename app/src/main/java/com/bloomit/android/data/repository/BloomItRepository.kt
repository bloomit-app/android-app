package com.bloomit.android.data.repository

import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.ProfileQuestionType
import com.bloomit.android.data.model.TreeDecor
import com.bloomit.android.data.model.TreeSpecies
import kotlinx.coroutines.flow.StateFlow

/** Local data source of the app and the actions screens can call */

interface BloomItActions {
    fun setGoal(habit: Habit, goal: Float)

    // False when the habit cannot change: one must stay active, and Premium ones need Premium
    fun setHabitActive(habit: Habit, active: Boolean): Boolean

    fun addToHabit(habit: Habit, amount: Float)
    fun setHabitValue(habit: Habit, value: Float)
    fun startFasting()
    fun stopFasting()
    fun setSpecies(species: TreeSpecies)
    fun setDecor(decor: TreeDecor)
    fun setHealthConnectEnabled(enabled: Boolean)
}

object NoOpActions : BloomItActions {
    override fun setGoal(habit: Habit, goal: Float) = Unit
    override fun setHabitActive(habit: Habit, active: Boolean) = true
    override fun addToHabit(habit: Habit, amount: Float) = Unit
    override fun setHabitValue(habit: Habit, value: Float) = Unit
    override fun startFasting() = Unit
    override fun stopFasting() = Unit
    override fun setSpecies(species: TreeSpecies) = Unit
    override fun setDecor(decor: TreeDecor) = Unit
    override fun setHealthConnectEnabled(enabled: Boolean) = Unit
}

interface BloomItRepository : BloomItActions {
    val state: StateFlow<AppState>

    // Closes the days passed since the last call, at start and when the app comes back
    fun refreshDay()

    fun completeOnboarding(name: String, answers: Map<ProfileQuestionType, String>, stepsGoal: Float, waterGoal: Float)
    fun updateProfile(name: String, answers: Map<ProfileQuestionType, String>)

    // Value read from the phone (step sensor, Health Connect): kept only if higher than the stored one
    fun recordMeasuredValue(habit: Habit, value: Float)

    // Raw change used by the sync code, saved on the phone like any other change
    fun edit(transform: (AppState) -> AppState)
}
