package com.an0obis.magicduel.server

import kotlin.math.max
import kotlin.math.pow

/**
 * A player's PvP rating (PVP.md): the hidden Elo that matchmaking uses, and the shown rating that
 * starts at 0 and catches up with it over the first games.
 */
data class Rating(val elo: Double = Ratings.START_ELO, val shown: Double = 0.0, val games: Int = 0)

object Ratings {
    const val START_ELO = 1200.0

    /** A player's first games move their Elo quicker. */
    const val PROVISIONAL_GAMES = 15
    const val K_PROVISIONAL = 48.0
    const val K = 24.0

    /** Each win also moves the shown rating this share of the way to the Elo. */
    const val CATCH_UP = 0.3

    /** The chance that a player rated [elo] beats one rated [opponent]. */
    fun expected(elo: Double, opponent: Double): Double = 1.0 / (1.0 + 10.0.pow((opponent - elo) / 400.0))

    /**
     * [me] after a game against [opponent] (both as they were before it) with [score] 1 for a win,
     * 0.5 for a draw, 0 for a loss. The shown rating moves as the Elo does, a win also adds
     * [CATCH_UP] of the gap, and it stays between 0 and the Elo.
     */
    fun after(me: Rating, opponent: Rating, score: Double): Rating {
        val k = if (me.games < PROVISIONAL_GAMES) K_PROVISIONAL else K
        val elo = me.elo + k * (score - expected(me.elo, opponent.elo))
        var shown = me.shown + (elo - me.elo)
        if (score >= 1.0) shown += CATCH_UP * max(0.0, elo - shown)
        shown = shown.coerceIn(0.0, max(0.0, elo))
        return Rating(elo, shown, me.games + 1)
    }
}
