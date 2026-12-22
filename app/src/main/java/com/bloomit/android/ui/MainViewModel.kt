package com.bloomit.android.ui

import android.app.Activity
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bloomit.android.BuildConfig
import com.bloomit.android.R
import com.bloomit.android.data.AppContainer
import com.bloomit.android.data.billing.BillingEvent
import com.bloomit.android.data.billing.PlanOffer
import com.bloomit.android.data.model.AppState
import com.bloomit.android.data.model.PremiumPlan
import com.bloomit.android.data.remote.ApiException
import com.bloomit.android.data.repository.BloomItActions
import com.bloomit.android.data.repository.BloomItRepository
import com.bloomit.android.data.sync.SyncEvent
import com.bloomit.android.data.sync.SyncStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Shared by every tab: app state, local actions, and account, Premium and duo actions */

class MainViewModel(
    private val repository: BloomItRepository = AppContainer.repository,
) : ViewModel(), BloomItActions by repository {

    val state: StateFlow<AppState> = repository.state
    val syncStatus: StateFlow<SyncStatus> = AppContainer.syncManager.status
    val offers: StateFlow<Map<PremiumPlan, PlanOffer>> = AppContainer.billing.offers

    // Messages shown in a snackbar
    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val messages: SharedFlow<Int> = _messages.asSharedFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    init {
        viewModelScope.launch {
            AppContainer.syncManager.events.collect { event ->
                if (event == SyncEvent.SESSION_EXPIRED) _messages.emit(R.string.message_session_expired)
            }
        }
        viewModelScope.launch {
            AppContainer.billing.events.collect { event ->
                _busy.value = false
                val message = when (event) {
                    BillingEvent.PURCHASE_CONFIRMED -> null
                    BillingEvent.PURCHASE_PENDING -> R.string.premium_pending
                    BillingEvent.CANCELED -> null
                    BillingEvent.FAILED -> R.string.premium_error
                    BillingEvent.NOT_LINKED -> R.string.premium_not_linked
                }
                message?.let { _messages.emit(it) }
            }
        }
    }

    fun syncNow() = AppContainer.syncManager.requestSync()

    // Debug builds without Google Play use the free test grant of a local server
    fun purchase(activity: Activity, plan: PremiumPlan) {
        val account = state.value.account ?: return
        if (AppContainer.billing.launch(activity, plan, account.billingAccountId)) {
            _busy.value = true
            return
        }
        if (BuildConfig.DEBUG) {
            launchCall(R.string.premium_error) { AppContainer.syncManager.devGrant() }
        } else {
            _messages.tryEmit(R.string.premium_unavailable)
        }
    }

    fun restorePurchases() {
        AppContainer.billing.restore()
        syncNow()
    }

    fun signOut() {
        viewModelScope.launch {
            _busy.value = true
            AppContainer.syncManager.signOut()
            _busy.value = false
            _messages.emit(R.string.message_signed_out)
        }
    }

    fun deleteAccount() = launchCall(R.string.account_delete_error, R.string.message_account_deleted) {
        AppContainer.syncManager.deleteAccount()
    }

    fun createInvite() = launchCall(R.string.duo_error) { AppContainer.syncManager.createInvite() }

    fun cancelInvite() = launchCall(R.string.duo_error) { AppContainer.syncManager.cancelInvite() }

    fun joinDuo(code: String) = launchCall(R.string.duo_error_code) { AppContainer.syncManager.joinDuo(code) }

    fun leaveDuo() = launchCall(R.string.duo_error) { AppContainer.syncManager.leaveDuo() }

    private fun launchCall(@StringRes failure: Int, @StringRes success: Int? = null, call: suspend () -> ApiException?) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val error = call()
            _busy.value = false
            when {
                error == null -> success?.let { _messages.emit(it) }
                error.isNetwork -> _messages.emit(R.string.message_offline)
                else -> _messages.emit(failure)
            }
        }
    }
}
