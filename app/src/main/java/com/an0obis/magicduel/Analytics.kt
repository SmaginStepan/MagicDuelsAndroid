package com.an0obis.magicduel

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * How far new players get, for Firebase Analytics: a handful of events, each named below. Nothing else
 * about the player is sent by the game: no name, no level history.
 *
 * Nothing leaves the phone until [allow] says the player may be measured (Ads.kt: where the law asks
 * for consent, only after they gave it). Events up to then wait in memory; a refusal drops them.
 *
 * [marks] remembers what was already reported, so a milestone counts once per player; [sink] is
 * Firebase, or a stand-in in tests. Main thread only.
 */
class Analytics(private val marks: Marks, private val sink: Sink) {
    /** Small numbers kept on the phone, by name (0 until set). */
    interface Marks {
        operator fun get(key: String): Long
        operator fun set(key: String, value: Long)
    }

    /** Where the events go. */
    interface Sink {
        /** Turns the measuring on or off; off also forgets what the phone still held. */
        fun enable(on: Boolean)
        fun property(name: String, value: String)
        fun event(name: String, params: Map<String, Long>)
    }

    private class Event(val name: String, val params: Map<String, Long>)

    /** Whether the player may be measured: null until it's known. */
    private var allowed: Boolean? = null
    private val waiting = ArrayList<Event>()
    private val properties = LinkedHashMap<String, String>()

    /** The player may ([ok]) or may not be measured, or it isn't known yet (null). May change later. */
    fun allow(ok: Boolean?) {
        if (ok == null || ok == allowed) return
        allowed = ok
        sink.enable(ok)
        if (ok) {
            properties.forEach { (name, value) -> sink.property(name, value) }
            waiting.forEach { sink.event(it.name, it.params) }
        }
        waiting.clear()
    }

    /** Something every later event is told apart by. */
    fun property(name: String, value: String) {
        properties[name] = value
        if (allowed == true) sink.property(name, value)
    }

    fun event(name: String, params: Map<String, Long> = emptyMap()) {
        when (allowed) {
            true -> sink.event(name, params)
            false -> Unit
            null -> if (waiting.size < MAX_WAITING) waiting += Event(name, params)
        }
    }

    /** A milestone: reported the first time only, ever. */
    fun once(name: String, params: Map<String, Long> = emptyMap()) {
        if (marks[name] != 0L) return
        marks[name] = 1L
        event(name, params)
    }

    /** The player passed milestone [name] before the game reported any: it never counts for them. */
    fun passed(name: String) {
        marks[name] = 1L
    }

    /** A new player's very first day in the game, [day] (days since 1970, by the phone's clock). */
    fun firstDay(day: Long) {
        if (marks[FIRST_DAY] == 0L) marks[FIRST_DAY] = day
    }

    /** The game is on screen on [day]: the day after the first one makes it a next-day return. */
    fun opened(day: Long) {
        val first = marks[FIRST_DAY]
        if (first != 0L && day == first + 1) once(NEXT_DAY_RETURN)
    }

    companion object {
        /**
         * A new player's first duel begins. Since 0.2.6 the game opens straight into it, so this comes with
         * the first launch; up to 0.2.5 it was their first tap on Start game in the menu.
         */
        const val FIRST_DUEL = "first_duel_started"

        /** The first spell a new player casts, and their first line to explode, both in the tutorial duel. */
        const val FIRST_CAST = "first_spell_cast"
        const val FIRST_EXPLOSION = "first_explosion"

        /**
         * Left the tutorial duel before winning it, for the menu or out of the app (they may come back and
         * win); [CASTS] is how many spells they had cast in it since the app started.
         */
        const val FIRST_DUEL_LEFT = "first_duel_left"
        const val CASTS = "casts"

        /** The first win, guided by the tutorial (Google's own name for this event). */
        const val TUTORIAL_DONE = "tutorial_complete"

        /** Went on from the first victory card, to level 2. */
        const val LEVEL_2 = "level_2_reached"
        const val LEVEL_3 = "level_3_reached"
        const val LEVEL_5 = "level_5_reached"

        /** Tapped Play on the PvP screen (each time); [OTHERS] is how many other players were there. */
        const val PVP_ATTEMPT = "pvp_attempted"
        const val OTHERS = "others_online"

        /** Began a practice duel against the AI while waiting for an opponent (each time). */
        const val PVP_PRACTICE = "pvp_practice_started"

        /** Began a try at the duel of the day (each time). */
        const val DAILY_STARTED = "daily_duel_started"

        /** Won the duel of the day, the first time that day; with [CASTS], how many casts it took. */
        const val DAILY_WON = "daily_duel_won"

        /** Asked to be reminded of the next duel of the day, and later came in through a reminder (each time). */
        const val REMINDER_ON = "reminder_on"
        const val REMINDER_OPENED = "reminder_opened"

        /** Came back on the day after the first one. */
        const val NEXT_DAY_RETURN = "next_day_return"

        /** Chose a name of their own. */
        const val NAME_CHOSEN = "name_chosen"

        /** Google Play's stars card was asked for (Play decides whether it shows), with [LEVEL]: the level reached, as on screen. */
        const val RATING_ASKED = "rating_asked"
        const val LEVEL = "level"

        private const val FIRST_DAY = "first_day"
        private const val MAX_WAITING = 50

        /** The game's analytics: Firebase if this build has its settings (app/build.gradle.kts), else nowhere. */
        fun create(context: Context, prefs: SharedPreferences): Analytics {
            val marks = object : Marks {
                override fun get(key: String) = prefs.getLong("seen_$key", 0L)
                override fun set(key: String, value: Long) = prefs.edit().putLong("seen_$key", value).apply()
            }
            val firebase = if (FirebaseApp.getApps(context).isEmpty()) null else FirebaseAnalytics.getInstance(context)
            return Analytics(marks, FirebaseSink(firebase))
        }
    }
}

/** Sends to [firebase] (null: a build without its settings sends nothing). Debug builds also log it all. */
private class FirebaseSink(private val firebase: FirebaseAnalytics?) : Analytics.Sink {
    override fun enable(on: Boolean) {
        log("enabled: $on")
        firebase ?: return
        // Ads consent isn't set here: Firebase reads that part from the consent form's own record (IAB TCF).
        val analytics = if (on) FirebaseAnalytics.ConsentStatus.GRANTED else FirebaseAnalytics.ConsentStatus.DENIED
        firebase.setConsent(mapOf(FirebaseAnalytics.ConsentType.ANALYTICS_STORAGE to analytics))
        firebase.setAnalyticsCollectionEnabled(on)
        if (!on) firebase.resetAnalyticsData()
    }

    override fun property(name: String, value: String) {
        log("$name = $value")
        firebase?.setUserProperty(name, value)
    }

    override fun event(name: String, params: Map<String, Long>) {
        log("$name $params")
        firebase?.logEvent(name, Bundle().apply { params.forEach { (key, value) -> putLong(key, value) } })
    }

    private fun log(line: String) {
        if (BuildConfig.DEBUG) Log.d("Analytics", line)
    }
}
