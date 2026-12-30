package com.an0obis.magicduel.game

import kotlin.math.min
import kotlin.math.pow

enum class AvatarKind { DUMMY, MAGE }

/**
 * An opponent on the ladder. Dummies never fire. Mages repeat a visible, random
 * sequence of [Rules.BOT_SEQUENCE_LENGTH] shots: cast for [castTime], then wait [idleTime].
 */
data class Opponent(
    val name: String,
    val kind: AvatarKind,
    val hp: Int,
    val castTime: Float = 1.4f,
    val idleTime: Float = 2.5f,
    val elementCount: Int = Rules.START_ELEMENTS,
    val robeColor: Int = 0xFF8E2C3A.toInt(),
    /**
     * For showing the name in the player's language: a dummy's index, or a mage's title and name
     * indices (string arrays dummy_names, mage_titles, mage_names); [name] is the English name.
     */
    val dummyIndex: Int = -1,
    val titleIndex: Int = -1,
    val nameIndex: Int = -1,
    /** Its lane times as a share of the normal ones ([Opponents.laneScale]): under 1 for late bots. */
    val laneScale: Float = 1f,
    /** What share of the usual times all its casts take, spells and walls ([Rules.BOT_CAST_SCALE]). */
    val castScale: Float = Rules.BOT_CAST_SCALE,
    /** 0 on the first run up the ladder; n on its n-th repeat, "Nightmare n" (see [Opponents.forLevel]). */
    val nightmare: Int = 0,
    /** The chance that a move this bot plans is a wall instead of a shot. */
    val wallChance: Float = Rules.BOT_WALL_CHANCE,
    /** False on the first duel (the tutorial): walls unlock from level 2, which teaches them. */
    val walls: Boolean = true,
    /** Whether clearing the field counts in its duel ([Battle.clearHits]): not on the first level, whose lesson has enough to say. */
    val clears: Boolean = kind == AvatarKind.MAGE,
) {
    val fires: Boolean get() = kind == AvatarKind.MAGE
}

/**
 * The endless ladder: two training dummies, then mages that level up.
 * Each mage casts and waits a little shorter than the previous one (see [speed], then [LATE_SPEED_STEP])
 * and has a little more HP.
 */
object Opponents {
    private val dummies = listOf(
        Opponent("Target dummy", AvatarKind.DUMMY, hp = 40, dummyIndex = 0, walls = false),
        Opponent("Oak dummy", AvatarKind.DUMMY, hp = 130, dummyIndex = 1, clears = true),
    )

    /** How many training dummies open the ladder (the k-th mage is level dummyCount + k). */
    val dummyCount: Int get() = dummies.size

    /** The first mage's base cast (12 s, 20% under the 15 s it was) and its wait between shots, both before [early]. */
    const val FIRST_CAST_TIME = 12f
    const val FIRST_IDLE_TIME = 28f

    /**
     * Each next mage casts and waits this factor of the previous one's times. The steps are biggest
     * at the bottom of the ladder and shrink toward [LAST_SPEED_STEP]: 20% faster after the first
     * mage, 18.5% after the second, … about 10% by mage 11 and 5% far up, so the early levels speed
     * up quickly and the top speed comes around level 28 instead of level 21.
     */
    const val FIRST_SPEED_STEP = 0.80f
    const val LAST_SPEED_STEP = 0.95f

    /** How quickly the steps shrink: each step's gap to [LAST_SPEED_STEP] is this factor of the previous one's. */
    const val SPEED_STEP_EASING = 0.9f

    /** Mage [k]'s cast and wait times as a share of the first mage's (1 for k = 0). */
    fun speed(k: Int): Float {
        var s = 1f
        for (i in 0 until k) s *= LAST_SPEED_STEP - (LAST_SPEED_STEP - FIRST_SPEED_STEP) * SPEED_STEP_EASING.pow(i)
        return s
    }

    /**
     * Where the early curve turns: once a mage's base cast would drop under [MIN_CAST_TIME] (level 27)
     * or its wait under [MIN_IDLE_TIME] (level 47), that time instead gets [LATE_SPEED_STEP] shorter
     * every level from there, for ever (through the Nightmares too), so no stretch of the ladder stands
     * still. From the cast's turn on, the bot's lane times ([Rules.LANE_TIME]) shrink at the same rate
     * ([Opponent.laneScale]), so its whole casts get quicker, not just their small base part.
     */
    const val MIN_CAST_TIME = 0.8f
    const val MIN_IDLE_TIME = 0.6f
    const val LATE_SPEED_STEP = 0.99f

    /** The first mage whose early-curve cast would be under [MIN_CAST_TIME] or wait under [MIN_IDLE_TIME]. */
    private val castTurn: Int by lazy { generateSequence(0) { it + 1 }.first { FIRST_CAST_TIME * speed(it) <= MIN_CAST_TIME } }
    private val idleTurn: Int by lazy { generateSequence(0) { it + 1 }.first { FIRST_IDLE_TIME * speed(it) <= MIN_IDLE_TIME } }

