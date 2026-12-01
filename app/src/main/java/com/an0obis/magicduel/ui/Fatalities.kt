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
 * [EnemyAvatar.fatalityClips]), or drawn in code. The polymorph's needs no clip: the opponent fades out
 * under the puff, and the sheep is in the effect.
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

    /** Vanishes in the polymorph's puff of pink smoke (the sheep is the effect's). */
    SHEEP(null),
}

/**
 * The effect played in front of the opponent as the shot lands: a clip on black (Google Flow, the water
 * from Midjourney; art/fatalities), cut without its background by tools/art/cut-glow.ps1, 40 frames of a
 * 3:4 frame at the same scale as the opponents' videos, so it is drawn over the opponent's frame, [scale]
 * times its size (from the ground up). A looping one plays a loop every [playTime] seconds and fades out;
 * a one-shot one ([oneShot]: the flowers growing, the puff that leaves a sheep) plays once over [playTime]
 * and holds its last frame.
 */
enum class Effect(val sheetRes: Int, val scale: Float = 1f, val playTime: Float = 4f, val oneShot: Boolean = false) {
    FLAMES(R.drawable.fx_flames, scale = 1.3f),
    WATER(R.drawable.fx_water),
    ROCKS(R.drawable.fx_rocks),
    FLOWERS(R.drawable.fx_flowers, scale = 0.65f, playTime = 2.6f, oneShot = true),
    LIGHTNING(R.drawable.fx_lightning),
    SHEEP(R.drawable.fx_sheep, playTime = 3.4f, oneShot = true),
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
    val SHEEP = Fatality("sheep", R.string.fatality_sheep, Economy.PRICE_PREMIUM, 0xFFFF8AD8.toInt(), R.drawable.fatality_sheep, Ending.SHEEP, Effect.SHEEP, null)

    /** Friendship (premium): glowing flowers grow, and the opponent is spared, overjoyed. */
    val FRIENDSHIP = Fatality("friendship", R.string.fatality_friendship, Economy.PRICE_PREMIUM, 0xFFFFD36A.toInt(), R.drawable.fatality_friendship, Ending.HAPPY, Effect.FLOWERS, null)

    /** Every fatality, cheapest first. */
    val all = listOf(FIRE, THUNDER, ROCKS, WATER, SHEEP, FRIENDSHIP).sortedBy { it.price }

    fun byId(id: String?): Fatality? = all.firstOrNull { it.id == id }
}
