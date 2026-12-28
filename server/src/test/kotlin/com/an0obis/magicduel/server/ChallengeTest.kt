package com.an0obis.magicduel.server

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.server.testing.testApplication
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import io.ktor.websocket.send
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Duel challenges between players in ladder levels, over real connections (see [Challenges]). */
class ChallengeTest {
    private val dbFile = File.createTempFile("pvp-test", ".db").apply { delete() }
    private val store = Store(dbFile.path)
    private val skipped = AtomicLong()
    private val ids = HashMap<String, String>()
    private val server = PvpServer(store) { System.nanoTime() + skipped.get() }

    @AfterTest
    fun cleanUp() {
        server.stop()
        store.close()
        dbFile.delete()
    }

    private class Phone(val name: String, val ws: DefaultClientWebSocketSession) {
        suspend fun say(msg: String) = ws.send(msg)

        suspend fun next(type: String): JsonObject = withTimeout(5_000) {
            var found: JsonObject? = null
            while (found == null) found = read().takeIf { it.str("t") == type }
            found
        }

        /** The next message about challenges or a match within [ms], or null if there is none. */
        suspend fun news(ms: Long = 900): JsonObject? = withTimeoutOrNull(ms) {
            var found: JsonObject? = null
            while (found == null) found = read().takeIf { it.str("t") in setOf("challenge", "challenge_off", "match") }
            found
        }

        private suspend fun read(): JsonObject {
            while (true) (ws.incoming.receive() as? Frame.Text)?.let { return Json.parseToJsonElement(it.readText()).jsonObject }
        }

        /** Waits to be challenged by [by] and answers. */
        suspend fun answer(by: String, yes: Boolean) {
            val c = next("challenge")
            assertEquals(by, c.str("name"))
            assertFalse(c.bool("yes")!!)
            assertEquals(15, c.int("left"))
            say("""{"t":"answer","id":${c.int("id")},"yes":$yes}""")
        }
    }

    private suspend fun HttpClient.phone(name: String, ladder: Boolean = true): Phone {
        val id = Json.parseToJsonElement(post("/v1/register") { setBody("""{"name":"$name"}""") }.bodyAsText()).jsonObject
        ids[name] = id.str("player_id")!!
        val phone = Phone(name, webSocketSession("/v1/ws"))
        phone.say(
            buildJsonObject {
                put("t", "hello")
                put("id", id.str("player_id"))
                put("token", id.str("token"))
                put("name", name)
                put("v", PvpServer.PROTOCOL)
                if (ladder) put("ladder", true)
            }.toString(),
        )
        phone.next("me")
        if (ladder) phone.say(AVAILABLE)
        return phone
    }

    private fun withPhones(test: suspend HttpClient.() -> Unit) = testApplication {
        application { pvpModule(server) }
        createClient { install(WebSockets) }.test()
    }

    @Test
    fun bothSayYesAndTheDuelStarts() = withPhones {
        val a = phone("Alice")
        assertNull(a.news(700)) // nobody to challenge yet
        val b = phone("Bob")
        a.answer(by = "Bob", yes = true)
        assertNull(b.next("challenge").let { a.news(500) }) // Bob hasn't answered: no duel yet
        b.say(AVAILABLE) // no new challenge while this one runs
        b.say("""{"t":"answer","id":1,"yes":true}""")
        assertEquals("Bob", a.next("match")["opp"]!!.jsonObject.str("name"))
        assertEquals("Alice", b.next("match")["opp"]!!.jsonObject.str("name"))
        a.say("""{"t":"ready"}""")
        b.say("""{"t":"ready"}""")
        a.next("start")
        b.next("start")
    }

    @Test
    fun afterANoTheOtherGetsTheNextFreePlayerAtOnce() = withPhones {
        val a = phone("Alice")
        val b = phone("Bob")
        a.next("challenge")
        b.next("challenge")
        val c = phone("Carol")
        assertNull(c.news()) // Alice and Bob are busy with each other
        b.say("""{"t":"answer","id":1,"yes":false}""")
        b.next("challenge_off")
        // Alice hadn't answered: her message changes to Carol.
        a.answer(by = "Carol", yes = true)
        c.answer(by = "Alice", yes = true)
        assertEquals("Carol", a.next("match")["opp"]!!.jsonObject.str("name"))
        assertEquals("Alice", c.next("match")["opp"]!!.jsonObject.str("name"))
        assertNull(b.news())
    }

    @Test
    fun aYesStaysAYesForTheNextPlayer() = withPhones {
        val a = phone("Alice")
        val b = phone("Bob")
        a.answer(by = "Bob", yes = true)
        b.next("challenge")
        val c = phone("Carol")
        b.say("""{"t":"answer","id":1,"yes":false}""")
        // Alice isn't asked again, she only learns who she waits for now.
        val again = a.next("challenge")
        assertEquals("Carol", again.str("name"))
        assertTrue(again.bool("yes")!!)
        c.answer(by = "Alice", yes = true)
        assertEquals("Carol", a.next("match")["opp"]!!.jsonObject.str("name"))
        c.next("match")
    }

    @Test
    fun withNobodyElseFreeTheNextChallengeComesOnlyInTheNextLevel() = withPhones {
        val a = phone("Alice")
        val b = phone("Bob")
        a.answer(by = "Bob", yes = true)
        b.answer(by = "Alice", yes = false)
        a.next("challenge_off")
        b.next("challenge_off")
        // Somebody new comes, but both had their challenge in this level.
        val c = phone("Carol")
        assertNull(c.news())
        a.say(AVAILABLE) // Alice's next level
        assertEquals("Carol", a.next("challenge").str("name"))
        assertEquals("Alice", c.next("challenge").str("name"))
        assertNull(b.news(300))
    }

