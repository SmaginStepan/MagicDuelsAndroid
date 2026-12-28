package com.an0obis.magicduel.ui

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.an0obis.magicduel.game.Pvp
import com.an0obis.magicduel.game.PvpDuel
import com.an0obis.magicduel.game.PvpInput
import com.an0obis.magicduel.game.Side
import com.an0obis.magicduel.game.allows
import com.an0obis.magicduel.net.PvpClient
import org.json.JSONObject
import kotlin.math.ceil

/**
 * The PvP screen and the online duel (PVP.md), as the server's messages leave them: your rating, who
 * else is on the PvP screen, the search, and the duel's copy ([duel]) with its taps, pauses and
 * result. [GameView] draws it and turns taps into calls here. [look] gives your name, avatar and
 * element pack for the other player.
 *
 * In a ladder level it also carries the duel challenges ([offer], [challenge], [answer]).
 */
class PvpSession(
    private val client: PvpClient,
    private val prefs: SharedPreferences,
    private val look: () -> JSONObject,
) : PvpClient.Listener {

    /** Your rating as the server last sent it. */
    class Me(val rating: Int, val league: Int, val games: Int, val wins: Int, val losses: Int, val draws: Int)

    /** The other player: name, avatar and element pack ids, and their shown rating and league. */
    class Opp(val name: String, val avatar: String, val pack: String, val rating: Int, val league: Int)

    /**
     * How a duel ended for you: [outcome] is win, loss, draw, void (called off: no rating change) or
     * gone (it ended while this phone was away, so only the new rating is known); [reason] hp, time,
     * surrender or disconnect (for void: load, left or abandoned). [before] and [after]: your shown rating.
     */
    class Result(val outcome: String, val reason: String, val before: Int, val after: Int)

    /**
     * In a ladder level: [name] challenges you to a duel, or, once you have said yes ([accepted]), is who
     * you wait for. [until] is when the time to answer is up ([now] time).
     */
    class Challenge(val id: Int, val name: String, val until: Long, val accepted: Boolean)

    enum class Stage { LOBBY, SEARCHING, DUEL }

    /** A duel was found: [GameView] shows it (the duel's copy is new). */
    var onDuelFound: ((PvpDuel) -> Unit)? = null

    /**
     * How long (ms) after a duel was found this phone says it's ready, so a player who is practising sees
     * what is coming before it begins. The server waits 15 s for both players.
     */
    var readyDelay = 0L

    /** The duel's copy was rebuilt from the server's log after a reconnect: its old battle is gone. */
    var onDuelRebuilt: (() -> Unit)? = null

    var stage = Stage.LOBBY
        private set
    var me: Me? = null
        private set

    /** How many other players are on the PvP screen (not in a duel); -1 until the server says. */
    var others = -1
        private set

    /** When the search started ([now] time). */
    var searchSince = 0L
        private set

    /** The server refused this app's protocol: the game must be updated to play online. */
    var updateNeeded = false
        private set

    var duel: PvpDuel? = null
        private set
    var opp: Opp? = null
        private set

    /** Both players are in and the duel's ticks run (false while the art loads). */
    var started = false
        private set
    var result: Result? = null
        private set

    /** Connected (or connecting) from a ladder level, to be challenged; false on the PvP screen. */
    var ladder = false
        private set

    /** The server was told that you may be challenged now ([offer]), and hasn't said yet that it's over. */
    var offered = false
        private set

    /** The challenge to answer, or the one you said yes to and wait for. */
    var challenge: Challenge? = null
        private set

    /** Seconds left to answer [challenge]. */
    val challengeLeft: Int get() = challenge?.let { ceil((it.until - now()) / 1000.0).toInt().coerceAtLeast(0) } ?: 0

    /** You said yes, but nobody is free to duel you after all. */
    var onNobodyFree: (() -> Unit)? = null

    /** Your rating when the duel began (for a duel that ended while you were away). */
    private var ratingBefore = 0
    private var matchId: String? = null

    /** Back after a drop in a running duel: the server's log of taps is on its way. */
    private var waitingLog = false

    private val main = Handler(Looper.getMainLooper())
    private var opponentAwayUntil = 0L
    private var sent: PvpInput? = null
    private var sentAt = 0L

    init {
        client.listener = this
    }

    val configured: Boolean get() = client.configured
    val connected: Boolean get() = client.connected

    /** True after a failed connection attempt, until one succeeds. */
    val failing: Boolean get() = client.failing

    /** In a duel whose connection dropped: it waits until the phone is back in. */
    val reconnecting: Boolean get() = stage == Stage.DUEL && result == null && (!client.connected || waitingLog)

    /** Your last tap on its way to the server (it lights up until the server applies or refuses it). */
    val pending: PvpInput? get() = sent?.takeIf { now() - sentAt < PENDING_MS }

    /** Seconds left for the other player to come back, or -1 while they're connected. */
    val opponentAwayLeft: Int
        get() = if (opponentAwayUntil == 0L || result != null) -1 else ceil((opponentAwayUntil - now()) / 1000.0).toInt().coerceAtLeast(0)

    /** Your shown rating as last known (kept for the menu), or -1 before your first visit. */
    val savedRating: Int get() = prefs.getInt(KEY_RATING, -1)

    /** Connects (the PvP screen or a duel is up). */
    fun open() {
        if (ladder) close() // from a ladder level: a new connection, which counts as one on the PvP screen
        updateNeeded = false
        client.patient = false
        client.open(look)
    }

    /** Disconnects (the PvP screen was left, or the app went to the background). */
    fun close() {
        client.close()
        if (stage == Stage.SEARCHING) stage = Stage.LOBBY
        others = -1
        ladder = false
        offered = false
        challenge = null
    }

    /**
     * In a ladder level: you may be challenged from now on, once (connects first if needed). The server
     * sends a challenge when another player is there.
     */
    fun offer() {
        if (offered || updateNeeded || stage == Stage.DUEL) return
        offered = true
        if (ladder) {
            sendOffer(true)
            return
        }
        ladder = true
        client.patient = true
        client.open { look().put("ladder", true) }
    }

    /** You can't be challenged for now (the level ended, say); a challenge you haven't answered is over. */
    fun retract() {
        if (!offered) return
        offered = false
        challenge = null
        sendOffer(false)
    }

    /** Out of the ladder level, or its challenge is done with: disconnects (never from the PvP screen or a duel). */
    fun leaveLadder() {
        if (ladder && stage != Stage.DUEL) close()
    }

    /** Your answer to [challenge]. After a yes you wait: the duel begins once the other player agrees too. */
    fun answer(yes: Boolean) {
        val c = challenge ?: return
        val sent = client.send(JSONObject().put("t", "answer").put("id", c.id).put("yes", yes))
        challenge = if (yes && sent) Challenge(c.id, c.name, c.until, accepted = true) else null
        if (challenge == null) offered = false
    }

    private fun sendOffer(on: Boolean) {
        client.send(JSONObject().put("t", "avail").put("on", on))
    }

    /** Play: joins the queue. */
    fun play() {
        if (stage != Stage.LOBBY || !client.send(JSONObject().put("t", "play"))) return
        stage = Stage.SEARCHING
        searchSince = now()
    }

    /** Cancel: leaves the queue. */
    fun cancel() {
        if (stage != Stage.SEARCHING) return
        client.send(JSONObject().put("t", "cancel"))
        stage = Stage.LOBBY
    }

    /**
     * Sends your tap [input] to the server, which applies it for both players (it shows once it comes
     * back stamped). Returns false if it can't be done now, or a tap is still on its way.
     */
    fun tap(input: PvpInput): Boolean {
        val d = duel ?: return false
        if (!started || result != null || waitingLog) return false
        if (pending != null && input != PvpInput.Cancel) return false
        if (!d.battle.allows(Side.PLAYER, input)) return false
        val msg = JSONObject().put("t", "in").put("k", input.key)
        when (input) {
            is PvpInput.Cast -> msg.put("r", input.row).put("c", input.col)
            is PvpInput.Wall -> msg.put("c", input.column)
            else -> Unit
        }
        if (!client.send(msg)) return false
        sent = input
        sentAt = now()
        return true
    }

    /** Gives up the duel (a loss; before the start it just calls the match off). */
    fun surrender() {
        if (duel == null || result != null) return
        client.send(JSONObject().put("t", "in").put("k", "surrender"))
    }

    /** The copy's checksums taken since the last call (one a second), so the server can spot a desync. */
    fun sendChecksums(d: PvpDuel) {
        for ((n, h) in d.takeChecksums()) client.send(JSONObject().put("t", "sum").put("n", n).put("h", h))
    }

    /** The result card was closed: back to the PvP screen. */
    fun leaveDuel() {
        duel = null
        opp = null
        result = null
        matchId = null
        started = false
        waitingLog = false
        sent = null
        opponentAwayUntil = 0L
        stage = Stage.LOBBY
    }

    override fun onConnected() {
        if (ladder && offered) sendOffer(true)
    }

    override fun onDisconnected() {
        // The server forgets a search when the connection drops, and a challenge; a duel waits for us.
        if (stage == Stage.SEARCHING) stage = Stage.LOBBY
        others = -1
        sent = null
        challenge = null
    }

    override fun onMessage(msg: JSONObject) {
        when (msg.optString("t")) {
            "me" -> {
                val m = Me(
                    msg.optInt("rating"), msg.optInt("league"), msg.optInt("games"),
                    msg.optInt("wins"), msg.optInt("losses"), msg.optInt("draws"),
                )
                me = m
                prefs.edit().putInt(KEY_RATING, m.rating).apply()
            }
            "lobby" -> {
                others = msg.optInt("others")
                // Back in the lobby with a duel still on screen: it ended while this phone was away.
                if (stage == Stage.DUEL && result == null) {
                    result = Result("gone", "", ratingBefore, me?.rating ?: ratingBefore)
                    waitingLog = false
                }
            }
            "searching" -> if (stage != Stage.DUEL) {
                if (stage != Stage.SEARCHING) searchSince = now()
                stage = Stage.SEARCHING
            }
            "idle" -> if (stage == Stage.SEARCHING) stage = Stage.LOBBY
            // Another player to duel, in a ladder level; or, after your yes, another one to wait for.
            "challenge" -> if (ladder && offered) {
                challenge = Challenge(
                    msg.optInt("id"), msg.optString("name", "?"), now() + msg.optInt("left", 15) * 1000L, msg.optBoolean("yes"),
                )
            }
            "challenge_off" -> {
                val waited = challenge?.accepted == true
                offered = false
                challenge = null
                if (waited) onNobodyFree?.invoke()
            }
            "match" -> onMatch(msg)
            "start" -> started = true
            "in" -> {
                val d = duel ?: return
                val input = PvpInput.of(msg.optString("k"), msg.optInt("r", -1), msg.optInt("c", -1)) ?: return
                val by = msg.optInt("s")
                d.onTap(msg.optInt("n"), by, input)
                if (by == d.seat) sent = null
            }
            "tick" -> duel?.onTick(msg.optInt("n"))
            "reject" -> sent = null
            "log" -> {
                val d = duel ?: return
                val inputs = msg.optJSONArray("inputs")
                val log = (0 until (inputs?.length() ?: 0)).mapNotNull { i ->
                    val m = inputs!!.getJSONObject(i)
                    PvpInput.of(m.optString("k"), m.optInt("r", -1), m.optInt("c", -1))?.let { Triple(m.optInt("n"), m.optInt("s"), it) }
                }
                d.replay(log, msg.optInt("n"))
                started = true
                waitingLog = false
                onDuelRebuilt?.invoke()
            }
            "pause" -> opponentAwayUntil = now() + msg.optInt("left") * 1000L
            "resume" -> opponentAwayUntil = 0L
            "end" -> {
                result = Result(msg.optString("outcome"), msg.optString("reason"), msg.optInt("before"), msg.optInt("after"))
                sent = null
                opponentAwayUntil = 0L
                waitingLog = false
            }
            "error" -> when (msg.optString("code")) {
                "auth" -> client.forgetIdentity()
                "update" -> {
                    updateNeeded = true
                    client.close()
                }
            }
        }
    }

    private fun onMatch(msg: JSONObject) {
        val ready = JSONObject().put("t", "ready")
        val id = msg.optString("id")
        if (id == matchId && duel != null) {
            // Back after a drop: a running duel's taps so far follow ("log"); one still loading waits for "ready" again.
            waitingLog = started
            client.send(ready)
            return
        }
        val seeds = msg.optJSONArray("seeds") ?: return
        val o = msg.optJSONObject("opp") ?: JSONObject()
        val other = Opp(o.optString("name", "?"), o.optString("avatar"), o.optString("pack"), o.optInt("rating"), o.optInt("league"))
        val d = PvpDuel(
            msg.optInt("seat"), msg.optLong("boardSeed"), longArrayOf(seeds.getLong(0), seeds.getLong(1)), other.name,
            msg.optDouble("limit", Pvp.TIME_LIMIT.toDouble()).toFloat(),
        )
        offered = false
        challenge = null
        duel = d
        opp = other
        matchId = id
        stage = Stage.DUEL
        started = false
        result = null
        waitingLog = false
        sent = null
        opponentAwayUntil = 0L
        ratingBefore = me?.rating ?: savedRating.coerceAtLeast(0)
        onDuelFound?.invoke(d)
        // By then it may be another duel, or none (called off).
        if (readyDelay > 0L) main.postDelayed({ if (matchId == id && result == null) client.send(ready) }, readyDelay)
        else client.send(ready)
    }

    private fun now(): Long = SystemClock.elapsedRealtime()

    companion object {
        private const val KEY_RATING = "pvp_rating"

        /** A tap not answered within this long (ms) no longer blocks the next one. */
        private const val PENDING_MS = 1500L
    }
}
