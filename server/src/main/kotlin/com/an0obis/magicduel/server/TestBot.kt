package com.an0obis.magicduel.server

import com.an0obis.magicduel.game.Pvp
import com.an0obis.magicduel.game.PvpDuel
import com.an0obis.magicduel.game.PvpInput
import com.an0obis.magicduel.game.Rules
import com.an0obis.magicduel.game.Side
import com.an0obis.magicduel.game.allows
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import io.ktor.websocket.send
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import java.io.File
import kotlin.random.Random

/**
 * A test opponent for PvP (PVP.md): signs in, joins the queue, plays random taps about every
 * [minGap]–[maxGap] seconds of duel time, and queues again after each duel. It runs its copy of the
 * duel exactly as the phone does ([PvpDuel]) and sends the same checksums.
 *
 *   server/build/install/pvp-server/bin/pvp-server-bot <url> [name] [games] [play|yes|no]
 *
 * With yes or no it plays a ladder player instead of searching: it may be challenged, and gives that answer.
 *
 * <url> is the server's HTTP address, e.g. http://localhost:8092 or https://scores.preferansmaster.com/pvp.
 * Its identity is kept in testbot-<name>.json in the working directory.
 */
fun main(args: Array<String>) = runBlocking {
    val base = (args.getOrNull(0) ?: "http://localhost:8092").trimEnd('/')
    val name = args.getOrNull(1) ?: "Test Bot"
    val games = args.getOrNull(2)?.toIntOrNull() ?: Int.MAX_VALUE
    val answer = args.getOrNull(3)?.takeIf { it == "yes" || it == "no" }
    val client = HttpClient(CIO) { install(WebSockets) }
    val idFile = File("testbot-${name.replace(Regex("[^A-Za-z0-9]"), "_")}.json")
    val identity = if (idFile.exists()) {
        Json.parseToJsonElement(idFile.readText()).jsonObject
    } else {
        val reply = client.post("$base/v1/register") {
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("name", name) }.toString())
        }.bodyAsText()
        Json.parseToJsonElement(reply).jsonObject.also { idFile.writeText(it.toString()) }
    }
    val bot = TestBot(identity.str("player_id")!!, identity.str("token")!!, name, games, answer = answer)
    val wsUrl = base.replaceFirst(Regex("^http"), "ws") + "/v1/ws"
    while (bot.played < games) {
        try {
            client.webSocket(wsUrl) { bot.session(this) }
        } catch (e: Exception) {
            println("connection lost: ${e.message}")
        }
        if (bot.played < games) delay(3000)
    }
    client.close()
}

