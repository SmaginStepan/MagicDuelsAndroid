package com.an0obis.magicduel.server

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.slf4j.LoggerFactory
import kotlin.math.abs

/**
 * Duel challenges (PVP.md): players in a ladder level who may be asked ([Conn.open]) get "X is challenging
 * you to a duel", in pairs, and the duel starts once both said yes. A player searching on the PvP screen
 * has said yes already, so only the other one is asked.
 *
 * Someone who says no, doesn't answer within [ANSWER_NS] or leaves is out until their next level. The other
 * one, whether they said yes or haven't answered yet, gets the next free player at once; if nobody is free,
 * they are out until their next level too (a searching player just goes on searching).
 *
 * Two players are offered to each other only once: if their challenge doesn't become a duel, never again
 * ([Store.keepApart]). They can still meet when both press Play.
 *
 * Runs on the server's game thread, like everything else about connections.
 */
class Challenges(private val store: Store, private val startMatch: (Conn, Conn, Long) -> Unit) {
    /** [id] tells a late answer to an earlier challenge apart; unanswered at [until] counts as no. */
    class Challenge(val id: Int, val players: List<Conn>, val until: Long) {
        val refused = HashSet<Conn>()
    }

    private val running = ArrayList<Challenge>()
    private var lastId = 0

    /** [conn] answers challenge [id] (an answer to one that is over is ignored). */
    fun answer(conn: Conn, id: Int, yes: Boolean) {
        val challenge = conn.challenge?.takeIf { it.id == id } ?: return
        if (yes) conn.saidYes = true else challenge.refused += conn
    }

    /**
     * Called often with every signed-in connection: ends challenges, starts the duels both agreed to, and
     * finds the next player for whoever is left. New pairs form only when [pairNew] (twice a second).
     * Returns true if who may be asked changed.
     */
    fun step(conns: Collection<Conn>, now: Long, pairNew: Boolean): Boolean {
        val left = ArrayList<Conn>()
        var changed = false
        for (challenge in running.toList()) {
            val out = challenge.players.filter { it in challenge.refused || !it.free || (now >= challenge.until && !it.willing) }
            if (out.isEmpty() && challenge.players.any { !it.willing }) continue
            running -= challenge
            challenge.players.forEach { it.challenge = null }
            changed = true
            if (out.isEmpty()) {
                val (a, b) = challenge.players
                log.info("challenge {}: both said yes", challenge.id)
                release(a)
                release(b)
                startMatch(a, b, now)
                continue
            }
            log.info("challenge {}: {} of 2 out", challenge.id, out.size)
            store.keepApart(challenge.players[0].player!!.id, challenge.players[1].player!!.id, System.currentTimeMillis() / 1000)
            for (c in out) dismiss(c)
            left += challenge.players - out.toSet()
        }
        if (pairNew || left.isNotEmpty()) {
            val waiting = conns.filter { it.free && it.challenge == null }.toMutableList()
            while (true) {
                val (a, b) = bestPair(waiting, left, pairNew) ?: break
                waiting -= a
                waiting -= b
                begin(a, b, now)
                changed = true
            }
        }
        // Nobody is free for them: that was this level's challenge.
        for (c in left) if (c.challenge == null && c.match == null) dismiss(c)
        return changed
    }

    /**
     * The next two to bring together: someone whose opponent just dropped out first, then someone who has
     * said yes already (searching counts), then the closest hidden Elo. Two searching players are left to
     * the matchmaking, and two whose challenge came to nothing before stay apart. Without [pairNew] only pairs with someone in [left].
     */
    private fun bestPair(waiting: List<Conn>, left: List<Conn>, pairNew: Boolean): Pair<Conn, Conn>? {
        val pairs = waiting.indices.flatMap { i -> (i + 1 until waiting.size).map { waiting[i] to waiting[it] } }
        return pairs.filter { (a, b) -> !(a.searching && b.searching) && (pairNew || a in left || b in left) }
            .filterNot { (a, b) -> store.keptApart(a.player!!.id, b.player!!.id) }
            .minWithOrNull(
                compareByDescending<Pair<Conn, Conn>> { (a, b) -> a in left || b in left }
                    .thenByDescending { (a, b) -> a.willing || b.willing }
                    .thenBy { (a, b) -> abs(a.player!!.rating.elo - b.player!!.rating.elo) },
            )
    }

    private fun begin(a: Conn, b: Conn, now: Long) {
        val challenge = Challenge(++lastId, listOf(a, b), now + ANSWER_NS)
        running += challenge
        for ((c, other) in listOf(a to b, b to a)) {
            c.challenge = challenge
            if (c.searching) continue // their screen goes on searching
            c.send(buildJsonObject {
                put("t", "challenge")
                put("id", challenge.id)
                put("name", other.look.name)
                put("left", (ANSWER_NS / 1_000_000_000L).toInt())
                put("yes", c.saidYes) // said yes to an earlier one: nothing to ask, only who they wait for now
            })
        }
        log.info("challenge {}: {} and {}", challenge.id, a.player?.id, b.player?.id)
    }

    /** This level's challenge is over for [c] without a duel: the phone takes its message away. */
    private fun dismiss(c: Conn) {
        if (c.open) c.send(buildJsonObject { put("t", "challenge_off") })
        release(c)
    }

    private fun release(c: Conn) {
        c.open = false
        c.saidYes = false
    }

    /** Connected, in no duel, and either searching or in a level where they may be asked. */
    private val Conn.free: Boolean get() = !closed && match == null && player != null && (searching || open)

    /** Has agreed to a duel with whoever comes. */
    private val Conn.willing: Boolean get() = searching || saidYes

    companion object {
        private val log = LoggerFactory.getLogger(Challenges::class.java)

        /** How long a player has to answer; no answer counts as no. */
        const val ANSWER_NS = 15_000_000_000L
    }
}
