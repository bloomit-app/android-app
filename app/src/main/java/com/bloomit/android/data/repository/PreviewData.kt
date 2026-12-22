package com.bloomit.android.data.repository

import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.DayRecord
import com.bloomit.android.data.model.DuoPartner
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.ProfileQuestionType
import com.bloomit.android.data.model.TreeHealth
import com.bloomit.android.data.model.TreeStage
import kotlin.random.Random

/** Fixed sample states for Compose previews: 30 days of history with one missed day */

object PreviewData {

    private const val DAYS = 30
    private const val MISSED_INDEX = 4

    private fun withHistory(state: AppState): AppState {
        val random = Random(42)
        val today = state.todayEpochDay
        val records = (0 until DAYS).map { index ->
            val day = today - DAYS + index
            val missed = index == MISSED_INDEX
            val values = mapOf(
                Habit.STEPS to (if (missed) 4_120f else state.goal(Habit.STEPS) + random.nextInt(-200, 3_200)),
                Habit.WATER to (if (missed) 0.9f else state.goal(Habit.WATER) + random.nextInt(0, 3) * 0.1f),
                Habit.NUTRITION to (3 + random.nextInt(0, 3)).toFloat(),
                Habit.SLEEP to 6.5f + random.nextInt(0, 5) * 0.5f,
                Habit.FASTING to (13 + random.nextInt(0, 5)).toFloat(),
                Habit.BREATHING to (random.nextInt(1, 4) * 5).toFloat(),
            )
            DayRecord(day, values, validated = !missed)
        }
        val streak = DAYS - MISSED_INDEX - 1
        return state.copy(
            profileAnswers = mapOf(
                ProfileQuestionType.WALKER_TYPE to "regular",
                ProfileQuestionType.FREQUENCY to "three_to_five",
                ProfileQuestionType.GOAL to "stay_active",
                ProfileQuestionType.FITNESS_LEVEL to "intermediate",
            ),
            history = records,
            streakDays = streak,
            bestStreak = streak,
            growthDays = DAYS - 1,
            today = mapOf(
                Habit.STEPS to 7_854f,
                Habit.WATER to 0.75f,
                Habit.NUTRITION to 3f,
                Habit.SLEEP to 7.5f,
                Habit.BREATHING to 5f,
            ),
        )
    }

    val previewState: AppState by lazy {
        withHistory(AppState(onboardingDone = true, userName = "Lea", todayEpochDay = 20_808L))
    }

    val previewPremiumState: AppState by lazy {
        previewState.copy(
            isPremium = true,
            activeHabits = Habit.entries.toSet(),
            duoPartner = DuoPartner(
                name = "Sam",
                streakDays = 34,
                stage = TreeStage.BLOOMING,
                health = TreeHealth.HEALTHY,
                todayValidated = true,
                sharedStreak = 12,
                sharedStage = TreeStage.YOUNG_TREE,
            ),
        )
    }
}
