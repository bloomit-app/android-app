package com.bloomit.android.ui.screen.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bloomit.android.R
import com.bloomit.android.data.AppContainer
import com.bloomit.android.data.remote.ApiException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State and actions of the sign in screen: email and password, or Google */

enum class AuthMode { LOGIN, REGISTER }

data class AuthUiState(
    val mode: AuthMode = AuthMode.REGISTER,
    val email: String = "",
    val password: String = "",
    val name: String = "",
    val loading: Boolean = false,
    @StringRes val error: Int? = null,
    val done: Boolean = false,
)

class AuthViewModel : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState(name = AppContainer.repository.state.value.userName))
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun setMode(mode: AuthMode) = _state.update { it.copy(mode = mode, error = null) }
    fun onEmailChange(value: String) = _state.update { it.copy(email = value.trim().take(254), error = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value.take(128), error = null) }
    fun onNameChange(value: String) = _state.update { it.copy(name = value.take(40), error = null) }

    fun submit() {
        val current = _state.value
        val localError = when {
            !EMAIL_REGEX.matches(current.email) -> R.string.auth_error_email
            current.password.length < MIN_PASSWORD -> R.string.auth_error_password
            current.mode == AuthMode.REGISTER && current.name.isBlank() -> R.string.auth_error_name
            else -> null
        }
        if (localError != null) {
            _state.update { it.copy(error = localError) }
            return
        }
        launchCall {
            val sync = AppContainer.syncManager
            if (current.mode == AuthMode.REGISTER) {
                sync.register(current.email, current.password, current.name.trim())
            } else {
                sync.login(current.email, current.password)
            }
        }
    }

    fun signInWithGoogle(idToken: String) = launchCall { AppContainer.syncManager.signInWithGoogle(idToken) }

    fun onClosed() = _state.update { it.copy(done = false) }

    fun showError(@StringRes error: Int) = _state.update { it.copy(error = error, loading = false) }

    private fun launchCall(call: suspend () -> ApiException?) {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val error = call()
            _state.update { it.copy(loading = false, error = error?.let(::messageOf), done = error == null) }
        }
    }

    @StringRes
    private fun messageOf(error: ApiException): Int = when {
        error.isNetwork -> R.string.auth_error_network
        error.code == "invalid_credentials" -> R.string.auth_error_credentials
        error.code == "email_taken" -> R.string.auth_error_email_taken
        error.code == "compromised_password" -> R.string.auth_error_compromised
        error.code == "rate_limited" -> R.string.auth_error_rate_limited
        error.code.startsWith("google") -> R.string.auth_error_google
        error.code == "validation_failed" -> R.string.auth_error_invalid
        else -> R.string.auth_error_generic
    }

    private companion object {
        val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
        const val MIN_PASSWORD = 8
    }
}
