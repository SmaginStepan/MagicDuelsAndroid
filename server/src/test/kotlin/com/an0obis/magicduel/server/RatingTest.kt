package com.an0obis.magicduel.server

import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RatingTest {
    @Test
    fun firstWinFromZero() {
        val me = Rating()
        val after = Ratings.after(me, Rating(), 1.0)
        // Elo +24 (K 48, even odds); shown +24, then 30% of the 1200 gap.
        assertEquals(1224.0, after.elo, 1e-9)
        assertEquals(24.0 + 0.3 * 1200.0, after.shown, 1e-9)
        assertEquals(1, after.games)
    }

    @Test
    fun aLossAtZeroStaysAtZero() {
        val after = Ratings.after(Rating(), Rating(), 0.0)
        assertEquals(1176.0, after.elo, 1e-9)
        assertEquals(0.0, after.shown, 1e-9)
    }

    @Test
    fun shownNeverPassesElo() {
        var me = Rating()
        repeat(40) { me = Ratings.after(me, Rating(elo = 1100.0, games = 50), 1.0) }
        assertTrue(me.shown <= me.elo + 1e-9)
    }

    @Test
    fun kDropsAfterTheProvisionalGames() {
        val veteran = Rating(elo = 1200.0, shown = 1200.0, games = Ratings.PROVISIONAL_GAMES)
        assertEquals(1212.0, Ratings.after(veteran, Rating(), 1.0).elo, 1e-9)
    }

    @Test
    fun anAveragePlayerCatchesUpInAboutTwentyGames() {
        // Half wins, half losses against players of the same Elo, in random order.
        val random = Random(1)
        var tookGames = -1
        repeat(200) { trial ->
            var me = Rating()
            var games = 0
            while (abs(me.elo - me.shown) > 50 && games < 100) {
                me = Ratings.after(me, Rating(elo = me.elo, games = 50), if (random.nextBoolean()) 1.0 else 0.0)
                games++
            }
            if (trial == 0) tookGames = games
            assertTrue(games in 8..45, "took $games games")
        }
        assertTrue(tookGames > 0)
    }
}
