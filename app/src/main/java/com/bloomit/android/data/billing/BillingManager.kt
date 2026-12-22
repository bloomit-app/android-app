package com.bloomit.android.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.bloomit.android.data.model.PremiumPlan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Google Play subscription: loads the plans, starts the purchase and hands the token to the server */

data class PlanOffer(val plan: PremiumPlan, val price: String, val offerToken: String, val details: ProductDetails)

enum class BillingEvent { PURCHASE_CONFIRMED, PURCHASE_PENDING, CANCELED, FAILED, NOT_LINKED }

class BillingManager(
    context: Context,
    private val scope: CoroutineScope,
    // Sends the purchase to the server, gives false when the server refused it
    private val onPurchased: suspend (productId: String, purchaseToken: String) -> Boolean,
) : PurchasesUpdatedListener {

    private val client = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    private val _offers = MutableStateFlow<Map<PremiumPlan, PlanOffer>>(emptyMap())
    val offers: StateFlow<Map<PremiumPlan, PlanOffer>> = _offers.asStateFlow()

    private val _events = MutableSharedFlow<BillingEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<BillingEvent> = _events.asSharedFlow()

    fun connect() {
        if (client.isReady) return
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) loadOffers()
            }

            override fun onBillingServiceDisconnected() = Unit
        })
    }

    private fun loadOffers() {
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PRODUCT_ID)
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val params = QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()
        client.queryProductDetailsAsync(params) { result, productDetailsResult ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) return@queryProductDetailsAsync
            val details = productDetailsResult.productDetailsList.firstOrNull() ?: return@queryProductDetailsAsync
            // The plain base plan comes before promotional offers, so the regular price is shown
            val offers = details.subscriptionOfferDetails.orEmpty().sortedBy { it.offerId != null }.mapNotNull { offer ->
                val plan = planOf(offer.basePlanId) ?: return@mapNotNull null
                val price = offer.pricingPhases.pricingPhaseList.lastOrNull()?.formattedPrice ?: return@mapNotNull null
                PlanOffer(plan, price, offer.offerToken, details)
            }
            _offers.value = offers.groupBy { it.plan }.mapValues { (_, list) -> list.first() }
        }
    }

    // False when the plan is not loaded (no Google Play on the phone, or product not set up yet)
    fun launch(activity: Activity, plan: PremiumPlan, billingAccountId: String): Boolean {
        val offer = _offers.value[plan] ?: return false
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(offer.details)
            .setOfferToken(offer.offerToken)
            .build()
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .setObfuscatedAccountId(billingAccountId)
            .build()
        return client.launchBillingFlow(activity, params).responseCode == BillingClient.BillingResponseCode.OK
    }

    // Sends every active purchase again, used by "Restore my purchases" and at start
    fun restore() {
        if (!client.isReady) {
            connect()
            return
        }
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) purchases.forEach(::handle)
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases.orEmpty().forEach(::handle)
            BillingClient.BillingResponseCode.USER_CANCELED -> _events.tryEmit(BillingEvent.CANCELED)
            else -> _events.tryEmit(BillingEvent.FAILED)
        }
    }

    private fun handle(purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> scope.launch {
                val productId = purchase.products.firstOrNull() ?: PRODUCT_ID
                val linked = onPurchased(productId, purchase.purchaseToken)
                _events.tryEmit(if (linked) BillingEvent.PURCHASE_CONFIRMED else BillingEvent.NOT_LINKED)
            }
            Purchase.PurchaseState.PENDING -> _events.tryEmit(BillingEvent.PURCHASE_PENDING)
            else -> Unit
        }
    }

    private fun planOf(basePlanId: String): PremiumPlan? = when {
        basePlanId.contains("year", ignoreCase = true) -> PremiumPlan.YEARLY
        basePlanId.contains("month", ignoreCase = true) -> PremiumPlan.MONTHLY
        else -> null
    }

    companion object {
        const val PRODUCT_ID = "bloomit_premium"
        const val MANAGE_URL = "https://play.google.com/store/account/subscriptions?sku=$PRODUCT_ID&package=com.bloomit.android"
    }
}
