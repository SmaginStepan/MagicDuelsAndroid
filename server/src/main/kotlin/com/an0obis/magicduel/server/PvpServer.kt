package com.an0obis.magicduel.server

import com.an0obis.magicduel.game.Pvp
import com.an0obis.magicduel.game.PvpInput
import io.ktor.websocket.CloseReason
import io.ktor.websocket.DefaultWebSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.slf4j.LoggerFactory
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * One WebSocket connection. Messages go out through [out], drained by the connection's own sender,
 * so the game thread never waits on a slow phone; a phone that falls [OUT_CAPACITY] messages behind
 * is dropped.
 */
class Conn(private val ws: DefaultWebSocketSession) {
    val out = Channel<String>(OUT_CAPACITY)
    var player: PlayerRecord? = null
    var look = Look("", "", "")
    var searching = false
    var searchSince = 0L
    var match: Match? = null
    var seat = -1

    /** Connected from a ladder level, not from the PvP screen (see [Challenges]). */
    var ladder = false

    /** In a ladder level where this player may be asked for a duel. */
    var open = false

    /** The challenge this player is in, and whether they have said yes (it holds until a duel or the end). */
    var challenge: Challenges.Challenge? = null
    var saidYes = false

    /** Set when the same player connected again: this old connection closes without leaving its match. */
    var replaced = false

    @Volatile
    var closed = false
        private set
    var lastHeard = 0L
    var lastLobby = -1
    private var tapWindow = 0L
    private var taps = 0

    fun send(msg: JsonObject) {
        if (closed) return
        if (out.trySend(msg.toString()).isFailure) close("slow")
    }

    /** Closes after what was already queued has gone out. */
    fun close(reason: String) {
        if (closed) return
        closed = true
        closeReason = reason
        out.close()
    }

    var closeReason = ""
        private set

    /** At most [MAX_TAPS_PER_SECOND] taps a second are taken. */
    fun tapAllowed(now: Long): Boolean {
        if (now - tapWindow > 1_000_000_000L) {
            tapWindow = now
            taps = 0
        }
        return ++taps <= MAX_TAPS_PER_SECOND
    }

    /** Sends [out] until it closes, then closes the socket. Runs in the connection's own coroutine. */
    suspend fun pump() {
        try {
            for (text in out) ws.send(Frame.Text(text))
            ws.close(CloseReason(CloseReason.Codes.NORMAL, closeReason))
        } catch (e: Exception) {
            // The socket is gone already; the reader side cleans up.
            out.cancel()
        }
    }

    companion object {
        const val OUT_CAPACITY = 2048
        const val MAX_TAPS_PER_SECOND = 20
    }
}

/**
 * The lobby and the game thread (PVP.md). Every connection, the queue and every match live on one
 * thread ([game]); the WebSocket handlers hand their messages over to it, and a loop on the same
 * thread runs the matches and the matchmaking.
 */
