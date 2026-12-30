package com.an0obis.magicduel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TutorialTest {

    @Test
    fun hintsFollowWhatThePlayerDoes() {
        val t = Tutorial()
        assertEquals(Tutorial.TAP_SPELL, t.hint)
        t.onEvent(BattleEvent.CastStarted(Side.PLAYER, Element.FIRE, 2))
        assertEquals(Tutorial.WATCH_SHOT, t.hint)

        // The first shot explodes: the line hint says why, and stays to be read.
        t.onEvent(BattleEvent.Landed(Side.PLAYER, Element.FIRE, 2, 4))
        assertEquals(Tutorial.MAKE_LINE, t.hint)
        t.onEvent(explosion(chain = 1))
        t.onEvent(explosion(chain = 2))
        assertEquals(Tutorial.MAKE_LINE, t.hint)
        t.update(Tutorial.LINE_HINT_TIME + 0.1f)
        assertEquals(Tutorial.DAMAGE, t.hint)

        t.update(Tutorial.DAMAGE_HINT_TIME + 0.1f)
        assertEquals(Tutorial.Step.DONE, t.step)
        assertNull(t.hint)
    }

    private fun explosion(chain: Int = 1) =
        BattleEvent.Matched(listOf(Cell(4, 0)), listOf(Element.FIRE), Side.ENEMY, 15 * chain, chain)

    @Test
    fun theHandStaysUntilTheDuelEnds() {
        val t = Tutorial()
        assertEquals(Point.SPELL, t.pointsAt)
        t.onEvent(BattleEvent.CastStarted(Side.PLAYER, Element.FIRE, 2))
        t.onEvent(BattleEvent.Landed(Side.PLAYER, Element.FIRE, 2, 4))
        t.onEvent(explosion())
        t.update(Tutorial.LINE_HINT_TIME + 0.1f)
        t.update(Tutorial.DAMAGE_HINT_TIME + 0.1f)
        assertTrue(t.done)
        assertEquals(Point.SPELL, t.pointsAt)
        t.onEvent(BattleEvent.GameOver(Side.PLAYER))
        assertNull(t.pointsAt)
    }

    @Test
    fun whicheverSpellIsCastFirstItExplodesALineOfItsOwn() {
        for (row in 0 until Rules.GRID_ROWS) for (col in 0 until Rules.GRID_COLS) {
            val b = Tutorial.battle(seed = 1)
            assertTrue(b.board.findMatches().isEmpty())
            assertFalse(b.board.copy().applyGravity())
            while (!b.started) b.update(0.05f)
            val element = b.spells[row, col]
            assertTrue(b.tryCast(row, col))
            val events = ArrayList<BattleEvent>()
            while (b.player.isCasting || !b.still) {
                b.update(0.05f)
                events += b.drainEvents()
            }
            val first = events.filterIsInstance<BattleEvent.Matched>().first()
            assertTrue("$row $col", first.elements.count { it == element } >= 3)
            assertEquals("$row $col", 40 - 15, b.enemy.hp)
        }
    }

    @Test
    fun followingTheHandBeatsTheDummyInAFewCasts() {
        for (seed in 1L..60L) {
            val b = Tutorial.battle(seed)
            var casts = 0
            while (!b.over) {
                b.update(0.05f)
                assertFalse(b.drainEvents().any { it is BattleEvent.Backfired })
                if (!b.still) continue
                val cell = Aim.bestCast(b) ?: continue
                assertTrue(b.tryCast(cell.row, cell.col))
                casts++
            }
            assertEquals(Side.PLAYER, b.winner)
            assertTrue("seed $seed took $casts", casts in 3..4)
        }
    }

    @Test
    fun cancellingTheFirstCastGoesBackToTheTapHint() {
        val t = Tutorial()
        t.onEvent(BattleEvent.CastStarted(Side.PLAYER, Element.FIRE, 1))
        t.onEvent(BattleEvent.CastCancelled(Side.PLAYER, Element.FIRE, 1, emptyList()))
        assertEquals(Tutorial.TAP_SPELL, t.hint)
    }

    @Test
    fun enemyCastsDoNotAdvanceTheTutorial() {
        val t = Tutorial()
        t.onEvent(BattleEvent.CastStarted(Side.ENEMY, Element.WATER, 0))
        assertEquals(Tutorial.Step.TAP_SPELL, t.step)
    }

    @Test
    fun backfireShowsItsOwnHintForAWhile() {
        val t = Tutorial()
        t.onEvent(BattleEvent.CastStarted(Side.PLAYER, Element.WATER, 4))
        t.onEvent(BattleEvent.Backfired(Side.PLAYER, 4))
        assertEquals(Tutorial.BACKFIRE, t.hint)
        t.update(Tutorial.BACKFIRE_HINT_TIME + 0.1f)
        assertEquals(Tutorial.MAKE_LINE, t.hint)
    }

    @Test
    fun aLaterExplosionMovesOnToDamage() {
        val t = Tutorial()
        t.onEvent(BattleEvent.CastStarted(Side.PLAYER, Element.EARTH, 4))
        t.onEvent(BattleEvent.Landed(Side.PLAYER, Element.EARTH, 4, 0))
        assertEquals(Tutorial.MAKE_LINE, t.hint)
        t.onEvent(BattleEvent.CastStarted(Side.PLAYER, Element.EARTH, 4))
        t.onEvent(BattleEvent.Landed(Side.PLAYER, Element.EARTH, 4, 0))
        t.onEvent(BattleEvent.Matched(listOf(Cell(4, 0)), listOf(Element.EARTH), Side.ENEMY, 15, 1))
        assertEquals(Tutorial.DAMAGE, t.hint)
    }

    @Test
    fun endOfTheDuelEndsTheTutorial() {
        val t = Tutorial()
        t.onEvent(BattleEvent.GameOver(Side.PLAYER))
        assertNull(t.hint)
    }

    @Test
    fun wallsAreLockedOnTheFirstDuelAndUnlockOnTheSecond() {
        assertFalse(Opponents.forLevel(0).walls)
        assertTrue(Opponents.forLevel(1).walls)
        assertTrue(Opponents.forLevel(2).walls)
        val first = Battle(Opponents.forLevel(0), seed = 1, introTime = 0f)
        assertFalse(first.canRaiseWall(1))
        assertFalse(first.tryCastWall(1))
        val second = Battle(Opponents.forLevel(1), seed = 1, startBoard = Board.parse(".....", ".....", ".....", ".....", "....."), introTime = 0f)
        assertTrue(second.tryCastWall(1))
    }

    /** A walls lesson in its prepared duel, past the intro, played as the screen plays it. */
    private class WallsDuel(seed: Long = 1) {
        val battle = WallTutorial.battle(seed)
        val lesson = WallTutorial(battle)
        val events = ArrayList<BattleEvent>()
        val hints = LinkedHashSet<String>()

        init {
            while (!battle.started) step()
        }

        fun step() {
            battle.update(0.05f)
            for (e in battle.drainEvents()) {
                events += e
                lesson.onEvent(e)
            }
            lesson.update(0.05f)
            lesson.hint?.let { hints += it }
        }

        /** Until the player can act again and the hand is out. */
        fun settle() {
            do step() while (!battle.over && !(battle.still && !battle.player.isCasting && lesson.pointsAt != null))
        }

        fun grid() = (0 until 5).map { r -> (0 until 3).joinToString("") { Board.code(battle.spells[r, it]).toString() } }

        /** Does what the hand shows. */
        fun followHand() {
            when (lesson.pointsAt) {
                Point.WALL -> assertTrue(battle.tryCastWall(Aim.bestWall(battle)!!))
                Point.REFRESH -> assertTrue(battle.tryRefreshAll())
                else -> Aim.bestCast(battle)!!.let { assertTrue(battle.tryCast(it.row, it.col)) }
            }
            settle()
        }
    }

    @Test
    fun noSpellExplodesAnythingOnLevel2UntilWallsAreUp() {
        val b = WallTutorial.battle(seed = 1)
        assertTrue(b.board.findMatches().isEmpty())
        assertFalse(b.board.copy().applyGravity())
        for (row in 0 until Rules.GRID_ROWS) for (col in 0 until Rules.GRID_COLS) {
            assertFalse("$row $col", Aim.backfires(b.board, row))
            assertEquals("$row $col", 0, Aim.damageOf(b.board.copy(), row, b.spells[row, col]))
        }
    }

    @Test
    fun followingTheHandOnLevel2IsWallsSpellRefreshSpell() {
        for (seed in 1L..40L) {
            val d = WallsDuel(seed)
            assertEquals(WallTutorial.TAP_WALL, d.lesson.hint)
            assertEquals(Point.WALL, d.lesson.pointsAt)
            assertEquals(1, Aim.bestWall(d.battle))
            d.followHand()
            // The walls make one spell strong: 4 fires, then 5 waters as a chain. Two globes are left: the field is cleared.
            assertEquals(Point.SPELL, d.lesson.pointsAt)
            assertEquals(WallTutorial.USE_WALL, d.lesson.hint)
            assertEquals(5, d.battle.globesToClear)
            d.followHand()
            assertEquals("seed $seed", 130 - 70 - 30, d.battle.enemy.hp)
            assertEquals(WallTutorial.REFILL, d.battle.board.describe())
            assertEquals(5, d.battle.globesToClear)
            // Nothing fits now, so the hand is on Refresh all, which brings what finishes the dummy. The hint about the
            // cleared field stays until it has been read, or the refresh begins.
            assertEquals("seed $seed ${d.grid()}", 0, Aim.bestDamage(d.battle))
            assertEquals(Point.REFRESH, d.lesson.pointsAt)
            assertEquals(WallTutorial.CLEARED, d.lesson.hint)
            if (seed % 2 == 0L) {
                repeat((WallTutorial.CLEARED_HINT_TIME / 0.05f).toInt()) { d.step() }
                assertEquals(WallTutorial.TAP_REFRESH, d.lesson.hint)
                assertEquals(Point.REFRESH, d.lesson.pointsAt)
            }
            d.followHand()
            assertTrue(d.lesson.refreshTaught)
            assertEquals(Point.SPELL, d.lesson.pointsAt)
            assertEquals(WallTutorial.FINISH, d.lesson.hint)
            assertFalse(d.lesson.done)
            assertTrue("a chain that clears the field again", Aim.bestDamage(d.battle) >= 100)
            d.followHand()
            assertEquals("seed $seed", Side.PLAYER, d.battle.winner)
            assertTrue(d.lesson.done)
            assertTrue(d.lesson.refreshSeen)
            assertNull(d.lesson.hint)
            assertNull(d.lesson.pointsAt)
            assertEquals(
                listOf(WallTutorial.TAP_WALL, WallTutorial.WATCH_WALL, WallTutorial.USE_WALL, WallTutorial.HOW_THEY_BREAK, WallTutorial.CLEARED, WallTutorial.TAP_REFRESH, WallTutorial.FINISH),
                d.hints.toList(),
            )
        }
    }

    @Test
    fun whicheverWallButtonIsTappedTheNextSpellExplodesALineAndTheHandStillWins() {
        for (column in Rules.WALL_COLUMNS) for (seed in 1L..40L) {
            val d = WallsDuel(seed)
            assertTrue(d.battle.tryCastWall(column))
            d.settle()
            d.followHand()
            assertTrue("column $column", d.battle.enemy.hp <= 130 - 25)
            var moves = 2
            while (!d.battle.over) {
                d.followHand()
                moves++
            }
            assertTrue("column $column seed $seed took $moves", moves <= 10)
            assertTrue(d.events.none { it is BattleEvent.Backfired })
        }
    }

    @Test
    fun aPlayerWhoIgnoresTheHandIsStillLedToTheWin() {
        for (seed in 1L..40L) for (row in 0 until Rules.GRID_ROWS) {
            val d = WallsDuel(seed)
            assertTrue(d.battle.tryCast(row, 0)) // a spell before any walls
            d.settle()
            assertEquals(WallTutorial.Step.TAP_WALL, d.lesson.step)
            var moves = 1
            while (!d.battle.over) {
                d.followHand()
                moves++
            }
            assertEquals(Side.PLAYER, d.battle.winner)
            assertTrue("row $row seed $seed took $moves", moves <= 12)
        }
    }

    @Test
    fun theLessonsRefreshBringsTheSameSpellsAfterACancel() {
        val d = WallsDuel()
        repeat(2) { d.followHand() }
        fun coming() = (0 until 5).flatMap { r -> (0 until 3).map { d.battle.spells.upcoming(r, it) } }
        assertTrue(d.battle.tryRefreshAll())
        repeat(30) { d.step() }
        assertNull(d.lesson.pointsAt)
        val first = coming()
        assertTrue(d.battle.cancelCast())
        repeat(30) { d.step() }
        assertEquals(Point.REFRESH, d.lesson.pointsAt)
        assertFalse(d.lesson.refreshTaught)
        assertTrue(d.battle.tryRefreshAll())
        d.step()
        assertEquals(first, coming())
        // What it brings finishes the dummy.
        d.settle()
        assertTrue(Aim.bestDamage(d.battle) >= d.battle.enemy.hp)
    }

    @Test
    fun cancellingInTheWallsLessonGoesBackAStep() {
        val d = WallsDuel()
        // The bot's walls don't count.
        d.lesson.onEvent(BattleEvent.WallCastStarted(Side.ENEMY, 1))
        assertEquals(WallTutorial.Step.TAP_WALL, d.lesson.step)
        assertTrue(d.battle.tryCastWall(1))
        repeat(30) { d.step() }
        assertEquals(WallTutorial.WATCH_WALL, d.lesson.hint)
        assertNull(d.lesson.pointsAt)
        assertTrue(d.battle.cancelCast())
        d.step()
        assertEquals(Point.WALL, d.lesson.pointsAt)
        d.followHand()
        val before = d.grid()
        assertTrue(d.battle.tryCast(3, 1))
        repeat(30) { d.step() }
        assertEquals(WallTutorial.HOW_THEY_BREAK, d.lesson.hint)
        assertTrue(d.battle.cancelCast())
        d.step()
        assertEquals(WallTutorial.USE_WALL, d.lesson.hint)
        assertEquals(before, d.grid())
    }

    @Test
    fun aPlayerWhoLearnedWallsGetsOnlyTheRefreshLesson() {
        val t = WallTutorial(Battle(Opponents.forLevel(2), seed = 1), walls = false)
        assertEquals(WallTutorial.TAP_REFRESH, t.hint)
        assertEquals(Point.REFRESH, t.pointsAt)
        // The duel ending first leaves Refresh all untaught, but this was its last chance: it isn't shown again.
        t.onEvent(BattleEvent.GameOver(Side.PLAYER))
        assertTrue(t.done)
        assertFalse(t.refreshTaught)
        assertTrue(t.refreshSeen)
    }

    @Test
    fun theRefreshOnlyLessonEndsWithTheRefresh() {
        val t = WallTutorial(Battle(Opponents.forLevel(2), seed = 1), walls = false)
        t.onEvent(BattleEvent.RefreshStarted)
        assertNull(t.pointsAt)
        t.onEvent(BattleEvent.RefreshDone)
        assertTrue(t.done)
        assertNull(t.pointsAt) // no hand in a duel against a mage
        assertTrue(t.refreshSeen)
    }

    @Test
    fun aWallsDuelEndingBeforeARefreshLeavesRefreshAllForTheNextDuel() {
        val t = WallTutorial(WallTutorial.battle())
        assertFalse(t.refreshOnly)
        t.onEvent(BattleEvent.GameOver(Side.PLAYER))
        assertTrue(t.done)
        assertFalse(t.refreshSeen) // the next duel teaches just Refresh all, once
    }
}
