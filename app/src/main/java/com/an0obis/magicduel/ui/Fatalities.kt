package com.an0obis.magicduel.ui

import com.an0obis.magicduel.R
import com.an0obis.magicduel.game.Economy

/**
 * A fatality: after a win, "Finish him!" (or her, or it) zooms in on the beaten opponent, your avatar
 * casts once more and the fatality ends it (art/enemies/FATALITIES.md). Every fatality is bought
 * with essence, at the normal or the premium price; none is free.
 *
 * Each opponent can have its own clip of it (a Midjourney extension of its defeat video, see
 * [EnemyAvatar.burnRes]); one without its clip yet gets the effect drawn in code. [previewRes]: its
 * picture in the shop. [glow]: its colour there.
 */
class Fatality(val id: String, val nameRes: Int, val price: Int, val glow: Int, val previewRes: Int)

object Fatalities {
    /** Immolation: a fireball sets the beaten opponent ablaze and it burns away to smoke and ash. */
    val FIRE = Fatality("fire", R.string.fatality_fire, Economy.PRICE_NORMAL, 0xFFFF8A3D.toInt(), R.drawable.fatality_fire)

    /** Every fatality, cheapest first. */
    val all = listOf(FIRE).sortedBy { it.price }

    fun byId(id: String?): Fatality? = all.firstOrNull { it.id == id }
}
