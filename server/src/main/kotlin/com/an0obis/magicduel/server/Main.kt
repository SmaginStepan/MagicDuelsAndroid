package com.an0obis.magicduel.server

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.withCharset
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.origin
import io.ktor.server.request.receiveText
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.pingPeriod
import io.ktor.server.websocket.timeout
import io.ktor.server.websocket.webSocket
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

/**
 * The PvP duel server (PVP.md). Settings from the environment: PORT (8092) and DB_PATH
 * (./data/pvp.db). Behind nginx at https://scores.preferansmaster.com/pvp/ (the prefix is stripped).
 */
fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8092
    val store = Store(System.getenv("DB_PATH") ?: "./data/pvp.db")
    val server = PvpServer(store)
    embeddedServer(CIO, port = port, host = "0.0.0.0") { pvpModule(server) }.start(wait = true)
}

/** Registrations per address per hour: a new identity is cheap, but not free to spam. */
private const val REGISTRATIONS_PER_HOUR = 20

fun Application.pvpModule(server: PvpServer) {
    install(WebSockets) {
        pingPeriod = 5.seconds
        timeout = 10.seconds
        maxFrameSize = 64 * 1024L
        masking = false
    }
    val registrations = ConcurrentHashMap<String, MutableList<Long>>()
    // The game's privacy policy (the Play listing links to it): https://scores.preferansmaster.com/privacy
    // (nginx-pvp.conf) and /pvp/privacy.
    val privacy = Application::class.java.getResource("/privacy.html")?.readText() ?: error("privacy.html is missing")
    routing {
        get("/health") {
            call.respondText(server.health(), ContentType.Application.Json)
        }
        get("/privacy") {
            call.respondText(privacy, ContentType.Text.Html.withCharset(Charsets.UTF_8))
        }
        // A new identity: {name} -> {player_id, token}. The phone keeps both; the token is its password.
        post("/v1/register") {
            val ip = call.request.headers["X-Forwarded-For"]?.substringBefore(',')?.trim() ?: call.request.origin.remoteHost
            val now = System.currentTimeMillis()
            val recent = registrations.getOrPut(ip) { mutableListOf() }
            val allowed = synchronized(recent) {
                recent.removeAll { now - it > 3_600_000L }
                if (recent.size >= REGISTRATIONS_PER_HOUR) false else recent.add(now)
            }
            if (!allowed) {
                call.respondText("""{"error":"too many registrations"}""", ContentType.Application.Json, HttpStatusCode.TooManyRequests)
                return@post
            }
            val name = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject["name"]?.jsonPrimitive?.contentOrNull }.getOrNull()
            val (id, token) = server.store.register(PvpServer.cleanName(name), now / 1000)
            call.respondText(
                buildJsonObject {
                    put("player_id", id)
                    put("token", token)
                }.toString(),
                ContentType.Application.Json,
            )
        }
        webSocket("/v1/ws") {
            server.serve(this)
        }
    }
}
