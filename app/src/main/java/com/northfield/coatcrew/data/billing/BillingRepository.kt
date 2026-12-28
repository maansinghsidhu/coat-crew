package com.northfield.coatcrew.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ProPlanType(val productId: String, val isSubscription: Boolean) {
    MONTHLY("coatcrew_pro_monthly", true),
    YEARLY("coatcrew_pro_yearly", true),
    LIFETIME("coatcrew_pro_lifetime", false),
}

enum class BillingStatusMessage {
    NONE,
    PENDING_PURCHASE,
    BILLING_UNAVAILABLE,
    PURCHASE_RESTORED,
    PURCHASE_ACTIVATED,
}

data class BillingState(
    val isPlayProActive: Boolean = false,
    val isPendingPurchase: Boolean = false,
    val billingConnected: Boolean = false,
    val formattedPrices: Map<String, String> = mapOf(
        ProPlanType.MONTHLY.productId to "$4.99/mo",
        ProPlanType.YEARLY.productId to "$34.99/yr",
        ProPlanType.LIFETIME.productId to "$59.99",
    ),
    val statusMessage: BillingStatusMessage = BillingStatusMessage.NONE,
)

class BillingRepository(context: Context) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val productDetailsMap = mutableMapOf<String, ProductDetails>()
    private var pendingRestoreOnConnect = false

    private val _billingState = MutableStateFlow(BillingState())
    val billingState: StateFlow<BillingState> = _billingState.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build(),
        )
        .build()

    fun connectAndRefresh() {
        if (billingClient.isReady) {
            queryCatalogAndPurchases()
            return
        }
        runCatching {
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        val ready = result.responseCode == BillingClient.BillingResponseCode.OK
                        _billingState.update { it.copy(billingConnected = ready) }
                        if (ready) {
                            queryCatalogAndPurchases(fromRestore = pendingRestoreOnConnect)
                            pendingRestoreOnConnect = false
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        _billingState.update { it.copy(billingConnected = false) }
                    }
                },
            )
        }.onFailure {
            _billingState.update { it.copy(billingConnected = false) }
        }
    }

    fun onResumeRefresh() {
        if (billingClient.isReady) {
            queryActivePurchases()
        } else {
            connectAndRefresh()
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            pendingRestoreOnConnect = true
            _billingState.update { it.copy(statusMessage = BillingStatusMessage.BILLING_UNAVAILABLE) }
            connectAndRefresh()
            return
        }
        queryActivePurchases(fromRestore = true)
    }

    fun launchPurchase(activity: Activity, plan: ProPlanType): Boolean {
        val details = productDetailsMap[plan.productId]
        val offerToken = if (plan.isSubscription) {
            details?.subscriptionOfferDetails?.firstOrNull()?.offerToken
        } else {
            "inapp"
        }
        val launched = if (!billingClient.isReady || details == null || offerToken.isNullOrBlank()) {
            _billingState.update { it.copy(statusMessage = BillingStatusMessage.BILLING_UNAVAILABLE) }
            connectAndRefresh()
            false
        } else {
            val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
            if (plan.isSubscription) {
                productParamsBuilder.setOfferToken(offerToken)
            }
            val flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
                .build()
            billingClient.launchBillingFlow(activity, flowParams).responseCode == BillingClient.BillingResponseCode.OK
        }
        return launched
    }

    fun clearStatusMessage() {
        _billingState.update { it.copy(statusMessage = BillingStatusMessage.NONE) }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases != null) reconcilePurchases(purchases, fromRestore = false)
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryActivePurchases(fromRestore = true)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> {
                _billingState.update { it.copy(statusMessage = BillingStatusMessage.BILLING_UNAVAILABLE) }
            }
        }
    }

    private fun queryCatalogAndPurchases(fromRestore: Boolean = false) {
        queryProducts(BillingClient.ProductType.SUBS, listOf(ProPlanType.MONTHLY, ProPlanType.YEARLY))
        queryProducts(BillingClient.ProductType.INAPP, listOf(ProPlanType.LIFETIME))
        queryActivePurchases(fromRestore = fromRestore)
    }

    private fun queryProducts(productType: String, plans: List<ProPlanType>) {
        val products = plans.map { plan ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(plan.productId)
                .setProductType(productType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()
        billingClient.queryProductDetailsAsync(params) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val updatedPrices = _billingState.value.formattedPrices.toMutableMap()
                detailsResult.productDetailsList.forEach { detail ->
                    productDetailsMap[detail.productId] = detail
                    val price = if (detail.productType == BillingClient.ProductType.SUBS) {
                        val phases = detail.subscriptionOfferDetails
                            ?.firstOrNull()
                            ?.pricingPhases
                            ?.pricingPhaseList
                        (phases?.lastOrNull { it.priceAmountMicros > 0L } ?: phases?.lastOrNull())
                            ?.formattedPrice
                    } else {
                        detail.oneTimePurchaseOfferDetails?.formattedPrice
                    }
                    if (!price.isNullOrBlank()) {
                        updatedPrices[detail.productId] = price
                    }
                }
                _billingState.update { it.copy(formattedPrices = updatedPrices) }
            }
        }
    }

    private fun queryActivePurchases(fromRestore: Boolean = false) {
        val accumulated = mutableListOf<Purchase>()
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(subsParams) { subsResult, subsList ->
            if (subsResult.responseCode == BillingClient.BillingResponseCode.OK) {
                accumulated.addAll(subsList)
            }
            val inAppParams = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
            billingClient.queryPurchasesAsync(inAppParams) { inAppResult, inAppList ->
                if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    accumulated.addAll(inAppList)
                }
                reconcilePurchases(accumulated, fromRestore = fromRestore)
            }
        }
    }

    private fun reconcilePurchases(purchases: List<Purchase>, fromRestore: Boolean) {
        val proIds = ProPlanType.entries.map { it.productId }.toSet()
        val matching = purchases.filter { p -> p.products.any { it in proIds } }
        val purchased = matching.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        val pending = matching.any { it.purchaseState == Purchase.PurchaseState.PENDING }

        purchased.filter { !it.isAcknowledged }.forEach { purchase ->
            val ack = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(ack) { }
        }

        val hasPro = purchased.isNotEmpty()
        val status = when {
            pending && !hasPro -> BillingStatusMessage.PENDING_PURCHASE
            hasPro && fromRestore -> BillingStatusMessage.PURCHASE_RESTORED
            hasPro -> BillingStatusMessage.PURCHASE_ACTIVATED
            else -> _billingState.value.statusMessage
        }
        _billingState.update {
            it.copy(
                isPlayProActive = hasPro,
                isPendingPurchase = pending,
                statusMessage = status,
            )
        }
    }
}
