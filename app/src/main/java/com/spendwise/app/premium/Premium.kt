package com.spendwise.app.premium

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * While false, every Premium feature is unlocked for everyone (beta / sideloaded builds).
 * Set to true once the app is on Google Play with these products set up in Play Console.
 */
const val PREMIUM_ENFORCED = false

/** Product IDs to create in Play Console > Monetize. */
object Products {
    const val MONTHLY = "premium_monthly"   // subscription, e.g. PKR 299 / $2.99
    const val YEARLY = "premium_yearly"     // subscription, e.g. PKR 1,999 / $19.99
    const val LIFETIME = "premium_lifetime" // one-time, e.g. PKR 4,999 / $39.99
    val subs = listOf(MONTHLY, YEARLY)
}

enum class Plan(val productId: String, val title: String, val period: String) {
    MONTHLY(Products.MONTHLY, "Monthly", "per month"),
    YEARLY(Products.YEARLY, "Yearly", "per year"),
    LIFETIME(Products.LIFETIME, "Lifetime", "one time"),
}

sealed interface StoreState {
    data object Connecting : StoreState
    data object Ready : StoreState
    data class Unavailable(val reason: String) : StoreState
}

object PremiumManager : PurchasesUpdatedListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var client: BillingClient? = null
    private lateinit var appContext: Context
    private val details = mutableMapOf<String, ProductDetails>()

    private val _owned = MutableStateFlow(false)
    /** True when the user bought Premium (cached so it works offline). */
    val owned: StateFlow<Boolean> = _owned

    private val _store = MutableStateFlow<StoreState>(StoreState.Connecting)
    val store: StateFlow<StoreState> = _store

    private val _prices = MutableStateFlow<Map<Plan, String>>(emptyMap())
    val prices: StateFlow<Map<Plan, String>> = _prices

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    /** Whether Premium features should be unlocked right now. */
    fun unlocked(): Boolean = !PREMIUM_ENFORCED || _owned.value

    fun start(context: Context) {
        if (client != null) return
        appContext = context.applicationContext
        _owned.value = prefs().getBoolean("premium_owned", false)
        client = BillingClient.newBuilder(appContext)
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build()
        connect()
    }

    private fun prefs() = appContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private fun connect() {
        val c = client ?: return
        _store.value = StoreState.Connecting
        c.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _store.value = StoreState.Ready
                    scope.launch {
                        loadProducts()
                        refreshPurchases()
                    }
                } else {
                    _store.value = StoreState.Unavailable("Google Play billing isn't available on this install.")
                }
            }

            override fun onBillingServiceDisconnected() {
                _store.value = StoreState.Unavailable("Lost connection to Google Play.")
            }
        })
    }

    private suspend fun loadProducts() {
        val c = client ?: return
        val subs = QueryProductDetailsParams.newBuilder().setProductList(
            Products.subs.map {
                QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(ProductType.SUBS).build()
            },
        ).build()
        val inapp = QueryProductDetailsParams.newBuilder().setProductList(
            listOf(
                QueryProductDetailsParams.Product.newBuilder().setProductId(Products.LIFETIME).setProductType(ProductType.INAPP).build(),
            ),
        ).build()
        val found = (c.queryProductDetails(subs).productDetailsList.orEmpty() +
            c.queryProductDetails(inapp).productDetailsList.orEmpty())
        found.forEach { details[it.productId] = it }

        _prices.value = Plan.entries.mapNotNull { plan ->
            val d = details[plan.productId] ?: return@mapNotNull null
            val price = if (plan == Plan.LIFETIME) {
                d.oneTimePurchaseOfferDetails?.formattedPrice
            } else {
                d.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice
            }
            price?.let { plan to it }
        }.toMap()
        if (found.isEmpty()) {
            _store.value = StoreState.Unavailable("Premium plans aren't set up on Google Play yet.")
        }
    }

    /** Checks Google Play for anything already bought, e.g. after reinstalling. */
    suspend fun refreshPurchases() {
        val c = client ?: return
        if (_store.value !is StoreState.Ready) return
        val subs = c.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(ProductType.SUBS).build())
        val inapp = c.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build())
        val all = subs.purchasesList + inapp.purchasesList
        handle(all, announce = false)
        val has = all.any { it.purchaseState == Purchase.PurchaseState.PURCHASED && it.products.any { p -> p in Plan.entries.map { e -> e.productId } } }
        setOwned(has)
    }

    fun buy(activity: Activity, plan: Plan) {
        val c = client
        val d = details[plan.productId]
        if (c == null || d == null) {
            _message.value = "This plan isn't available yet. Premium is free while Spendwise is in beta."
            return
        }
        val params = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d)
        if (plan != Plan.LIFETIME) {
            val token = d.subscriptionOfferDetails?.firstOrNull()?.offerToken ?: return
            params.setOfferToken(token)
        }
        c.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(params.build())).build())
    }

    fun clearMessage() {
        _message.value = null
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> scope.launch { handle(purchases.orEmpty()) }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> scope.launch { refreshPurchases() }
            else -> _message.value = "Purchase didn't go through (${result.debugMessage.ifBlank { "code ${result.responseCode}" }})."
        }
    }

    private suspend fun handle(purchases: List<Purchase>, announce: Boolean = true) {
        val c = client ?: return
        purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }.forEach { p ->
            if (!p.isAcknowledged) {
                c.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build())
            }
            setOwned(true)
            if (announce) _message.value = "Welcome to Spendwise Premium!"
        }
        if (announce && purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING }) {
            _message.value = "Payment pending. Premium unlocks as soon as it clears."
        }
    }

    private fun setOwned(value: Boolean) {
        _owned.value = value
        prefs().edit().putBoolean("premium_owned", value).apply()
    }
}
