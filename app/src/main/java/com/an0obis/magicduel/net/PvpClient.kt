package com.an0obis.magicduel.net

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import com.an0obis.magicduel.game.Pvp
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * The connection to the PvP duel server (PVP.md, server/): this phone's identity (a player id and a
 * secret token the server issued, kept in [prefs]) and one WebSocket, open while the PvP screen or an
 * online duel is up, or while a ladder level waits for a challenge. After a drop it connects again by itself until [close]. Every [Listener] call
 * runs on the main thread.
 */
class PvpClient(baseUrl: String, private val prefs: SharedPreferences) {
    interface Listener {
        /** The socket is open and "hello" has gone out (the server answers with "me"). */
        fun onConnected()

        /** A message from the server. */
        fun onMessage(msg: JSONObject)

        /** The connection is down; it is tried again while wanted. */
        fun onDisconnected()
    }

    private val base = baseUrl.trimEnd('/')

    /** False when the build has no server address (`pvp.url` in local.properties). */
    val configured: Boolean = base.isNotEmpty()

    var listener: Listener? = null

    /** True while the socket is open (and "hello" has been sent). */
    var connected = false
        private set

    /** True after a failed attempt, until the next one succeeds: the screen says it is retrying. */
    var failing = false
        private set

    private val main = Handler(Looper.getMainLooper())
    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        // A dead connection (the phone lost its network) shows up within a few seconds.
        .pingInterval(4, TimeUnit.SECONDS)
        .build()

    private var socket: WebSocket? = null
    private var wanted = false

    /**
     * After failed attempts, try again less and less often (up to [RETRY_PATIENT_MS]): for a connection the
     * player isn't waiting for (challenges in a ladder level, maybe played offline).
     */
    var patient = false

    /** Bumped by every new attempt and by [close]: callbacks of an older socket are ignored. */
    private var generation = 0
    private var retries = 0
    private var hello: () -> JSONObject = { JSONObject() }

    private val ping = object : Runnable {
        override fun run() {
            // The server drops a phone it hasn't heard from for a while during a duel.
            if (connected) send(JSONObject().put("t", "ping"))
            main.postDelayed(this, PING_MS)
        }
    }

    /**
     * Connects (registering this phone first if it has no identity yet) and keeps connecting after
     * drops. [hello] gives the name, avatar and element pack to show the other player.
     */
    fun open(hello: () -> JSONObject) {
        this.hello = hello
        if (wanted || !configured) return
        wanted = true
        retries = 0
        main.removeCallbacks(ping)
        main.postDelayed(ping, PING_MS)
        connect()
    }

    /** Closes the connection and stops reconnecting (the server then treats this phone as gone). */
    fun close() {
        wanted = false
        generation++
        main.removeCallbacksAndMessages(null)
        val was = connected
        connected = false
        failing = false
        socket?.close(1000, "bye")
        socket = null
        if (was) listener?.onDisconnected()
    }

    /** Sends [msg] if connected; returns false if it couldn't. */
    fun send(msg: JSONObject): Boolean = connected && socket?.send(msg.toString()) == true

    /** The server didn't know this phone's token (its database was reset): get a new identity and connect again. */
    fun forgetIdentity() {
        prefs.edit().remove(KEY_ID).remove(KEY_TOKEN).apply()
        if (!wanted) return
        generation++
        connected = false
        socket?.close(1000, "new identity")
        socket = null
        connect()
    }

    private fun connect() {
        val gen = ++generation
        val id = prefs.getString(KEY_ID, null)
        val token = prefs.getString(KEY_TOKEN, null)
        if (id == null || token == null) {
            register(gen)
            return
        }
        val request = Request.Builder().url("$base/v1/ws").build()
        socket = http.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                main.post {
                    if (gen != generation) return@post
                    val msg = hello()
                        .put("t", "hello")
                        .put("id", id)
                        .put("token", token)
                        .put("v", Pvp.PROTOCOL)
                    webSocket.send(msg.toString())
                    connected = true
                    failing = false
                    retries = 0
                    listener?.onConnected()
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val msg = try {
                    JSONObject(text)
                } catch (e: Exception) {
                    return
                }
                main.post { if (gen == generation) listener?.onMessage(msg) }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) = lost(gen)

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = lost(gen)
        })
    }

    /** Asks the server for an identity (a new player id and token), then connects. */
    private fun register(gen: Int) {
        val name = hello().optString("name")
        val body = JSONObject().put("name", name).toString().toRequestBody(JSON)
        val request = Request.Builder().url("$base/v1/register").post(body).build()
        http.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = lost(gen)

            override fun onResponse(call: Call, response: Response) {
                val reply = response.use { r ->
                    if (!r.isSuccessful) null else try {
                        JSONObject(r.body?.string() ?: "")
                    } catch (e: Exception) {
                        null
                    }
                }
                val id = reply?.optString("player_id").orEmpty()
                val token = reply?.optString("token").orEmpty()
                if (id.isEmpty() || token.isEmpty()) {
                    lost(gen)
                    return
                }
                main.post {
                    prefs.edit().putString(KEY_ID, id).putString(KEY_TOKEN, token).apply()
                    if (gen == generation && wanted) connect()
                }
            }
        })
    }

    /** Attempt [gen] failed or its socket closed: tell the game, and try again soon while wanted. */
    private fun lost(gen: Int) {
        main.post {
            if (gen != generation) return@post
            val was = connected
            connected = false
            failing = true
            socket = null
            if (was) listener?.onDisconnected()
            if (!wanted) return@post
            // Quickly at first (a duel waits only 20 s for a dropped player), then every few seconds.
            val delay = (RETRY_FIRST_MS shl retries.coerceAtMost(8)).coerceAtMost(if (patient) RETRY_PATIENT_MS else RETRY_MAX_MS)
            retries++
            generation++
            val next = generation
            main.postDelayed({ if (next == generation && wanted) connect() }, delay)
        }
    }

    companion object {
        private const val KEY_ID = "pvp_player_id"
        private const val KEY_TOKEN = "pvp_token"
        private const val PING_MS = 2000L
        private const val RETRY_FIRST_MS = 500L
        private const val RETRY_MAX_MS = 4000L
        private const val RETRY_PATIENT_MS = 60_000L
        private val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
