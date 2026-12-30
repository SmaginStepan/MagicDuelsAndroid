package com.an0obis.magicduel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class OpponentsTest {

    @Test
    fun ladderStartsWithTwoDummiesThatNeverFire() {
        assertFalse(Opponents.forLevel(0).fires)
        assertFalse(Opponents.forLevel(1).fires)
        assertTrue(Opponents.forLevel(2).fires)
    }

    @Test
    fun firstMageCasts12sAndWaits28sLess15Percent() {
        val first = Opponents.forLevel(2)
        assertEquals(12f, first.castTime, 0.001f)
        assertEquals(0.85f * Rules.BOT_CAST_SCALE, first.castScale, 0.001f)
        assertEquals(0.85f * 28f, first.idleTime, 0.001f)
    }

    /** Casts and waits: 15% less on levels 3 to 6 (forLevel counts from 0), then 12, 9, 6 and 3%, and the full time from level 11 on. */
    @Test
    fun theFirstLevelsOpponentsAreQuickerStill() {
        val shares = listOf(0.85f, 0.85f, 0.85f, 0.85f, 0.88f, 0.91f, 0.94f, 0.97f, 1f, 1f)
        for ((k, share) in shares.withIndex()) {
            val o = Opponents.forLevel(2 + k)
            assertEquals("level ${3 + k}", share * Rules.BOT_CAST_SCALE, o.castScale, 0.0001f)
            assertEquals("level ${3 + k}", share * Opponents.FIRST_IDLE_TIME * Opponents.speed(k), o.idleTime, 0.001f)
        }
        for (level in 10..200) assertEquals(Rules.BOT_CAST_SCALE, Opponents.forLevel(level).castScale, 0f)
    }

    @Test
    fun theSpeedUpIsBiggestAtTheBottomOfTheLadder() {
        // Mage 2 is 20% faster than mage 1; each next step is smaller, approaching 5%.
        assertEquals(0.8f, Opponents.speed(1), 0.0001f)
        var previousStep = 0f
        for (k in 1..40) {
            val step = Opponents.speed(k) / Opponents.speed(k - 1)
            assertTrue("step $k", step > previousStep)
            assertTrue("step $k", step < Opponents.LAST_SPEED_STEP)
            previousStep = step
        }
    }

    @Test
    fun everyLevelCastsQuickerThanTheLastWithNoPlateau() {
        val last = Opponents.dummyCount + Opponents.mageCount - 1 // the first run's last level
        var previous = Opponents.forLevel(2)
        for (level in 3..last + 2 * Opponents.mageCount) {
            val next = Opponents.forLevel(level)
            // Strictly quicker every level, the whole way (no stretch where nothing changes).
            assertTrue("cast $level", next.castTime < previous.castTime)
            assertTrue("wait $level", next.idleTime < previous.idleTime)
            assertTrue("lanes $level", next.laneScale <= previous.laneScale)
            assertTrue(next.hp >= previous.hp)
            for (lane in Rules.LANE_TIME.indices) {
                fun cast(o: Opponent) = o.castScale * Rules.castTime(o.castTime, lane, o.laneScale)
                assertTrue("lane $lane at $level", cast(next) < cast(previous))
            }
            previous = next
        }
        // The early curve turns at its old floors (the cast at level 27, the wait at 47; forLevel counts from 0) into 1% per level.
        assertEquals(Opponents.MIN_CAST_TIME, Opponents.forLevel(26).castTime, 0.001f)
        assertEquals(Opponents.MIN_IDLE_TIME, Opponents.forLevel(46).idleTime, 0.001f)
        assertEquals(1f, Opponents.forLevel(26).laneScale, 0.0001f)
        assertEquals(Opponents.LATE_SPEED_STEP, Opponents.forLevel(27).laneScale, 0.0001f)
        assertEquals(Opponents.MIN_CAST_TIME * Opponents.LATE_SPEED_STEP.pow(last - 26), Opponents.forLevel(last).castTime, 0.001f)
        assertEquals(Opponents.MAX_HP, Opponents.forLevel(last).hp)
        assertEquals(0, Opponents.forLevel(last).nightmare)
    }

    @Test
    fun afterTheLastMageTheMagesComeBackAsNightmaresEachLevelHarder() {
        val first = Opponents.dummyCount // the first mage
        val n = Opponents.mageCount
        // Nightmare 1 starts with the first mage again (no dummies), then Nightmare 2.
        for ((level, nightmare) in listOf(first + n to 1, first + 2 * n - 1 to 1, first + 2 * n to 2, first + 3 * n to 3)) {
            val o = Opponents.forLevel(level)
            assertEquals("level $level", nightmare, o.nightmare)
            assertTrue(o.fires)
        }
        assertEquals(Opponents.forLevel(first).nameIndex, Opponents.forLevel(first + n).nameIndex)
        assertEquals(Opponents.forLevel(first).titleIndex, Opponents.forLevel(first + n).titleIndex)
        assertEquals(Opponents.forLevel(first + n - 1).nameIndex, Opponents.forLevel(first + 2 * n - 1).nameIndex)
        // HP stays at the cap; casts, waits and lane times keep getting 1% quicker every level.
        var previous = Opponents.forLevel(first + n - 1)
        for (level in first + n until first + 3 * n) {
            val next = Opponents.forLevel(level)
            assertEquals(Opponents.MAX_HP, next.hp)
            assertEquals(previous.castTime * Opponents.LATE_SPEED_STEP, next.castTime, 0.0001f)
            assertEquals(previous.idleTime * Opponents.LATE_SPEED_STEP, next.idleTime, 0.0001f)
            assertEquals(previous.laneScale * Opponents.LATE_SPEED_STEP, next.laneScale, 0.0001f)
            previous = next
        }
    }
}
