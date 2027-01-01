package com.an0obis.magicduel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BattleTest {
    private val dummy = Opponent("Test dummy", AvatarKind.DUMMY, hp = 100)

    private fun run(b: Battle, seconds: Float) {
        var t = 0f
        while (t < seconds) {
            b.update(0.02f)
            t += 0.02f
        }
    }

    /** How long the player's cast into [lane] takes. */
    private fun playerCast(lane: Int) = Rules.PLAYER_CAST_SCALE * Rules.castTime(Rules.PLAYER_CAST_TIME, lane)

    /** Enough time for the player's shot into [lane] to be cast, fly and fully resolve. */
    private fun shotTime(lane: Int) = playerCast(lane) + Rules.FLIGHT_TIME + 2.5f

    @Test
    fun takingASpellRefreshesItsRowAndColumn() {
        val grid = SpellGrid(Random(1), Element.active(4))
        grid.take(2, 1)
        val gone = (0 until grid.rows).flatMap { r ->
            (0 until grid.cols).filter { c -> !grid.isAvailable(r, c) }.map { c -> Cell(r, c) }
        }
        assertEquals(7, gone.size)
        assertTrue(gone.all { it.row == 2 || it.col == 1 })
        assertEquals(7, grid.refill().size)
        assertTrue((0 until grid.rows).all { r -> (0 until grid.cols).all { c -> grid.isAvailable(r, c) } })
    }

    @Test
    fun newSpellsAreChosenWhenTheCastStartsAndArriveWhenItEnds() {
        val grid = SpellGrid(Random(4), Element.active(4))
        assertNull(grid.upcoming(0, 0))
        grid.take(2, 1)
        val coming = (0 until grid.rows).flatMap { r -> (0 until grid.cols).mapNotNull { c -> grid.upcoming(r, c)?.let { Cell(r, c) to it } } }
        assertEquals(7, coming.size) // row 2 and column 1
        grid.refill()
        coming.forEach { (cell, e) -> assertEquals(e, grid[cell.row, cell.col]) }
        assertNull(grid.upcoming(2, 1))
        // A cancelled cast forgets the chosen spells: the old ones come back.
        val before = grid[0, 0]
        grid.take(0, 0)
        assertTrue(grid.upcoming(0, 0) != null)
        grid.restore()
        assertNull(grid.upcoming(0, 0))
        assertEquals(before, grid[0, 0])
    }

    @Test
    fun castingTakesItsLanesTimeAndBlocksAnotherCast() {
        val b = Battle(dummy, seed = 3, introTime = 0f)
        assertTrue(b.tryCast(0, 0))
        assertFalse(b.tryCast(1, 1))
        run(b, playerCast(0) - 0.1f)
        assertTrue(b.player.isCasting) // the top lane takes the longest
        run(b, 0.15f)
        assertFalse(b.player.isCasting)
        assertEquals(1, b.projectiles.size)
        assertTrue(b.tryCast(1, 1))
    }

    @Test
    fun fastShotsKeepTheTimeFromCastToFieldPerLane() {
        // Before: a 2.7 s cast, then a slow flight of LANE_TIME seconds. Now the cast is longer
        // and the flight short, but a shot still reaches the field at the same moment.
        for (lane in 0 until Rules.ROWS) {
            for (base in listOf(Rules.PLAYER_CAST_TIME, 0.8f, 15f)) {
                assertEquals(base + Rules.LANE_TIME[lane], Rules.castTime(base, lane) + Rules.FLIGHT_TIME, 0.0001f)
            }
            if (lane > 0) assertTrue(Rules.castTime(2.7f, lane) < Rules.castTime(2.7f, lane - 1))
        }
        assertTrue(Rules.FLIGHT_TIME < 0.2f)
    }

    @Test
    fun biggerFieldAndSlowerShotsAreWorkedOutTogether() {
        // The field is 25% larger: 5 cells of 1.25 layout units = 6.25 units. The whole width stays
        // 9.75 units, so each side lane is 1.75 units and a shot flies 1.75 - 0.5 - 0.625 = 0.625
        // units (half a field cell) before it reaches the field.
        val fieldUnits = 5f * Rules.FIELD_CELL_UNITS
        val laneUnits = (9.75f - fieldUnits) / 2f
        val flightUnits = laneUnits - 0.5f - 0.5f * Rules.FIELD_CELL_UNITS
        assertEquals(6.25f, fieldUnits, 0.0001f)
        assertEquals(flightUnits, Rules.FLIGHT_CELLS * Rules.FIELD_CELL_UNITS, 0.0001f)
        // On screen shots are 25% slower than the 9 units a second before, in and out of the field.
        assertEquals(9f * 0.75f, Rules.SHOT_SPEED * Rules.FIELD_CELL_UNITS, 0.0001f)
        assertEquals(flightUnits / Rules.SHOT_SCREEN_SPEED, Rules.FLIGHT_TIME, 0.0001f)
        // So the player's casts (20% quicker than these times) are 7.56 s into lane 1 down to 3.51 s into lane 5.
        assertEquals(7.558f, playerCast(0), 0.001f)
        assertEquals(3.514f, playerCast(4), 0.001f)
    }

    @Test
    fun laneCastTimesSpreadHalfAgainAsWideAsTheOriginalFlights() {
        val original = floatArrayOf(6.0f, 5.16f, 4.32f, 3.47f, 2.63f)
        // Lane 1 vs lane 5: 50% more difference than before, around the same middle lane.
        assertEquals(1.5f * (original[0] - original[4]), Rules.LANE_TIME[0] - Rules.LANE_TIME[4], 0.001f)
        assertEquals(original[2], Rules.LANE_TIME[2], 0.0001f)
        for (lane in 0 until Rules.ROWS) {
            assertEquals(original[2] + 1.5f * (original[lane] - original[2]), Rules.LANE_TIME[lane], 0.001f)
            if (lane > 0) assertTrue(Rules.LANE_TIME[lane] < Rules.LANE_TIME[lane - 1])
        }
        // Even the fastest bot (0.8 s base) still needs a moment to cast into the fastest lane.
        assertTrue(Rules.castTime(0.8f, 4) > 2f)
    }

    @Test
    fun aShotFreezesInPlaceBeforeItFalls() {
        // Lane 2 has one globe at the right edge, held up by a full column; the shot stops next to it,
        // above three empty cells.
        val board = Board.parse(".....", "....F", "....W", "....E", "....A")
        val b = Battle(dummy, seed = 3, startBoard = board, introTime = 0f)
        assertTrue(b.tryCast(1, 0))
        val arrives = playerCast(1) + Rules.FLIGHT_TIME
        val slide = 4f / Rules.SHOT_SPEED // from one cell outside the field to column 3
        run(b, arrives + slide + 0.1f)
        // Landed and freezing where it stopped: nothing has fallen yet.
        assertEquals(Battle.Phase.FREEZE, b.phase)
        assertTrue(b.board[1, 3] != null && !b.board[1, 3]!!.inFlight)
        assertNull(b.board[4, 3])
        run(b, Rules.FREEZE_TIME - 0.2f)
        assertTrue(b.board[1, 3] != null) // still frozen in place
        // Once frozen it falls as a globe to the bottom.
        run(b, 0.2f + Rules.FALL_TIME + 0.1f)
        assertNull(b.board[1, 3])
        assertTrue(b.board[4, 3] != null)
        assertTrue(b.board[4, 3]!!.freeze == 0f)
    }

    @Test
    fun aShotThatStaysPutDoesNotWaitForItsFreeze() {
        // The shot stops on top of a globe: the field settles straight away, as before.
        val board = Board.parse(".....", ".....", ".....", ".....", "....F")
        val b = Battle(dummy, seed = 3, startBoard = board, introTime = 0f)
        assertTrue(b.tryCast(4, 0))
        run(b, playerCast(4) + Rules.FLIGHT_TIME + 4f / Rules.SHOT_SPEED + 0.1f)
        assertEquals(Battle.Phase.IDLE, b.phase)
        assertTrue(b.board[4, 3]!!.freeze > 0f) // still freezing (drawn only)
    }

    @Test
    fun aShotReachesTheFieldRightAfterItsCast() {
        val b = Battle(dummy, seed = 3, introTime = 0f)
        assertTrue(b.tryCast(3, 0))
        val before = playerCast(3) + Rules.FLIGHT_TIME
        run(b, before - 0.1f)
        assertTrue(b.drainEvents().none { it is BattleEvent.Landed })
        run(b, 0.2f + 5f / Rules.SHOT_SPEED)
        assertTrue(b.drainEvents().any { it is BattleEvent.Landed && it.side == Side.PLAYER })
    }

    @Test
    fun cancellingACastFiresNothingAndBringsTheSpellsBack() {
        val b = Battle(dummy, seed = 3, introTime = 0f)
        val before = (0 until b.spells.rows).map { r -> (0 until b.spells.cols).map { c -> b.spells[r, c] } }
        assertFalse(b.cancelCast()) // nothing to cancel yet
        assertTrue(b.tryCast(2, 1))
        run(b, Rules.PLAYER_CAST_TIME / 2)
        assertTrue(b.cancelCast())
        assertFalse(b.player.isCasting)
        val after = (0 until b.spells.rows).map { r -> (0 until b.spells.cols).map { c -> b.spells[r, c] } }
        assertEquals(before, after)
        assertTrue((0 until b.spells.rows).all { r -> (0 until b.spells.cols).all { c -> b.spells.isAvailable(r, c) } })
        val events = b.drainEvents()
        val cancelled = events.filterIsInstance<BattleEvent.CastCancelled>().single()
        assertEquals(7, cancelled.cells.size)
        // Nothing is ever launched, and a new cast can start straight away.
        run(b, Rules.PLAYER_CAST_TIME + 1f)
        assertTrue(b.projectiles.isEmpty())
        assertTrue(b.drainEvents().none { it is BattleEvent.Launched })
        assertTrue(b.tryCast(0, 0))
    }

    /** A battle where your next shot (into the full bottom row) backfires and takes your last HP. */
    private fun downedBattle(): Battle {
        val board = Board.parse(".....", ".....", ".....", ".....", "FWEAF")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        b.player.takeDamage(Rules.PLAYER_HP - Rules.BACKFIRE_DAMAGE)
        b.spells[4, 0] = Element.WATER
        assertTrue(b.tryCast(4, 0))
        val events = runCollecting(b, shotTime(4))
        assertTrue(events.contains(BattleEvent.PlayerDown))
        return b
    }

    @Test
    fun theTestWinEndsTheRoundInYourFavour() {
        val b = Battle(Opponents.forLevel(12), seed = 1, introTime = 0f)
        assertTrue(b.debugWin())
        assertEquals(Side.PLAYER, b.winner)
        assertEquals(0, b.enemy.hp)
        assertTrue(b.drainEvents().contains(BattleEvent.GameOver(Side.PLAYER)))
        assertFalse(b.debugWin()) // only once
        assertFalse(downedBattle().debugWin()) // not while you are down
    }

    @Test
    fun atZeroHpYouGoDownAndTheDuelPauses() {
        val b = downedBattle()
        assertTrue(b.playerDown)
        assertNull(b.winner)
        assertEquals(0, b.player.hp)
        assertFalse(b.tryCast(0, 0))
        assertTrue(b.drainEvents().none { it is BattleEvent.GameOver })
    }

    @Test
    fun whileDownNothingHurtsAndTheBotDoesNotCast() {
        val b = downedBattle()
        b.drainEvents()
        run(b, 30f)
        assertTrue(b.playerDown)
        assertTrue(b.projectiles.isEmpty())
        assertFalse(b.enemy.isCasting)
        assertTrue(b.drainEvents().none { it is BattleEvent.Launched || it is BattleEvent.GameOver })
    }

    @Test
    fun yourShotBecomesYourGlobeAndStartingGlobesBelongToNobody() {
        val board = Board.parse(".....", ".....", ".....", ".....", "W....")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        b.spells[3, 0] = Element.FIRE
        assertTrue(b.tryCast(3, 0))
        run(b, shotTime(3))
        val owners = HashMap<Element, Side?>()
        b.board.forEachGlobe { _, _, g -> owners[g.element] = g.owner }
        assertEquals(Side.PLAYER, owners[Element.FIRE]) // drawn in your element pack
        assertTrue(Element.WATER in owners)
        assertNull(owners[Element.WATER]) // the starting globe keeps the classic look
    }

    @Test
    fun shotIntoFullRowBackfiresOnCaster() {
        val board = Board.parse(".....", ".....", ".....", ".....", "FWEAF")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        b.spells[4, 0] = Element.WATER
        assertTrue(b.tryCast(4, 0))
        run(b, shotTime(4))
        assertEquals(Rules.PLAYER_HP - Rules.BACKFIRE_DAMAGE, b.player.hp)
        assertEquals(dummy.hp, b.enemy.hp)
        assertEquals("FWEAF", board.describe()[4])
    }

    @Test
    fun completingALineDamagesTheOpponent() {
        val board = Board.parse(".....", ".....", ".....", ".....", ".FFWE")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        b.spells[4, 2] = Element.FIRE
        assertTrue(b.tryCast(4, 2))
        run(b, shotTime(4))
        assertEquals(dummy.hp - Rules.matchDamage(3, 1), b.enemy.hp)
        assertEquals(Rules.PLAYER_HP, b.player.hp)
        assertEquals("...WE", board.describe()[4])
    }

    @Test
    fun damageGrowsWithGlobesAndChainStep() {
        assertEquals(15, Rules.matchDamage(3, 1))
        assertEquals(20, Rules.matchDamage(4, 1))
        assertEquals(30, Rules.matchDamage(3, 2))
        assertEquals(60, Rules.matchDamage(4, 3))
    }

    @Test
    fun chainReactionUsesMultiplier() {
        // Water pushes the floor row to "WWWWF": four waters explode, then the two fires
        // above fall next to the last fire and FFF explodes as the second step of the chain.
        val board = Board.parse(".....", ".....", ".....", "..FF.", "W.WWF")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        b.spells[4, 0] = Element.WATER
        assertTrue(b.tryCast(4, 0))
        run(b, shotTime(4))
        assertEquals(dummy.hp - Rules.matchDamage(4, 1) - Rules.matchDamage(3, 2), b.enemy.hp)
        assertEquals(listOf(".....", ".....", ".....", ".....", "....."), board.describe())
    }

    @Test
    fun shotCrossesTheFieldFreezesThenFalls() {
        val board = Board.parse(".....", ".....", ".....", ".....", "FW...")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        b.spells[0, 1] = Element.EARTH
        assertTrue(b.tryCast(0, 1))
        val landed = mutableListOf<BattleEvent.Landed>()
        var t = 0f
        while (t < shotTime(0)) {
            b.update(0.02f)
            t += 0.02f
            landed += b.drainEvents().filterIsInstance<BattleEvent.Landed>()
        }
        // It froze at the far end of lane 1, then fell to the floor.
        assertEquals(listOf(BattleEvent.Landed(Side.PLAYER, Element.EARTH, 0, 4)), landed)
        assertEquals("FW..E", board.describe()[4])
    }

    @Test
    fun enemyShotCrossesAnEmptyFieldToTheLeftEdge() {
        // The bot waits idleTime / 2 (30 s) before its first cast, then 60 s between casts.
        val mage = Opponent("Test mage", AvatarKind.MAGE, hp = 100, castTime = 0.3f, idleTime = 60f, wallChance = 0f)
        val board = Board.parse(".....", ".....", ".....", ".....", ".....")
        val b = Battle(mage, seed = 9, startBoard = board, introTime = 0f)
        val shot = (b.botQueue[0] as Spell).shot
        // Slide across (up to 6 cells), freeze in place, then fall to the bottom row.
        run(b, 30f + Rules.castTime(mage.castTime, shot.lane) + Rules.FLIGHT_TIME + 6f / Rules.SHOT_SPEED + Rules.FREEZE_TIME + 1f)
        assertEquals("${Board.code(shot.element)}....", board.describe()[4])
    }

    @Test
    fun botCastsTheHeadOfItsQueueThenPlansANewShotAtTheTail() {
        val mage = Opponent("Test mage", AvatarKind.MAGE, hp = 100, castTime = 0.5f, idleTime = 0.5f, wallChance = 0f)
        val b = Battle(mage, seed = 5, introTime = 0f)
        assertEquals(Rules.BOT_SEQUENCE_LENGTH, b.botQueue.size)
        var before = b.botQueue.toList()
        var launches = 0
        var t = 0f
        while (launches < 7 && t < 80f) {
            b.update(0.02f)
            t += 0.02f
            for (e in b.drainEvents()) {
                if (e !is BattleEvent.Launched || e.side != Side.ENEMY) continue
                assertEquals(before.first(), Spell(e.element, e.lane))
                val now = b.botQueue.toList()
                assertEquals(Rules.BOT_SEQUENCE_LENGTH, now.size)
                assertEquals(before.drop(1), now.dropLast(1))
                before = now
                launches++
            }
        }
        assertEquals(7, launches)
    }

    @Test
    fun botPlanIsRandomNotARepeatingLoop() {
        val mage = Opponent("Test mage", AvatarKind.MAGE, hp = 100, castTime = 0.2f, idleTime = 0.2f, wallChance = 0f)
        // Everything the bot plans: its first queue, then the shot added at the tail after each cast.
        val plans = (1L..40L).map { seed ->
            val b = Battle(mage, seed = seed, introTime = 0f)
            val fired = b.botQueue.toMutableList()
            var t = 0f
            while (fired.size < 20 && t < 200f && !b.playerDown) {
                b.update(0.02f)
                t += 0.02f
                if (b.drainEvents().any { it is BattleEvent.Launched && it.side == Side.ENEMY }) fired += b.botQueue.last()
            }
            fired
        }.filter { it.size >= 20 } // (In the others the idle player went down before 20 shots.)
        assertTrue("${plans.size} duels", plans.size >= 5)
        // A 5-shot loop would repeat exactly every 5 shots.
        for (fired in plans) assertTrue((5 until 20).any { fired[it] != fired[it - 5] })
    }

    @Test
    fun botShotIntoFullRowPushesAGlobeOutAtThePlayer() {
        // A field full but for its top left corner (a completely full one loses you the duel): the bot's shot into
        // another row still pushes it one cell toward the player, and the globe pushed off the left edge hits the
        // player. The bot never backfires.
        // The bot waits idleTime / 2 (20 s) before its first cast, then 40 s between casts.
        val mage = Opponent("Test mage", AvatarKind.MAGE, hp = 100, castTime = 0.3f, idleTime = 40f, wallChance = 0f)
        fun field() = Board.parse(".WEAF", "EAFWE", "FWEAF", "EAFWE", "FWEAF")
        val seed = (1L..100L).first { (Battle(mage, seed = it, startBoard = field(), introTime = 0f).botQueue[0] as Spell).shot.lane != 0 }
        val full = field()
        val b = Battle(mage, seed = seed, startBoard = full, introTime = 0f)
        val shot = (b.botQueue[0] as Spell).shot
        val events = mutableListOf<BattleEvent>()
        var t = 0f
        while (t < 20f + Rules.castTime(mage.castTime, shot.lane) + Rules.FLIGHT_TIME + 2f) {
            b.update(0.02f)
            t += 0.02f
            events += b.drainEvents()
        }
        assertEquals(1, events.count { it == BattleEvent.PushedOut(Side.ENEMY, shot.lane) })
        assertEquals(1, events.count { it is BattleEvent.PushOutHit && it.target == Side.PLAYER && it.damage == Rules.PUSH_OUT_DAMAGE })
        assertTrue(events.none { it is BattleEvent.Backfired || it is BattleEvent.BackfireHit })
        assertEquals(100, b.enemy.hp)
        assertTrue(b.player.hp <= Rules.PLAYER_HP - Rules.PUSH_OUT_DAMAGE)
    }

    @Test
    fun dummyNeverFires() {
        val b = Battle(dummy, seed = 2, introTime = 0f)
        run(b, 20f)
        assertTrue(b.projectiles.none { it.owner == Side.ENEMY })
        assertFalse(b.enemy.isCasting)
    }

    // ---------------------------------------------------------------- walls

    private fun runCollecting(b: Battle, seconds: Float): List<BattleEvent> {
        val events = mutableListOf<BattleEvent>()
        var t = 0f
        while (t < seconds) {
            b.update(0.02f)
            t += 0.02f
            events += b.drainEvents()
        }
        return events
    }

    @Test
    fun aWallCastTakesLongerThanAnySpellAndRaisesWallsInItsColumn() {
        val board = Board.parse(".....", ".....", ".....", "..F..", "..W..")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        assertTrue(b.tryCastWall(2))
        assertFalse(b.tryCast(4, 0)) // one cast at a time
        val wallTime = b.player.castTime
        assertTrue((0 until Rules.ROWS).all { wallTime > playerCast(it) + 1.5f })
        val events = runCollecting(b, wallTime + 0.1f)
        assertEquals(listOf("..#..", "..#..", "..#..", "..F..", "..W.."), board.describe())
        assertTrue(events.contains(BattleEvent.WallsRaised(Side.PLAYER, 2, listOf(Cell(0, 2), Cell(1, 2), Cell(2, 2)))))
        assertFalse(b.player.isCasting)
    }

    @Test
    fun wallsCanOnlyBeCastIntoAColumnWhoseTopCellIsFree() {
        val board = Board.parse(".F...", ".W#..", ".E#..", ".A#..", ".F#..")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        assertFalse(b.canRaiseWall(1)) // a globe sits right below the button
        assertFalse(b.tryCastWall(1))
        assertTrue(b.canRaiseWall(2)) // walls below, but the top cell is free
        assertTrue(b.tryCastWall(2))
        run(b, b.player.castTime + 0.1f)
        assertEquals(".F#..", board.describe()[0])
        assertFalse(b.canRaiseWall(2)) // now full: its button is disabled
    }

    @Test
    fun wallsCanOnlyBeCastIntoTheMiddleColumns() {
        val board = Board.parse(".....", ".....", ".....", ".....", ".....")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        assertEquals(listOf(1, 2, 3), Rules.WALL_COLUMNS.toList())
        assertFalse(b.canRaiseWall(0))
        assertFalse(b.canRaiseWall(4))
        assertFalse(b.tryCastWall(0))
        assertFalse(b.tryCastWall(4))
        assertTrue((1..3).all { b.canRaiseWall(it) })
        // Bots plan walls only there too.
        val mage = Opponent("Wall mage", AvatarKind.MAGE, hp = 100, wallChance = 1f)
        repeat(20) { seed ->
            assertTrue(Battle(mage, seed = seed.toLong()).botQueue.all { (it as WallSpell).column in Rules.WALL_COLUMNS })
        }
    }

    @Test
    fun theBotMovesAPlannedWallOutOfABlockedColumn() {
        val mage = Opponent("Wall mage", AvatarKind.MAGE, hp = 100, castTime = 0.4f, idleTime = 0.4f, wallChance = 1f)
        // Every column but the middle one is blocked at the top.
        val board = Board.parse("FW.EA", "WE.AF", "EA.FW", "AF.WE", "FW.EA")
        val b = Battle(mage, seed = 3, startBoard = board, introTime = 0f)
        val events = runCollecting(b, 1f)
        assertTrue(events.contains(BattleEvent.WallCastStarted(Side.ENEMY, 2)))
        assertTrue(events.none { it is BattleEvent.WallCastStarted && it.column != 2 })
    }

    @Test
    fun theBotDropsAWallCastWhoseColumnFillsUpAndMovesOn() {
        val mage = Opponent("Wall mage", AvatarKind.MAGE, hp = 100, castTime = 0.4f, idleTime = 30f, wallChance = 1f)
        val board = Board.parse(".....", ".....", ".....", ".....", ".....")
        val b = Battle(mage, seed = 3, startBoard = board, introTime = 0f)
        // The bot starts its first wall after idleTime / 2.
        val started = runCollecting(b, 15.1f).filterIsInstance<BattleEvent.WallCastStarted>().single()
        val column = started.column
        val next = b.botQueue[1]
        // Meanwhile walls fill that column (as if you got there first).
        board.raiseWalls(column)
        val events = runCollecting(b, 0.1f)
        assertTrue(events.contains(BattleEvent.WallCastCancelled(Side.ENEMY, column)))
        // Straight on to the next move, without waiting: a wall, into a free column.
        val again = events.filterIsInstance<BattleEvent.WallCastStarted>().single()
        assertTrue(again.column != column)
        assertTrue(b.enemy.isCasting)
        assertEquals(Rules.BOT_SEQUENCE_LENGTH, b.botQueue.size)
        assertEquals(if (next is WallSpell && next.column != column) next else b.botQueue[0], b.botQueue[0])
        assertTrue(board.describe().all { row -> row.count { it == '#' } == 1 })
    }

    @Test
    fun youCannotCastWallsIntoTheColumnTheBotIsWalling() {
        val mage = Opponent("Wall mage", AvatarKind.MAGE, hp = 100, castTime = 0.4f, idleTime = 30f, wallChance = 1f)
        val board = Board.parse(".....", ".....", ".....", ".....", ".....")
        val b = Battle(mage, seed = 3, startBoard = board, introTime = 0f)
        val column = runCollecting(b, 15.1f).filterIsInstance<BattleEvent.WallCastStarted>().single().column
        assertTrue(b.canRaiseWall(column))
        assertFalse(b.canPlayerCastWall(column))
        assertFalse(b.tryCastWall(column))
        // Any other free column is fine.
        val other = Rules.WALL_COLUMNS.first { it != column }
        assertTrue(b.tryCastWall(other))
    }

    @Test
    fun cancellingAWallCastRaisesNothing() {
        val board = Board.parse(".....", ".....", ".....", ".....", ".....")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        assertTrue(b.tryCastWall(1))
        run(b, Rules.CANCEL_DELAY + 0.1f)
        assertTrue(b.cancelCast())
        run(b, 3f)
        assertTrue(board.describe().none { '#' in it })
    }

    @Test
    fun aShotBreaksTheWallItReachesAndStopsThere() {
        val board = Board.parse(".....", ".....", ".....", ".....", "..#.E")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        b.spells[4, 0] = Element.WATER
        assertTrue(b.tryCast(4, 0))
        val events = runCollecting(b, shotTime(4))
        assertEquals("..W.E", board.describe()[4])
        assertFalse(board.isWall(4, 2))
        assertTrue(events.contains(BattleEvent.WallsBroken(listOf(Cell(4, 2)), byShot = true)))
    }

    @Test
    fun yourShotPushesThroughAWallLikeTheBots() {
        // The stretch in front of the wall is full: instead of backfiring, your shot pushes the globes
        // one cell and the front one breaks into the wall's cell, as a bot's shot does.
        val board = Board.parse(".....", ".....", ".....", ".....", "FW#..")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        b.spells[4, 0] = Element.EARTH
        assertTrue(b.tryCast(4, 0))
        val events = runCollecting(b, shotTime(4))
        assertTrue(events.none { it is BattleEvent.Backfired || it is BattleEvent.BackfireHit })
        assertTrue(events.contains(BattleEvent.WallsBroken(listOf(Cell(4, 2)), byShot = true)))
        assertEquals(Rules.PLAYER_HP, b.player.hp)
        assertEquals("EFW..", board.describe()[4])
    }

    @Test
    fun yourShotStillBouncesOffAFullRowWithoutWalls() {
        val board = Board.parse(".....", ".....", ".....", ".....", "FWAFW")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        b.spells[4, 0] = Element.EARTH
        assertTrue(b.tryCast(4, 0))
        run(b, shotTime(4))
        assertEquals(Rules.PLAYER_HP - Rules.BACKFIRE_DAMAGE, b.player.hp)
        assertEquals("FWAFW", board.describe()[4])
    }

    @Test
    fun aBotShotPushesThroughTheFirstWallOfAFullRow() {
        // Every row is full, with a wall in the middle: whichever lane the bot picks, the stretch in
        // front of the wall (from the right) is full.
        val board = Board.parse("EA#WF", "WF#EA", "EA#WF", "WF#EA", "EA#WF")
        val mage = Opponent("Test mage", AvatarKind.MAGE, hp = 100, castTime = 0.3f, idleTime = 40f, wallChance = 0f)
        val b = Battle(mage, seed = 4, startBoard = board, introTime = 0f)
        val lane = (b.botQueue[0] as Spell).shot.lane
        val before = board.describe()[lane]
        val events = runCollecting(b, 20f + Rules.castTime(mage.castTime, lane) + Rules.FLIGHT_TIME + 0.5f)
        // No backfire: the push broke the wall and the front globe moved into its cell.
        assertTrue(events.none { it is BattleEvent.Backfired || it is BattleEvent.BackfireHit })
        assertTrue(events.contains(BattleEvent.WallsBroken(listOf(Cell(lane, 2)), byShot = true)))
        assertFalse(board.isWall(lane, 2))
        assertEquals(100, b.enemy.hp)
        assertEquals(before.substring(0, 2) + before.substring(3, 5), board.describe()[lane].substring(0, 4))
        // That leaves the field full (globes everywhere), which loses you the duel.
        assertTrue(events.contains(BattleEvent.FieldFull))
        assertTrue(b.playerDown)
    }

    @Test
    fun anExplosionBreaksTheWallBesideIt() {
        // F into ".FF#." packs against the wall: FFF explodes and breaks the wall next to it.
        val board = Board.parse(".....", ".....", ".....", "...E.", ".FF#.")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        b.spells[4, 0] = Element.FIRE
        assertTrue(b.tryCast(4, 0))
        val events = runCollecting(b, shotTime(4))
        assertEquals(dummy.hp - Rules.matchDamage(3, 1), b.enemy.hp)
        assertTrue(events.contains(BattleEvent.WallsBroken(listOf(Cell(4, 3)), byShot = false)))
        // The earth globe that stood on the wall fell into its place.
        assertEquals(listOf(".....", ".....", ".....", ".....", "...E."), board.describe())
    }

    @Test
    fun aWallFallsIntoTheGapAPushLeavesBelowIt() {
        // F into "F.F.." pushes both globes to the far end: the wall above the first one drops into
        // the bottom-left cell, the three fires explode and the wall (not next to them) survives.
        val board = Board.parse(".....", ".....", ".....", "#....", "F.F..")
        val b = Battle(dummy, seed = 1, startBoard = board, introTime = 0f)
        b.spells[4, 0] = Element.FIRE
        assertTrue(b.tryCast(4, 0))
        run(b, shotTime(4))
        assertEquals(dummy.hp - Rules.matchDamage(3, 1), b.enemy.hp)
        assertEquals(listOf(".....", ".....", ".....", ".....", "#...."), board.describe())
    }

    @Test
    fun theBotConjuresWallsToo() {
        val mage = Opponent("Wall mage", AvatarKind.MAGE, hp = 100, castTime = 0.4f, idleTime = 0.4f, wallChance = 1f)
        val board = Board.parse(".....", ".....", ".....", ".....", ".....")
        val b = Battle(mage, seed = 3, startBoard = board, introTime = 0f)
        assertTrue(b.botQueue.all { it is WallSpell })
        val column = (b.botQueue[0] as WallSpell).column
        val events = runCollecting(b, 0.3f + Rules.wallCastTime(mage.castTime) + 0.3f)
        assertTrue(events.contains(BattleEvent.WallCastStarted(Side.ENEMY, column)))
        assertTrue(events.any { it is BattleEvent.WallsRaised && it.side == Side.ENEMY && it.column == column && it.cells.size == 5 })
        assertTrue(board.describe().all { it[column] == '#' })
    }

    // ---------------------------------------------------------------- the cleared field

    /** A mage who hardly ever casts, so that only your shots matter. */
    private fun sleepyMage(hp: Int = 100) = Opponent("Test mage", AvatarKind.MAGE, hp = hp, idleTime = 1000f, wallChance = 0f)

    /** Your fire into the bottom lane, played until everything has come to rest. */
    private fun fireBelow(b: Battle): List<BattleEvent> {
        b.spells[4, 0] = Element.FIRE
        assertTrue(b.tryCast(4, 0))
        return runCollecting(b, shotTime(4) + Rules.CLEAR_TIME + Rules.REFILL_FALL_TIME)
    }

    @Test
    fun clearingTheFieldHitsTheOpponentAndBringsNewGlobes() {
        for (seed in 1L..40L) {
            val board = Board.parse(".....", ".....", ".....", ".....", "...FF")
            val b = Battle(sleepyMage(), seed = seed, startBoard = board, introTime = 0f)
            val events = fireBelow(b)
            assertEquals(
                listOf(BattleEvent.FieldCleared(Side.PLAYER, Rules.CLEAR_DAMAGE, emptyList(), emptyList(), emptyList())),
                events.filterIsInstance<BattleEvent.FieldCleared>(),
            )
            assertEquals(1, events.count { it == BattleEvent.FieldRefilled })
            assertEquals(100 - Rules.matchDamage(3, 1) - 30, b.enemy.hp)
            assertEquals(Rules.PLAYER_HP, b.player.hp)
            // As at the start of a duel: 1 to 3 globes in every column, at rest, and nothing explodes by itself; but never few.
            assertTrue(board.globeCount in Rules.REFILL_GLOBES..15)
            for (c in 0 until board.cols) assertTrue((0 until board.rows).count { !board.isEmpty(it, c) } in 1..3)
            assertFalse(board.applyGravity())
            assertTrue(board.findMatches().isEmpty())
            assertTrue(b.still)
            board.forEachGlobe { r, c, g -> assertEquals(r.toFloat() to c.toFloat(), g.drawRow to g.drawCol) }
        }
    }

    @Test
    fun aFewGlobesThatAreLeftFlyAtTheOpponentToo() {
        // The three fires explode, and what stood on them comes down: four globes, too few.
        val four = Board.parse(".....", ".....", "...AW", "...WE", "...FF")
        val b = Battle(sleepyMage(), seed = 1, startBoard = four, introTime = 0f)
        val cleared = fireBelow(b).filterIsInstance<BattleEvent.FieldCleared>().single()
        assertEquals(listOf(Cell(3, 3), Cell(3, 4), Cell(4, 3), Cell(4, 4)), cleared.globes)
        assertEquals(listOf(Element.AIR, Element.WATER, Element.WATER, Element.EARTH), cleared.elements)
        assertEquals(100 - Rules.matchDamage(3, 1) - 30, b.enemy.hp)
        assertTrue(four.globeCount >= Rules.REFILL_GLOBES)

        // Five are too few as well, six are not.
        for ((top, left) in listOf("...E." to 5, "...EA" to 6)) {
            val board = Board.parse(".....", top, "...AW", "...WE", "...FF")
            val duel = Battle(sleepyMage(), seed = 1, startBoard = board, introTime = 0f)
            val events = fireBelow(duel)
            assertEquals("$left left", if (left == 5) 1 else 0, events.count { it is BattleEvent.FieldCleared })
            assertEquals("$left left", if (left == 5) 55 else 85, duel.enemy.hp)
            if (left == 6) assertEquals(listOf(".....", ".....", "...EA", "...AW", "...WE"), board.describe())
        }
    }

    @Test
    fun theCounterSaysHowManyGlobesMustStillGo() {
        val board = Board.parse(".....", "...EA", "...AW", "...WE", "...FF")
        val b = Battle(sleepyMage(), seed = 1, startBoard = board, introTime = 0f)
        assertEquals(3, b.globesToClear)
        fireBelow(b)
        assertEquals("three fires went, your shot came: six are left", 1, b.globesToClear)
        assertEquals(0, Battle(sleepyMage(), startBoard = Board.parse(".....", ".....", ".....", ".....", "...WE")).globesToClear)
        // Nothing to count where the field isn't refilled.
        assertNull(Battle(dummy, seed = 1).globesToClear)
        assertNull(Battle(Pvp.opponent("Other"), seed = 1, pvp = PvpSetup(Side.PLAYER, 1, 2)).globesToClear)
        // No level starts with too few globes.
        for (seed in 0L..500L) assertTrue(Battle(Opponents.forLevel(2), seed = seed).globesToClear!! >= Rules.REFILL_GLOBES - Rules.FEW_GLOBES)
    }

    @Test
    fun theNextFieldCanBeKnownBeforehand() {
        val first = listOf(".....", ".....", ".....", "..W..", "EEFWA")
        val board = Board.parse(".....", ".....", ".....", ".....", "...FF")
        val b = Battle(sleepyMage(), seed = 3, startBoard = board, introTime = 0f, firstRefill = first)
        assertEquals(first, b.nextField().describe())
        fireBelow(b)
        assertEquals(first, board.describe())
        // The one after that is random, and stays the same however often it is asked for.
        val second = b.nextField().describe()
        assertEquals(second, b.nextField().describe())
        assertTrue(b.nextField().globeCount >= Rules.REFILL_GLOBES)
        assertEquals("asking changes nothing", first, board.describe())
    }

    @Test
    fun onlyAnExplosionClearsTheField() {
        // Two globes and a shot that explodes nothing: however few there are, nothing happens.
        val board = Board.parse(".....", ".....", ".....", ".....", "...WE")
        val b = Battle(sleepyMage(), seed = 1, startBoard = board, introTime = 0f)
        assertTrue(fireBelow(b).none { it is BattleEvent.FieldCleared })
        assertEquals("..FWE", board.describe()[4])
        assertEquals(100, b.enemy.hp)
    }

    @Test
    fun aShotThatComesWhileTheFieldIsEmptyWaitsForTheNewGlobes() {
        val board = Board.parse(".....", ".....", ".....", ".....", "...FF")
        val b = Battle(sleepyMage(), seed = 5, startBoard = board, introTime = 0f)
        b.spells[4, 0] = Element.FIRE
        assertTrue(b.tryCast(4, 0))
        while (b.phase != Battle.Phase.CLEARED) b.update(0.02f)
        assertTrue(board.isClear())
        assertFalse(b.still)
        val events = runCollecting(b, Rules.CLEAR_TIME - 0.1f)
        assertTrue(board.isClear())
        assertTrue(events.none { it == BattleEvent.FieldRefilled })
        run(b, 0.2f)
        assertFalse(board.isClear())
        board.forEachGlobe { r, _, g -> assertTrue("it is still falling", g.drawRow < r) }
    }

    @Test
    fun theOpponentCanClearTheFieldTooAndAScriptSaysWhatFallsIn() {
        // Whichever of these fields there is, his fire from the right completes the three and leaves nothing.
        val first = listOf(".....", ".....", ".....", ".....", "FF...")
        val second = listOf(".....", ".....", ".....", ".....", "...FF")
        val script = DuelScript({ _, _, _ -> Element.WATER }, listOf(Spell(Element.FIRE, 4)), listOf(first, second))
        val mage = Opponent("Test mage", AvatarKind.MAGE, hp = 100, castTime = 0.3f, idleTime = 6f, wallChance = 0f)
        val b = Battle(mage, startBoard = Board.parse(*second.toTypedArray()), introTime = 0f, script = script)
        val fields = ArrayList<List<String>>()
        var t = 0f
        while (t < 60f && !b.playerDown) {
            b.update(0.02f)
            t += 0.02f
            for (e in b.drainEvents()) if (e == BattleEvent.FieldRefilled) fields += b.board.describe() else if (e is BattleEvent.FieldCleared) assertEquals(Side.ENEMY, e.by)
        }
        assertEquals("then you are down: 3 × 45", listOf(first, second), fields)
        assertTrue(b.playerDown)
        assertEquals(100, b.enemy.hp)
    }

    @Test
    fun theHitForTheClearedFieldCanWin() {
        val board = Board.parse(".....", ".....", ".....", ".....", "...FF")
        val b = Battle(sleepyMage(hp = 40), seed = 1, startBoard = board, introTime = 0f)
        val events = fireBelow(b)
        assertEquals(Side.PLAYER, b.winner)
        assertEquals(1, events.count { it is BattleEvent.FieldCleared })
        assertTrue("nothing new falls in after the end", events.none { it == BattleEvent.FieldRefilled } && board.isClear())
    }

    @Test
    fun wallsThatAreLeftGoToo() {
        val board = Board.parse(".....", ".....", ".....", "#....", "F.F..")
        val b = Battle(sleepyMage(), seed = 1, startBoard = board, introTime = 0f)
        val cleared = fireBelow(b).filterIsInstance<BattleEvent.FieldCleared>().single()
        assertEquals(listOf(Cell(4, 0)), cleared.walls)
        assertEquals(100 - Rules.matchDamage(3, 1) - 30, b.enemy.hp)
        assertTrue(board.describe().none { '#' in it })
        assertTrue(board.globeCount >= Rules.REFILL_GLOBES)
    }

    @Test
    fun aFullFieldLosesTheDuelAgainstABot() {
        // Your fire fills the last cell and makes no line: the field is full, so you lose at once, as at 0 HP.
        for (opponent in listOf(sleepyMage(), dummy)) {
            val board = Board.parse("AAWWA", "AAWWA", "EEFFE", "EEFFE", ".AWWA")
            val b = Battle(opponent, seed = 1, startBoard = board, introTime = 0f)
            assertTrue(b.fullFieldLoses)
            val events = fireBelow(b)
            assertEquals(listOf(BattleEvent.FieldFull, BattleEvent.PlayerDown), events.filter { it == BattleEvent.FieldFull || it == BattleEvent.PlayerDown })
            assertTrue(b.playerDown)
            assertEquals(0, b.player.hp)
            assertEquals(opponent.hp, b.enemy.hp)
            assertEquals("FAWWA", board.describe()[4])
        }
        // Online a full field is a draw instead (PvpTest).
        assertFalse(Battle(Pvp.opponent("Other"), seed = 1, pvp = PvpSetup(Side.PLAYER, 1, 2)).fullFieldLoses)
    }

    @Test
    fun leavingABotDuelThatIsOnLosesIt() {
        val b = Battle(sleepyMage(), seed = 1, introTime = 0.5f)
        assertFalse("not yet: the intro is still on", b.inProgress)
        run(b, 0.6f)
        assertTrue(b.inProgress)
        assertTrue(b.forfeit())
        assertTrue(b.playerDown)
        assertEquals(0, b.player.hp)
        assertTrue(b.drainEvents().contains(BattleEvent.PlayerDown))
        assertFalse(b.inProgress)
        assertFalse("once is enough", b.forfeit())
        // Online there is no forfeit: leaving there is giving up.
        val online = Battle(Pvp.opponent("Other"), seed = 1, pvp = PvpSetup(Side.PLAYER, 1, 2), introTime = 0f)
        assertFalse(online.inProgress)
        assertFalse(online.forfeit())
    }

    @Test
    fun aFieldWithAnEmptyCellLeftLosesNothing() {
        // Your fire stops against the water in the top row; the corner beside it stays empty.
        val board = Board.parse("..WWA", "AAWWA", "EEFFE", "EEFFE", "AAWWA")
        val b = Battle(sleepyMage(), seed = 1, startBoard = board, introTime = 0f)
        b.spells[0, 0] = Element.FIRE
        assertTrue(b.tryCast(0, 0))
        val events = runCollecting(b, shotTime(0) + 1f)
        assertTrue(events.none { it == BattleEvent.FieldFull || it == BattleEvent.PlayerDown })
        assertEquals(".FWWA", board.describe()[0])
        assertEquals(Rules.PLAYER_HP, b.player.hp)
    }

    @Test
    fun theRuleIsNotForTheFirstLevelAndOnlineDuels() {
        for (pvp in listOf(null, PvpSetup(Side.PLAYER, 1, 2))) {
            val board = Board.parse(".....", ".....", ".....", ".....", "...FF")
            val b = Battle(if (pvp == null) dummy else Pvp.opponent("Other"), seed = 1, startBoard = board, introTime = 0f, pvp = pvp)
            assertFalse(b.clearHits)
            val events = fireBelow(b)
            assertTrue(events.none { it is BattleEvent.FieldCleared || it == BattleEvent.FieldRefilled })
            assertEquals(100 - Rules.matchDamage(3, 1), b.enemy.hp)
            assertTrue(board.isClear())
        }
        assertFalse(Battle(Opponents.forLevel(0)).clearHits)
        assertTrue((1..60).all { Battle(Opponents.forLevel(it)).clearHits })
    }

    @Test
    fun aBotsCastsTakeALittleLess() {
        // Level 20, then level 3, whose opponent is 15% quicker still.
        for ((level, share) in listOf(19 to 0.935f, 2 to 0.85f * 0.935f)) {
            val b = Battle(Opponents.forLevel(level), seed = 1)
            val base = b.opponent.castTime
            for (lane in 0 until Rules.ROWS) assertEquals(share * Rules.castTime(base, lane), b.enemy.castTimeOf(Spell(Element.FIRE, lane)), 1e-4f)
            assertEquals(share * Rules.wallCastTime(base), b.enemy.castTimeOf(WallSpell(2)), 1e-4f)
        }
    }

    // ---------------------------------------------------------------- refresh all and cancelling

    private fun grid(b: Battle) = (0 until b.spells.rows).map { r -> (0 until b.spells.cols).map { c -> b.spells[r, c] } }
    private fun upcoming(b: Battle) = (0 until b.spells.rows).map { r -> (0 until b.spells.cols).map { c -> b.spells.upcoming(r, c) } }

    @Test
    fun aCastCanOnlyBeCancelledAfterASecond() {
        val b = Battle(dummy, seed = 3, introTime = 0f)
        assertTrue(b.tryCast(4, 0))
        run(b, Rules.CANCEL_DELAY - 0.1f)
        assertFalse(b.cancelCast())
        assertTrue(b.player.isCasting)
        run(b, 0.2f)
        assertTrue(b.cancelCast())
    }

    @Test
    fun refreshAllTakesTheQuickestSpellsTimeAndReplacesEverySpell() {
        val b = Battle(dummy, seed = 5, introTime = 0f)
        assertTrue(b.tryRefreshAll())
        assertEquals(b.player.shortestCastTime, b.player.castTime, 1e-4f)
        // Every spell dissolves and its replacement is already chosen; nothing can be cast meanwhile.
        val plan = upcoming(b)
        assertTrue(plan.flatten().all { it != null })
        assertFalse(b.tryCast(0, 0))
        assertFalse(b.tryRefreshAll())
        run(b, b.player.shortestCastTime + 0.1f)
        assertFalse(b.player.isCasting)
        assertEquals(plan, grid(b))
        val events = b.drainEvents()
        assertEquals(15, events.filterIsInstance<BattleEvent.SpellsRefilled>().single().cells.size)
        assertTrue(events.contains(BattleEvent.RefreshDone))
        assertTrue(b.projectiles.isEmpty()) // nothing is fired
    }

    @Test
    fun aCancelledRefreshBringsTheSameSpellsNextTimeAndRestsASecond() {
        val b = Battle(dummy, seed = 7, introTime = 0f)
        val before = grid(b)
        assertTrue(b.tryRefreshAll())
        val plan = upcoming(b)
        run(b, Rules.CANCEL_DELAY + 0.1f)
        assertTrue(b.cancelCast())
        assertEquals(before, grid(b)) // the old spells are back
        assertEquals(15, b.drainEvents().filterIsInstance<BattleEvent.RefreshCancelled>().single().cells.size)
        // It rests for a moment, but other spells can be cast at once.
        assertTrue(b.refreshResting)
        assertFalse(b.tryRefreshAll())
        run(b, Rules.REFRESH_REST + 0.05f)
        assertTrue(b.canRefreshAll())
        assertTrue(b.tryRefreshAll())
        assertEquals(plan, upcoming(b))
        run(b, b.player.shortestCastTime + 0.1f)
        assertEquals(plan, grid(b))
    }

    @Test
    fun refreshAllUnlocksWithTheWalls() {
        val first = Battle(Opponents.forLevel(0), seed = 1, introTime = 0f)
        assertFalse(first.refreshUnlocked)
        assertFalse(first.tryRefreshAll())
        val second = Battle(Opponents.forLevel(1), seed = 1, introTime = 0f)
        assertTrue(second.refreshUnlocked)
        assertTrue(second.tryRefreshAll())
    }
}