    /** The early curve [first] × [speed] until [turn], then [turnValue] × [LATE_SPEED_STEP] per level. */
    private fun curve(k: Int, first: Float, turn: Int, turnValue: Float): Float =
        if (k < turn) first * speed(k) else turnValue * LATE_SPEED_STEP.pow(k - turn)

    /** Mage [k]'s lane times as a share of the normal ones: 1 until the cast's turn, then [LATE_SPEED_STEP] per level. */
    fun laneScale(k: Int): Float = if (k < castTurn) 1f else LATE_SPEED_STEP.pow(k - castTurn)

    /**
     * The first [EARLY_MAGES] mages (levels 3 to 6) need 15% less time for everything, casts and waits; from there it is a
     * little more with each mage, until the [EARLY_FADE]th after them (level 11) takes its full time.
     */
    const val EARLY_SCALE = 0.85f
    const val EARLY_MAGES = 4
    const val EARLY_FADE = 5

    /** What share of its casts and waits mage [k] takes: [EARLY_SCALE] for the first ones, 1 from level 11 on. */
    fun early(k: Int): Float = EARLY_SCALE + (1f - EARLY_SCALE) * ((k - EARLY_MAGES + 1f) / EARLY_FADE).coerceIn(0f, 1f)

    /** The first mage's HP (half the 90 it was); each next one has [HP_PER_LEVEL] more, up to [MAX_HP]. */
    const val FIRST_MAGE_HP = 45
    const val HP_PER_LEVEL = 8
    const val MAX_HP = 250

    private val titles = listOf(
        "Novice", "Apprentice", "Initiate", "Adept", "Conjurer",
        "Magus", "Sorcerer", "Warlock", "Archmage", "Grand Archmage",
        // Past Grand Archmage (bots 21-50, two per title), as the mages turn into machines.
        "Spellforger", "Runelord", "Technomancer", "Aethermancer", "Ironmage",
        "Gearlord", "Reactor Sage", "Arch-Technomancer", "Mechanomancer", "Aether Lord",
        "Clockwork Sovereign", "Arcane Colossus", "Titan Magus", "Starforged", "Eternal Engine",
    )
    private val names = listOf(
        "Cogwin", "Rustjaw", "Ozrin", "Tamsa", "Brannoc", "Rimeya",
        "Vexa", "Voltan", "Druven", "Ysolde", "Harrow", "Quill",
        "Morwen", "Kaldrek", "Vaelis", "Gorran", "Ashkar", "Malachar",
        "Fornak", "Oriel", "Draxus", "Tessra", "Vorm", "Kestran",
        "Ezariel", "Nyxar", "Brontus", "Cindra",
        "Verdane", "Ostrum", "Thalos", "Ravenna", "Gundrik", "Skelm",
        "Neve", "Vortigan", "Mirelle", "Azurak", "Pyrrhus", "Jadra",
        "Solarion", "Kravena", "Cerebrax", "Obsidius", "Leontor", "Glacius",
        "Nebrisa", "Viridax", "Ignarok", "Aeternum",
    )
    private val robes = listOf(0xFF7A3E9D, 0xFFB0432F, 0xFF2F7D6B, 0xFF8E2C3A, 0xFF9A7A1F, 0xFF3E4FA8)

    /** How many mages one run up the ladder has (one per name and avatar); then the Nightmares repeat them. */
    val mageCount: Int get() = names.size

    /** Which mage of the run (0 until [mageCount]) the k-th mage of the ladder is. */
    fun mageOf(k: Int): Int = Math.floorMod(k, mageCount)

    /**
     * The opponent at [level] (0 = first duel). After the dummies come the [mageCount] mages, each a
     * little quicker and tougher; then the same mages again as Nightmare 1, then Nightmare 2 and so on
     * (the dummies don't come back). HP stops at [MAX_HP] for good (from level 28), and casts and waits
     * keep getting [LATE_SPEED_STEP] quicker per level through the Nightmares.
     */
    fun forLevel(level: Int): Opponent {
        if (level < dummies.size) return dummies[level.coerceAtLeast(0)]
        val k = level - dummies.size
        val m = mageOf(k)
        val nightmare = k / mageCount
        return Opponent(
            name = "${titles[min(m / 2, titles.lastIndex)]} ${names[m]}",
            kind = AvatarKind.MAGE,
            hp = min(MAX_HP, FIRST_MAGE_HP + HP_PER_LEVEL * k),
            castTime = curve(k, FIRST_CAST_TIME, castTurn, MIN_CAST_TIME),
            idleTime = early(k) * curve(k, FIRST_IDLE_TIME, idleTurn, MIN_IDLE_TIME),
            laneScale = laneScale(k),
            castScale = early(k) * Rules.BOT_CAST_SCALE,
            robeColor = robes[m % robes.size].toInt(),
            titleIndex = min(m / 2, titles.lastIndex),
            nameIndex = m,
            nightmare = nightmare,
        )
    }
}
