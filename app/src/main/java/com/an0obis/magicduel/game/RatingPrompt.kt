package com.an0obis.magicduel.game

/**
 * When to ask the player to rate the game in the store: only right after a win that matters
 * ([afterLevel], or the first win of a duel of the day), at most [MAX_ASKS] times, and at least
 * [DAYS_BETWEEN] days apart. The store then decides for itself whether its card really shows
 * (Google Play and the App Store both limit it), so an ask may show nothing.
 */
class RatingPrompt(
    /** How many times the game has asked so far. */
    asks: Int = 0,
    /** The epoch day of the last ask, or [NEVER]. */
    lastDay: Long = NEVER,
) {
    var asks = asks
        private set
    var lastDay = lastDay
        private set

    /** Whether to ask now, on [today] (an epoch day), after a win that matters. */
    fun due(today: Long): Boolean =
        asks < MAX_ASKS && (lastDay == NEVER || today - lastDay >= DAYS_BETWEEN)

    /** An ask was made on [today]. */
    fun asked(today: Long) {
        asks++
        lastDay = today
    }

    companion object {
        const val NEVER = Long.MIN_VALUE
        const val MAX_ASKS = 3
        const val DAYS_BETWEEN = 7L

        /** The ladder levels (counted from 0, as in the game) whose first reaching is worth an ask: levels 3, 5 and 8 on screen. */
        private val LEVELS = setOf(2, 4, 7)

        /** Whether reaching [level] (counted from 0) by a win is a moment to ask. */
        fun afterLevel(level: Int): Boolean = level in LEVELS
    }
}
