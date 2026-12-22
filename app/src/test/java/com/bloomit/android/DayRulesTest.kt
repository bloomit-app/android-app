package com.bloomit.android

import com.bloomit.android.data.DayRules
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.DayRecord
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.TreeHealth
import com.bloomit.android.data.model.TreeStage
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests of the growth and wilting rules of the tree */

class DayRulesTest {

    private val start = AppState(onboardingDone = true, todayEpochDay = 20_000L)

    private fun AppState.withGoalsMet(): AppState =
        copy(today = visibleHabits.associateWith { goal(it) })

    @Test
    fun stageThresholds() {
        assertEquals(TreeStage.SEED, TreeStage.forGrowth(0))
        assertEquals(TreeStage.SPROUT, TreeStage.forGrowth(1))
        assertEquals(TreeStage.SAPLING, TreeStage.forGrowth(3))
        assertEquals(TreeStage.YOUNG_TREE, TreeStage.forGrowth(7))
        assertEquals(TreeStage.TREE, TreeStage.forGrowth(29))
        assertEquals(TreeStage.BLOOMING, TreeStage.forGrowth(30))
    }

    @Test
    fun todayCountsAsSoonAsItIsValidated() {
        val state = start.withGoalsMet()
        assertEquals(1, state.currentStreak)
        assertEquals(TreeStage.SPROUT, state.treeStage)
    }

    @Test
    fun validatedDayGrowsTheTree() {
        val next = DayRules.closeDay(start.withGoalsMet())
        assertEquals(1, next.streakDays)
        assertEquals(1, next.growthDays)
        assertEquals(20_001L, next.todayEpochDay)
        assertEquals(TreeHealth.HEALTHY, next.treeHealth)
    }

    @Test
    fun firstDayIsNeverPenalized() {
        val next = DayRules.closeDay(start)
        assertEquals(0, next.missedDays)
        assertEquals(TreeHealth.HEALTHY, next.treeHealth)
    }

    @Test
    fun missedDayWiltsThenRepeatedMissesShrinkTheTree() {
        val grown = start.copy(
            growthDays = 10,
            streakDays = 10,
            history = listOf(DayRecord(19_999L, emptyMap(), validated = true)),
        )
        val missedOnce = DayRules.closeDay(grown)
        assertEquals(0, missedOnce.streakDays)
        assertEquals(10, missedOnce.growthDays)
        assertEquals(TreeHealth.WILTED, missedOnce.treeHealth)

        val missedTwice = DayRules.closeDay(missedOnce)
        assertEquals(10 - DayRules.GROWTH_PENALTY, missedTwice.growthDays)
        assertEquals(TreeHealth.HEALTHY, missedTwice.withGoalsMet().treeHealth)
    }

    @Test
    fun rolloverClosesEveryElapsedDay() {
        val state = start.copy(history = listOf(DayRecord(19_999L, emptyMap(), validated = true)))
        val later = DayRules.rollover(state, currentEpochDay = 20_003L)
        assertEquals(20_003L, later.todayEpochDay)
        assertEquals(4, later.history.size)
        assertEquals(3, later.missedDays)
    }

    @Test
    fun measuredDaysAreMarkedForTheNextSync() {
        val closed = DayRules.closeDay(start.copy(dirtyDays = setOf(20_000L)))
        assertEquals(setOf(20_000L), closed.dirtyDays)
        assertEquals(20_000L, closed.history.last().epochDay)
    }

    @Test
    fun premiumHabitsAreIgnoredWithoutPremium() {
        val state = start.copy(activeHabits = Habit.entries.toSet())
        assertEquals(Habit.free, state.visibleHabits)
    }
}
