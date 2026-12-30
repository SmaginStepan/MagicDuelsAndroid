package com.an0obis.magicduel.ui

import android.content.Context
import android.content.SharedPreferences
import com.an0obis.magicduel.game.DailyCalendar
import com.an0obis.magicduel.game.DailyDuel
import com.an0obis.magicduel.game.DailyResult
import com.an0obis.magicduel.net.ScoreClient
import com.an0obis.magicduel.net.ScoreEntry
import java.time.LocalDate
import java.util.concurrent.Executors

/**
 * The duels of the day: which one is today's, your best result in it, and the day's own leaderboard (a board of
 * its own on the ScoreServer for every date, see [boardOf]).
 *
 * Your best result is sent when it gets better, and again later if the phone was offline. Network calls run on
 * one background thread; results reach the game through [post] (the UI thread).
 */
class Dailies(
    private val context: Context,
    private val prefs: SharedPreferences,
    override val playerId: String,
    /** A client for the board of that name. */
    private val client: (String) -> ScoreClient,
    private val post: (Runnable) -> Unit,
) : ScoreBoard {
    private val calendar by lazy {
        DailyCalendar(context.assets.open(FILE).bufferedReader().useLines { lines -> lines.filter { it.isNotBlank() }.toList() })
    }
    private var loaded: Pair<Long, DailyDuel>? = null

    /** The duel of [day] (an epoch day). */
    fun duel(day: Long): DailyDuel = loaded?.takeIf { it.first == day }?.second ?: calendar.duel(day).also { loaded = day to it }

    /** Your best result in the duel of [day], or null if you haven't won it. */
    fun best(day: Long): DailyResult? = if (prefs.getLong(KEY_DAY, NEVER) == day) DailyResult.of(prefs.getInt(KEY_BEST, 0)) else null

    /** You won the duel of [day] with [result]: kept if it's your best (true), and sent under [name]. */
    fun won(day: Long, result: DailyResult, name: String): Boolean {
        val before = best(day)
        val better = before == null || result > before
        if (better) prefs.edit().putLong(KEY_DAY, day).putInt(KEY_BEST, result.score).putBoolean(KEY_SENT, false).apply()
        if (before == null) place = 0
        sync(name)
        return better
    }

    /** Your place on the board of the day you last won, once the server has told it (0 until then). */
    var place = 0
        private set

    override var state = Leaderboard.State.IDLE
        private set
    override var top: List<ScoreEntry> = emptyList()
        private set
    override var mine: List<ScoreEntry> = emptyList()
        private set

    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "dailies").apply { isDaemon = true } }

    /** Sends your best result if the server doesn't have it yet. */
    fun sync(name: String) {
        if (prefs.getBoolean(KEY_SENT, true)) return
        worker.execute { trySubmit(name) }
    }

    /** Loads the board of [day]: the best players and your row. */
    fun open(day: Long, name: String) {
        val board = client(boardOf(day))
        if (!board.configured) {
            state = Leaderboard.State.UNAVAILABLE
            return
        }
        state = Leaderboard.State.LOADING
        worker.execute {
            try {
                trySubmit(name)
                val best = board.top(Leaderboard.TOP)
                val around = if (best.any { it.playerId == playerId }) emptyList() else board.around(playerId, Leaderboard.AROUND)
                post(Runnable {
                    top = best
                    mine = around
                    (best + around).firstOrNull { it.playerId == playerId }?.let { place = it.rank }
                    state = Leaderboard.State.READY
                })
            } catch (e: Exception) {
                post(Runnable { state = Leaderboard.State.ERROR })
            }
        }
    }

    private fun trySubmit(name: String) {
        if (prefs.getBoolean(KEY_SENT, true)) return
        val day = prefs.getLong(KEY_DAY, NEVER)
        val score = prefs.getInt(KEY_BEST, 0)
        val board = client(boardOf(day))
        if (day == NEVER || !board.configured) return
        try {
            val rank = board.submit(playerId, name, score)
            // Unless a better result came meanwhile (then that one goes next).
            if (prefs.getInt(KEY_BEST, 0) == score) prefs.edit().putBoolean(KEY_SENT, true).apply()
            post(Runnable { place = rank })
        } catch (e: Exception) {
            // Offline or refused: it is tried again at the next win, start or visit to the board.
        }
    }

    companion object {
        /** The duels, made by server/src/test/.../DailyMaker.kt. */
        const val FILE = "daily/duels.txt"
        private const val KEY_DAY = "dailyDay"
        private const val KEY_BEST = "dailyBest"
        private const val KEY_SENT = "dailySent"
        private const val NEVER = Long.MIN_VALUE

        /** The name of the day's board on the server, e.g. "daily-2026-12-31". */
        fun boardOf(day: Long): String = "daily-" + LocalDate.ofEpochDay(day)
    }
}

/** What the leaderboard popup shows: the ladder's board ([Leaderboard]) or the duel of the day's ([Dailies]). */
interface ScoreBoard {
    val state: Leaderboard.State
    val top: List<ScoreEntry>
    val mine: List<ScoreEntry>
    val playerId: String
}
