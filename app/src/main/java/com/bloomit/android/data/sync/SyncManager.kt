package com.bloomit.android.data.sync

import com.bloomit.android.data.DayRules
import com.bloomit.android.data.model.Account
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.DayRecord
import com.bloomit.android.data.model.DuoInvite
import com.bloomit.android.data.model.DuoPartner
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.ProfileQuestionType
import com.bloomit.android.data.remote.ApiException
import com.bloomit.android.data.remote.BloomItApi
import com.bloomit.android.data.remote.RemoteAuth
import com.bloomit.android.data.remote.RemoteDay
import com.bloomit.android.data.remote.RemoteDuo
import com.bloomit.android.data.remote.RemoteHabit
import com.bloomit.android.data.remote.RemoteMe
import com.bloomit.android.data.remote.RemoteProgress
import com.bloomit.android.data.remote.RemoteSubscription
import com.bloomit.android.data.remote.TokenStore
import com.bloomit.android.data.repository.BloomItRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.time.OffsetDateTime
import java.util.TimeZone

/** Links the local state with the account on the server: sign in, settings, days, progress, Premium and duo */

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Running : SyncStatus
    data class Failed(val offline: Boolean) : SyncStatus
}

enum class SyncEvent { SESSION_EXPIRED }

class SyncManager(
    private val repository: BloomItRepository,
    private val api: BloomItApi,
    private val tokenStore: TokenStore,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val lock = Mutex()
    private var pendingJob: Job? = null

    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    private val _events = MutableSharedFlow<SyncEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SyncEvent> = _events.asSharedFlow()

    // Sends local changes a few seconds after the last one
    fun start() {
        scope.launch {
            repository.state.collect { state ->
                if (needsPush(state) && !lock.isLocked) schedule(PUSH_DELAY_MS)
            }
        }
    }

    // Does nothing while a sync runs, it already sends the latest state
    fun requestSync() {
        if (!lock.isLocked) schedule(0L)
    }

    private fun schedule(delayMs: Long) {
        pendingJob?.cancel()
        pendingJob = scope.launch {
            delay(delayMs)
            sync()
        }
    }

    private fun needsPush(state: AppState) =
        state.isSignedIn && (state.settingsDirty || (state.syncEnabled && state.dirtyDays.isNotEmpty()))

    suspend fun sync(): Boolean {
        val ok = lock.withLock {
            if (!repository.state.value.isSignedIn) return@withLock true
            _status.value = SyncStatus.Running
            val result = guarded { runSync() }
            _status.value = if (result == null) SyncStatus.Idle else SyncStatus.Failed(result.isNetwork)
            result == null
        }
        if (ok && needsPush(repository.state.value)) schedule(PUSH_DELAY_MS)
        return ok
    }

    suspend fun register(email: String, password: String, displayName: String): ApiException? =
        guarded { onSignedIn(api.register(email, password, displayName)) }

    suspend fun login(email: String, password: String): ApiException? =
        guarded { onSignedIn(api.login(email, password)) }

    suspend fun signInWithGoogle(idToken: String): ApiException? =
        guarded { onSignedIn(api.signInWithGoogle(idToken)) }

    suspend fun signOut() {
        lock.withLock {
            guarded { if (tokenStore.read() != null) api.logout() }
            clearSession()
        }
    }

    suspend fun deleteAccount(): ApiException? = lock.withLock {
        guarded {
            api.deleteMe()
            clearSession()
        }
    }

    // Called by the HTTP client when the refresh token is refused
    fun onSessionExpired() {
        if (repository.state.value.isSignedIn) {
            clearSession()
            _events.tryEmit(SyncEvent.SESSION_EXPIRED)
        }
    }

    suspend fun verifyPurchase(productId: String, purchaseToken: String): ApiException? =
        guarded { applySubscription(api.verifyGooglePlayPurchase(productId, purchaseToken)) }
            .also { if (it == null) sync() }

    suspend fun devGrant(): ApiException? = guarded { applySubscription(api.devGrant()) }.also { if (it == null) sync() }

    suspend fun createInvite(): ApiException? = guarded {
        val invite = api.createInvite()
        val expiresAt = runCatching { OffsetDateTime.parse(invite.expiresAt).toInstant().toEpochMilli() }
            .getOrDefault(clock() + INVITE_FALLBACK_MS)
        repository.edit { it.copy(duoInvite = DuoInvite(invite.code, expiresAt)) }
    }

    suspend fun cancelInvite(): ApiException? = guarded {
        api.cancelInvite()
        repository.edit { it.copy(duoInvite = null) }
    }

    suspend fun joinDuo(code: String): ApiException? =
        guarded { applyDuo(api.joinDuo(code)) }.also { if (it == null) sync() }

    suspend fun leaveDuo(): ApiException? = guarded {
        api.leaveDuo()
        repository.edit { it.copy(duoPartner = null) }
    }.also { if (it == null) sync() }

    private suspend fun onSignedIn(auth: RemoteAuth) {
        val me = auth.me
        // An existing account that is already set up wins over the phone profile
        val adoptServer = me.onboardingDone && !auth.created
        repository.edit { state ->
            val base = state.copy(
                account = accountOf(me),
                historyUploaded = false,
                lastSyncAt = null,
            ).withSubscription(me.premium)
            if (adoptServer) {
                base.withServerProfile(me).copy(onboardingDone = true, settingsDirty = false)
            } else {
                base.copy(
                    userName = state.userName.ifBlank { me.displayName },
                    settingsDirty = state.onboardingDone,
                )
            }
        }
        if (adoptServer) applyHabits(api.habits())
        scope.launch { sync() }
    }

    private suspend fun runSync() {
        val before = repository.state.value
        if (before.settingsDirty) pushSettings(before)

        val me = api.me()
        repository.edit { state ->
            val keepUploadFlag = state.historyUploaded && state.account?.syncEnabled == true && me.syncEnabled
            val updated = state.copy(account = accountOf(me), historyUploaded = keepUploadFlag).withSubscription(me.premium)
            if (updated.settingsDirty) updated else updated.withServerProfile(me)
        }
        if (!repository.state.value.settingsDirty) applyHabits(api.habits())

        if (me.syncEnabled) {
            uploadDays()
            downloadDays()
            applyProgress(api.progress())
        } else {
            // Free accounts keep their days on the phone only
            repository.edit { it.copy(dirtyDays = emptySet(), historyUploaded = false) }
        }

        if (me.inDuo) applyDuo(api.duo()) else repository.edit { it.copy(duoPartner = null) }
        repository.edit { it.copy(lastSyncAt = clock()) }
    }

    private suspend fun pushSettings(state: AppState) {
        val profile = JSONObject()
        ANSWER_KEYS.forEach { (type, key) -> state.profileAnswers[type]?.let { profile.put(key, it) } }
        val change = JSONObject()
            .put("displayName", state.userName.trim().ifBlank { DEFAULT_NAME })
            .put("timezone", TimeZone.getDefault().id)
            .put("onboardingDone", state.onboardingDone)
            .put("profile", profile)
        if (state.isPremium) change.put("species", state.species.name).put("decor", state.decor.name)
        api.updateMe(change)

        // Activations first, so the server never has zero active habits
        val (active, inactive) = Habit.entries.partition { it in state.activeHabits && state.isAvailable(it) }
        active.forEach { api.updateHabit(it, active = true, goal = state.goal(it)) }
        inactive.forEach { habit ->
            val activeValue = if (habit.isPremium && !state.isPremium) null else false
            api.updateHabit(habit, active = activeValue, goal = state.goal(habit))
        }

        repository.edit { current -> if (settingsOf(current) == settingsOf(state)) current.copy(settingsDirty = false) else current }
    }

    private fun settingsOf(state: AppState) = listOf(
        state.userName, state.profileAnswers, state.activeHabits, state.goals, state.species, state.decor, state.onboardingDone,
    )

    private suspend fun uploadDays() {
        val state = repository.state.value
        val allDays = state.history.associate { it.epochDay to it.values } + (state.todayEpochDay to state.today)
        val wanted = if (state.historyUploaded) state.dirtyDays else allDays.keys
        val oldest = state.todayEpochDay - MAX_DAYS_BACK
        val toSend = wanted
            .filter { it >= oldest && it <= state.todayEpochDay }
            .sorted()
            .mapNotNull { day -> allDays[day]?.let { day to clamp(it) } }
        toSend.chunked(BATCH_SIZE).forEach { chunk -> api.uploadDays(chunk.toMap()) }
        repository.edit { it.copy(dirtyDays = it.dirtyDays - wanted, historyUploaded = true) }
    }

    private suspend fun downloadDays() {
        val today = repository.state.value.todayEpochDay
        val remote = api.days(today - DOWNLOAD_DAYS, today)
        repository.edit { it.withRemoteDays(remote) }
    }

    private fun AppState.withRemoteDays(remote: List<RemoteDay>): AppState {
        var todayValues = today
        val byDay = history.associateBy { it.epochDay }.toMutableMap()
        remote.forEach { day ->
            // Changed again on the phone during the sync: the next upload wins
            if (day.epochDay in dirtyDays) return@forEach
            if (day.epochDay == todayEpochDay) {
                todayValues = merge(todayValues, day.values)
            } else if (day.epochDay < todayEpochDay) {
                val local = byDay[day.epochDay]?.values.orEmpty()
                byDay[day.epochDay] = DayRecord(day.epochDay, merge(local, day.values), day.validated)
            }
        }
        return copy(
            today = todayValues,
            history = byDay.values.sortedBy { it.epochDay }.takeLast(DayRules.MAX_HISTORY_DAYS),
        )
    }

    // Server values win, except steps: the phone sensor may already be ahead
    private fun merge(local: Map<Habit, Float>, remote: Map<Habit, Float>): Map<Habit, Float> {
        val merged = local + remote
        val steps = maxOf(local[Habit.STEPS] ?: 0f, remote[Habit.STEPS] ?: 0f)
        return if (steps > 0f) merged + (Habit.STEPS to steps) else merged
    }

    private fun applyProgress(progress: RemoteProgress) = repository.edit { state ->
        // The server counts today in its numbers, the phone adds it on its own
        val bonus = if (progress.todayValidated) 1 else 0
        state.copy(
            streakDays = (progress.streakDays - bonus).coerceAtLeast(0),
            growthDays = (progress.growthDays - bonus).coerceAtLeast(0),
            missedDays = progress.missedDays,
            bestStreak = maxOf(state.bestStreak, progress.bestStreak - bonus),
        )
    }

    private fun applyHabits(habits: List<RemoteHabit>) {
        if (habits.isEmpty()) return
        repository.edit { state ->
            state.copy(
                goals = state.goals + habits.associate { it.habit to it.goal },
                activeHabits = habits.filter { it.active }.map { it.habit }.toSet().ifEmpty { state.activeHabits },
            )
        }
    }

    private fun applySubscription(subscription: RemoteSubscription) = repository.edit { it.withSubscription(subscription) }

    private fun applyDuo(duo: RemoteDuo) = repository.edit { state ->
        val partner = duo.partner?.let {
            DuoPartner(
                name = it.name,
                streakDays = it.streakDays,
                stage = it.stage,
                health = it.health,
                todayValidated = it.todayValidated,
                sharedStreak = duo.sharedStreak,
                sharedStage = duo.sharedStage,
            )
        }
        state.copy(
            duoPartner = partner,
            duoInvite = if (partner != null || duo.inviteExpiresAt == null) null else state.duoInvite,
        )
    }

    private fun AppState.withSubscription(subscription: RemoteSubscription) = copy(
        isPremium = subscription.active,
        premiumPlan = subscription.plan,
        premiumExpiresAt = subscription.expiresAt,
        premiumAutoRenewing = subscription.autoRenewing,
    )

    private fun AppState.withServerProfile(me: RemoteMe) = copy(
        userName = me.displayName,
        profileAnswers = me.answers.ifEmpty { profileAnswers },
        species = me.species,
        decor = me.decor,
    )

    private fun accountOf(me: RemoteMe) = Account(me.id, me.email, me.syncEnabled, me.billingAccountId, me.inDuo)

    private fun clearSession() {
        tokenStore.clear()
        repository.edit {
            it.copy(
                account = null,
                isPremium = false,
                premiumPlan = null,
                premiumExpiresAt = null,
                premiumAutoRenewing = false,
                duoPartner = null,
                duoInvite = null,
                dirtyDays = emptySet(),
                settingsDirty = false,
                historyUploaded = false,
                lastSyncAt = null,
            )
        }
    }

    private fun clamp(values: Map<Habit, Float>): Map<Habit, Float> =
        values.mapValues { (habit, value) -> value.coerceIn(0f, MAX_DAILY.getValue(habit)) }

    // Runs a server call and gives the error instead of throwing it
    private suspend fun guarded(block: suspend () -> Unit): ApiException? = try {
        block()
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: ApiException) {
        e
    } catch (e: Exception) {
        ApiException(-1, "unexpected", e.message ?: "Unexpected error")
    }

    private companion object {
        const val PUSH_DELAY_MS = 4_000L
        const val MAX_DAYS_BACK = 399L
        const val DOWNLOAD_DAYS = 60L
        const val BATCH_SIZE = 200
        const val INVITE_FALLBACK_MS = 48L * 3_600_000L
        const val DEFAULT_NAME = "Bloomer"

        val ANSWER_KEYS = listOf(
            ProfileQuestionType.WALKER_TYPE to "walkerType",
            ProfileQuestionType.FREQUENCY to "walkFrequency",
            ProfileQuestionType.GOAL to "mainGoal",
            ProfileQuestionType.FITNESS_LEVEL to "fitnessLevel",
        )

        // Same limits as the server, to never send a value it refuses
        val MAX_DAILY = mapOf(
            Habit.STEPS to 200_000f,
            Habit.WATER to 20f,
            Habit.NUTRITION to 50f,
            Habit.SLEEP to 24f,
            Habit.FASTING to 72f,
            Habit.BREATHING to 1_440f,
        )
    }
}
