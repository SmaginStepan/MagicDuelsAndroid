package com.an0obis.magicduel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.random.Random

class DailyDuelTest {
    private val lines = File("src/main/assets/daily/duels.txt").readLines()
    private val calendar = DailyCalendar(lines)
    private val duels = lines.map { DailyDuel.parse(it) }

    private fun day(date: String) = LocalDate.parse(date).toEpochDay()

    // ---- the calendar

    @Test
    fun everyWeekdayHasItsOwnOpponent() {
        assertEquals(DayOfWeek.MONDAY, LocalDate.ofEpochDay(DailyCalendar.FIRST_DAY).dayOfWeek)
        for (i in -400L..800L) {
            val day = DailyCalendar.FIRST_DAY + i
            val expected = DailyMage.entries[LocalDate.ofEpochDay(day).dayOfWeek.ordinal]
            assertEquals(expected, calendar.duel(day).mage)
            assertEquals(expected, DailyCalendar.mage(day))
        }
    }

    @Test
    fun theDuelChangesEveryDayForAYear() {
        assertEquals(52 * 7, lines.size)
        assertEquals("no duel comes twice", lines.size, lines.toSet().size)
        assertEquals(calendar.duel(day("2026-12-31")).line(), calendar.duel(day("2026-12-31")).line())
        assertNotEquals(calendar.duel(day("2026-12-31")).line(), calendar.duel(day("2027-01-07")).line())
        assertEquals("then the list starts again", calendar.duel(day("2026-12-31")).line(), calendar.duel(day("2026-12-31") + lines.size).line())
    }

    // ---- the duels

    @Test
    fun aLineReadsBackAsItWas() = lines.forEach { assertEquals(it, DailyDuel.parse(it).line()) }

    @Test
    fun everyDuelStartsAtRestAndFitsItsOpponent() {
        for ((i, d) in duels.withIndex()) {
            val b = d.battle()
            assertEquals("day $i", d.field, b.board.describe())
            assertTrue("day $i: nothing explodes yet", b.board.findMatches().isEmpty())
            assertFalse("day $i: nothing hangs in the air", b.board.applyGravity())
            assertEquals(d.hp, b.enemy.hp)
            assertEquals("casts 10% longer than on the levels", 1.1f * 0.935f * Rules.castTime(d.mage.castTime, 2), b.enemy.castTimeOf(Spell(Element.FIRE, 2)), 1e-4f)
            assertTrue(b.refreshUnlocked)
            val walls = d.field.sumOf { row -> row.count { it == '#' } }
            assertEquals("day $i", d.mage == DailyMage.MORROW, walls > 0)
            if (d.mage == DailyMage.GLOBBO) assertTrue("day $i", d.field.sumOf { row -> row.count { it != '.' } } >= 16)
            assertTrue("day $i", b.board.globeCount > Rules.FEW_GLOBES)
            // What falls in when the field was cleared is at rest too, has no walls and isn't too little itself.
            assertEquals("day $i", 3, d.refills.toSet().size)
            for (f in d.refills) Board.parse(*f.toTypedArray()).let { r ->
                assertEquals("day $i", f, r.describe())
                assertTrue("day $i", r.globeCount > Rules.FEW_GLOBES)
                assertTrue("day $i", r.findMatches().isEmpty() && !r.applyGravity() && f.none { '#' in it })
            }
        }
    }

    /**
     * The master's casts (testdata/daily/wins.txt, made with the duels) win every duel in as many casts as its par says,
     * whether the player thinks for one, two or three seconds before each.
     */
    @Test
    fun everyDuelCanBeWonInItsPar() {
        val wins = File("../testdata/daily/wins.txt").readLines()
        assertEquals(duels.size, wins.size)
        for ((i, d) in duels.withIndex()) {
            val casts = wins[i].split(' ')
            assertEquals("day $i", d.par, casts.size)
            for (think in listOf(1f, 2f, 3f)) {
                val b = d.battle()
                play(b, casts, think)
                assertEquals("day $i (${d.mage}), thinking $think s: ${wins[i]}", Side.PLAYER, b.winner)
                assertEquals("day $i", d.par, b.playerCasts)
            }
        }
    }

    /** Casts [casts] one after another, each once the field has been still for [think] seconds: "2a" a spell (row, place), "#3" a wall, "R" Refresh all. */
    private fun play(b: Battle, casts: List<String>, think: Float) {
        var next = 0
        var rest = 0f
        while (!b.over && !b.playerDown && b.time < 300f) {
            b.update(STEP)
            if (!b.started || b.player.isCasting || !b.still) rest = 0f else rest += STEP
            if (rest < think || next == casts.size) continue
            val c = casts[next++]
            val done = when (c[0]) {
                '#' -> b.tryCastWall(c[1] - '1')
                'R' -> b.tryRefreshAll()
                else -> b.tryCast(c[0] - '1', c[1] - 'a')
            }
            assertTrue("cast $next ($c)", done)
        }
    }