    @Test
    fun twoPlayersWhoDidntAgreeAreNeverOfferedToEachOtherAgain() = withPhones {
        val a = phone("Alice")
        val b = phone("Bob")
        a.answer(by = "Bob", yes = true)
        b.answer(by = "Alice", yes = false)
        a.next("challenge_off")
        b.next("challenge_off")
        // Both in a new level: still not each other, but anyone else.
        a.say(AVAILABLE)
        b.say(AVAILABLE)
        assertNull(a.news())
        assertNull(b.news(300))
        val c = phone("Carol")
        val challenged = c.next("challenge").str("name")
        assertTrue(challenged == "Alice" || challenged == "Bob")
        // It is kept in the database, so also after a restart of the server.
        val again = Store(dbFile.path)
        val (idA, idB) = ids.getValue("Alice") to ids.getValue("Bob")
        assertTrue(again.keptApart(idA, idB) && again.keptApart(idB, idA))
        assertFalse(again.keptApart(idA, ids.getValue("Carol")))
        again.close()
    }

    @Test
    fun playersWhoAgreedCanMeetAgain() = withPhones {
        val a = phone("Alice")
        val b = phone("Bob")
        a.answer(by = "Bob", yes = true)
        b.answer(by = "Alice", yes = true)
        a.next("match")
        b.next("match")
        a.say("""{"t":"in","k":"surrender"}""") // before the start: called off
        a.next("end")
        b.next("end")
        a.say(AVAILABLE)
        b.say(AVAILABLE)
        a.next("challenge")
        b.next("challenge")
    }

    @Test
    fun bothSayNo() = withPhones {
        val a = phone("Alice")
        val b = phone("Bob")
        a.answer(by = "Bob", yes = false)
        b.next("challenge")
        // Bob's opponent is gone and nobody else is free: his message goes away.
        b.next("challenge_off")
        a.next("challenge_off")
        assertNull(a.news())
        assertNull(b.news(300))
    }

    @Test
    fun noAnswerIn15SecondsIsANo() = withPhones {
        val a = phone("Alice")
        val b = phone("Bob")
        a.answer(by = "Bob", yes = true)
        b.next("challenge")
        skipped.addAndGet(14_000_000_000L)
        assertNull(a.news(400))
        skipped.addAndGet(1_500_000_000L)
        a.next("challenge_off")
        b.next("challenge_off")
        // Too late.
        b.say("""{"t":"answer","id":1,"yes":true}""")
        assertNull(a.news())
    }

    @Test
    fun aPlayerSearchingOnThePvpScreenHasSaidYesAlready() = withPhones {
        val s = phone("Sam", ladder = false)
        s.say("""{"t":"play"}""")
        s.next("searching")
        val a = phone("Alice")
        // Alice counts as an opponent on Sam's screen.
        while (s.next("lobby").int("others") != 1) Unit
        val b = phone("Bob")
        a.answer(by = "Sam", yes = false)
        a.next("challenge_off")
        // Sam only sees the search; the next one is asked.
        b.answer(by = "Sam", yes = true)
        assertEquals("Bob", s.news()!!.also { assertEquals("match", it.str("t")) }["opp"]!!.jsonObject.str("name"))
        assertEquals("Sam", b.next("match")["opp"]!!.jsonObject.str("name"))
    }

    @Test
    fun twoSearchingPlayersPlayEachOtherAndTheMessageGoesAway() = withPhones {
        val s = phone("Sam", ladder = false)
        s.say("""{"t":"play"}""")
        val a = phone("Alice")
        a.next("challenge")
        val t = phone("Tina", ladder = false)
        t.say("""{"t":"play"}""")
        assertEquals("Tina", s.next("match")["opp"]!!.jsonObject.str("name"))
        t.next("match")
        a.next("challenge_off")
    }

    @Test
    fun leavingTheLevelOrTheGameEndsTheChallenge() = withPhones {
        val a = phone("Alice")
        val b = phone("Bob")
        a.answer(by = "Bob", yes = true)
        b.next("challenge")
        b.ws.close() // the app went to the background
        a.next("challenge_off")
        a.say(AVAILABLE)
        val c = phone("Carol")
        a.next("challenge")
        c.next("challenge")
        a.say("""{"t":"avail","on":false}""") // back to the menu
        c.next("challenge_off")
        assertNull(a.news(300))
    }

    @Test
    fun ladderPlayersWhoCantBeAskedDontCountAsOpponents() = withPhones {
        val s = phone("Sam", ladder = false)
        assertEquals(0, s.next("lobby").int("others"))
        val a = phone("Alice")
        assertEquals(1, s.next("lobby").int("others"))
        a.say("""{"t":"avail","on":false}""")
        assertEquals(0, s.next("lobby").int("others"))
    }

    private companion object {
        const val AVAILABLE = """{"t":"avail","on":true}"""
    }
}

private fun JsonObject.str(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull
private fun JsonObject.int(key: String): Int? = this[key]?.jsonPrimitive?.intOrNull
private fun JsonObject.bool(key: String): Boolean? = this[key]?.jsonPrimitive?.booleanOrNull
