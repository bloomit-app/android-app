package com.bloomit.android.data

import android.content.Context
import com.bloomit.android.BuildConfig
import com.bloomit.android.data.billing.BillingManager
import com.bloomit.android.data.health.HealthConnectManager
import com.bloomit.android.data.remote.ApiClient
import com.bloomit.android.data.remote.BloomItApi
import com.bloomit.android.data.remote.TokenStore
import com.bloomit.android.data.repository.BloomItRepository
import com.bloomit.android.data.repository.InMemoryStorage
import com.bloomit.android.data.repository.LocalBloomItRepository
import com.bloomit.android.data.repository.SharedPreferencesStorage
import com.bloomit.android.data.steps.StepCounter
import com.bloomit.android.data.sync.SyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Creates the shared objects of the app once (small manual dependency injection) */

object AppContainer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var localRepository: BloomItRepository? = null

    // Compose previews run without init and get a memory only repository
    val repository: BloomItRepository
        get() = localRepository ?: synchronized(this) {
            localRepository ?: LocalBloomItRepository(InMemoryStorage()).also { localRepository = it }
        }

    lateinit var syncManager: SyncManager
        private set
    lateinit var stepCounter: StepCounter
        private set
    lateinit var healthConnect: HealthConnectManager
        private set
    lateinit var billing: BillingManager
        private set

    @Volatile
    private var ready = false

    fun init(context: Context) {
        if (ready) return
        synchronized(this) {
            if (ready) return
            val appContext = context.applicationContext
            val repository = LocalBloomItRepository(SharedPreferencesStorage(appContext)).also { localRepository = it }
            val tokenStore = TokenStore(appContext)
            lateinit var sync: SyncManager
            val api = BloomItApi(ApiClient(BuildConfig.API_BASE_URL, tokenStore) { sync.onSessionExpired() })
            sync = SyncManager(repository, api, tokenStore, scope)
            syncManager = sync
            stepCounter = StepCounter(appContext, repository)
            healthConnect = HealthConnectManager(appContext, repository)
            billing = BillingManager(appContext, scope) { productId, token -> sync.verifyPurchase(productId, token) == null }
            sync.start()
            ready = true
        }
    }
}