    // ---- the same duel for everybody

    /** Whatever a player does, each place of the grid gets the same spells and the opponent plans the same moves. */
    @Test
    fun spellsAndMovesDontDependOnThePlayer() {
        val duel = duels[2]
        val spells = Array(Rules.GRID_ROWS * Rules.GRID_COLS) { HashMap<Int, Element>() }
        val plans = HashMap<Int, Move>()
        repeat(12) { seed ->
            val random = Random(seed)
            val b = duel.battle()
            val dealt = IntArray(spells.size)
            fun see(row: Int, col: Int) {
                val place = row * Rules.GRID_COLS + col
                assertEquals("place $place, spell ${dealt[place]}", spells[place].getOrPut(dealt[place]) { b.spells[row, col] }, b.spells[row, col])
            }
            for (r in 0 until Rules.GRID_ROWS) for (c in 0 until Rules.GRID_COLS) see(r, c)
            var moves = 0
            while (!b.over && !b.playerDown && b.time < 90f) {
                if (random.nextInt(20) == 0) when (random.nextInt(12)) {
                    0 -> b.tryRefreshAll()
                    1 -> b.tryCastWall(1 + random.nextInt(3))
                    2, 3 -> b.cancelCast()
                    else -> b.tryCast(random.nextInt(Rules.GRID_ROWS), random.nextInt(Rules.GRID_COLS))
                }
                b.update(STEP)
                for (e in b.drainEvents()) when (e) {
                    is BattleEvent.SpellsRefilled -> e.cells.forEach { dealt[it.row * Rules.GRID_COLS + it.col]++; see(it.row, it.col) }
                    is BattleEvent.Launched -> if (e.side == Side.ENEMY) moves++
                    is BattleEvent.WallCastDone -> if (e.side == Side.ENEMY) moves++
                    is BattleEvent.WallCastCancelled -> if (e.side == Side.ENEMY) moves++
                    else -> Unit
                }
                // The first move may have been changed on the way (a wall whose column was full); the others are as planned.
                b.botQueue.drop(1).forEachIndexed { i, m -> assertEquals("move ${moves + 1 + i}", plans.getOrPut(moves + 1 + i) { m }, m) }
            }
        }
        assertTrue("the players did get further spells", spells.all { it.size > 1 })
    }

    @Test
    fun cancellingBringsNoOtherSpells() {
        val b = duels[0].battle()
        while (!b.started) b.update(STEP)
        assertTrue(b.tryCast(2, 1))
        val coming = (0 until Rules.GRID_ROWS).map { b.spells.upcoming(it, 1) }
        repeat(80) { b.update(STEP) }
        assertTrue(b.cancelCast())
        assertTrue(b.tryCast(4, 1))
        assertEquals(coming, (0 until Rules.GRID_ROWS).map { b.spells.upcoming(it, 1) })
    }

    @Test
    fun onlyFinishedCastsCount() {
        val b = duels[0].battle()
        while (!b.started) b.update(STEP)
        assertTrue(b.tryCast(4, 0))
        repeat(80) { b.update(STEP) }
        assertTrue(b.cancelCast())
        assertEquals(0, b.playerCasts)
        assertTrue(b.tryCast(4, 0))
        while (b.player.isCasting) b.update(STEP)
        assertEquals(1, b.playerCasts)
    }

    // ---- results

    @Test
    fun fewerCastsWinAndThenTheQuickerDuel() {
        val sorted = listOf(DailyResult(4, 80), DailyResult(5, 30), DailyResult(4, 60), DailyResult(12, 200), DailyResult(3, 999)).sortedDescending()
        assertEquals(listOf(DailyResult(3, 999), DailyResult(4, 60), DailyResult(4, 80), DailyResult(5, 30), DailyResult(12, 200)), sorted)
        for (r in sorted) assertEquals(r, DailyResult.of(r.score))
    }

    @Test
    fun aResultAlwaysFitsTheServersLimits() {
        // The score server takes 0 to 100,000 for this game.
        for (casts in listOf(0, 1, 50, 99, 500)) for (seconds in listOf(0, 1, 999, 5000)) assertTrue(DailyResult(casts, seconds).score in 0..100_000)
    }

    private companion object {
        const val STEP = 1f / 60f
    }
}
