package com.an0obis.magicduel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpponentsTest {

    @Test
    fun ladderStartsWithTwoDummiesThatNeverFire() {
        assertFalse(Opponents.forLevel(0).fires)
        assertFalse(Opponents.forLevel(1).fires)
        assertTrue(Opponents.forLevel(2).fires)
    }

    @Test
    fun firstMageCasts12sAndWaits28s() {
        val first = Opponents.forLevel(2)
        assertEquals(12f, first.castTime, 0.001f)
        assertEquals(28f, first.idleTime, 0.001f)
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
    fun eachMageIsSlightlyFasterAndTougherUntilTheFloor() {
        val last = Opponents.dummyCount + Opponents.mageCount - 1 // the first run's last level
        var previous = Opponents.forLevel(2)
        for (level in 3..last) {
            val next = Opponents.forLevel(level)
            assertTrue(next.castTime <= previous.castTime)
            assertTrue(next.idleTime <= previous.idleTime)
            assertTrue(next.hp >= previous.hp)
            assertTrue(next.castTime >= Opponents.MIN_CAST_TIME)
            assertTrue(next.idleTime >= Opponents.MIN_IDLE_TIME)
            previous = next
        }
        assertEquals(Opponents.MIN_CAST_TIME, Opponents.forLevel(last).castTime, 0.001f)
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
        // The progression goes on: +HP_PER_LEVEL HP and 1% quicker every level, past the cap and floors.
        var previous = Opponents.forLevel(first + n - 1)
        for (level in first + n until first + 3 * n) {
            val next = Opponents.forLevel(level)
            assertEquals(previous.hp + Opponents.HP_PER_LEVEL, next.hp)
            assertEquals(previous.castTime * Opponents.NIGHTMARE_SPEED_STEP, next.castTime, 0.0001f)
            assertEquals(previous.idleTime * Opponents.NIGHTMARE_SPEED_STEP, next.idleTime, 0.0001f)
            previous = next
        }
    }
}
