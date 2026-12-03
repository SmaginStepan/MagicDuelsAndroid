package com.an0obis.magicduel

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.util.Base64
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

/**
 * Google Play Billing for the essence packs in the shop: the one-time products essence_10, essence_30 and
 * essence_100 (set up in Play Console → Monetize with Play → One-time products), bought again and again.
 *
 * A purchase is checked here on the phone: it must carry Google Play's signature for this app (the
 * licensing key below, from Play Console → Monetization setup) before its essence is granted. The game
 * grants it once per purchase token ([grant] remembers every token, saved together with the essence, so a
 * purchase seen twice — from the purchase sheet and from [restore] — is granted once), then the purchase
 * is consumed so the pack can be bought again. Purchases that arrived while the game was closed or are
 * still unconsumed (a crash, a pending payment that went through later) are picked up by [restore], at
 * start and whenever the game comes back to the front.
 *
 * Everything here and every callback runs on the main thread.
 */
class Billing(private val activity: Activity) : PurchasesUpdatedListener {
    /** What the shop should say after a tap on a pack. */
    enum class Note { PENDING, UNAVAILABLE, FAILED }

    /**
     * Grants [amount] essence for the purchase [token], once (the same token again grants nothing).
     * True when the essence is granted (now or before), so the purchase may be consumed.
     */
    var grant: (token: String, amount: Int) -> Boolean = { _, _ -> false }

    /** A message for the shop. */
    var onNote: (Note) -> Unit = {}

    private val main = Handler(Looper.getMainLooper())
    private val client = BillingClient.newBuilder(activity)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /** The packs' details from Play (their prices in the player's currency), by product id. */
    private val details = HashMap<String, ProductDetails>()
    private var connecting = false
    private var querying = false

    /** Connects to Google Play, then loads the prices and picks up any purchase still to be granted. */
    fun start() = connect()

    /** Ends the connection (the activity is going away). */
    fun stop() = client.endConnection()

    private fun connect() {
        if (client.isReady || connecting) return
        connecting = true
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                main.post {
                    connecting = false
                    if (result.responseCode == BillingResponseCode.OK) {
                        queryDetails()
                        restore()
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                main.post { connecting = false }
            }
        })
    }

    private fun queryDetails() {
        if (querying || !client.isReady) return
        querying = true
        val products = AMOUNTS.keys.map {
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(it)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(products).build()) { result, found ->
            main.post {
                querying = false
                if (result.responseCode == BillingResponseCode.OK) {
                    for (d in found.productDetailsList) details[d.productId] = d
                }
            }
        }
    }

    /** The price of the pack of [amount] essence, as Play shows it in the player's currency; null until known. */
    fun price(amount: Int): String? = details[productId(amount)]?.let { offerOf(it)?.formattedPrice }

    /** Opens Google Play's purchase sheet for the pack of [amount] essence. */
    fun buy(amount: Int) {
        val d = details[productId(amount)]
        if (!client.isReady || d == null) {
            onNote(Note.UNAVAILABLE)
            if (client.isReady) queryDetails() else connect()
            return
        }
        val params = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d)
        offerOf(d)?.offerToken?.let { params.setOfferToken(it) }
        val result = client.launchBillingFlow(
            activity,
            BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(params.build())).build()
        )
        if (result.responseCode != BillingResponseCode.OK) onFailure(result.responseCode)
    }

    /** Grants and consumes every purchase Play still holds for this player (unconsumed or no longer pending). */
    fun restore() {
        if (!client.isReady) {
            connect()
            return
        }
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            main.post {
                if (result.responseCode == BillingResponseCode.OK) purchases.forEach { handle(it, fromSheet = false) }
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        main.post {
            if (result.responseCode == BillingResponseCode.OK) purchases?.forEach { handle(it, fromSheet = true) }
            else onFailure(result.responseCode)
        }
    }

    private fun onFailure(code: Int) {
        when (code) {
            BillingResponseCode.USER_CANCELED -> Unit
            // An earlier purchase of this pack was never consumed: grant it now, then it can be bought again.
            BillingResponseCode.ITEM_ALREADY_OWNED -> restore()
            BillingResponseCode.BILLING_UNAVAILABLE, BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingResponseCode.SERVICE_DISCONNECTED, BillingResponseCode.ITEM_UNAVAILABLE -> onNote(Note.UNAVAILABLE)
            else -> onNote(Note.FAILED)
        }
    }

    /** One purchase: a paid one is checked, granted and consumed; a pending one waits (and says so in the shop). */
    private fun handle(p: Purchase, fromSheet: Boolean) {
        when (p.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                if (!genuine(p)) return
                val amount = p.products.sumOf { AMOUNTS[it] ?: 0 } * maxOf(1, p.quantity)
                if (amount <= 0) return
                if (grant(p.purchaseToken, amount)) consume(p.purchaseToken)
            }
            Purchase.PurchaseState.PENDING -> if (fromSheet) onNote(Note.PENDING)
        }
    }

    /** Consumes a granted purchase, so the pack can be bought again; if this fails, [restore] tries again later. */
    private fun consume(token: String) {
        client.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(token).build()) { _, _ -> }
    }

    /** Whether [p] is for this app and signed by Google Play with this app's licensing key. */
    private fun genuine(p: Purchase): Boolean = try {
        val key = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.decode(LICENSE_KEY, Base64.DEFAULT)))
        val check = Signature.getInstance("SHA1withRSA")
        check.initVerify(key)
        check.update(p.originalJson.toByteArray(Charsets.UTF_8))
        p.packageName == activity.packageName && check.verify(Base64.decode(p.signature, Base64.DEFAULT))
    } catch (e: Exception) {
        false
    }

    private fun offerOf(d: ProductDetails): ProductDetails.OneTimePurchaseOfferDetails? =
        d.oneTimePurchaseOfferDetailsList?.firstOrNull() ?: d.oneTimePurchaseOfferDetails

    companion object {
        /** The essence in each product, by product id (the shop's packs, GameView.SHOP_PACKS). */
        val AMOUNTS = mapOf("essence_10" to 10, "essence_30" to 30, "essence_100" to 100)

        fun productId(amount: Int) = "essence_$amount"

        /** This app's Google Play licensing key (public; Play Console → Monetization setup → Licensing). */
        private const val LICENSE_KEY =
            "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA3yM2qt7+XR27LiSQvpzqUzhJt2GeXNO80BmIaGk5Ar4ii1wTN1cRRpwQ" +
                "jWc+c2cyssdhW6H70PoBJAspkqfHZPdx96KG136QVywroGuNBh8cFlCvYRYEEqVpfagZBOZn36JYuwcyh8KRvG7Std+Oy9x/" +
                "WbEXUn9Myke4MydGefdIjxsVkM9+h1gQhP3t13BBhmCnRt3zbBWXuir101nforrDdpE0W9auE2ZJvf7+Megq/p/VtVizzmZk+" +
                "YMQ0vTPddACMLbxyOtMnvQdCMC989+cZG23kbb0/mW0eQTNICzdKajkDeHrgMnKQX7Fs7MCwjgcMKQUycyyIwAgr/yskQIDAQAB"
    }
}
