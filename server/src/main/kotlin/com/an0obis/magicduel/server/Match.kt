package com.an0obis.magicduel.server

import com.an0obis.magicduel.game.EndReason
import com.an0obis.magicduel.game.Pvp
import com.an0obis.magicduel.game.PvpInput
import com.an0obis.magicduel.game.Side
import com.an0obis.magicduel.game.apply
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.slf4j.LoggerFactory
import kotlin.math.roundToInt

/** What a player shows the other one: name, avatar and element pack ids (the app's own ids). */
data class Look(val name: String, val avatar: String, val pack: String)

/**
 * One duel between two players (PVP.md), run on the server's game thread. The server's copy of the
 * duel is seat 0's ([Side.PLAYER] is seat 0). Taps are checked against it, applied at the current
 * tick and sent to both players stamped with that tick; heartbeats tell the phones how far they may
 * run their own copies. A player whose connection drops pauses the duel for both, up to
 * [AWAY_LIMIT_NS]; otherwise they lose.
 */
class Match(
    private val server: PvpServer,
    val id: String,
    val players: List<PlayerRecord>,
    private val looks: List<Look>,
    private val conns: Array<Conn?>,
    val boardSeed: Long,
    val seeds: LongArray,
    private val createdAt: Long,
) {
    enum class State { LOADING, RUNNING, PAUSED, ENDED }

    var state = State.LOADING
        private set

    private val battle = Pvp.battle(0, boardSeed, seeds, looks[1].name)
    private val ready = BooleanArray(2)

    /** Updates done so far: the duel is in state S(tick). A tap now is stamped [tick]. */
    var tick = 0
        private set
    private var clockStart = 0L
    private var pausedAt = 0L
    private var startedAtS = 0L
    private var lastHeartbeat = -1
    private val awaySince = LongArray(2) { -1L }
    private val taps = ArrayList<JsonObject>()

    /** The server's state hash at recent whole seconds of ticks, to compare with the phones'. */
    private val hashes = LinkedHashMap<Int, Int>()
    private var desyncs = 0

    fun conn(seat: Int): Conn? = conns[seat]

    /** The "match" message for [seat]: everything its phone needs to build its copy of the duel. */
    fun matchMessage(seat: Int): JsonObject = buildJsonObject {
        put("t", "match")
        put("id", id)
        put("seat", seat)
        put("boardSeed", boardSeed)
        putJsonArray("seeds") { seeds.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } }
        putJsonObject("opp") {
            val other = 1 - seat
            val rating = players[other].rating.shown.roundToInt()
            put("name", looks[other].name)
            put("avatar", looks[other].avatar)
            put("pack", looks[other].pack)
            put("rating", rating)
            put("league", Pvp.league(rating))
        }
        put("limit", Pvp.TIME_LIMIT)
    }

    fun onReady(seat: Int, now: Long) {
        if (state != State.LOADING) return
        ready[seat] = true
        if (ready.all { it }) {
            state = State.RUNNING
            clockStart = now
            startedAtS = System.currentTimeMillis() / 1000
            broadcast(buildJsonObject { put("t", "start") })
            log.info("match {} started: {} vs {}", id, players[0].id, players[1].id)
        }
    }

    /** [seat] taps [input], in its own (for seat 1 mirrored) frame. */
    fun onInput(seat: Int, input: PvpInput, now: Long) {
        if (input == PvpInput.Surrender && state == State.LOADING) {
            void("left", now)
            return
        }
        if (state != State.RUNNING || battle.over) {
            conns[seat]?.send(reject(input))
            return
        }
        // The server's copy is seat 0's: seat 1's walls are mirrored into it.
        val canonical = if (seat == 1) input.mirrored() else input
        if (!battle.apply(Pvp.sideOf(seat, 0), canonical)) {
            conns[seat]?.send(reject(input))
            return
        }
        record(seat, canonical)
        if (battle.over) finish(now)
    }

    private fun record(seat: Int, input: PvpInput) {
        val msg = buildJsonObject {
            put("t", "in")
            put("n", tick)
            put("s", seat)
            put("k", input.key)
            when (input) {
                is PvpInput.Cast -> {
                    put("r", input.row)
                    put("c", input.col)
                }
                is PvpInput.Wall -> put("c", input.column)
                else -> Unit
            }
        }
        taps += msg
        broadcast(msg)
    }

    private fun reject(input: PvpInput) = buildJsonObject {
        put("t", "reject")
        put("k", input.key)
    }

    /** A phone's state hash at tick [n]; a mismatch is a desync (logged). */
    fun onChecksum(seat: Int, n: Int, hash: Int) {
        val mine = hashes[n] ?: return
        if (mine != hash) {
            desyncs++
            log.warn("match {} desync: seat {} at tick {} ({} vs server {})", id, seat, n, hash, mine)
        }
    }

    /** Called often by the game loop: runs the duel up to the clock, sends heartbeats, enforces time-outs. */
    fun step(now: Long) {
        when (state) {
            State.LOADING -> if (now - createdAt > LOAD_LIMIT_NS) void("load", now)
            State.RUNNING -> {
                val due = ((now - clockStart) / TICK_NS).toInt()
                var steps = 0
                while (tick < due && steps < MAX_CATCH_UP && !battle.over) {
                    battle.update(Pvp.TICK)
                    battle.drainEvents()
                    tick++
                    steps++
                    if (tick % Pvp.TICK_RATE == 0) {
                        hashes[tick] = battle.stateHash(mirrored = false)
                        if (hashes.size > 40) hashes.remove(hashes.keys.first())
                    }
                }
                // Too far behind (the server stalled): don't race to catch up.
                if (due - tick > MAX_CATCH_UP * 4) clockStart = now - tick * TICK_NS
                if (tick - lastHeartbeat >= HEARTBEAT_TICKS || battle.over) heartbeat()
                if (battle.over) finish(now)
                // A phone that went quiet (no checksum or ping for a while) counts as gone.
                for (seat in 0..1) {
                    val c = conns[seat] ?: continue
                    if (now - c.lastHeard > SILENT_LIMIT_NS) c.close("silent")
                }
            }
            State.PAUSED -> {
                val away = (0..1).filter { awaySince[it] >= 0 && now - awaySince[it] > AWAY_LIMIT_NS }
                if (away.isEmpty()) return
                if (awaySince.all { it >= 0 }) {
                    void("abandoned", now)
                    return
                }
                val seat = away.first()
                // Not back in time: the server gives up for them.
                battle.surrender(Pvp.sideOf(seat, 0))
                record(seat, PvpInput.Surrender)
                heartbeat()
                finish(now, disconnect = true)
            }
            State.ENDED -> Unit
        }
    }

    private fun heartbeat() {
        lastHeartbeat = tick
        broadcast(buildJsonObject {
            put("t", "tick")
            put("n", tick)
        })
    }

    fun onDisconnect(seat: Int, now: Long) {
        conns[seat] = null
        when (state) {
            State.LOADING -> void("left", now)
            State.RUNNING, State.PAUSED -> {
                awaySince[seat] = now
                if (state == State.RUNNING) {
                    state = State.PAUSED
                    pausedAt = now
                }
                conns[1 - seat]?.send(pauseMessage(seat, now))
                log.info("match {}: seat {} away, paused at tick {}", id, seat, tick)
            }
            State.ENDED -> Unit
        }
    }

    private fun pauseMessage(seat: Int, now: Long) = buildJsonObject {
        put("t", "pause")
        put("s", seat)
        put("left", ((AWAY_LIMIT_NS - (now - awaySince[seat])) / 1_000_000_000L).coerceAtLeast(0))
    }

    /** [seat] is back (a new connection): it gets the match and every tap so far, and the duel goes on. */
    fun onReconnect(seat: Int, conn: Conn, now: Long) {
        conns[seat] = conn
        conn.send(matchMessage(seat))
        if (state == State.LOADING) return // it answers "ready" again
        conn.send(buildJsonObject {
            put("t", "log")
            put("n", tick)
            put("inputs", JsonArray(taps))
        })
        awaySince[seat] = -1L
        if (state == State.PAUSED) {
            if (awaySince.all { it < 0 }) {
                state = State.RUNNING
                clockStart += now - pausedAt
                broadcast(buildJsonObject { put("t", "resume") })
                log.info("match {}: seat {} back, resumed at tick {}", id, seat, tick)
            } else {
                conn.send(pauseMessage(1 - seat, now))
            }
        }
    }

    /** The duel is decided: ratings change, both players hear how it went. */
    private fun finish(now: Long, disconnect: Boolean = false) {
        if (state == State.ENDED) return
        state = State.ENDED
        val winner = battle.winner
        val outcome = when {
            battle.drawn -> "draw"
            winner == Side.PLAYER -> "0"
            else -> "1"
        }
        val reason = when {
            disconnect -> "disconnect"
            battle.endReason == EndReason.TIME -> "time"
            battle.endReason == EndReason.SURRENDER -> "surrender"
            battle.endReason == EndReason.STALEMATE -> "stalemate"
            else -> "hp"
        }
        val before = players.map { server.store.player(it.id)?.rating ?: it.rating }
        val scores = when (outcome) {
            "0" -> doubleArrayOf(1.0, 0.0)
            "1" -> doubleArrayOf(0.0, 1.0)
            else -> doubleArrayOf(0.5, 0.5)
        }
        val after = listOf(Ratings.after(before[0], before[1], scores[0]), Ratings.after(before[1], before[0], scores[1]))
        save(outcome, reason, before, after)
        for (seat in 0..1) {
            val result = when (outcome) {
                "draw" -> "draw"
                "$seat" -> "win"
                else -> "loss"
            }
            conns[seat]?.send(endMessage(result, reason, before[seat], after[seat]))
        }
        log.info("match {} ended: {} by {} at tick {}", id, outcome, reason, tick)
        server.matchEnded(this)
    }

    /** The match is called off with no rating change (someone didn't load, or both left). */
    private fun void(reason: String, now: Long) {
        if (state == State.ENDED) return
        state = State.ENDED
        val ratings = players.map { server.store.player(it.id)?.rating ?: it.rating }
        save("void", reason, ratings, ratings)
        for (seat in 0..1) conns[seat]?.send(endMessage("void", reason, ratings[seat], ratings[seat]))
        log.info("match {} void: {}", id, reason)
        server.matchEnded(this)
    }

    private fun endMessage(outcome: String, reason: String, before: Rating, after: Rating) = buildJsonObject {
        put("t", "end")
        put("outcome", outcome)
        put("reason", reason)
        put("before", before.shown.roundToInt())
        put("after", after.shown.roundToInt())
        put("league", Pvp.league(after.shown.roundToInt()))
    }

    private fun save(outcome: String, reason: String, before: List<Rating>, after: List<Rating>) {
        try {
            server.store.saveMatch(
                MatchRecord(
                    id, players.map { it.id }, boardSeed, seeds, startedAtS, System.currentTimeMillis() / 1000,
                    outcome, reason, tick, before, after, JsonArray(taps).toString(), desyncs,
                ),
            )
        } catch (e: Exception) {
            log.error("match {}: saving failed", id, e)
        }
    }

    private fun broadcast(msg: JsonObject) {
        for (c in conns) c?.send(msg)
    }

    companion object {
        private val log = LoggerFactory.getLogger(Match::class.java)
        const val TICK_NS = 1_000_000_000L / Pvp.TICK_RATE
        const val HEARTBEAT_TICKS = 2
        const val MAX_CATCH_UP = 30
        const val LOAD_LIMIT_NS = 15_000_000_000L
        const val AWAY_LIMIT_NS = 20_000_000_000L
        const val SILENT_LIMIT_NS = 6_000_000_000L
    }
}