class TestBot(
    private val id: String,
    private val token: String,
    private val name: String,
    private val games: Int,
    private val minGap: Float = 1.5f,
    private val maxGap: Float = 4f,
    /** "yes" or "no": a ladder player who gives this answer to challenges; null searches on the PvP screen. */
    private val answer: String? = null,
) {
    var played = 0
        private set
    private var duel: PvpDuel? = null
    private var nextMove = 0f
    private var pending = false

    suspend fun session(ws: DefaultClientWebSocketSession) {
        suspend fun send(msg: JsonObject) = ws.send(msg.toString())
        // Like the phone: a ping every 2 s, so a paused duel (no ticks, so no checksums) doesn't
        // make the server drop this connection as silent.
        val pinger = ws.launch {
            while (isActive) {
                delay(2000)
                send(buildJsonObject { put("t", "ping") })
            }
        }
        try {
            handle(ws, ::send)
        } finally {
            pinger.cancel()
        }
    }

    private suspend fun handle(ws: DefaultClientWebSocketSession, send: suspend (JsonObject) -> Unit) {
        var queued = false
        suspend fun play() {
            queued = true
            if (answer == null) send(buildJsonObject { put("t", "play") })
            else send(buildJsonObject {
                put("t", "avail")
                put("on", true)
            })
        }
        send(buildJsonObject {
            put("t", "hello")
            put("id", id)
            put("token", token)
            put("name", name)
            put("avatar", "mage")
            put("pack", "classic")
            put("v", PvpServer.PROTOCOL)
            if (answer != null) put("ladder", true)
        })
        for (frame in ws.incoming) {
            if (frame !is Frame.Text) continue
            val msg = Json.parseToJsonElement(frame.readText()).jsonObject
            when (msg.str("t")) {
                "me" -> {
                    println("$name: rating ${msg.int("rating")} (league ${msg.int("league")}), games ${msg.int("games")}")
                    if (duel == null && !queued) play()
                }
                "lobby" -> println("$name: ${msg.int("others")} other(s) on the PvP screen")
                "searching" -> println("$name: searching")
                "challenge" -> {
                    println("$name: challenge ${msg.int("id")} by ${msg.str("name")}" + if (msg.str("yes") == "true") " (waiting)" else ", answer $answer")
                    if (msg.str("yes") != "true") {
                        delay(ANSWER_DELAY)
                        send(buildJsonObject {
                            put("t", "answer")
                            put("id", msg.int("id"))
                            put("yes", answer == "yes")
                        })
                    }
                }
                "challenge_off" -> println("$name: no duel this time")
                "match" -> {
                    queued = false
                    val seat = msg.int("seat")!!
                    val seeds = msg["seeds"]!!.jsonArray.map { it.jsonPrimitive.long }.toLongArray()
                    val opp = msg["opp"]!!.jsonObject
                    duel = PvpDuel(seat, msg["boardSeed"]!!.jsonPrimitive.long, seeds, opp.str("name") ?: "?")
                    nextMove = Pvp.INTRO_TIME + 1f
                    pending = false
                    println("$name: match ${msg.str("id")} as seat $seat against ${opp.str("name")} (${opp.int("rating")})")
                    send(buildJsonObject { put("t", "ready") })
                }
                "in" -> {
                    val d = duel ?: continue
                    val input = PvpInput.of(msg.str("k") ?: "", msg.int("r") ?: -1, msg.int("c") ?: -1) ?: continue
                    if (msg.int("s") == d.seat) pending = false
                    d.onTap(msg.int("n")!!, msg.int("s")!!, input)
                }
                "tick" -> {
                    val d = duel ?: continue
                    d.onTick(msg.int("n")!!)
                    d.advance(d.behind)
                    d.battle.drainEvents()
                    for ((n, h) in d.takeChecksums()) send(buildJsonObject {
                        put("t", "sum")
                        put("n", n)
                        put("h", h)
                    })
                    move(d)?.let { send(it) }
                }
                "reject" -> pending = false
                "log" -> {
                    val d = duel ?: continue
                    val log = msg["inputs"]!!.jsonArray.map { it.jsonObject }.mapNotNull { m ->
                        PvpInput.of(m.str("k") ?: "", m.int("r") ?: -1, m.int("c") ?: -1)?.let { Triple(m.int("n")!!, m.int("s")!!, it) }
                    }
                    d.replay(log, msg.int("n")!!)
                }
                "pause" -> println("$name: paused, seat ${msg.int("s")} away (${msg.int("left")} s)")
                "resume" -> println("$name: resumed")
                "end" -> {
                    played++
                    val mism = duel?.mismatches ?: 0
                    println("$name: ${msg.str("outcome")} by ${msg.str("reason")}, rating ${msg.int("before")} -> ${msg.int("after")}" + if (mism > 0) " ($mism mismatches!)" else "")
                    duel = null
                    if (played >= games) return
                    delay(2000)
                    play()
                }
                "error" -> {
                    println("$name: error ${msg.str("code")}")
                    return
                }
            }
        }
    }

    private companion object {
        /** How long (ms) the bot takes to answer a challenge. */
        const val ANSWER_DELAY = 6000L
    }

    /** A random tap when it's time for one: mostly spells, now and then walls or Refresh all. */
    private fun move(d: PvpDuel): JsonObject? {
        val b = d.battle
        if (pending || b.over || !b.started || b.player.isCasting || b.time < nextMove) return null
        nextMove = b.time + minGap + Random.nextFloat() * (maxGap - minGap)
        val roll = Random.nextInt(10)
        val input = when {
            roll == 0 -> PvpInput.Wall(Rules.WALL_COLUMNS.random())
            roll == 1 -> PvpInput.Refresh
            else -> PvpInput.Cast(Random.nextInt(Rules.GRID_ROWS), Random.nextInt(Rules.GRID_COLS))
        }
        if (!b.allows(Side.PLAYER, input)) return null
        pending = true
        return buildJsonObject {
            put("t", "in")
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
    }
}

private fun JsonObject.str(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull
private fun JsonObject.int(key: String): Int? = this[key]?.jsonPrimitive?.intOrNull
