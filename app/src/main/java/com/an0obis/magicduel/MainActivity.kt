package com.an0obis.magicduel

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.window.OnBackInvokedDispatcher
import com.an0obis.magicduel.ui.GameView
import com.an0obis.magicduel.ui.PackArt

class MainActivity : Activity() {
    private lateinit var game: GameView
    private var billing: Billing? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        // The animations of bots 11 and up: the enemyanims asset pack, asked for from Play if it's missing.
        PackArt.start(this)
        game = GameView(this)
        // Debug builds only: `adb shell am start -n com.an0obis.magicduel/.MainActivity --ez storeShots true`
        // plays matches and shots in slow motion, to take the store screenshots.
        if (BuildConfig.DEBUG) game.storeShots = intent.getBooleanExtra("storeShots", false)
        setContentView(game)
        // The interstitial after "Skip (watch ad)" on the victory card, after the consent form where one
        // is needed; the first-launch name question waits for that form, so the two don't pile up.
        val ads = Ads(this)
        ads.onAnalyticsConsent = { ok -> game.analytics.allow(ok) }
        ads.start { game.askNameIfNew() }
        game.showInterstitial = { done -> ads.showInterstitial(done) }
        game.privacyOptionsRequired = { ads.privacyOptionsRequired }
        game.showPrivacyOptions = { ads.showPrivacyOptions() }
        // The shop's essence packs through Google Play; debug builds keep them free to test with.
        if (!BuildConfig.DEBUG) {
            val b = Billing(this)
            b.grant = { token, amount -> game.grantPurchase(token, amount) }
            b.onNote = { note -> game.shopNote(note) }
            game.buyEssence = { amount -> b.buy(amount) }
            game.essencePrice = { amount -> b.price(amount) }
            b.start()
            billing = b
        }
        hideSystemBars()
        // Back: close a dialog, or leave the duel for the menu; on the menu, exit.
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) {
                if (!game.onBack()) finish()
            }
        }
    }

    @Deprecated("Only used below Android 13; newer versions use the OnBackInvokedCallback above.")
    override fun onBackPressed() {
        if (!game.onBack()) {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        game.resume()
        // A payment that was pending (or a purchase made while away) is granted on coming back.
        billing?.restore()
    }

    override fun onDestroy() {
        billing?.stop()
        super.onDestroy()
    }

    override fun onPause() {
        game.pause()
        super.onPause()
    }

    override fun onStop() {
        // Out of sight: free the decoded images (Play limits bitmap memory in the background).
        game.releaseArt()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.systemBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                )
        }
    }
}
