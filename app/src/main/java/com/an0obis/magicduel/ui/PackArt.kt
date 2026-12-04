package com.an0obis.magicduel.ui

import android.app.Activity
import android.content.Context
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemClock
import com.google.android.play.core.assetpacks.AssetPackManager
import com.google.android.play.core.assetpacks.AssetPackManagerFactory
import com.google.android.play.core.assetpacks.AssetPackState
import com.google.android.play.core.assetpacks.AssetPackStateUpdateListener
import com.google.android.play.core.assetpacks.model.AssetPackStatus
import java.io.File

/**
 * The animations that ship in the enemyanims asset pack instead of the app's res (enemyanims/build.gradle.kts):
 * the casts, idle loops and fatality clips of bots 11 and up. Each file has a stand-in id ([id]), a negative
 * number so it never matches a resource id, which [Art] takes wherever it takes a drawable's id.
 *
 * Google Play downloads the pack (fast-follow) right after install. Until it's there, and while an update
 * fetches a changed pack, [Art] has no picture for these ids and draws what it draws while a sheet is still
 * decoding: the bot's still pose instead of its idle loop and cast, the fatality ending drawn in code.
 * Debug builds carry the files in the APK's own assets, so they never wait.
 */
object PackArt {
    const val PACK = "enemyanims"
    private const val DIR = "anim"

    /** How often [ready] looks for the pack again while it isn't there (it's also told when it arrives). */
    private const val LOOK_EVERY_MS = 3000L

    private val names = ArrayList<String>()
    private val ids = HashMap<String, Int>()

    /** The stand-in id of the pack's sheet [name] (its file name without .webp, e.g. "bot_11_cast1"). */
    @Synchronized
    fun id(name: String): Int = ids.getOrPut(name) { names.add(name); -names.size }

    /** Whether [id] is one of the pack's stand-in ids rather than a resource id. */
    fun isPacked(id: Int): Boolean = id < 0

    @Synchronized
    private fun name(id: Int): String = names[-id - 1]

    private var assets: AssetManager? = null
    private var manager: AssetPackManager? = null

    /** The files are in the APK's own assets (debug builds). */
    @Volatile
    private var bundled = false

    /** The downloaded pack's assets folder, once Play has it on the device. */
    @Volatile
    private var packDir: String? = null

    @Volatile
    private var lastLook = 0L

    /** Play holds the download back until the player agrees (mobile data, or set to Wi-Fi only). */
    @Volatile
    private var waitingForUser = false
    private var asked = false

    private val listener = AssetPackStateUpdateListener { onState(it) }

    /** Finds the files (the APK's own or a downloaded pack) and asks Play for the pack if it's missing. */
    fun start(context: Context) {
        val app = context.applicationContext
        assets = app.assets
        bundled = app.assets.list(DIR)?.isNotEmpty() == true
        if (bundled || manager != null) return
        val m = try {
            AssetPackManagerFactory.getInstance(app)
        } catch (e: RuntimeException) {
            return
        }
        manager = m
        m.registerListener(listener)
        look()
        // Not installed from Play, or offline: the fetch fails and those bots keep their still poses.
        if (packDir == null) m.fetch(listOf(PACK)).addOnSuccessListener { s -> s.packStates()[PACK]?.let { onState(it) } }
    }

    private fun onState(s: AssetPackState) {
        if (s.name() != PACK) return
        when (s.status()) {
            AssetPackStatus.COMPLETED -> {
                waitingForUser = false
                look()
            }
            AssetPackStatus.WAITING_FOR_WIFI, AssetPackStatus.REQUIRES_USER_CONFIRMATION -> waitingForUser = true
        }
    }

    private fun look() {
        lastLook = SystemClock.uptimeMillis()
        packDir = try {
            manager?.getPackLocation(PACK)?.assetsPath()
        } catch (e: RuntimeException) {
            null
        }
    }

    /** Whether the pack's files can be read now. */
    fun ready(): Boolean {
        if (bundled || packDir != null) return true
        if (manager == null || SystemClock.uptimeMillis() - lastLook < LOOK_EVERY_MS) return false
        look()
        return packDir != null
    }

    /** The pack's sheet [id] decoded with [opts], or null while the pack isn't there (or the file is missing). */
    fun decode(id: Int, opts: BitmapFactory.Options): Bitmap? {
        if (!ready()) return null
        val file = "$DIR/${name(id)}.webp"
        return try {
            val dir = packDir
            if (dir != null) BitmapFactory.decodeFile(File(dir, file).path, opts)
            else assets?.open(file)?.use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (e: java.io.IOException) {
            null
        }
    }

    /**
     * If Play is holding the pack back until the player agrees (a large download on mobile data, or Play set
     * to Wi-Fi only), shows Play's own dialog asking to download it now: once a run, when a duel needs it.
     */
    fun askIfWaiting(activity: Activity) {
        val m = manager ?: return
        if (!waitingForUser || asked || ready()) return
        asked = true
        m.showConfirmationDialog(activity)
    }
}
