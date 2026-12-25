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
        assertTrue(t.pointsAtBestCast)
        t.onEvent(BattleEvent.CastStarted(Side.PLAYER, Element.FIRE, 2))
        t.onEvent(BattleEvent.Landed(Side.PLAYER, Element.FIRE, 2, 4))
        t.onEvent(explosion())
        t.update(Tutorial.LINE_HINT_TIME + 0.1f)
        t.update(Tutorial.DAMAGE_HINT_TIME + 0.1f)
        assertTrue(t.done)
        assertTrue(t.pointsAtBestCast)
        t.onEvent(BattleEvent.GameOver(Side.PLAYER))
        assertFalse(t.pointsAtBestCast)
        assertFalse(WallTutorial().pointsAtBestCast)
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

    @Test
    fun theWallsLessonFollowsTheFirstWallCast() {
        val t = WallTutorial()
        assertEquals(WallTutorial.TAP_WALL, t.hint)
        assertTrue(t.pointsAtWalls)
        // Spells and the bot's walls don't count.
        t.onEvent(BattleEvent.CastStarted(Side.PLAYER, Element.FIRE, 2))
        t.onEvent(BattleEvent.WallCastStarted(Side.ENEMY, 1))
        assertEquals(WallTutorial.TAP_WALL, t.hint)
        t.onEvent(BattleEvent.WallCastStarted(Side.PLAYER, 3))
        assertFalse(t.pointsAtWalls)
        // Cancelling goes back to the first hint.
        t.onEvent(BattleEvent.WallCastCancelled(Side.PLAYER, 3))
        assertTrue(t.pointsAtWalls)
        t.onEvent(BattleEvent.WallCastStarted(Side.PLAYER, 3))
        t.onEvent(BattleEvent.WallsRaised(Side.PLAYER, 3, listOf(Cell(0, 3))))
        assertEquals(WallTutorial.HOW_THEY_BREAK, t.hint)
        assertFalse(t.done)
        // Then Refresh all, which unlocks with the walls.
        t.update(WallTutorial.HOW_THEY_BREAK_TIME + 0.1f)
        assertEquals(WallTutorial.TAP_REFRESH, t.hint)
        assertTrue(t.pointsAtRefresh)
        t.onEvent(BattleEvent.RefreshStarted)
        assertFalse(t.pointsAtRefresh)
        t.onEvent(BattleEvent.RefreshCancelled(emptyList()))
        assertTrue(t.pointsAtRefresh)
        t.onEvent(BattleEvent.RefreshStarted)
        assertFalse(t.done)
        assertFalse(t.refreshTaught)
        t.onEvent(BattleEvent.RefreshDone)
        assertTrue(t.done)
        assertTrue(t.refreshTaught)
        assertNull(t.hint)
    }

    @Test
    fun aPlayerWhoLearnedWallsGetsOnlyTheRefreshLesson() {
        val t = WallTutorial(walls = false)
        assertEquals(WallTutorial.TAP_REFRESH, t.hint)
        assertFalse(t.pointsAtWalls)
        // The duel ending first leaves Refresh all untaught, but this was its last chance: it isn't shown again.
        t.onEvent(BattleEvent.GameOver(Side.PLAYER))
        assertTrue(t.done)
        assertFalse(t.refreshTaught)
        assertTrue(t.refreshSeen)
    }

    @Test
    fun aWallsDuelEndingBeforeARefreshLeavesRefreshAllForTheNextDuel() {
        val t = WallTutorial()
        assertFalse(t.refreshOnly)
        t.onEvent(BattleEvent.GameOver(Side.PLAYER))
        assertTrue(t.done)
        assertFalse(t.refreshSeen) // the next duel teaches just Refresh all, once
    }
}
