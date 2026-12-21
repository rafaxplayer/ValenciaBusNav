package com.jrs.valenciabusnav.data

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class BillingManager(context: Context) :
    PurchasesUpdatedListener {
    companion object {
        const val SUBSCRIPTIONS_ENABLED = true
    }

    private val _isSubscribed = MutableStateFlow(run { !SUBSCRIPTIONS_ENABLED })
    val isSubscribed = _isSubscribed.asStateFlow()

    private val billingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    init {
        if (SUBSCRIPTIONS_ENABLED) {
            startConnection()
        }
    }

    private fun startConnection() {
        if (!SUBSCRIPTIONS_ENABLED) return
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    Log.d("BillingManager", "Billing setup finished")
                    queryPurchases()
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.d("BillingManager", "Billing service disconnected")
                startConnection()
            }
        })
    }

    fun refresh() {
        if (!SUBSCRIPTIONS_ENABLED) {
            _isSubscribed.value = true
            return
        }
        if (billingClient.isReady) {
            queryPurchases()
        } else {
            startConnection()
        }
    }

    fun queryPurchases() {
        if (!SUBSCRIPTIONS_ENABLED) {
            _isSubscribed.value = true
            return
        }
        if (!billingClient.isReady) return

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val hasPremium = purchases.any { purchase ->
                    purchase.products.contains("premium_mensual") && purchase.isAcknowledged
                }
                _isSubscribed.value = hasPremium
                Log.d("BillingManager", "Subscription status: $hasPremium")
            }
        }
    }

    fun buySubscription(activity: Activity) {
        if (!SUBSCRIPTIONS_ENABLED) return
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId("premium_mensual")
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )

        val params = QueryProductDetailsParams.newBuilder().setProductList(productList).build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsResult ->
            val detailsList = productDetailsResult.productDetailsList
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && detailsList.isNotEmpty()) {
                val offerToken =
                    detailsList[0].subscriptionOfferDetails?.firstOrNull()?.offerToken ?: ""

                val productDetailsParamsList = listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(detailsList[0])
                        .setOfferToken(offerToken)
                        .build()
                )

                val billingFlowParams = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(productDetailsParamsList)
                    .build()

                billingClient.launchBillingFlow(activity, billingFlowParams)
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            if (!purchases.isNullOrEmpty()) {
                for (purchase in purchases) {
                    handlePurchase(purchase)
                }
            } else {
                queryPurchases()
            }
        } else if (billingResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            Log.d("BillingManager", "User canceled purchase flow")
        } else {
            Log.e("BillingManager", "Error onPurchasesUpdated: ${billingResult.debugMessage}")
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            if (!purchase.isAcknowledged) {
                val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(acknowledgePurchaseParams) { billingResult ->
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        Log.d("BillingManager", "Purchase acknowledged")
                        queryPurchases()
                    }
                }
            } else {
                queryPurchases()
            }
        }
    }
}
