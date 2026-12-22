package com.bloomit.android.data.repository

import com.bloomit.android.data.model.Account
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.DayRecord
import com.bloomit.android.data.model.DuoInvite
import com.bloomit.android.data.model.DuoPartner
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.PremiumPlan
import com.bloomit.android.data.model.ProfileQuestionType
import com.bloomit.android.data.model.ProfileQuestions
import com.bloomit.android.data.model.TreeDecor
import com.bloomit.android.data.model.TreeHealth
import com.bloomit.android.data.model.TreeSpecies
import com.bloomit.android.data.model.TreeStage
import org.json.JSONArray
import org.json.JSONObject

/** JSON form of AppState for local storage */

internal object AppStateCodec {

    private const val VERSION = 2

    fun encode(state: AppState): String = JSONObject().apply {
        put("version", VERSION)
        put("onboardingDone", state.onboardingDone)
        put("userName", state.userName)
        put("answers", JSONObject().apply { state.profileAnswers.forEach { (k, v) -> put(k.name, v) } })
        put("isPremium", state.isPremium)
        state.premiumPlan?.let { put("premiumPlan", it.name) }
        state.premiumExpiresAt?.let { put("premiumExpiresAt", it) }
        put("premiumAutoRenewing", state.premiumAutoRenewing)
        put("activeHabits", JSONArray().apply { state.activeHabits.forEach { put(it.name) } })
        put("goals", encodeValues(state.goals))
        put("todayEpochDay", state.todayEpochDay)
        put("today", encodeValues(state.today))
        put("history", JSONArray().apply {
            state.history.forEach { record ->
                put(JSONObject().apply {
                    put("d", record.epochDay)
                    put("ok", record.validated)
                    put("v", encodeValues(record.values))
                })
            }
        })
        put("streakDays", state.streakDays)
        put("bestStreak", state.bestStreak)
        put("growthDays", state.growthDays)
        put("missedDays", state.missedDays)
        put("species", state.species.name)
        put("decor", state.decor.name)
        state.duoPartner?.let { partner ->
            put("duo", JSONObject().apply {
                put("name", partner.name)
                put("streak", partner.streakDays)
                put("stage", partner.stage.name)
                put("health", partner.health.name)
                put("todayOk", partner.todayValidated)
                put("sharedStreak", partner.sharedStreak)
                put("sharedStage", partner.sharedStage.name)
            })
        }
        state.duoInvite?.let { invite ->
            put("invite", JSONObject().apply {
                put("code", invite.code)
                put("expiresAt", invite.expiresAtMillis)
            })
        }
        state.fastingStartedAt?.let { put("fastingStartedAt", it) }
        state.account?.let { account ->
            put("account", JSONObject().apply {
                put("id", account.id)
                account.email?.let { put("email", it) }
                put("sync", account.syncEnabled)
                put("billing", account.billingAccountId)
                put("inDuo", account.inDuo)
            })
        }
        put("dirtyDays", JSONArray().apply { state.dirtyDays.forEach { put(it) } })
        put("settingsDirty", state.settingsDirty)
        state.lastSyncAt?.let { put("lastSyncAt", it) }
        put("historyUploaded", state.historyUploaded)
        put("healthConnect", state.healthConnectEnabled)
    }.toString()

