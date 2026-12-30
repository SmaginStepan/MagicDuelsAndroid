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
 * The animations that ship in Play asset packs instead of the app's res, so that the app itself, the part a
 * new player waits for, stays small:
 * - [EXTRAS] (extraanims/build.gradle.kts): the paid avatars, bots 4 to 10, the opponents of the duel of the day,
 *   and the globes, shots and wall breaks of the element packs;
 * - [ENEMIES] (enemyanims/build.gradle.kts): the casts, idle loops and fatality clips of bots 11 and up.
 *
 * Each file has a stand-in id ([id]), a negative number so it never matches a resource id, which [Art] takes
 * wherever it takes a drawable's id.
 *
 * Google Play downloads both packs (fast-follow) right after install. Until a pack is there, and while an
 * update fetches a changed one, [Art] has no picture for its ids and draws what it draws while a sheet is still
 * decoding: a figure's still pose instead of its idle loop and cast, the fatality ending drawn in code, an
 * element pack's globes and shots as stills. Debug builds carry the files in the APK's own assets, so they
 * never wait.
 */
object PackArt {
    const val EXTRAS = "extraanims"
    const val ENEMIES = "enemyanims"
    private const val DIR = "anim"

    /** The first bot whose animations are in [ENEMIES]. */
    private const val FIRST_ENEMY = 11
    private val BOT = Regex("bot_(\\d+)_.+")

    /** How often [ready] looks for a pack again while it isn't there (it's also told when it arrives). */
    private const val LOOK_EVERY_MS = 3000L

    /** One asset pack, by its Play name. */
    private class Pack(val name: String) {
        /** Its assets folder, once Play has it on the device. */
        @Volatile
        var dir: String? = null

        @Volatile
        var lastLook = 0L

        /** Play holds the download back until the player agrees (mobile data, or set to Wi-Fi only). */
        @Volatile
        var waitingForUser = false
    }

    private class Sheet(val name: String, val pack: Pack)

    /** The small one, which new players need first, is asked for first. */
    private val packs = listOf(Pack(EXTRAS), Pack(ENEMIES))
    private val sheets = ArrayList<Sheet>()
    private val ids = HashMap<String, Int>()

    /** The stand-in id of the sheet [name] (its file name without .webp, e.g. "bot_11_cast1"). */
    @Synchronized
    fun id(name: String): Int = ids.getOrPut(name) {
        sheets.add(Sheet(name, packs.first { it.name == packOf(name) }))
        -sheets.size
    }

    /** The asset pack the sheet [name] ships in (tools/art/sheet-dir.ps1 has the same rule). */
    fun packOf(name: String): String {
        val bot = BOT.matchEntire(name)?.groupValues?.get(1)?.toInt()
        return if (bot != null && bot >= FIRST_ENEMY) ENEMIES else EXTRAS
    }

    /** Whether [id] is a stand-in id rather than a resource id. */
    fun isPacked(id: Int): Boolean = id < 0

    @Synchronized
    private fun sheet(id: Int): Sheet = sheets[-id - 1]

    /** The file name (without .webp) behind the stand-in [id]. */
    fun nameOf(id: Int): String = sheet(id).name

    private var assets: AssetManager? = null
    private var manager: AssetPackManager? = null

    /** The files are in the APK's own assets (debug builds). */
    @Volatile
    private var bundled = false
    private var asked = false

    private val listener = AssetPackStateUpdateListener { onState(it) }

    /** Finds the files (the APK's own or the downloaded packs) and asks Play for a pack that's missing. */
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
        for (p in packs) {
            look(p)
            // Not installed from Play, or offline: the fetch fails and its figures keep their still poses.
            if (p.dir == null) m.fetch(listOf(p.name)).addOnSuccessListener { s -> s.packStates()[p.name]?.let { onState(it) } }
        }
    }

    private fun onState(s: AssetPackState) {
        val p = packs.firstOrNull { it.name == s.name() } ?: return
        when (s.status()) {
            AssetPackStatus.COMPLETED -> {
                p.waitingForUser = false
                look(p)
            }
            AssetPackStatus.WAITING_FOR_WIFI, AssetPackStatus.REQUIRES_USER_CONFIRMATION -> p.waitingForUser = true
        }
    }

    private fun look(p: Pack) {
        p.lastLook = SystemClock.uptimeMillis()
        p.dir = try {
            manager?.getPackLocation(p.name)?.assetsPath()
        } catch (e: RuntimeException) {
            null
        }
    }

    /** Whether the file behind the stand-in [id] can be read now: its pack is on the phone. */
    fun ready(id: Int): Boolean = ready(sheet(id).pack)

    private fun ready(p: Pack): Boolean {
        if (bundled || p.dir != null) return true
        if (manager == null || SystemClock.uptimeMillis() - p.lastLook < LOOK_EVERY_MS) return false
        look(p)
        return p.dir != null
    }

    /** The sheet behind [id] decoded with [opts], or null while its pack isn't there (or the file is missing). */
    fun decode(id: Int, opts: BitmapFactory.Options): Bitmap? {
        val sheet = sheet(id)
        if (!ready(sheet.pack)) return null
        val file = "$DIR/${sheet.name}.webp"
        return try {
            val dir = sheet.pack.dir
            if (dir != null) BitmapFactory.decodeFile(File(dir, file).path, opts)
            else assets?.open(file)?.use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (e: java.io.IOException) {
            null
        }
    }

    /**
     * If Play is holding back a pack that [ids] (the ones a duel needs; resource ids are ignored) are in, until
     * the player agrees (a large download on mobile data, or Play set to Wi-Fi only), shows Play's own dialog
     * asking to download it now: once a run.
     */
    fun askIfWaiting(activity: Activity, ids: Collection<Int>) {
        val m = manager ?: return
        if (asked || ids.none { isPacked(it) && sheet(it).pack.let { p -> p.waitingForUser && !ready(p) } }) return
        asked = true
        m.showConfirmationDialog(activity)
    }
}
