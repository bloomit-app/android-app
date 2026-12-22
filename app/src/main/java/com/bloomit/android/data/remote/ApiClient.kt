package com.bloomit.android.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Small JSON HTTP client for the Bloomit API, with automatic token refresh */

class ApiException(val status: Int, val code: String, message: String) : Exception(message) {
    val isNetwork: Boolean get() = status == 0
}

class ApiClient(
    private val baseUrl: String,
    private val tokenStore: TokenStore,
    private val onSessionExpired: () -> Unit,
) {
    private val refreshLock = Mutex()

    private class RawResponse(val status: Int, val body: String)

    suspend fun request(method: String, path: String, body: Any? = null, auth: Boolean = true): String =
        withContext(Dispatchers.IO) {
            if (!auth) return@withContext checked(send(method, path, body, null))

            var access = validAccessToken()
            var response = send(method, path, body, access)
            if (response.status == HttpURLConnection.HTTP_UNAUTHORIZED) {
                access = refresh(access)
                response = send(method, path, body, access)
                if (response.status == HttpURLConnection.HTTP_UNAUTHORIZED) expire()
            }
            checked(response)
        }

    // Refreshes a bit before the expiry, to save one failed call
    private suspend fun validAccessToken(): String {
        val tokens = tokenStore.read() ?: expire()
        if (System.currentTimeMillis() < tokens.accessExpiresAt - EXPIRY_MARGIN_MS) return tokens.accessToken
        return refresh(tokens.accessToken)
    }

    private suspend fun refresh(usedAccessToken: String): String = refreshLock.withLock {
        val tokens = tokenStore.read() ?: expire()
        // Another call already refreshed while this one was waiting
        if (tokens.accessToken != usedAccessToken) return@withLock tokens.accessToken

        val response = send("POST", "/sessions/refresh", JSONObject().put("refreshToken", tokens.refreshToken), null)
        when {
            response.status == HttpURLConnection.HTTP_OK -> saveTokens(JSONObject(response.body)).accessToken
            response.status in 400..499 -> expire()
            else -> throw errorOf(response)
        }
    }

    fun saveTokens(json: JSONObject): Tokens {
        val tokens = Tokens(
            accessToken = json.getString("accessToken"),
            refreshToken = json.getString("refreshToken"),
            accessExpiresAt = System.currentTimeMillis() + json.getLong("expiresIn") * 1000L,
        )
        tokenStore.save(tokens)
        return tokens
    }

    private fun expire(): Nothing {
        tokenStore.clear()
        onSessionExpired()
        throw ApiException(HttpURLConnection.HTTP_UNAUTHORIZED, "session_expired", "Session expired")
    }

    private fun checked(response: RawResponse): String {
        if (response.status in 200..299) return response.body
        throw errorOf(response)
    }

    private fun errorOf(response: RawResponse): ApiException {
        val problem = runCatching { JSONObject(response.body) }.getOrNull()
        val code = problem?.optString("code")?.ifEmpty { null } ?: "http_${response.status}"
        val firstFieldError = problem?.optJSONArray("errors")?.optJSONObject(0)?.optString("message")
        val message = firstFieldError ?: problem?.optString("detail")?.ifEmpty { null } ?: "HTTP ${response.status}"
        return ApiException(response.status, code, message)
    }

    private fun send(method: String, path: String, body: Any?, accessToken: String?): RawResponse {
        val connection = try {
            URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
        } catch (e: IOException) {
            throw ApiException(0, "network", e.message ?: "Network error")
        }
        return try {
            connection.requestMethod = method
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/json")
            accessToken?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val stream = if (status >= 400) connection.errorStream else connection.inputStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            RawResponse(status, text)
        } catch (e: IOException) {
            throw ApiException(0, "network", e.message ?: "Network error")
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000
        const val EXPIRY_MARGIN_MS = 30_000L
    }
}
