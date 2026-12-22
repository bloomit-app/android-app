package com.bloomit.android.data.remote

import android.os.Build
import com.bloomit.android.data.model.Habit
import com.bloomit.android.data.model.PremiumPlan
import com.bloomit.android.data.model.ProfileQuestionType
import com.bloomit.android.data.model.TreeDecor
import com.bloomit.android.data.model.TreeHealth
import com.bloomit.android.data.model.TreeSpecies
import com.bloomit.android.data.model.TreeStage
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.TimeZone

/** Typed calls to the Bloomit API */

data class RemoteSubscription(val active: Boolean, val plan: PremiumPlan?, val expiresAt: String?, val autoRenewing: Boolean)

data class RemoteMe(
    val id: Long,
    val email: String?,
    val displayName: String,
    val onboardingDone: Boolean,
    val answers: Map<ProfileQuestionType, String>,
    val species: TreeSpecies,
    val decor: TreeDecor,
    val premium: RemoteSubscription,
    val inDuo: Boolean,
    val syncEnabled: Boolean,
    val billingAccountId: String,
)

data class RemoteAuth(val me: RemoteMe, val created: Boolean)

data class RemoteHabit(val habit: Habit, val active: Boolean, val goal: Float)

data class RemoteDay(val epochDay: Long, val values: Map<Habit, Float>, val validated: Boolean)

data class RemoteProgress(
    val streakDays: Int,
    val bestStreak: Int,
    val growthDays: Int,
    val missedDays: Int,
    val todayValidated: Boolean,
)

data class RemotePartner(
    val name: String,
    val streakDays: Int,
    val stage: TreeStage,
    val health: TreeHealth,
    val todayValidated: Boolean,
)

data class RemoteDuo(val partner: RemotePartner?, val sharedStreak: Int, val sharedStage: TreeStage, val inviteExpiresAt: String?)

data class RemoteInvite(val code: String, val expiresAt: String)

class BloomItApi(private val client: ApiClient) {

    suspend fun register(email: String, password: String, displayName: String): RemoteAuth {
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .put("displayName", displayName)
            .put("termsAccepted", true)
            .put("timezone", TimeZone.getDefault().id)
            .put("deviceName", deviceName())
        return auth(client.request("POST", "/users", body, auth = false))
    }

    suspend fun login(email: String, password: String): RemoteAuth {
        val body = JSONObject().put("email", email).put("password", password).put("deviceName", deviceName())
        return auth(client.request("POST", "/sessions", body, auth = false))
    }

    suspend fun signInWithGoogle(idToken: String): RemoteAuth {
        val body = JSONObject()
            .put("idToken", idToken)
            .put("termsAccepted", true)
            .put("deviceName", deviceName())
            .put("timezone", TimeZone.getDefault().id)
        return auth(client.request("POST", "/auth/google", body, auth = false))
    }

    suspend fun logout() {
        client.request("DELETE", "/sessions/current")
    }

    suspend fun me(): RemoteMe = parseMe(JSONObject(client.request("GET", "/me")))

    suspend fun updateMe(change: JSONObject): RemoteMe = parseMe(JSONObject(client.request("PATCH", "/me", change)))

    suspend fun deleteMe() {
        client.request("DELETE", "/me")
    }

    suspend fun habits(): List<RemoteHabit> {
        val array = JSONArray(client.request("GET", "/me/habits"))
        return (0 until array.length()).mapNotNull { parseHabit(array.getJSONObject(it)) }
    }

    suspend fun updateHabit(habit: Habit, active: Boolean?, goal: Float?) {
        val body = JSONObject()
        active?.let { body.put("active", it) }
        goal?.let { body.put("goal", it.toDouble()) }
        client.request("PUT", "/me/habits/${habit.name}", body)
    }

    suspend fun uploadDays(days: Map<Long, Map<Habit, Float>>): List<RemoteDay> {
        val array = JSONArray()
        days.forEach { (epochDay, values) ->
            array.put(JSONObject().put("date", isoDate(epochDay)).put("values", valuesJson(values)))
        }
        return parseDays(JSONArray(client.request("PUT", "/me/days", JSONObject().put("days", array))))
    }

    suspend fun days(fromEpochDay: Long, toEpochDay: Long): List<RemoteDay> =
        parseDays(JSONArray(client.request("GET", "/me/days?from=${isoDate(fromEpochDay)}&to=${isoDate(toEpochDay)}")))

    suspend fun progress(): RemoteProgress {
        val o = JSONObject(client.request("GET", "/me/progress"))
        return RemoteProgress(
            streakDays = o.getInt("streakDays"),
            bestStreak = o.getInt("bestStreak"),
            growthDays = o.getInt("growthDays"),
            missedDays = o.getInt("missedDays"),
            todayValidated = o.getBoolean("todayValidated"),
        )
    }

    suspend fun verifyGooglePlayPurchase(productId: String, purchaseToken: String): RemoteSubscription {
        val body = JSONObject().put("productId", productId).put("purchaseToken", purchaseToken)
        return parseSubscription(JSONObject(client.request("POST", "/me/subscription/google-play", body)))
    }

