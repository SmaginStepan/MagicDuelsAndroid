package com.an0obis.magicduel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PracticeDuelTest {
    /**
     * Runs practice duel [seed] to its end; when the player is free to cast, and 1 to 3 seconds have
     * passed since the last cast, [play] picks their spell.
     */
    private fun run(seed: Int, play: (Battle, Random) -> Cell? = { _, _ -> null }): Battle {
        val random = Random(seed)
        val duel = PracticeDuel("AI", Random(seed + 1000))
        val b = duel.battle
        var pause = 0f
        while (!b.over && b.time < Pvp.TIME_LIMIT + 10f) {
            if (b.player.isCasting) {
                pause = 1f + 2f * random.nextFloat()
            } else if (b.started) {
                pause -= Pvp.TICK
                if (pause <= 0f) play(b, random)?.let { b.tryCast(it.row, it.col) }
            }
            duel.update(Pvp.TICK)
        }
        assertTrue("the duel ends within its time limit", b.over)
        return b
    }

    @Test
    fun theAiPlaysByThePvpRules() {
        val b = PracticeDuel("AI", Random(1)).battle
        assertTrue(b.isPvp)
        assertEquals(Rules.PLAYER_HP, b.enemy.hp)
        assertEquals("AI", b.opponent.name)
    }

    @Test
    fun theAiWaitsForTheIntro() {
        val duel = PracticeDuel("AI", Random(2))
        repeat((Pvp.INTRO_TIME * Pvp.TICK_RATE).toInt()) {
            duel.update(Pvp.TICK)
            assertFalse(duel.battle.enemy.isCasting)
        }
    }

    @Test
    fun anIdlePlayerLosesToTheAi() {
        // Now and then the field fills up first (a draw).
        val ends = (1..20).map { run(it).winner }
        assertFalse(Side.PLAYER in ends)
        assertTrue("$ends", ends.count { it == Side.ENEMY } >= 10)
    }

    /** The AI is there to practise against: a player who looks for a good spell wins most duels, not all. */
    @Test
    fun aCarefulPlayerUsuallyWins() {
        val won = (1..100).count { seed ->
            run(seed) { b, _ ->
                (0 until Rules.GRID_ROWS).filterNot { PracticeDuel.backfires(b.board, it) }
                    .flatMap { row -> (0 until Rules.GRID_COLS).map { Cell(row, it) } }
                    .maxByOrNull { (1 + PracticeDuel.damageOf(copy(b.board), it.row, b.spells[it.row, it.col])) / b.player.castTimeOf(Spell(b.spells[it.row, it.col], it.row)) }
            }.winner == Side.PLAYER
        }
        assertTrue("won $won of 100", won in 60..90)
    }

    private fun copy(board: Board): Board = board.mirrored().mirrored()

    @Test
    fun aRandomPlayerUsuallyLoses() {
        val won = (1..100).count { seed ->
            run(seed) { _, r -> Cell(r.nextInt(Rules.GRID_ROWS), r.nextInt(Rules.GRID_COLS)) }.winner == Side.PLAYER
        }
        assertTrue("won $won of 100", won < 40)
    }

    @Test
    fun damageCountsChainsAndWalls() {
        // A line of three in the bottom row.
        assertEquals(15, PracticeDuel.damageOf(Board.parse(".....", ".....", ".....", ".....", "...FF"), 4, Element.FIRE))
        assertEquals(0, PracticeDuel.damageOf(Board.parse(".....", ".....", ".....", ".....", "...FF"), 4, Element.WATER))
        // The W on top of the exploding F falls onto two more W: a chain reaction, twice the damage.
        assertEquals(15 + 30, PracticeDuel.damageOf(Board.parse(".....", "....W", "...FF", "..EAW", "..AEW"), 2, Element.FIRE))
        // A full stretch in front of a wall: the shot pushes on and breaks the wall.
        assertEquals(15, PracticeDuel.damageOf(Board.parse(".....", ".....", ".....", ".....", "FFE#A"), 4, Element.FIRE))
    }

    @Test
    fun aFullRowBackfiresUnlessAWallIsInIt() {
        assertTrue(PracticeDuel.backfires(Board.parse(".....", ".....", ".....", ".....", "FWEAF"), 4))
        assertFalse(PracticeDuel.backfires(Board.parse(".....", ".....", ".....", ".....", "FW#AF"), 4))
        assertFalse(PracticeDuel.backfires(Board.parse(".....", ".....", ".....", ".....", "FWEA."), 4))
    }
}
