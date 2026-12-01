package com.an0obis.magicduel

import android.app.Activity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * AdMob interstitials: the full-screen ad shown after "Skip (watch ad)" on the victory card. One ad is
 * loaded ahead and, once shown, the next one starts loading. The ad unit is BuildConfig.ADS_INTERSTITIAL
 * (from local.properties, else Google's test unit, see app/build.gradle.kts).
 */
class Ads(private val activity: Activity) {
    private var interstitial: InterstitialAd? = null
    private var loading = false

    /** Starts the Mobile Ads SDK (off the main thread) and loads the first interstitial. */
    fun start() {
        Thread {
            MobileAds.initialize(activity) { activity.runOnUiThread { load() } }
        }.apply { isDaemon = true }.start()
    }

    /** Loads the next interstitial, unless one is ready or on its way. Main thread only. */
    private fun load() {
        if (loading || interstitial != null) return
        loading = true
        InterstitialAd.load(activity, BuildConfig.ADS_INTERSTITIAL, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                interstitial = ad
                loading = false
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                interstitial = null
                loading = false
            }
        })
    }

    /**
     * Shows an interstitial and calls [done] (on the main thread) once it is closed; with none ready (no
     * network, not loaded yet) [done] runs at once, so the game never waits on an ad.
     */
    fun showInterstitial(done: () -> Unit) {
        val ad = interstitial
        if (ad == null) {
            load()
            done()
            return
        }
        interstitial = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                load()
                done()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                load()
                done()
            }
        }
        ad.show(activity)
    }
}