    suspend fun devGrant(): RemoteSubscription =
        parseSubscription(JSONObject(client.request("POST", "/me/subscription/dev-grant")))

    suspend fun duo(): RemoteDuo = parseDuo(JSONObject(client.request("GET", "/me/duo")))

    suspend fun createInvite(): RemoteInvite {
        val o = JSONObject(client.request("POST", "/me/duo/invites"))
        return RemoteInvite(o.getString("code"), o.getString("expiresAt"))
    }

    suspend fun cancelInvite() {
        client.request("DELETE", "/me/duo/invites")
    }

    suspend fun joinDuo(code: String): RemoteDuo =
        parseDuo(JSONObject(client.request("POST", "/me/duo/join", JSONObject().put("code", code))))

    suspend fun leaveDuo() {
        client.request("DELETE", "/me/duo")
    }

    private fun auth(text: String): RemoteAuth {
        val o = JSONObject(text)
        client.saveTokens(o)
        return RemoteAuth(parseMe(o.getJSONObject("user")), o.optBoolean("created", false))
    }

    private fun parseMe(o: JSONObject): RemoteMe {
        val profile = o.optJSONObject("profile") ?: JSONObject()
        val answers = buildMap<ProfileQuestionType, String> {
            profile.optString("walkerType").ifEmpty { null }?.let { put(ProfileQuestionType.WALKER_TYPE, it) }
            profile.optString("walkFrequency").ifEmpty { null }?.let { put(ProfileQuestionType.FREQUENCY, it) }
            profile.optString("mainGoal").ifEmpty { null }?.let { put(ProfileQuestionType.GOAL, it) }
            profile.optString("fitnessLevel").ifEmpty { null }?.let { put(ProfileQuestionType.FITNESS_LEVEL, it) }
        }
        return RemoteMe(
            id = o.getLong("id"),
            email = o.optString("email").ifEmpty { null },
            displayName = o.getString("displayName"),
            onboardingDone = o.optBoolean("onboardingDone", false),
            answers = answers,
            species = enumOrNull<TreeSpecies>(o.optString("species")) ?: TreeSpecies.OAK,
            decor = enumOrNull<TreeDecor>(o.optString("decor")) ?: TreeDecor.MEADOW,
            premium = o.optJSONObject("premium")?.let(::parseSubscription) ?: RemoteSubscription(false, null, null, false),
            inDuo = o.optBoolean("inDuo", false),
            syncEnabled = o.optBoolean("syncEnabled", false),
            billingAccountId = o.optString("billingAccountId"),
        )
    }

    private fun parseSubscription(o: JSONObject) = RemoteSubscription(
        active = o.optBoolean("active", false),
        plan = enumOrNull<PremiumPlan>(o.optString("plan")),
        expiresAt = o.optString("expiresAt").ifEmpty { null },
        autoRenewing = o.optBoolean("autoRenewing", false),
    )

    private fun parseHabit(o: JSONObject): RemoteHabit? {
        val habit = enumOrNull<Habit>(o.optString("habit")) ?: return null
        return RemoteHabit(habit, o.getBoolean("active"), o.getDouble("goal").toFloat())
    }

    private fun parseDays(array: JSONArray): List<RemoteDay> = (0 until array.length()).map { index ->
        val o = array.getJSONObject(index)
        val values = o.optJSONObject("values") ?: JSONObject()
        RemoteDay(
            epochDay = LocalDate.parse(o.getString("date")).toEpochDay(),
            values = values.keys().asSequence().mapNotNull { key ->
                enumOrNull<Habit>(key)?.let { it to values.getDouble(key).toFloat() }
            }.toMap(),
            validated = o.optBoolean("validated", false),
        )
    }

    private fun parseDuo(o: JSONObject): RemoteDuo {
        val partner = o.optJSONObject("partner")?.let {
            RemotePartner(
                name = it.getString("displayName"),
                streakDays = it.optInt("streakDays", 0),
                stage = enumOrNull<TreeStage>(it.optString("stage")) ?: TreeStage.SEED,
                health = enumOrNull<TreeHealth>(it.optString("health")) ?: TreeHealth.HEALTHY,
                todayValidated = it.optBoolean("todayValidated", false),
            )
        }
        val shared = o.optJSONObject("shared")
        return RemoteDuo(
            partner = partner,
            sharedStreak = shared?.optInt("streakDays", 0) ?: 0,
            sharedStage = enumOrNull<TreeStage>(shared?.optString("stage").orEmpty()) ?: TreeStage.SEED,
            inviteExpiresAt = o.optString("inviteExpiresAt").ifEmpty { null },
        )
    }

    private fun valuesJson(values: Map<Habit, Float>) = JSONObject().apply {
        values.forEach { (habit, value) -> put(habit.name, value.toDouble()) }
    }

    private fun isoDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).toString()

    private fun deviceName(): String = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(80)

    private inline fun <reified T : Enum<T>> enumOrNull(name: String): T? =
        enumValues<T>().firstOrNull { it.name == name }
}
