package com.an0obis.magicduel.server

import com.an0obis.magicduel.game.Pvp
import com.an0obis.magicduel.game.PvpInput
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.server.testing.testApplication
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import io.ktor.websocket.send
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ServerTest {
    private val dbFile = File.createTempFile("pvp-test", ".db").apply { delete() }
    private val store = Store(dbFile.path)
    private val server = PvpServer(store)

    @AfterTest
    fun cleanUp() {
        server.stop()
        store.close()
        dbFile.delete()
    }

    private suspend fun HttpClient.register(name: String): Pair<String, String> {
        val reply = Json.parseToJsonElement(post("/v1/register") { setBody("""{"name":"$name"}""") }.bodyAsText()).jsonObject
        return reply.str("player_id")!! to reply.str("token")!!
    }

    private suspend fun DefaultClientWebSocketSession.next(type: String): JsonObject {
        while (true) {
            val frame = incoming.receive()
            if (frame !is Frame.Text) continue
            val msg = Json.parseToJsonElement(frame.readText()).jsonObject
            if (msg.str("t") == type) return msg
        }
    }

    private suspend fun DefaultClientWebSocketSession.hello(id: Pair<String, String>, name: String) = send(
        buildJsonObject {
            put("t", "hello")
            put("id", id.first)
            put("token", id.second)
            put("name", name)
            put("avatar", "mage")
            put("pack", "classic")
            put("v", PvpServer.PROTOCOL)
        }.toString(),
    )

    @Test
    fun aDuelFromLobbyToRatings() = testApplication {
        application { pvpModule(server) }
        val client = createClient { install(WebSockets) }
        val alice = client.register("Alice")
        val bob = client.register("Bob")
        coroutineScope {
            val a = async {
                client.webSocket("/v1/ws") {
                    hello(alice, "Alice")
                    assertEquals(0, next("me").int("rating"))
                    // Bob arrives: the count goes up to 1 (it may already be 1 on the first message).
                    while (next("lobby").int("others") != 1) Unit
                    send("""{"t":"play"}""")
                    val match = next("match")
                    val seat = match.int("seat")!!
                    assertEquals("Bob", match["opp"]!!.jsonObject.str("name"))
                    send("""{"t":"ready"}""")
                    next("start")
                    // Taps count once the 1.6 s intro is over.
                    while (next("tick").int("n")!! <= (Pvp.INTRO_TIME * Pvp.TICK_RATE).toInt()) Unit
                    // The quickest spell (bottom lane); the server stamps it and sends it to both.
                    send("""{"t":"in","k":"cast","r":4,"c":0}""")
                    val tap = next("in")
                    assertEquals(seat, tap.int("s"))
                    assertEquals("cast", tap.str("k"))
                    val end = next("end")
                    assertEquals("win", end.str("outcome"))
                    assertEquals("surrender", end.str("reason"))
                    assertTrue(end.int("after")!! > 300)
                    assertTrue(next("me").int("rating")!! > 300)
                }
            }
            val b = async {
                client.webSocket("/v1/ws") {
                    hello(bob, "Bob")
                    next("me")
                    send("""{"t":"play"}""")
                    next("match")
                    send("""{"t":"ready"}""")
                    next("start")
                    next("in") // Alice's spell
                    send("""{"t":"in","k":"surrender"}""")
                    val end = next("end")
                    assertEquals("loss", end.str("outcome"))
                    assertEquals(0, end.int("after"))
                }
            }
            withTimeout(20_000) {
                a.await()
                b.await()
            }
        }
        val health = Json.parseToJsonElement(client.get("/health").bodyAsText()).jsonObject
        assertEquals(1, health.int("matches"))
        val aliceAfter = store.player(alice.first)!!
        assertEquals(1, aliceAfter.wins)
        assertEquals(1, aliceAfter.rating.games)
        assertEquals(1, store.player(bob.first)!!.losses)
    }

    @Test
    fun thePrivacyPolicyIsServed() = testApplication {
        application { pvpModule(server) }
        val reply = client.get("/privacy")
        assertEquals(200, reply.status.value)
        assertTrue(reply.headers["Content-Type"]!!.startsWith("text/html"))
        assertTrue("Privacy Policy" in reply.bodyAsText())
    }

    @Test
    fun aBadTokenIsRefused() = testApplication {
        application { pvpModule(server) }
        val client = createClient { install(WebSockets) }
        val alice = client.register("Alice")
        client.webSocket("/v1/ws") {
            hello(alice.first to "nope", "Alice")
            assertEquals("auth", next("error").str("code"))
        }
    }

    @Test
    fun aDroppedPlayerPausesTheDuelAndCanComeBack() = testApplication {
        application { pvpModule(server) }
        val client = createClient { install(WebSockets) }
        val alice = client.register("Alice")
        val bob = client.register("Bob")
        coroutineScope {
            val a = async {
                client.webSocket("/v1/ws") {
                    hello(alice, "Alice")
                    send("""{"t":"play"}""")
                    next("match")
                    send("""{"t":"ready"}""")
                    next("start")
                    val pause = next("pause")
                    assertTrue(pause.int("left")!! in 15..20)
                    next("resume")
                    send("""{"t":"in","k":"surrender"}""")
                    assertEquals("loss", next("end").str("outcome"))
                }
            }
            val b = async {
                // Bob's first connection drops right after the start…
                client.webSocket("/v1/ws") {
                    hello(bob, "Bob")
                    send("""{"t":"play"}""")
                    next("match")
                    send("""{"t":"ready"}""")
                    next("start")
                    next("tick")
                }
                // …and he comes back: the match and its taps so far, then the duel goes on.
                client.webSocket("/v1/ws") {
                    hello(bob, "Bob")
                    next("match")
                    val log = next("log")
                    assertTrue(log.int("n")!! > 0)
                    assertEquals("win", next("end").str("outcome"))
                }
            }
            withTimeout(20_000) {
                a.await()
                b.await()
            }
        }
    }

    @Test
    fun tapNamesRoundTrip() {
        for (input in listOf(PvpInput.Cast(1, 2), PvpInput.Cancel, PvpInput.Wall(3), PvpInput.Refresh, PvpInput.Surrender)) {
            val (r, c) = when (input) {
                is PvpInput.Cast -> input.row to input.col
                is PvpInput.Wall -> -1 to input.column
                else -> -1 to -1
            }
            assertEquals(input, PvpInput.of(input.key, r, c))
        }
    }
}

private fun JsonObject.str(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull
private fun JsonObject.int(key: String): Int? = this[key]?.jsonPrimitive?.intOrNull
