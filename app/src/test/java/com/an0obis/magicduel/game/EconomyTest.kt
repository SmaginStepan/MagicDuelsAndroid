package com.an0obis.magicduel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EconomyTest {
    @Test
    fun aNewPlayerStartsWithThreeAndGetsDayOne() {
        val e = Economy()
        assertEquals(3, e.essence)
        val gift = e.claim(100)!!
        assertEquals(1, gift.streakDay)
        assertEquals(1, gift.total)
        assertEquals(4, e.essence)
    }

    @Test
    fun theGiftComesOnceADay() {
        val e = Economy()
        e.claim(100)
        assertFalse(e.giftDue(100))
        assertNull(e.claim(100))
        assertEquals(4, e.essence)
        assertTrue(e.giftDue(101))
    }

    @Test
    fun aStreakGrowsOverSevenDaysThenStartsAgain() {
        val e = Economy(essence = 0)
        val totals = (100L..108L).map { e.claim(it)!!.total }
        // Days 1..7: 1 + bonus 0, 1, 1, 2, 2, 3, 5; then day 1 and 2 again.
        assertEquals(listOf(1, 2, 2, 3, 3, 4, 6, 1, 2), totals)
        assertEquals(totals.sum(), e.essence)
    }

    @Test
    fun missingADayResetsTheStreak() {
        val e = Economy(essence = 0)
        e.claim(100); e.claim(101); e.claim(102)
        assertEquals(3, e.streakDay)
        val gift = e.claim(104)!! // skipped day 103
        assertEquals(1, gift.streakDay)
        assertEquals(1, gift.total)
    }

    @Test
    fun turningTheClockBackGivesNothing() {
        val e = Economy(essence = 0)
        e.claim(100)
        assertNull(e.claim(99))
        assertEquals(1, e.essence)
        // The next real day still continues the streak.
        assertEquals(2, e.claim(101)!!.streakDay)
    }

    @Test
    fun spendingNeedsEnoughEssence() {
        val e = Economy(essence = 2)
        assertFalse(e.spend(3))
        assertEquals(2, e.essence)
        assertTrue(e.spend(2))
        assertEquals(0, e.essence)
    }

    @Test
    fun theDuelOfTheDayIsRewardedOnceADay() {
        val e = Economy()
        assertTrue(e.duelRewardDue(100))
        assertEquals(Economy.DUEL_REWARD, e.wonDuel(100))
        assertEquals("a second win brings nothing", 0, e.wonDuel(100))
        assertEquals("nor does turning the date back", 0, e.wonDuel(99))
        assertEquals(Economy.DUEL_REWARD, e.wonDuel(101))
        assertEquals(Economy.START_ESSENCE + 2 * Economy.DUEL_REWARD, e.essence)
    }

    /** A player who wins on their first two days and takes the gifts can unlock a first avatar on the second. */
    @Test
    fun twoDaysOfWinsAreEnoughForAnAvatar() {
        val e = Economy()
        for (day in 100L..101L) {
            e.claim(day)
            e.wonDuel(day)
        }
        assertTrue("has ${e.essence}", e.essence >= Economy.PRICE_NORMAL)
    }

    @Test
    fun theVeryFirstGiftWaitsForTheFirstWins() {
        val e = Economy()
        assertTrue(e.firstGiftWaits(wins = 0, onMenu = false))
        assertTrue(e.firstGiftWaits(wins = 0, onMenu = true))
        assertTrue(e.firstGiftWaits(wins = 1, onMenu = false))
        assertFalse(e.firstGiftWaits(wins = 1, onMenu = true))
        assertFalse(e.firstGiftWaits(wins = 2, onMenu = false))
        // Once one has been collected, no gift waits, also after "Restart game".
        e.claim(100)
        assertFalse(e.firstGiftWaits(wins = 0, onMenu = false))
    }

    @Test
    fun threeRevivesADayAreFreeThenEachCostsOneEssence() {
        val e = Economy(essence = 1)
        repeat(3) { i ->
            assertEquals(3 - i, e.freeRevivesLeft(100))
            assertEquals(0, e.reviveCost(100))
            assertTrue(e.revive(100))
        }
        assertEquals(1, e.essence)
        assertEquals(0, e.freeRevivesLeft(100))
        assertEquals(Economy.REVIVE_PRICE, e.reviveCost(100))
        assertTrue("the fourth costs one essence", e.revive(100))
        assertEquals(0, e.essence)
        assertFalse("without essence there is no fifth", e.revive(100))
        assertEquals(4, e.revivesOn(100))
        // The next day the free ones are back; turning the clock back brings none.
        assertEquals(0, e.reviveCost(101))
        assertEquals(Economy.REVIVE_PRICE, e.reviveCost(99))
        assertTrue(e.revive(101))
        assertEquals(1, e.revivesOn(101))
        assertEquals(1, Economy(reviveDay = e.reviveDay, revivesUsed = e.revivesUsed).revivesOn(101))
    }
}
