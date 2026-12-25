package com.an0obis.magicduel

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/**
 * AdMob interstitials: the full-screen ad shown after "Skip (watch ad)" on the victory card. One ad is
 * loaded ahead and, once shown, the next one starts loading. The ad unit is BuildConfig.ADS_INTERSTITIAL
 * (from local.properties, else Google's test unit, see app/build.gradle.kts).
 *
 * Before any ad, Google's consent SDK (UMP) asks players where the law wants it (the EEA, the UK and
 * Switzerland, some US states) whether ads may use their data; the form and its wording come from the
 * AdMob console (Privacy & messaging), and Options has "Privacy choices" to change the answer later.
 */
class Ads(private val activity: Activity) {
    /** Told whether the player may be measured (Analytics.kt), at start and after every answer; null: not known yet. */
    var onAnalyticsConsent: ((Boolean?) -> Unit)? = null

    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(activity)
    private var adsStarted = false
    private var interstitial: InterstitialAd? = null
    private var loading = false

    /**
     * Checks for consent (showing the consent form if this player must answer it now) and starts the
     * ads once they are allowed; [ready] runs once (main thread) when the consent form is closed or not
     * needed, or the check failed (offline: ads then go by an earlier answer, if any).
     */
    fun start(ready: () -> Unit) {
        var readyCalled = false
        fun done() {
            if (consent.canRequestAds()) startAds()
            onAnalyticsConsent?.invoke(analyticsAllowed())
            if (!readyCalled) {
                readyCalled = true
                ready()
            }
        }
        val params = ConsentRequestParameters.Builder()
        // Debug builds can pretend to be in the EEA to see the form (ads.consentTestEea in local.properties).
        if (BuildConfig.DEBUG && BuildConfig.ADS_CONSENT_TEST_EEA) {
            params.setConsentDebugSettings(
                ConsentDebugSettings.Builder(activity)
                    .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                    .setForceTesting(true)
                    .build()
            )
        }
        consent.requestConsentInfoUpdate(activity, params.build(), {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { done() }
        }, { done() })
        // An answer from an earlier launch lets the ads start now, without waiting for the check.
        if (consent.canRequestAds()) startAds()
        onAnalyticsConsent?.invoke(analyticsAllowed())
    }

    /**
     * Whether the player may be measured: yes where the law asks for no consent; where it does, what they
     * answered in the consent form; null while that isn't known. The form keeps the answer in the app's
     * default preferences, in the ad industry's format (IAB TCF): a 0 or 1 for each purpose. Measuring
     * needs purpose 1 (keeping data on the phone) and purpose 10 (improving the product).
     */
    private fun analyticsAllowed(): Boolean? = when (consent.consentStatus) {
        ConsentInformation.ConsentStatus.NOT_REQUIRED -> true
        ConsentInformation.ConsentStatus.OBTAINED -> {
            val answers = activity.getSharedPreferences(activity.packageName + "_preferences", Context.MODE_PRIVATE)
            val purposes = answers.getString("IABTCF_PurposeConsents", null).orEmpty()
            answers.getInt("IABTCF_gdprApplies", 0) != 1 || (purposes.getOrNull(0) == '1' && purposes.getOrNull(9) == '1')
        }
        else -> null
    }

    /** Whether this player must be able to change their consent later (Options then shows "Privacy choices"). */
    val privacyOptionsRequired: Boolean
        get() = consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    /** Shows the consent form again to change the answer ("Privacy choices" in Options). */
    fun showPrivacyOptions() {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            if (consent.canRequestAds()) startAds()
            onAnalyticsConsent?.invoke(analyticsAllowed())
        }
    }

    /** Starts the Mobile Ads SDK (off the main thread) and loads the first interstitial, once. Main thread only. */
    private fun startAds() {
        if (adsStarted) return
        adsStarted = true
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
     * network, not loaded yet, no consent) [done] runs at once, so the game never waits on an ad.
     */
    fun showInterstitial(done: () -> Unit) {
        val ad = interstitial
        if (ad == null) {
            if (adsStarted) load()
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
