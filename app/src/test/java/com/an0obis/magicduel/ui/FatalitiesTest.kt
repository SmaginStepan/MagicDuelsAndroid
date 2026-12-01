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
        assertEquals(Economy.PRICE_NORMAL, Fatalities.FIRE.price)
    }

    @Test
    fun fatalitiesAreListedCheapestFirstWithUniqueIds() {
        assertEquals(Fatalities.all.sortedBy { it.price }, Fatalities.all)
        assertEquals(Fatalities.all.size, Fatalities.all.map { it.id }.toSet().size)
        assertEquals(Fatalities.FIRE, Fatalities.byId("fire"))
        assertNull(Fatalities.byId("nope"))
    }
}
