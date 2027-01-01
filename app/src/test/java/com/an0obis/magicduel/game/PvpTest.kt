package com.an0obis.magicduel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PvpTest {
    /**
     * Plays a duel of random taps through the server's copy (seat 0's frame) and seat 1's mirrored
     * copy, the way the server and seat 1's phone do: every tap the server accepts is applied to both
     * at the same tick. The two must stay exact mirror images, tick by tick, to the same end.
     */
    private fun playMirrored(seed: Long, tapChance: Float = 0.04f): Battle {
        val random = Random(seed)
        val boardSeed = random.nextLong()
        val seeds = longArrayOf(random.nextLong(), random.nextLong())
        val server = Pvp.battle(0, boardSeed, seeds, "B")
        val mirror = Pvp.battle(1, boardSeed, seeds, "A")
        assertEquals(server.stateHash(mirrored = false), mirror.stateHash(mirrored = true))
        var tick = 0
        while (!server.over && tick < (Pvp.TIME_LIMIT + 5f).toInt() * Pvp.TICK_RATE) {
            if (random.nextFloat() < tapChance) {
                val seat = random.nextInt(2)
                val input = when (random.nextInt(10)) {
                    0 -> PvpInput.Cancel
                    1 -> PvpInput.Wall(random.nextInt(Rules.COLS))
                    2 -> PvpInput.Refresh
                    else -> PvpInput.Cast(random.nextInt(Rules.GRID_ROWS), random.nextInt(Rules.GRID_COLS))
                }
                val serverSide = Pvp.sideOf(seat, 0)
                val allowed = server.allows(serverSide, input)
                val applied = server.apply(serverSide, input)
                assertEquals("allows() and apply() disagree at tick $tick: $input", allowed, applied)
                if (applied) {
                    // The phone gets the tap in seat 0's frame and turns it into its own.
                    assertTrue("seat 1's copy refused $input at tick $tick", mirror.apply(Pvp.sideOf(seat, 1), input.mirrored()))
                }
            }
            server.update(Pvp.TICK)
            mirror.update(Pvp.TICK)
            tick++
            assertEquals("diverged at tick $tick (seed $seed)", server.stateHash(mirrored = false), mirror.stateHash(mirrored = true))
            assertEquals(server.board.describe(), mirror.board.describe().map { it.reversed() })
        }
        assertEquals(server.over, mirror.over)
        assertEquals(server.drawn, mirror.drawn)
        assertEquals(server.winner, mirror.winner?.opponent)
        assertEquals(server.endReason, mirror.endReason)
        return server
    }

    @Test
    fun seatCopiesStayMirrorImages() {
        var decided = 0
        repeat(40) { i ->
            val end = playMirrored(1000L + i)
            if (end.winner != null) decided++
        }
        assertTrue("most random duels should end by HP before the time limit: $decided", decided > 20)
    }

    @Test
    fun busyDuelsStayMirrorImages() {
        // Many more taps: lots of casts, cancels and walls at once, often in the same tick.
        repeat(15) { playMirrored(5000L + it, tapChance = 0.3f) }
    }

    @Test
    fun timeLimitDecidesByHp() {
        val b = Pvp.battle(0, 1L, longArrayOf(2L, 3L), "B", timeLimit = 2f)
        repeat(((Pvp.INTRO_TIME + 2f) * Pvp.TICK_RATE).toInt() + 2) { b.update(Pvp.TICK) }
        assertTrue(b.over)
        assertTrue(b.drawn) // nobody cast: equal HP
        assertEquals(EndReason.TIME, b.endReason)
        assertEquals(0f, b.timeLeft)
    }

    @Test
    fun surrenderEndsAtOnce() {
        val b = Pvp.battle(1, 1L, longArrayOf(2L, 3L), "A")
        assertTrue(b.apply(Side.ENEMY, PvpInput.Surrender))
        assertEquals(Side.PLAYER, b.winner)
        assertEquals(EndReason.SURRENDER, b.endReason)
        assertFalse(b.apply(Side.PLAYER, PvpInput.Surrender))
    }

    @Test
    fun bothSidesPlayByThePlayersRules() {
        val b = Pvp.battle(0, 7L, longArrayOf(8L, 9L), "B")
        repeat((Pvp.INTRO_TIME * Pvp.TICK_RATE).toInt() + 1) { b.update(Pvp.TICK) }
        assertEquals(Rules.PLAYER_HP, b.enemy.hp)
        assertTrue(b.apply(Side.ENEMY, PvpInput.Cast(4, 0)))
        // The enemy casts as quickly as the player would (20% quicker than a bot's full times).
        assertEquals(Rules.PLAYER_CAST_SCALE * Rules.castTime(Rules.PLAYER_CAST_TIME, 4), b.enemy.castTime, 1e-5f)
        assertTrue(b.botQueue.isEmpty())
        assertFalse(b.debugWin())
    }

    @Test
    fun leaguesFollowTheShownRating() {
        assertEquals(0, Pvp.league(0))
        assertEquals(0, Pvp.league(999))
        assertEquals(1, Pvp.league(1000))
        assertEquals(2, Pvp.league(1399))
        assertEquals(3, Pvp.league(1400))
        assertEquals(4, Pvp.league(2500))
    }

    /**
     * A field full of globes with no line of three: `A A B B A / A A B B A / C C D D C / C C D D C /
     * A A B B A`. Every shot into it would backfire.
     */
    private fun fullBoard(): Board {
        val (a, b, c, d) = Element.active(Rules.START_ELEMENTS)
        val pattern = listOf(listOf(a, a, b, b, a), listOf(a, a, b, b, a), listOf(c, c, d, d, c), listOf(c, c, d, d, c), listOf(a, a, b, b, a))
        return Board().also { board ->
            for (r in 0 until board.rows) for (col in 0 until board.cols) board[r, col] = Globe(pattern[r][col])
        }
    }

    private fun pvpBattle(board: Board) =
        Battle(Pvp.opponent("B"), startBoard = board, introTime = Pvp.INTRO_TIME, pvp = PvpSetup(Side.PLAYER, 1L, 2L))

    private fun Battle.runFor(seconds: Float) = repeat((seconds * Pvp.TICK_RATE).toInt()) { update(Pvp.TICK) }

    @Test
    fun aFullFieldIsAStalemateDraw() {
        val b = pvpBattle(fullBoard())
        b.runFor(Pvp.INTRO_TIME + 0.1f)
        assertTrue(b.over)
        assertTrue(b.drawn)
        assertEquals(EndReason.STALEMATE, b.endReason)
        assertEquals(Rules.PLAYER_HP, b.player.hp)
        assertEquals(Rules.PLAYER_HP, b.enemy.hp)
        // Against a bot a full field is no draw: once it settles full you lose instead (BattleTest).
        val ladder = Battle(Pvp.opponent("B"), startBoard = fullBoard(), introTime = Pvp.INTRO_TIME)
        ladder.runFor(Pvp.INTRO_TIME + 1f)
        assertFalse(ladder.drawn)
    }

    @Test
    fun aWallOrAnEmptyCellIsNoStalemate() {
        // A wall in a full row breaks under a shot instead of bouncing it back.
        val walled = fullBoard().also {
            it[4, 2] = null
            it.raiseWalls(2)
        }
        val b = pvpBattle(walled)
        b.runFor(Pvp.INTRO_TIME + 3f)
        assertFalse(b.over)
        // One empty cell: a shot can still land there.
        val gap = pvpBattle(fullBoard().also { it[0, 0] = null })
        gap.runFor(Pvp.INTRO_TIME + 3f)
        assertFalse(gap.over)
    }

    @Test
    fun theShotThatFillsTheFieldEndsItInADraw() {
        // The top-left cell is the only gap; whatever element lands there makes no line of three.
        val b = pvpBattle(fullBoard().also { it[0, 0] = null })
        b.runFor(Pvp.INTRO_TIME + 0.1f)
        assertTrue(b.apply(Side.PLAYER, PvpInput.Cast(0, 0)))
        var t = 0f
        while (!b.over && t < 15f) {
            b.update(Pvp.TICK)
            t += Pvp.TICK
        }
        assertTrue(b.drawn)
        assertEquals(EndReason.STALEMATE, b.endReason)
        assertTrue(b.board[0, 0] != null)
        assertEquals(Rules.PLAYER_HP, b.player.hp)
    }

    /**
     * A phone's copy runs a few ticks behind the server, so a tap stamped with a whole second's tick
     * can arrive before the copy gets there. Its checksum for that tick must still be the server's:
     * taken before the tick's taps, as the server takes its own.
     */
    @Test
    fun checksumsAreTakenBeforeTheTicksTaps() {
        val seeds = longArrayOf(11, 22)
        val server = Pvp.battle(0, 7, seeds, "B")
        val phone = PvpDuel(0, 7, seeds, "B")
        val n = 2 * Pvp.TICK_RATE // past the intro
        repeat(n) { server.update(Pvp.TICK) }
        val atN = server.stateHash(mirrored = false)
        val tap = PvpInput.Cast(Rules.GRID_ROWS - 1, 0)
        assertTrue(server.apply(Side.PLAYER, tap))
        // The tap and a heartbeat past it arrive before the copy has run a single tick.
        phone.onTap(n, 0, tap)
        phone.onTick(n + 2)
        phone.advance(n + 2)
        assertEquals(n, phone.tick - 2)
        val sums = phone.takeChecksums()
        assertEquals(listOf(Pvp.TICK_RATE, n), sums.map { it.first })
        assertEquals(atN, sums.last().second)
        assertTrue(phone.battle.player.isCasting) // the tap was applied, just after the checksum
        assertEquals(0, phone.mismatches)
        assertTrue(phone.takeChecksums().isEmpty())
    }
}
