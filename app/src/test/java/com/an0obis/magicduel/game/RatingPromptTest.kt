package com.an0obis.magicduel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RatingPromptTest {
    @Test
    fun asksOnlyAfterLevelsThreeFiveAndEight() {
        val asked = (0..20).filter { RatingPrompt.afterLevel(it) }
        assertEquals(listOf(2, 4, 7), asked)
    }

    @Test
    fun asksAtMostThreeTimesAWeekApart() {
        val r = RatingPrompt()
        assertTrue(r.due(100))
        r.asked(100)
        assertFalse(r.due(100))
        assertFalse(r.due(106))
        assertTrue(r.due(107))
        r.asked(107)
        assertTrue(r.due(114))
        r.asked(114)
        assertEquals(3, r.asks)
        assertFalse(r.due(500))
    }

    @Test
    fun aSavedStateCarriesOn() {
        val r = RatingPrompt(asks = 1, lastDay = 50)
        assertFalse(r.due(53))
        assertTrue(r.due(57))
    }
}
