package com.an0obis.magicduel

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.window.OnBackInvokedDispatcher
import com.an0obis.magicduel.ui.GameView
import com.an0obis.magicduel.ui.PackArt
import com.google.android.play.core.review.ReviewManagerFactory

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
        // The animations outside the app itself: the asset packs, asked for from Play if they're missing.
        PackArt.start(this)
        game = GameView(this)
        // Debug builds only: `adb shell am start -n com.an0obis.magicduel/.MainActivity --ez storeShots true`
        // plays matches and shots in slow motion, to take the store screenshots.
        // `--el dayShift 3` shows the duel of the day of three days later.
        if (BuildConfig.DEBUG) {
            game.storeShots = intent.getBooleanExtra("storeShots", false)
            game.dayShift = intent.getLongExtra("dayShift", 0L)
        }
        setContentView(game)
        // The interstitial after "Skip (watch ad)" on the victory card, after the consent form where one
        // is needed (it opens over the tutorial duel, where the dummy waits for you).
        val ads = Ads(this)
        ads.onAnalyticsConsent = { ok -> game.analytics.allow(ok) }
        ads.start()
        game.showInterstitial = { done -> ads.showInterstitial(done) }
        game.privacyOptionsRequired = { ads.privacyOptionsRequired }
        game.showPrivacyOptions = { ads.showPrivacyOptions() }
        // Google Play's stars card after a win that matters (GameView.maybeAskRating); Play decides whether it shows.
        val reviews = ReviewManagerFactory.create(this)
        game.askRating = {
            reviews.requestReviewFlow().addOnCompleteListener { task ->
                if (task.isSuccessful && !isFinishing) reviews.launchReviewFlow(this, task.result)
            }
        }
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
        // The reminder of the duel of the day (Reminder.kt).
        game.notificationsAllowed = { Reminder.allowed(this) }
        game.askNotifications = { askNotifications() }
        if (savedInstanceState == null && intent.getBooleanExtra(Reminder.OPEN_DAILY, false)) game.post { game.openDaily() }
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

    /** A reminder was tapped while the game was still there in the background. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(Reminder.OPEN_DAILY, false)) game.openDaily()
    }

    /**
     * Asks the player to let the game show notifications (Android 13 and up). Where the phone doesn't ask any more,
     * because they refused before or turned them off, it opens the game's page in the phone's settings instead.
     */
    private fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            canAsk = shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), ASK_NOTIFICATIONS)
            askedAt = SystemClock.elapsedRealtime()
        } else {
            openNotificationSettings()
        }
    }

    /** Whether the phone would have asked before the last question, and when that was (see [onRequestPermissionsResult]). */
    private var canAsk = false
    private var askedAt = 0L

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        if (code != ASK_NOTIFICATIONS) return
        val granted = results.firstOrNull() == PackageManager.PERMISSION_GRANTED
        // Refused for good earlier: the phone answers no at once, without having asked.
        val silent = !granted && !canAsk && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) &&
            SystemClock.elapsedRealtime() - askedAt < SILENT_ANSWER_MS
        if (silent) openNotificationSettings() else game.notificationsAnswered()
    }

    private fun openNotificationSettings() {
        try {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        } catch (e: ActivityNotFoundException) {
            // No such page on this phone: nothing to do.
        }
    }

    override fun onResume() {
        super.onResume()
        Reminder.callOff(this)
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
        if (game.remind) Reminder.plan(this)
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

    private companion object {
        const val ASK_NOTIFICATIONS = 1

        /** An answer to the phone's question that comes sooner than this wasn't given by a person. */
        const val SILENT_ANSWER_MS = 400L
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
