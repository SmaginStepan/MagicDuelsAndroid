package com.an0obis.magicduel.ui

import com.an0obis.magicduel.game.Economy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FatalitiesTest {
    @Test
    fun noFatalityIsFreeAndEachCostsANormalOrAPremiumPrice() {
        val tiers = setOf(Economy.PRICE_NORMAL, Economy.PRICE_PREMIUM)
        assertTrue(Fatalities.all.isNotEmpty())
        Fatalities.all.forEach { assertTrue("${it.id} costs ${it.price}", it.price in tiers) }
        listOf(Fatalities.FIRE, Fatalities.THUNDER, Fatalities.ROCKS, Fatalities.WATER).forEach { assertEquals(it.id, Economy.PRICE_NORMAL, it.price) }
        listOf(Fatalities.SHEEP, Fatalities.FRIENDSHIP).forEach { assertEquals(it.id, Economy.PRICE_PREMIUM, it.price) }
    }

    @Test
    fun onlyThePolymorphAndFriendshipLeaveTheOpponentStanding() {
        assertEquals(setOf(Fatalities.SHEEP, Fatalities.FRIENDSHIP), Fatalities.all.filter { it.keepsRemains }.toSet())
        // Every ending and every effect is used.
        assertEquals(Ending.entries.toSet(), Fatalities.all.map { it.ending }.toSet())
        assertEquals(Effect.entries.toSet(), Fatalities.all.mapNotNull { it.effect }.toSet())
        // The pairs: fire and thunder crumble to dust, rocks burst, water sinks, flowers spare.
        assertEquals(Ending.DUST, Fatalities.FIRE.ending)
        assertEquals(Ending.EXPLODE, Fatalities.ROCKS.ending)
        assertEquals(Ending.BURROW, Fatalities.WATER.ending)
        assertEquals(Ending.HAPPY, Fatalities.FRIENDSHIP.ending)
    }

    @Test
    fun fatalitiesAreListedCheapestFirstWithUniqueIds() {
        assertEquals(Fatalities.all.sortedBy { it.price }, Fatalities.all)
        assertEquals(Fatalities.all.size, Fatalities.all.map { it.id }.toSet().size)
        assertEquals(Fatalities.FIRE, Fatalities.byId("fire"))
        assertNull(Fatalities.byId("nope"))
    }
}