    fun decode(json: String): AppState? = runCatching {
        val o = JSONObject(json)
        val defaults = AppState()
        AppState(
            onboardingDone = o.optBoolean("onboardingDone", false),
            userName = o.optString("userName", ""),
            profileAnswers = o.optJSONObject("answers")?.let { answers ->
                answers.keys().asSequence().mapNotNull { key ->
                    val type = enumOrNull<ProfileQuestionType>(key) ?: return@mapNotNull null
                    ProfileQuestions.normalize(answers.getString(key))?.let { type to it }
                }.toMap()
            } ?: emptyMap(),
            isPremium = o.optBoolean("isPremium", false),
            premiumPlan = enumOrNull<PremiumPlan>(o.optString("premiumPlan", "")),
            premiumExpiresAt = o.optString("premiumExpiresAt", "").ifEmpty { null },
            premiumAutoRenewing = o.optBoolean("premiumAutoRenewing", false),
            activeHabits = o.optJSONArray("activeHabits")?.let { array ->
                (0 until array.length()).mapNotNull { enumOrNull<Habit>(array.getString(it)) }.toSet()
            } ?: defaults.activeHabits,
            goals = defaults.goals + decodeValues(o.optJSONObject("goals")),
            todayEpochDay = o.optLong("todayEpochDay", 0L),
            today = decodeValues(o.optJSONObject("today")),
            history = o.optJSONArray("history")?.let { array ->
                (0 until array.length()).map { index ->
                    val day = array.getJSONObject(index)
                    DayRecord(
                        epochDay = day.getLong("d"),
                        values = decodeValues(day.optJSONObject("v")),
                        validated = day.optBoolean("ok", false),
                    )
                }
            } ?: emptyList(),
            streakDays = o.optInt("streakDays", 0),
            bestStreak = o.optInt("bestStreak", 0),
            growthDays = o.optInt("growthDays", 0),
            missedDays = o.optInt("missedDays", 0),
            species = enumOrNull<TreeSpecies>(o.optString("species", "")) ?: TreeSpecies.OAK,
            // Old decors (dawn, night) became the time of day sky
            decor = enumOrNull<TreeDecor>(o.optString("decor", "")) ?: TreeDecor.MEADOW,
            duoPartner = o.optJSONObject("duo")?.takeIf { it.has("stage") }?.let {
                DuoPartner(
                    name = it.getString("name"),
                    streakDays = it.optInt("streak", 0),
                    stage = enumOrNull<TreeStage>(it.optString("stage")) ?: TreeStage.SEED,
                    health = enumOrNull<TreeHealth>(it.optString("health")) ?: TreeHealth.HEALTHY,
                    todayValidated = it.optBoolean("todayOk", false),
                    sharedStreak = it.optInt("sharedStreak", 0),
                    sharedStage = enumOrNull<TreeStage>(it.optString("sharedStage")) ?: TreeStage.SEED,
                )
            },
            duoInvite = o.optJSONObject("invite")?.let { DuoInvite(it.getString("code"), it.getLong("expiresAt")) },
            fastingStartedAt = if (o.has("fastingStartedAt")) o.getLong("fastingStartedAt") else null,
            account = o.optJSONObject("account")?.let {
                Account(
                    id = it.getLong("id"),
                    email = it.optString("email", "").ifEmpty { null },
                    syncEnabled = it.optBoolean("sync", false),
                    billingAccountId = it.optString("billing", ""),
                    inDuo = it.optBoolean("inDuo", false),
                )
            },
            dirtyDays = o.optJSONArray("dirtyDays")?.let { array ->
                (0 until array.length()).map { array.getLong(it) }.toSet()
            } ?: emptySet(),
            settingsDirty = o.optBoolean("settingsDirty", false),
            lastSyncAt = if (o.has("lastSyncAt")) o.getLong("lastSyncAt") else null,
            historyUploaded = o.optBoolean("historyUploaded", false),
            healthConnectEnabled = o.optBoolean("healthConnect", false),
        )
    }.getOrNull()

    private fun encodeValues(values: Map<Habit, Float>) = JSONObject().apply {
        values.forEach { (habit, value) -> put(habit.name, value.toDouble()) }
    }

    private fun decodeValues(o: JSONObject?): Map<Habit, Float> {
        if (o == null) return emptyMap()
        return o.keys().asSequence().mapNotNull { key ->
            enumOrNull<Habit>(key)?.let { it to o.getDouble(key).toFloat() }
        }.toMap()
    }

    private inline fun <reified T : Enum<T>> enumOrNull(name: String): T? =
        enumValues<T>().firstOrNull { it.name == name }
}