class PvpServer(val store: Store, private val clock: () -> Long = System::nanoTime) {
    private val executor = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "pvp-game").apply { isDaemon = true } }
    val game = executor.asCoroutineDispatcher()

    /** Signed-in connections by player id (one per player). */
    private val conns = LinkedHashMap<String, Conn>()

    /** Running matches by player id. */
    private val matches = HashMap<String, Match>()
    private var lastMatchmaking = 0L
    private val random = SecureRandom()
    private val challenges = Challenges(store, ::startMatch)

    init {
        executor.scheduleAtFixedRate({
            try {
                loop()
            } catch (e: Throwable) {
                log.error("game loop failed", e)
            }
        }, 0, LOOP_NS, TimeUnit.NANOSECONDS)
    }

    /** Serves one WebSocket until it closes. */
    suspend fun serve(ws: DefaultWebSocketSession) {
        val conn = Conn(ws)
        withContext(game) { conn.lastHeard = clock() }
        val sender = ws.launch { conn.pump() }
        try {
            for (frame in ws.incoming) {
                if (frame !is Frame.Text) continue
                val msg = runCatching { Json.parseToJsonElement(frame.readText()).jsonObject }.getOrNull() ?: continue
                withContext(game) { onMessage(conn, msg) }
                if (conn.closed) break
            }
        } finally {
            withContext(NonCancellable + game) { onClose(conn) }
            sender.join()
        }
    }

    private fun onMessage(conn: Conn, msg: JsonObject) {
        val now = clock()
        conn.lastHeard = now
        val type = msg.str("t")
        if (type == "hello") {
            hello(conn, msg, now)
            return
        }
        val player = conn.player
        if (player == null) {
            conn.send(error("hello first"))
            conn.close("no hello")
            return
        }
        when (type) {
            // In a ladder level (5 and up) where this player may be challenged, once; or no longer.
            "avail" -> if (conn.match == null) {
                conn.ladder = true
                conn.searching = false
                if (msg.bool("on")) {
                    if (conn.challenge == null) conn.open = true
                } else {
                    conn.open = false
                }
                lobbyChanged()
            }
            "answer" -> challenges.answer(conn, msg.int("id") ?: -1, msg.bool("yes"))
            "play" -> if (conn.match == null) {
                conn.ladder = false
                conn.open = false
                if (!conn.searching) {
                    conn.searching = true
                    conn.searchSince = now
                }
                conn.send(buildJsonObject { put("t", "searching") })
                lobbyChanged()
            }
            "cancel" -> if (conn.searching) {
                conn.searching = false
                conn.send(buildJsonObject { put("t", "idle") })
                lobbyChanged()
            }
            "ready" -> conn.match?.onReady(conn.seat, now)
            "in" -> {
                val match = conn.match ?: return
                if (!conn.tapAllowed(now)) return
                val input = PvpInput.of(msg.str("k") ?: "", msg.int("r") ?: -1, msg.int("c") ?: -1) ?: return
                match.onInput(conn.seat, input, now)
            }
            "sum" -> conn.match?.onChecksum(conn.seat, msg.int("n") ?: -1, msg.int("h") ?: 0)
            "ping" -> conn.send(buildJsonObject { put("t", "pong") })
        }
    }

    private fun hello(conn: Conn, msg: JsonObject, now: Long) {
        if ((msg.int("v") ?: 0) != PROTOCOL) {
            conn.send(error("update"))
            conn.close("old app")
            return
        }
        val record = store.auth(msg.str("id") ?: "", msg.str("token") ?: "")
        if (record == null) {
            conn.send(error("auth"))
            conn.close("auth")
            return
        }
        val name = cleanName(msg.str("name"))
        conn.look = Look(name, clean(msg.str("avatar")), clean(msg.str("pack")))
        store.seen(record.id, name, System.currentTimeMillis() / 1000)
        conn.player = record.copy(name = name)
        conn.ladder = msg.bool("ladder")
        // The same player again (a new connection after a network change, say): it takes over.
        conns[record.id]?.let { old ->
            if (old !== conn) {
                old.replaced = true
                old.close("replaced")
            }
        }
        conns[record.id] = conn
        conn.send(me(record))
        val match = matches[record.id]
        if (match != null) {
            conn.match = match
            conn.seat = match.players.indexOfFirst { it.id == record.id }
            match.onReconnect(conn.seat, conn, now)
        }
        lobbyChanged()
    }

    private fun onClose(conn: Conn) {
        conn.close("gone")
        val player = conn.player ?: return
        if (conn.replaced || conns[player.id] !== conn) return
        conns.remove(player.id)
        conn.match?.onDisconnect(conn.seat, clock())
        conn.searching = false
        lobbyChanged()
    }

    private fun loop() {
        val now = clock()
        for (m in matches.values.toSet()) m.step(now)
        val pairNew = now - lastMatchmaking >= MATCHMAKING_NS
        if (pairNew) {
            lastMatchmaking = now
            matchmake(now)
        }
        if (challenges.step(conns.values, now, pairNew)) lobbyChanged()
    }

    /**
     * Pairs searching players, closest hidden Elo first. Two players pair when their Elo gap is within
     * 100 + 50 × the seconds the longer of them has waited (so after about 30 s, anyone with anyone).
     */
    private fun matchmake(now: Long) {
        val searching = conns.values.filter { it.searching && it.match == null && !it.closed }.toMutableList()
        while (searching.size >= 2) {
            var best: Pair<Conn, Conn>? = null
            var bestGap = Double.MAX_VALUE
            for (i in searching.indices) for (j in i + 1 until searching.size) {
                val a = searching[i]
                val b = searching[j]
                val gap = abs(a.player!!.rating.elo - b.player!!.rating.elo)
                val waited = max(now - a.searchSince, now - b.searchSince) / 1e9
                if (gap <= 100 + 50 * waited && gap < bestGap) {
                    best = a to b
                    bestGap = gap
                }
            }
            val (a, b) = best ?: break
            searching.remove(a)
            searching.remove(b)
            startMatch(a, b, now)
        }
    }

    private fun startMatch(a: Conn, b: Conn, now: Long) {
        val pair = if (random.nextBoolean()) listOf(a, b) else listOf(b, a)
        val players = pair.map { store.player(it.player!!.id)!!.copy(name = it.look.name) }
        // Seeds fit in 48 bits, so any JSON reader keeps them exact.
        fun seed() = random.nextLong() and 0xFFFF_FFFF_FFFFL
        val match = Match(
            this, UUID.randomUUID().toString(), players, pair.map { it.look }, arrayOf(pair[0], pair[1]),
            seed(), longArrayOf(seed(), seed()), now,
        )
        pair.forEachIndexed { seat, c ->
            c.searching = false
            c.match = match
            c.seat = seat
            matches[c.player!!.id] = match
            c.send(match.matchMessage(seat))
        }
        log.info("match {}: {} ({}) vs {} ({})", match.id, players[0].id, players[0].rating.elo.roundToInt(), players[1].id, players[1].rating.elo.roundToInt())
        lobbyChanged()
    }

    /** Called by a match when it is over: its players are back in the lobby with their new ratings. */
    fun matchEnded(match: Match) {
        for (p in match.players) {
            if (matches[p.id] === match) matches.remove(p.id)
            val c = conns[p.id] ?: continue
            if (c.match === match) {
                c.match = null
                c.seat = -1
                store.player(p.id)?.let {
                    c.player = it.copy(name = c.look.name)
                    c.send(me(it))
                }
            }
        }
        lobbyChanged()
    }

    /**
     * Tells every player who isn't in a duel how many others there are to play against, when that number
     * changed for them: the players on the PvP screen, and those in a ladder level who may be challenged.
     * With nobody else, the app shows "Too few players are online" over Play.
     */
    private fun lobbyChanged() {
        val here = conns.values.filter { it.match == null && !it.closed }
        for (c in here) {
            val others = here.count { it !== c && (!it.ladder || it.open) }
            if (c.lastLobby == others) continue
            c.lastLobby = others
            c.send(buildJsonObject {
                put("t", "lobby")
                put("others", others)
            })
        }
        for (c in conns.values) if (c.match != null) c.lastLobby = -1
    }

    private fun me(p: PlayerRecord) = buildJsonObject {
        val rating = p.rating.shown.roundToInt()
        put("t", "me")
        put("id", p.id)
        put("rating", rating)
        put("league", Pvp.league(rating))
        put("games", p.rating.games)
        put("wins", p.wins)
        put("losses", p.losses)
        put("draws", p.draws)
    }

    private fun error(code: String) = buildJsonObject {
        put("t", "error")
        put("code", code)
    }

    /** For /health: players online, in duels, and stored. */
    suspend fun health(): String = withContext(game) {
        val (players, total) = store.counts()
        buildJsonObject {
            put("ok", true)
            put("online", conns.size)
            put("inDuels", matches.size)
            put("players", players)
            put("matches", total)
        }.toString()
    }

    fun stop() {
        executor.shutdownNow()
    }

    companion object {
        private val log = LoggerFactory.getLogger(PvpServer::class.java)
        const val PROTOCOL = Pvp.PROTOCOL
        const val LOOP_NS = 1_000_000_000L / 120
        const val MATCHMAKING_NS = 500_000_000L

        /** A shown name: trimmed, without control characters, at most 24 characters. */
        fun cleanName(name: String?): String =
            clean(name, 24).ifBlank { "Mage" }

        fun clean(s: String?, max: Int = 32): String =
            (s ?: "").filter { !it.isISOControl() }.trim().take(max)
    }
}

private fun JsonObject.str(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull
private fun JsonObject.int(key: String): Int? = this[key]?.jsonPrimitive?.intOrNull
private fun JsonObject.bool(key: String): Boolean = this[key]?.jsonPrimitive?.booleanOrNull ?: false
