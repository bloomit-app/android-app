package com.bloomit.android.data.model

/** Whole app state saved on the phone */

enum class PremiumPlan { MONTHLY, YEARLY }

data class DuoPartner(
    val name: String,
    val streakDays: Int,
    val stage: TreeStage,
    val health: TreeHealth,
    val todayValidated: Boolean,
    val sharedStreak: Int,
    val sharedStage: TreeStage,
)

data class Account(
    val id: Long,
    val email: String?,
    // Premium, or member of a duo with a Premium partner: days are uploaded to the server
    val syncEnabled: Boolean,
    val billingAccountId: String,
    val inDuo: Boolean,
)

data class DuoInvite(val code: String, val expiresAtMillis: Long)

// streakDays and growthDays count closed days only, today is added on top once validated
data class AppState(
    val onboardingDone: Boolean = false,
    val userName: String = "",
    val profileAnswers: Map<ProfileQuestionType, String> = emptyMap(),
    val isPremium: Boolean = false,
    val premiumPlan: PremiumPlan? = null,
    val premiumExpiresAt: String? = null,
    val premiumAutoRenewing: Boolean = false,
    val activeHabits: Set<Habit> = Habit.free.toSet(),
    val goals: Map<Habit, Float> = Habit.entries.associateWith { it.defaultGoal },
    val todayEpochDay: Long = 0L,
    val today: Map<Habit, Float> = emptyMap(),
    val history: List<DayRecord> = emptyList(),
    val streakDays: Int = 0,
    val bestStreak: Int = 0,
    val growthDays: Int = 0,
    val missedDays: Int = 0,
    val species: TreeSpecies = TreeSpecies.OAK,
    val decor: TreeDecor = TreeDecor.MEADOW,
    val duoPartner: DuoPartner? = null,
    val duoInvite: DuoInvite? = null,
    val fastingStartedAt: Long? = null,
    val account: Account? = null,
    // Days changed since the last upload
    val dirtyDays: Set<Long> = emptySet(),
    // Profile or habit changes not sent to the server yet
    val settingsDirty: Boolean = false,
    val lastSyncAt: Long? = null,
    // False until the whole local history was sent once (first sync with cloud access)
    val historyUploaded: Boolean = false,
    val healthConnectEnabled: Boolean = false,
) {
    fun goal(habit: Habit): Float = goals[habit] ?: habit.defaultGoal

    fun todayValue(habit: Habit): Float = today[habit] ?: 0f

    fun progress(habit: Habit): Float = (todayValue(habit) / goal(habit)).coerceIn(0f, 1f)

    fun isDone(habit: Habit): Boolean = todayValue(habit) >= goal(habit) - EPSILON

    fun isAvailable(habit: Habit): Boolean = isPremium || !habit.isPremium

    val isSignedIn: Boolean get() = account != null

    val syncEnabled: Boolean get() = account?.syncEnabled == true

    // Active habits allowed by the current plan, in display order
    val visibleHabits: List<Habit>
        get() = Habit.entries.filter { it in activeHabits && isAvailable(it) }

    val todayValidated: Boolean
        get() = visibleHabits.isNotEmpty() && visibleHabits.all(::isDone)

    val currentStreak: Int get() = streakDays + if (todayValidated) 1 else 0

    val recordStreak: Int get() = maxOf(bestStreak, currentStreak)

    val effectiveGrowthDays: Int get() = growthDays + if (todayValidated) 1 else 0

    val treeStage: TreeStage get() = TreeStage.forGrowth(effectiveGrowthDays)

    val treeHealth: TreeHealth
        get() = if (missedDays > 0 && !todayValidated) TreeHealth.WILTED else TreeHealth.HEALTHY

    val effectiveSpecies: TreeSpecies get() = if (isPremium) species else TreeSpecies.OAK

    val effectiveDecor: TreeDecor get() = if (isPremium) decor else TreeDecor.MEADOW

    val isFasting: Boolean get() = fastingStartedAt != null

    val activeDuoPartner: DuoPartner? get() = duoPartner

    // Days of history that can be read: 7 for free, 30 with Premium
    val historyWindow: Int get() = if (isPremium) PREMIUM_HISTORY_DAYS else FREE_HISTORY_DAYS

    val todayRecord: DayRecord
        get() = DayRecord(todayEpochDay, today, todayValidated, isToday = true, hasData = true)

    // Last count days with today, oldest first; days without data have hasData = false
    fun recentDays(count: Int): List<DayRecord> {
        val byDay = history.associateBy { it.epochDay }
        return (count - 1 downTo 1).map { offset ->
            val day = todayEpochDay - offset
            byDay[day] ?: DayRecord(day, emptyMap(), validated = false, hasData = false)
        } + todayRecord
    }

    companion object {
        const val FREE_HISTORY_DAYS = 7
        const val PREMIUM_HISTORY_DAYS = 30
        private const val EPSILON = 0.001f
    }
}
