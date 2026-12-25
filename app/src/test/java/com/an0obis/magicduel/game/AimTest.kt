package com.an0obis.magicduel.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AimTest {
    @Test
    fun theMostDamagingSpellWinsUnlessLessIsEnough() {
        // Water in lane 4 makes a line of four (20 damage), fire in lane 5 a line of three (15).
        val field = Board.parse(".....", ".....", ".....", ".W.WW", ".FFAE")
        val spells = mapOf(Cell(3, 0) to Element.WATER, Cell(4, 0) to Element.FIRE)
        assertEquals(20, Aim.damageOf(field.copy(), 3, Element.WATER))
        assertEquals(15, Aim.damageOf(field.copy(), 4, Element.FIRE))
        assertEquals(Cell(3, 0), Aim.bestCast(field, spells, hp = 40))
        // Both finish an opponent with 15 HP left: the quicker one, in the lower lane, is better.
        assertEquals(Cell(4, 0), Aim.bestCast(field, spells, hp = 15))
    }

    @Test
    fun ofEqualSpellsTheQuickestLaneWins() {
        val field = Board.parse(".....", ".....", ".....", "....F", "....F")
        val spells = mapOf(Cell(0, 0) to Element.FIRE, Cell(1, 1) to Element.FIRE, Cell(2, 0) to Element.FIRE)
        assertEquals(Cell(2, 0), Aim.bestCast(field, spells, hp = 40))
    }

    @Test
    fun aShotThatWouldBackfireIsNeverPicked() {
        val full = Board.parse(".....", ".....", ".....", ".....", "FWEAF")
        assertEquals(Cell(3, 2), Aim.bestCast(full, mapOf(Cell(4, 0) to Element.FIRE, Cell(3, 2) to Element.AIR), hp = 40))
        assertNull(Aim.bestCast(full, mapOf(Cell(4, 0) to Element.FIRE, Cell(4, 1) to Element.AIR), hp = 40))
        assertNull(Aim.bestCast(full, emptyMap(), hp = 40))
    }

    @Test
    fun withNothingToExplodeItSetsUpTheNextCast() {
        val field = Board.parse(".....", ".....", ".....", ".....", "....F")
        // Two more fires land on the first: either starts it, as the other stays in the grid for the next cast.
        val spells = mapOf(Cell(4, 0) to Element.WATER, Cell(3, 1) to Element.FIRE, Cell(2, 2) to Element.FIRE)
        assertEquals(Cell(3, 1), Aim.bestCast(field, spells, hp = 40))
        // No line within two casts (a cast dissolves its row): at least put equal elements together.
        assertEquals(Cell(4, 1), Aim.bestCast(field, mapOf(Cell(4, 0) to Element.WATER, Cell(4, 1) to Element.FIRE), hp = 40))
    }

    @Test
    fun aimingLeavesTheDuelAsItIs() {
        val b = Battle(Opponents.forLevel(0), seed = 3, introTime = 0f)
        val before = b.board.describe()
        Aim.bestCast(b)
        assertEquals(before, b.board.describe())
        // Nothing to point at while a spell is being cast.
        b.tryCast(0, 0)
        assertNull(Aim.bestCast(b))
    }
}
