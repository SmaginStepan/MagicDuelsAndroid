package com.an0obis.magicduel.ui

import com.an0obis.magicduel.R
import com.an0obis.magicduel.game.Economy
import com.an0obis.magicduel.game.Element

/**
 * A fatality: after a win over a mage, "Finish him!" (or her) zooms in on the beaten opponent, who looks
 * up terrified while your avatar casts; the shot lands, an [effect] plays in front of the opponent and
 * the opponent meets its [ending] (art/enemies/FATALITIES.md). Every fatality is bought with essence, at
 * the normal or the premium price; none is free.
 *
 * The opponent's part (the scared look and each ending) is its own Midjourney clip where it has one
 * ([EnemyAvatar.fatalityClips]), else drawn in code; the effects are shared by every opponent. [shot]:
 * the element of the shot your avatar throws (null: a spell orb in [glow] drawn in code). [previewRes]:
 * its picture in the shop.
 */
class Fatality(
    val id: String,
    val nameRes: Int,
    val price: Int,
    val glow: Int,
    val previewRes: Int,
    val ending: Ending,
    val effect: Effect?,
    val shot: Element?,
) {
    /** What is left at the end stays (the sheep, the spared opponent) instead of fading away. */
    val keepsRemains: Boolean get() = ending == Ending.HAPPY || ending == Ending.SHEEP
}

/**
 * How the opponent ends, after its scared look: each is a clip per opponent ([clip] is its key in
 * [EnemyAvatar.fatalityClips]), or drawn in code. The sheep is always drawn in code.
 */
enum class Ending(val clip: String?) {
    /** Turns to stone and shatters into grey shards. */
    DUST("dust"),

    /** Bursts apart in a splatter of red. */
    EXPLODE("explode"),

    /** Sinks into a dark pool in the ground and is gone. */
    BURROW("burrow"),

    /** Beams with joy, drops the weapon and throws its arms up: spared. */
    HAPPY("happy"),

    /** A puff of pink smoke and a sheep stands where it knelt. */
    SHEEP(null),
}

/**
 * The effect played in front of the opponent as the shot lands. The four with a sheet are Midjourney
 * loops on black (art/fatalities, 40 frames over [loopTime] seconds), cut with their own crop: [cropTop]
 * and [cropBottom] are that crop in the 720-pixel-tall video, which has the same scale as the opponents'
 * videos, so the effect is drawn at the opponent's size; [scale] enlarges it from there. Lightning and
 * the polymorph's puff are drawn in code.
 */
enum class Effect(val sheetRes: Int?, val cropTop: Int = 0, val cropBottom: Int = 720, val scale: Float = 1f, val loopTime: Float = 5.04f) {
    FLAMES(R.drawable.fx_flames, scale = 1.35f),
    WATER(R.drawable.fx_water),
    ROCKS(R.drawable.fx_rocks, cropBottom = 658),
    FLOWERS(R.drawable.fx_flowers, cropTop = 159, cropBottom = 585),
    LIGHTNING(null),
}

object Fatalities {
    /** Immolation: a pillar of flames, and the opponent turns to stone and crumbles. */
    val FIRE = Fatality("fire", R.string.fatality_fire, Economy.PRICE_NORMAL, 0xFFFF8A3D.toInt(), R.drawable.fatality_fire, Ending.DUST, Effect.FLAMES, Element.FIRE)

    /** Thunderstrike (air): a lightning bolt from the sky, and the opponent crumbles. */
    val THUNDER = Fatality("thunder", R.string.fatality_thunder, Economy.PRICE_NORMAL, 0xFF7FC8FF.toInt(), R.drawable.fatality_thunder, Ending.DUST, Effect.LIGHTNING, Element.AIR)

    /** Falling rocks (earth): boulders rain down and the opponent bursts apart. */
    val ROCKS = Fatality("rocks", R.string.fatality_rocks, Economy.PRICE_NORMAL, 0xFFC8955A.toInt(), R.drawable.fatality_rocks, Ending.EXPLODE, Effect.ROCKS, Element.EARTH)

    /** Drowning (water): a torrent pours down and the opponent sinks into the ground. */
    val WATER = Fatality("water", R.string.fatality_water, Economy.PRICE_NORMAL, 0xFF3FA8FF.toInt(), R.drawable.fatality_water, Ending.BURROW, Effect.WATER, Element.WATER)

    /** Polymorph (premium): a puff of pink magic turns the opponent into a sheep, which stays. */
    val SHEEP = Fatality("sheep", R.string.fatality_sheep, Economy.PRICE_PREMIUM, 0xFFFF8AD8.toInt(), R.drawable.fatality_sheep, Ending.SHEEP, null, null)

    /** Friendship (premium): glowing flowers grow, and the opponent is spared, overjoyed. */
    val FRIENDSHIP = Fatality("friendship", R.string.fatality_friendship, Economy.PRICE_PREMIUM, 0xFFFFD36A.toInt(), R.drawable.fatality_friendship, Ending.HAPPY, Effect.FLOWERS, null)

    /** Every fatality, cheapest first. */
    val all = listOf(FIRE, THUNDER, ROCKS, WATER, SHEEP, FRIENDSHIP).sortedBy { it.price }

    fun byId(id: String?): Fatality? = all.firstOrNull { it.id == id }
}
