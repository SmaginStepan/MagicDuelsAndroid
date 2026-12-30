package com.an0obis.magicduel.ui

import android.graphics.PointF
import com.an0obis.magicduel.R
import com.an0obis.magicduel.game.DailyMage
import com.an0obis.magicduel.game.Economy

/**
 * A player avatar: a Midjourney character (see art/avatars/PROMPTS.md) with an idle pose and three
 * spell-cast animations, a defeat animation and its defeated pose, cut by tools/art/cut-avatar.ps1.
 * One of the casts is picked at random for
 * every cast.
 *
 * [tipX], [tipY]: where the staff's glowing crystal is, as a share of the frame's width and height,
 * so cast glows and bolts start there. [glow]: the crystal's colour. [scale]: the frame's height in
 * the duel relative to the others', for a frame with extra room above the figure (Google Flow clips
 * keep room for magic over the head), so every figure stands as tall. [price]: the essence it costs
 * to unlock (0 for the free one); once unlocked it is yours for good. The paid ones' animations are in the
 * extraanims asset pack ([PackArt.id]); their still poses stay in the app.
 */
class Avatar(
    val id: String,
    val nameRes: Int,
    val idleRes: Int,
    val castRes: IntArray,
    /** Its collapse when you lose (a sheet like the casts) and the defeated pose it ends in. */
    val defeatRes: Int,
    val defeatedRes: Int,
    val tipX: Float,
    val tipY: Float,
    val glow: Int,
    val price: Int = 0,
    val scale: Float = 1f,
    /**
     * Its revive in the revive popup (a sheet like the casts): rising from the defeated pose to the
     * idle one. Without one the popup plays the collapse backwards.
     */
    val reviveRes: Int? = null,
    /** Its idle loop (a sheet of [Avatars.IDLE_FRAMES] frames, the first the idle pose), or null to stand still. */
    val idleAnimRes: Int? = null,
    /**
     * Its part in a fatality when it loses an online duel, like [EnemyAvatar.fatalityClips]: "scared"
     * (starting from the defeated pose) and the endings that start from the scared clip's last frame
     * ("dust", "explode", "burrow", "happy"), each [Avatars.FATALITY_ROWS] rows with the avatar's own crop,
     * facing right like its other sheets (art/avatars/PROMPTS.md). One missing here is drawn in code.
     */
    val fatalityClips: Map<String, Int> = emptyMap(),
) {
    val paid: Boolean get() = price > 0
}

object Avatars {
    val MAGE = Avatar(
        "mage", R.string.avatar_mage, R.drawable.avatar_mage,
        intArrayOf(R.drawable.avatar_mage_cast1, R.drawable.avatar_mage_cast2, R.drawable.avatar_mage_cast3),
        R.drawable.avatar_mage_defeat, R.drawable.avatar_mage_defeated,
        // All his clips remade with Google Flow on a plain black background (art/avatars/PROMPTS.md, 2026-11-30).
        tipX = 0.182f, tipY = 0.217f, glow = 0xFFBFE4FF.toInt(), scale = 1.06f,
        reviveRes = R.drawable.avatar_mage_revive, idleAnimRes = R.drawable.avatar_mage_idle,
        fatalityClips = mapOf(
            "scared" to R.drawable.avatar_mage_fatal_scared, "dust" to R.drawable.avatar_mage_fatal_dust,
            "explode" to R.drawable.avatar_mage_fatal_explode, "burrow" to R.drawable.avatar_mage_fatal_burrow,
            "happy" to R.drawable.avatar_mage_fatal_happy,
        ),
    )
    val SORCERESS = Avatar(
        "sorceress", R.string.avatar_sorceress, R.drawable.avatar_sorceress,
        intArrayOf(PackArt.id("avatar_sorceress_cast1"), PackArt.id("avatar_sorceress_cast2"), PackArt.id("avatar_sorceress_cast3")),
        PackArt.id("avatar_sorceress_defeat"), R.drawable.avatar_sorceress_defeated,
        // Casts and defeat made with Google Flow (art/avatars/PROMPTS.md); the frame has room for magic
        // over her head, so it's drawn taller.
        tipX = 0.238f, tipY = 0.223f, glow = 0xFFB98CFF.toInt(), scale = 1.16f,
        reviveRes = PackArt.id("avatar_sorceress_revive"), idleAnimRes = PackArt.id("avatar_sorceress_idle"), price = Economy.PRICE_NORMAL,
        fatalityClips = mapOf(
            "scared" to PackArt.id("avatar_sorceress_fatal_scared"), "dust" to PackArt.id("avatar_sorceress_fatal_dust"),
            "explode" to PackArt.id("avatar_sorceress_fatal_explode"), "burrow" to PackArt.id("avatar_sorceress_fatal_burrow"),
            "happy" to PackArt.id("avatar_sorceress_fatal_happy"),
        ),
    )
    val CONJURER = Avatar(
        "conjurer", R.string.avatar_conjurer, R.drawable.avatar_conjurer,
        intArrayOf(PackArt.id("avatar_conjurer_cast1"), PackArt.id("avatar_conjurer_cast2"), PackArt.id("avatar_conjurer_cast3")),
        PackArt.id("avatar_conjurer_defeat"), R.drawable.avatar_conjurer_defeated,
        // Casts and defeat made with Google Flow (art/avatars/PROMPTS.md); room for magic over his head.
        tipX = 0.856f, tipY = 0.222f, glow = 0xFFFFB347.toInt(), scale = 1.09f,
        reviveRes = PackArt.id("avatar_conjurer_revive"), idleAnimRes = PackArt.id("avatar_conjurer_idle"), price = Economy.PRICE_NORMAL,
        fatalityClips = mapOf(
            "scared" to PackArt.id("avatar_conjurer_fatal_scared"), "dust" to PackArt.id("avatar_conjurer_fatal_dust"),
            "explode" to PackArt.id("avatar_conjurer_fatal_explode"), "burrow" to PackArt.id("avatar_conjurer_fatal_burrow"),
            "happy" to PackArt.id("avatar_conjurer_fatal_happy"),
        ),
    )

    val SKELETON = Avatar(
        "skeleton", R.string.avatar_skeleton, R.drawable.avatar_skeleton,
        intArrayOf(PackArt.id("avatar_skeleton_cast1"), PackArt.id("avatar_skeleton_cast2"), PackArt.id("avatar_skeleton_cast3")),
        PackArt.id("avatar_skeleton_defeat"), R.drawable.avatar_skeleton_defeated,
        // The premium skeleton lich: a Midjourney image, every clip made with Google Flow on black
        // (art/avatars/PROMPTS.md, 2026-11-30). Its figure fills less of its frame, so it's drawn taller.
        tipX = 0.731f, tipY = 0.245f, glow = 0xFF6CF07A.toInt(), scale = 1.20f,
        reviveRes = PackArt.id("avatar_skeleton_revive"), idleAnimRes = PackArt.id("avatar_skeleton_idle"), price = Economy.PRICE_PREMIUM,
        fatalityClips = mapOf(
            "scared" to PackArt.id("avatar_skeleton_fatal_scared"), "dust" to PackArt.id("avatar_skeleton_fatal_dust"),
            "explode" to PackArt.id("avatar_skeleton_fatal_explode"), "burrow" to PackArt.id("avatar_skeleton_fatal_burrow"),
            "happy" to PackArt.id("avatar_skeleton_fatal_happy"),
        ),
    )

    val DWARF = Avatar(
        "dwarf", R.string.avatar_dwarf, R.drawable.avatar_dwarf,
        intArrayOf(PackArt.id("avatar_dwarf_cast1"), PackArt.id("avatar_dwarf_cast2"), PackArt.id("avatar_dwarf_cast3")),
        PackArt.id("avatar_dwarf_defeat"), R.drawable.avatar_dwarf_defeated,
        // The premium dwarf mechanic: a Midjourney image, every clip made with Google Flow on black
        // (art/avatars/PROMPTS.md, 2026-11-30). Drawn as tall as the Lich (his figure fills as little of its frame).
        tipX = 0.186f, tipY = 0.232f, glow = 0xFFFFA43C.toInt(), scale = 1.20f,
        reviveRes = PackArt.id("avatar_dwarf_revive"), idleAnimRes = PackArt.id("avatar_dwarf_idle"), price = Economy.PRICE_PREMIUM,
        fatalityClips = mapOf(
            "scared" to PackArt.id("avatar_dwarf_fatal_scared"), "dust" to PackArt.id("avatar_dwarf_fatal_dust"),
            "explode" to PackArt.id("avatar_dwarf_fatal_explode"), "burrow" to PackArt.id("avatar_dwarf_fatal_burrow"),
            "happy" to PackArt.id("avatar_dwarf_fatal_happy"),
        ),
    )

    val WITCH = Avatar(
        "witch", R.string.avatar_witch, R.drawable.avatar_witch,
        intArrayOf(PackArt.id("avatar_witch_cast1"), PackArt.id("avatar_witch_cast2"), PackArt.id("avatar_witch_cast3")),
        PackArt.id("avatar_witch_defeat"), R.drawable.avatar_witch_defeated,
        // The premium witch doctor: a Midjourney image, every clip made with Google Flow on black with
        // ghostly teal magic (art/avatars/PROMPTS.md, 2026-12-01). Drawn as tall as the Lich and the Dwarf.
        tipX = 0.724f, tipY = 0.268f, glow = 0xFF3FE8D8.toInt(), scale = 1.05f,
        reviveRes = PackArt.id("avatar_witch_revive"), idleAnimRes = PackArt.id("avatar_witch_idle"), price = Economy.PRICE_PREMIUM,
        fatalityClips = mapOf(
            "scared" to PackArt.id("avatar_witch_fatal_scared"), "dust" to PackArt.id("avatar_witch_fatal_dust"),
            "explode" to PackArt.id("avatar_witch_fatal_explode"), "burrow" to PackArt.id("avatar_witch_fatal_burrow"),
            "happy" to PackArt.id("avatar_witch_fatal_happy"),
        ),
    )

    /** Every avatar, the free one first (it is the default): the Archmage; then the paid ones. */
    val all = listOf(MAGE, SORCERESS, CONJURER, SKELETON, DWARF, WITCH)

    /** The avatars on sale (shown in the shop). */
    val paid: List<Avatar> get() = all.filter { it.paid }

    fun byId(id: String?): Avatar = all.firstOrNull { it.id == id } ?: all.first()

    /** Cast sheets: 48 frames, 8 across and 6 down, looping back to the idle pose. */
    const val CAST_COLS = 8
    const val CAST_ROWS = 6

    /**
     * Idle loops: a Midjourney "Loop" video of the figure breathing in place, [IDLE_FRAMES] frames
     * (8 across, [IDLE_ROWS] down) over [IDLE_LOOP_TIME] seconds, the last flowing back into the first.
     */
    const val IDLE_ROWS = 4
    const val IDLE_FRAMES = CAST_COLS * IDLE_ROWS
    const val IDLE_LOOP_TIME = 5f

    /** Fatality clips ([EnemyAvatar.fatalityClips]): 40 frames, 8 across and 5 down. */
    const val FATALITY_ROWS = 5
}

/**
 * An enemy mage's avatar (art/enemies/PLAN.md): a Midjourney character facing left, with
 * cybernetic parts that grow from level to level. It has an idle pose, one cast animation (48 frames
 * ending in a throw to the left) and a defeated pose for the victory card. [tipX], [tipY]: its
 * crystal, as a share of the frame. [scale]: the frame's height relative to the others', when its
 * frame has extra room (bot_02's cast raises a ring of fire above its head), so the figures match.
 * From bot_04 on, the cast, idle loop and fatality clips are in an asset pack (extraanims up to bot_10, then
 * enemyanims), given by [PackArt.id] stand-ins; the still poses stay in the app, so the bot can stand still
 * until the pack is downloaded.
 */
class EnemyAvatar(
    val id: String,
    val idleRes: Int,
    val castRes: Int,
    val defeatedRes: Int,
    val tipX: Float,
    val tipY: Float,
    val glow: Int,
    val scale: Float = 1f,
    /** Its idle loop (see [Avatars.IDLE_FRAMES]), or null to stand still. */
    val idleAnimRes: Int? = null,
    /** A woman ("Finish her!" after you beat her), else a man ("Finish him!"). */
    val female: Boolean = false,
    /**
     * Its part in the fatalities: "scared" (its defeat video extended in Midjourney with a terrified look)
     * and the endings that continue it, by [Ending.clip] ("dust", "explode", "burrow", "happy"), each
     * [Avatars.FATALITY_ROWS] rows cut with its own crop (art/enemies/FATALITIES.md). One missing here
     * is drawn in code.
     */
    val fatalityClips: Map<String, Int> = emptyMap(),
)

/**
 * The opponents of the duel of the day ([DailyMage], Monday's first), made with Google Flow (art/daily/PLAN.md): each has a still
 * pose, a cast, an idle loop and a defeated pose. Their fatality endings are drawn in code.
 */
object DailyAvatars {
    private fun avatar(id: String, defeatedRes: Int, idleRes: Int, tipX: Float, tipY: Float, glow: Long, scale: Float, female: Boolean = false) =
        EnemyAvatar(id, idleRes, PackArt.id("${id}_cast1"), defeatedRes, tipX, tipY, glow.toInt(), scale, PackArt.id("${id}_idle"), female)

    private val byMage = mapOf(
        DailyMage.BRICTA to avatar("day_bricta", R.drawable.day_bricta_defeated, R.drawable.day_bricta, 0.12f, 0.20f, 0xFF8C6BFF, 1.04f, female = true),
        DailyMage.SCORCH to avatar("day_scorch", R.drawable.day_scorch_defeated, R.drawable.day_scorch, 0.20f, 0.25f, 0xFFFF7A2A, 0.98f),
        DailyMage.GRUMM to avatar("day_grumm", R.drawable.day_grumm_defeated, R.drawable.day_grumm, 0.16f, 0.23f, 0xFF3BE07A, 1.18f),
        DailyMage.GLOBBO to avatar("day_globbo", R.drawable.day_globbo_defeated, R.drawable.day_globbo, 0.15f, 0.28f, 0xFFFFC23A, 1.05f),
        DailyMage.FLEETA to avatar("day_fleeta", R.drawable.day_fleeta_defeated, R.drawable.day_fleeta, 0.16f, 0.22f, 0xFF39E0F0, 1.0f, female = true),
        DailyMage.MORROW to avatar("day_morrow", R.drawable.day_morrow_defeated, R.drawable.day_morrow, 0.16f, 0.31f, 0xFF5FEBD8, 1.08f),
        DailyMage.TEMPESTA to avatar("day_tempesta", R.drawable.day_tempesta_defeated, R.drawable.day_tempesta, 0.17f, 0.29f, 0xFFF04FE0, 1.06f, female = true),
    )

    val all: List<EnemyAvatar> = DailyMage.entries.map { byMage.getValue(it) }

    fun of(mage: DailyMage): EnemyAvatar = byMage.getValue(mage)

    /** Where the head is in the still pose, as a share of the frame (for a small portrait). */
    fun head(mage: DailyMage): PointF = when (mage) {
        DailyMage.BRICTA -> PointF(0.50f, 0.29f)
        DailyMage.SCORCH -> PointF(0.51f, 0.25f)
        DailyMage.GRUMM -> PointF(0.48f, 0.31f)
        DailyMage.GLOBBO -> PointF(0.48f, 0.33f)
        DailyMage.FLEETA -> PointF(0.48f, 0.27f)
        DailyMage.MORROW -> PointF(0.52f, 0.27f)
        DailyMage.TEMPESTA -> PointF(0.47f, 0.29f)
    }
}

object EnemyAvatars {
    /** By mage: the first mage (game level 3) wears the first. Mages without one yet are drawn. */
    val all = listOf(
        EnemyAvatar("bot_01", R.drawable.bot_01, R.drawable.bot_01_cast1, R.drawable.bot_01_defeated, 0.22f, 0.74f, 0xFF3FE0C8.toInt(), idleAnimRes = R.drawable.bot_01_idle, fatalityClips = mapOf(
            "scared" to R.drawable.bot_01_fatal_scared, "dust" to R.drawable.bot_01_fatal_dust, "explode" to R.drawable.bot_01_fatal_explode,
            "burrow" to R.drawable.bot_01_fatal_burrow, "happy" to R.drawable.bot_01_fatal_happy,
        )),
        // Cast made with Google Flow (Veo 3.1 Lite); its frame has room for the fire ring above the head.
        EnemyAvatar("bot_02", R.drawable.bot_02, R.drawable.bot_02_cast1, R.drawable.bot_02_defeated, 0.21f, 0.37f, 0xFFFFA63C.toInt(), scale = 1.19f, idleAnimRes = R.drawable.bot_02_idle, fatalityClips = mapOf(
            "scared" to R.drawable.bot_02_fatal_scared, "dust" to R.drawable.bot_02_fatal_dust, "explode" to R.drawable.bot_02_fatal_explode,
            "burrow" to R.drawable.bot_02_fatal_burrow, "happy" to R.drawable.bot_02_fatal_happy,
        )),
        // Made on a black background (cut-avatar.ps1 -BlackBg).
        EnemyAvatar("bot_03", R.drawable.bot_03, R.drawable.bot_03_cast1, R.drawable.bot_03_defeated, 0.75f, 0.12f, 0xFFA66BFF.toInt(), idleAnimRes = R.drawable.bot_03_idle, fatalityClips = mapOf(
            "scared" to R.drawable.bot_03_fatal_scared, "dust" to R.drawable.bot_03_fatal_dust, "explode" to R.drawable.bot_03_fatal_explode,
            "burrow" to R.drawable.bot_03_fatal_burrow, "happy" to R.drawable.bot_03_fatal_happy,
        )),
        EnemyAvatar("bot_04", R.drawable.bot_04, PackArt.id("bot_04_cast1"), R.drawable.bot_04_defeated, 0.78f, 0.31f, 0xFF7CFF6B.toInt(), idleAnimRes = PackArt.id("bot_04_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_04_fatal_scared"), "dust" to PackArt.id("bot_04_fatal_dust"), "explode" to PackArt.id("bot_04_fatal_explode"),
            "burrow" to PackArt.id("bot_04_fatal_burrow"), "happy" to PackArt.id("bot_04_fatal_happy"),
        )),
        EnemyAvatar("bot_05", R.drawable.bot_05, PackArt.id("bot_05_cast1"), R.drawable.bot_05_defeated, 0.18f, 0.15f, 0xFFFF4A4A.toInt(), idleAnimRes = PackArt.id("bot_05_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_05_fatal_scared"), "dust" to PackArt.id("bot_05_fatal_dust"), "explode" to PackArt.id("bot_05_fatal_explode"),
            "burrow" to PackArt.id("bot_05_fatal_burrow"), "happy" to PackArt.id("bot_05_fatal_happy"),
        )),
        // Cut with -Haze: her cast fills the frame with frost dust.
        EnemyAvatar("bot_06", R.drawable.bot_06, PackArt.id("bot_06_cast1"), R.drawable.bot_06_defeated, 0.29f, 0.12f, 0xFF8FE8FF.toInt(), idleAnimRes = PackArt.id("bot_06_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_06_fatal_scared"), "dust" to PackArt.id("bot_06_fatal_dust"), "explode" to PackArt.id("bot_06_fatal_explode"),
            "burrow" to PackArt.id("bot_06_fatal_burrow"), "happy" to PackArt.id("bot_06_fatal_happy"),
        )),
        // Cut with -Halo 30: her magenta crystal and bolt glow softly instead of in dark discs.
        EnemyAvatar("bot_07", R.drawable.bot_07, PackArt.id("bot_07_cast1"), R.drawable.bot_07_defeated, 0.73f, 0.07f, 0xFFFF4FD8.toInt(), idleAnimRes = PackArt.id("bot_07_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_07_fatal_scared"), "dust" to PackArt.id("bot_07_fatal_dust"), "explode" to PackArt.id("bot_07_fatal_explode"),
            "burrow" to PackArt.id("bot_07_fatal_burrow"), "happy" to PackArt.id("bot_07_fatal_happy"),
        )),
        EnemyAvatar("bot_08", R.drawable.bot_08, PackArt.id("bot_08_cast1"), R.drawable.bot_08_defeated, 0.75f, 0.20f, 0xFFFFE04A.toInt(), idleAnimRes = PackArt.id("bot_08_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_08_fatal_scared"), "dust" to PackArt.id("bot_08_fatal_dust"), "explode" to PackArt.id("bot_08_fatal_explode"),
            "burrow" to PackArt.id("bot_08_fatal_burrow"), "happy" to PackArt.id("bot_08_fatal_happy"),
        )),
        // Adepts and on (bots 9-18): made in Relax, cut with -BlackBg -Halo 30 (12 and 14-18 also -FrameBg; 16 -Close 6; 18 -Haze).
        EnemyAvatar("bot_09", R.drawable.bot_09, PackArt.id("bot_09_cast1"), R.drawable.bot_09_defeated, 0.27f, 0.14f, 0xFFF9991F.toInt(), idleAnimRes = PackArt.id("bot_09_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_09_fatal_scared"), "dust" to PackArt.id("bot_09_fatal_dust"), "explode" to PackArt.id("bot_09_fatal_explode"),
            "burrow" to PackArt.id("bot_09_fatal_burrow"), "happy" to PackArt.id("bot_09_fatal_happy"),
        )),
        EnemyAvatar("bot_10", R.drawable.bot_10, PackArt.id("bot_10_cast1"), R.drawable.bot_10_defeated, 0.71f, 0.11f, 0xFF72D9D1.toInt(), idleAnimRes = PackArt.id("bot_10_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_10_fatal_scared"), "dust" to PackArt.id("bot_10_fatal_dust"), "explode" to PackArt.id("bot_10_fatal_explode"),
            "burrow" to PackArt.id("bot_10_fatal_burrow"), "happy" to PackArt.id("bot_10_fatal_happy"),
        )),
        EnemyAvatar("bot_11", R.drawable.bot_11, PackArt.id("bot_11_cast1"), R.drawable.bot_11_defeated, 0.84f, 0.14f, 0xFF0FCDE5.toInt(), idleAnimRes = PackArt.id("bot_11_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_11_fatal_scared"), "dust" to PackArt.id("bot_11_fatal_dust"), "explode" to PackArt.id("bot_11_fatal_explode"),
            "burrow" to PackArt.id("bot_11_fatal_burrow"), "happy" to PackArt.id("bot_11_fatal_happy"),
        )),
        EnemyAvatar("bot_12", R.drawable.bot_12, PackArt.id("bot_12_cast1"), R.drawable.bot_12_defeated, 0.87f, 0.36f, 0xFFF4C546.toInt(), idleAnimRes = PackArt.id("bot_12_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_12_fatal_scared"), "dust" to PackArt.id("bot_12_fatal_dust"), "explode" to PackArt.id("bot_12_fatal_explode"),
            "burrow" to PackArt.id("bot_12_fatal_burrow"), "happy" to PackArt.id("bot_12_fatal_happy"),
        )),
        EnemyAvatar("bot_13", R.drawable.bot_13, PackArt.id("bot_13_cast1"), R.drawable.bot_13_defeated, 0.18f, 0.18f, 0xFF17D19E.toInt(), idleAnimRes = PackArt.id("bot_13_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_13_fatal_scared"), "dust" to PackArt.id("bot_13_fatal_dust"), "explode" to PackArt.id("bot_13_fatal_explode"),
            "burrow" to PackArt.id("bot_13_fatal_burrow"), "happy" to PackArt.id("bot_13_fatal_happy"),
        )),
        EnemyAvatar("bot_14", R.drawable.bot_14, PackArt.id("bot_14_cast1"), R.drawable.bot_14_defeated, 0.80f, 0.19f, 0xFFF0532D.toInt(), idleAnimRes = PackArt.id("bot_14_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_14_fatal_scared"), "dust" to PackArt.id("bot_14_fatal_dust"), "explode" to PackArt.id("bot_14_fatal_explode"),
            "burrow" to PackArt.id("bot_14_fatal_burrow"), "happy" to PackArt.id("bot_14_fatal_happy"),
        )),
        EnemyAvatar("bot_15", R.drawable.bot_15, PackArt.id("bot_15_cast1"), R.drawable.bot_15_defeated, 0.32f, 0.14f, 0xFF2CDDDF.toInt(), idleAnimRes = PackArt.id("bot_15_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_15_fatal_scared"), "dust" to PackArt.id("bot_15_fatal_dust"), "explode" to PackArt.id("bot_15_fatal_explode"),
            "burrow" to PackArt.id("bot_15_fatal_burrow"), "happy" to PackArt.id("bot_15_fatal_happy"),
        )),
        EnemyAvatar("bot_16", R.drawable.bot_16, PackArt.id("bot_16_cast1"), R.drawable.bot_16_defeated, 0.18f, 0.71f, 0xFFDD64F7.toInt(), idleAnimRes = PackArt.id("bot_16_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_16_fatal_scared"), "dust" to PackArt.id("bot_16_fatal_dust"), "explode" to PackArt.id("bot_16_fatal_explode"),
            "burrow" to PackArt.id("bot_16_fatal_burrow"), "happy" to PackArt.id("bot_16_fatal_happy"),
        )),
        EnemyAvatar("bot_17", R.drawable.bot_17, PackArt.id("bot_17_cast1"), R.drawable.bot_17_defeated, 0.83f, 0.30f, 0xFFF5912B.toInt(), idleAnimRes = PackArt.id("bot_17_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_17_fatal_scared"), "dust" to PackArt.id("bot_17_fatal_dust"), "explode" to PackArt.id("bot_17_fatal_explode"),
            "burrow" to PackArt.id("bot_17_fatal_burrow"), "happy" to PackArt.id("bot_17_fatal_happy"),
        )),
        EnemyAvatar("bot_18", R.drawable.bot_18, PackArt.id("bot_18_cast1"), R.drawable.bot_18_defeated, 0.77f, 0.11f, 0xFF6FE9F6.toInt(), idleAnimRes = PackArt.id("bot_18_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_18_fatal_scared"), "dust" to PackArt.id("bot_18_fatal_dust"), "explode" to PackArt.id("bot_18_fatal_explode"),
            "burrow" to PackArt.id("bot_18_fatal_burrow"), "happy" to PackArt.id("bot_18_fatal_happy"),
        )),
        // Sorcerers and warlocks (bots 19-28): made in Relax, cut with -BlackBg -Halo 30 and per bot
        // -FrameBg (19, 20, 22, 23, 27, 28), -Close 6 (23, 27, 28) or -Close 3 (21, 24-26), -Haze (27's smoke).
        EnemyAvatar("bot_19", R.drawable.bot_19, PackArt.id("bot_19_cast1"), R.drawable.bot_19_defeated, 0.17f, 0.15f, 0xFFF4982E.toInt(), idleAnimRes = PackArt.id("bot_19_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_19_fatal_scared"), "dust" to PackArt.id("bot_19_fatal_dust"), "explode" to PackArt.id("bot_19_fatal_explode"),
            "burrow" to PackArt.id("bot_19_fatal_burrow"), "happy" to PackArt.id("bot_19_fatal_happy"),
        )),
        EnemyAvatar("bot_20", R.drawable.bot_20, PackArt.id("bot_20_cast1"), R.drawable.bot_20_defeated, 0.32f, 0.26f, 0xFFF2D58A.toInt(), idleAnimRes = PackArt.id("bot_20_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_20_fatal_scared"), "dust" to PackArt.id("bot_20_fatal_dust"), "explode" to PackArt.id("bot_20_fatal_explode"),
            "burrow" to PackArt.id("bot_20_fatal_burrow"), "happy" to PackArt.id("bot_20_fatal_happy"),
        )),
        EnemyAvatar("bot_21", R.drawable.bot_21, PackArt.id("bot_21_cast1"), R.drawable.bot_21_defeated, 0.12f, 0.83f, 0xFFFF4A3A.toInt(), idleAnimRes = PackArt.id("bot_21_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_21_fatal_scared"), "dust" to PackArt.id("bot_21_fatal_dust"), "explode" to PackArt.id("bot_21_fatal_explode"),
            "burrow" to PackArt.id("bot_21_fatal_burrow"), "happy" to PackArt.id("bot_21_fatal_happy"),
        )),
        EnemyAvatar("bot_22", R.drawable.bot_22, PackArt.id("bot_22_cast1"), R.drawable.bot_22_defeated, 0.80f, 0.27f, 0xFF46D9C6.toInt(), idleAnimRes = PackArt.id("bot_22_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_22_fatal_scared"), "dust" to PackArt.id("bot_22_fatal_dust"), "explode" to PackArt.id("bot_22_fatal_explode"),
            "burrow" to PackArt.id("bot_22_fatal_burrow"), "happy" to PackArt.id("bot_22_fatal_happy"),
        )),
        EnemyAvatar("bot_23", R.drawable.bot_23, PackArt.id("bot_23_cast1"), R.drawable.bot_23_defeated, 0.16f, 0.42f, 0xFF7CF08C.toInt(), idleAnimRes = PackArt.id("bot_23_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_23_fatal_scared"), "dust" to PackArt.id("bot_23_fatal_dust"), "explode" to PackArt.id("bot_23_fatal_explode"),
            "burrow" to PackArt.id("bot_23_fatal_burrow"), "happy" to PackArt.id("bot_23_fatal_happy"),
        )),
        EnemyAvatar("bot_24", R.drawable.bot_24, PackArt.id("bot_24_cast1"), R.drawable.bot_24_defeated, 0.61f, 0.13f, 0xFF8FE6FF.toInt(), idleAnimRes = PackArt.id("bot_24_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_24_fatal_scared"), "dust" to PackArt.id("bot_24_fatal_dust"), "explode" to PackArt.id("bot_24_fatal_explode"),
            "burrow" to PackArt.id("bot_24_fatal_burrow"), "happy" to PackArt.id("bot_24_fatal_happy"),
        )),
        EnemyAvatar("bot_25", R.drawable.bot_25, PackArt.id("bot_25_cast1"), R.drawable.bot_25_defeated, 0.27f, 0.26f, 0xFFE05FDE.toInt(), idleAnimRes = PackArt.id("bot_25_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_25_fatal_scared"), "dust" to PackArt.id("bot_25_fatal_dust"), "explode" to PackArt.id("bot_25_fatal_explode"),
            "burrow" to PackArt.id("bot_25_fatal_burrow"), "happy" to PackArt.id("bot_25_fatal_happy"),
        )),
        EnemyAvatar("bot_26", R.drawable.bot_26, PackArt.id("bot_26_cast1"), R.drawable.bot_26_defeated, 0.86f, 0.16f, 0xFFFB44EF.toInt(), idleAnimRes = PackArt.id("bot_26_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_26_fatal_scared"), "dust" to PackArt.id("bot_26_fatal_dust"), "explode" to PackArt.id("bot_26_fatal_explode"),
            "burrow" to PackArt.id("bot_26_fatal_burrow"), "happy" to PackArt.id("bot_26_fatal_happy"),
        )),
        EnemyAvatar("bot_27", R.drawable.bot_27, PackArt.id("bot_27_cast1"), R.drawable.bot_27_defeated, 0.16f, 0.23f, 0xFF06DAF5.toInt(), idleAnimRes = PackArt.id("bot_27_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_27_fatal_scared"), "dust" to PackArt.id("bot_27_fatal_dust"), "explode" to PackArt.id("bot_27_fatal_explode"),
            "burrow" to PackArt.id("bot_27_fatal_burrow"), "happy" to PackArt.id("bot_27_fatal_happy"),
        )),
        EnemyAvatar("bot_28", R.drawable.bot_28, PackArt.id("bot_28_cast1"), R.drawable.bot_28_defeated, 0.40f, 0.14f, 0xFFF77C23.toInt(), idleAnimRes = PackArt.id("bot_28_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_28_fatal_scared"), "dust" to PackArt.id("bot_28_fatal_dust"), "explode" to PackArt.id("bot_28_fatal_explode"),
            "burrow" to PackArt.id("bot_28_fatal_burrow"), "happy" to PackArt.id("bot_28_fatal_happy"),
        )),
        // Warlocks to the final titan (bots 29-50): made in Relax, cut with -BlackBg -Halo 30 -Close 3, plus
        // -FrameBg (34, 35, 39-41, 45), -Shadow (34), -FadeSides 40 (winged 41-45, 50), -Haze (cosmic 46-49);
        // bot_30 uses -Close 18 instead, so its dark back armour stays solid.
        EnemyAvatar("bot_29", R.drawable.bot_29, PackArt.id("bot_29_cast1"), R.drawable.bot_29_defeated, 0.28f, 0.18f, 0xFF1ECF91.toInt(), idleAnimRes = PackArt.id("bot_29_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_29_fatal_scared"), "dust" to PackArt.id("bot_29_fatal_dust"), "explode" to PackArt.id("bot_29_fatal_explode"),
            "burrow" to PackArt.id("bot_29_fatal_burrow"), "happy" to PackArt.id("bot_29_fatal_happy"),
        )),
        EnemyAvatar("bot_30", R.drawable.bot_30, PackArt.id("bot_30_cast1"), R.drawable.bot_30_defeated, 0.26f, 0.20f, 0xFFE5D1B7.toInt(), idleAnimRes = PackArt.id("bot_30_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_30_fatal_scared"), "dust" to PackArt.id("bot_30_fatal_dust"), "explode" to PackArt.id("bot_30_fatal_explode"),
            "burrow" to PackArt.id("bot_30_fatal_burrow"), "happy" to PackArt.id("bot_30_fatal_happy"),
        )),
        EnemyAvatar("bot_31", R.drawable.bot_31, PackArt.id("bot_31_cast1"), R.drawable.bot_31_defeated, 0.15f, 0.24f, 0xFF23D9D6.toInt(), idleAnimRes = PackArt.id("bot_31_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_31_fatal_scared"), "dust" to PackArt.id("bot_31_fatal_dust"), "explode" to PackArt.id("bot_31_fatal_explode"),
            "burrow" to PackArt.id("bot_31_fatal_burrow"), "happy" to PackArt.id("bot_31_fatal_happy"),
        )),
        EnemyAvatar("bot_32", R.drawable.bot_32, PackArt.id("bot_32_cast1"), R.drawable.bot_32_defeated, 0.20f, 0.63f, 0xFFFF4040.toInt(), idleAnimRes = PackArt.id("bot_32_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_32_fatal_scared"), "dust" to PackArt.id("bot_32_fatal_dust"), "explode" to PackArt.id("bot_32_fatal_explode"),
            "burrow" to PackArt.id("bot_32_fatal_burrow"), "happy" to PackArt.id("bot_32_fatal_happy"),
        )),
        EnemyAvatar("bot_33", R.drawable.bot_33, PackArt.id("bot_33_cast1"), R.drawable.bot_33_defeated, 0.18f, 0.38f, 0xFFF5A030.toInt(), idleAnimRes = PackArt.id("bot_33_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_33_fatal_scared"), "dust" to PackArt.id("bot_33_fatal_dust"), "explode" to PackArt.id("bot_33_fatal_explode"),
            "burrow" to PackArt.id("bot_33_fatal_burrow"), "happy" to PackArt.id("bot_33_fatal_happy"),
        )),
        EnemyAvatar("bot_34", R.drawable.bot_34, PackArt.id("bot_34_cast1"), R.drawable.bot_34_defeated, 0.15f, 0.24f, 0xFF94E192.toInt(), idleAnimRes = PackArt.id("bot_34_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_34_fatal_scared"), "dust" to PackArt.id("bot_34_fatal_dust"), "explode" to PackArt.id("bot_34_fatal_explode"),
            "burrow" to PackArt.id("bot_34_fatal_burrow"), "happy" to PackArt.id("bot_34_fatal_happy"),
        )),
        EnemyAvatar("bot_35", R.drawable.bot_35, PackArt.id("bot_35_cast1"), R.drawable.bot_35_defeated, 0.29f, 0.30f, 0xFF9BD8FF.toInt(), idleAnimRes = PackArt.id("bot_35_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_35_fatal_scared"), "dust" to PackArt.id("bot_35_fatal_dust"), "explode" to PackArt.id("bot_35_fatal_explode"),
            "burrow" to PackArt.id("bot_35_fatal_burrow"), "happy" to PackArt.id("bot_35_fatal_happy"),
        )),
        EnemyAvatar("bot_36", R.drawable.bot_36, PackArt.id("bot_36_cast1"), R.drawable.bot_36_defeated, 0.25f, 0.20f, 0xFFC060FF.toInt(), idleAnimRes = PackArt.id("bot_36_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_36_fatal_scared"), "dust" to PackArt.id("bot_36_fatal_dust"), "explode" to PackArt.id("bot_36_fatal_explode"),
            "burrow" to PackArt.id("bot_36_fatal_burrow"), "happy" to PackArt.id("bot_36_fatal_happy"),
        )),
        EnemyAvatar("bot_37", R.drawable.bot_37, PackArt.id("bot_37_cast1"), R.drawable.bot_37_defeated, 0.30f, 0.11f, 0xFFFF3FA8.toInt(), idleAnimRes = PackArt.id("bot_37_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_37_fatal_scared"), "dust" to PackArt.id("bot_37_fatal_dust"), "explode" to PackArt.id("bot_37_fatal_explode"),
            "burrow" to PackArt.id("bot_37_fatal_burrow"), "happy" to PackArt.id("bot_37_fatal_happy"),
        )),
        EnemyAvatar("bot_38", R.drawable.bot_38, PackArt.id("bot_38_cast1"), R.drawable.bot_38_defeated, 0.11f, 0.13f, 0xFF3A7BFF.toInt(), idleAnimRes = PackArt.id("bot_38_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_38_fatal_scared"), "dust" to PackArt.id("bot_38_fatal_dust"), "explode" to PackArt.id("bot_38_fatal_explode"),
            "burrow" to PackArt.id("bot_38_fatal_burrow"), "happy" to PackArt.id("bot_38_fatal_happy"),
        )),
        EnemyAvatar("bot_39", R.drawable.bot_39, PackArt.id("bot_39_cast1"), R.drawable.bot_39_defeated, 0.21f, 0.29f, 0xFFEC7012.toInt(), idleAnimRes = PackArt.id("bot_39_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_39_fatal_scared"), "dust" to PackArt.id("bot_39_fatal_dust"), "explode" to PackArt.id("bot_39_fatal_explode"),
            "burrow" to PackArt.id("bot_39_fatal_burrow"), "happy" to PackArt.id("bot_39_fatal_happy"),
        )),
        EnemyAvatar("bot_40", R.drawable.bot_40, PackArt.id("bot_40_cast1"), R.drawable.bot_40_defeated, 0.88f, 0.16f, 0xFF6CEDCF.toInt(), idleAnimRes = PackArt.id("bot_40_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_40_fatal_scared"), "dust" to PackArt.id("bot_40_fatal_dust"), "explode" to PackArt.id("bot_40_fatal_explode"),
            "burrow" to PackArt.id("bot_40_fatal_burrow"), "happy" to PackArt.id("bot_40_fatal_happy"),
        )),
        EnemyAvatar("bot_41", R.drawable.bot_41, PackArt.id("bot_41_cast1"), R.drawable.bot_41_defeated, 0.79f, 0.21f, 0xFFF2E2B0.toInt(), idleAnimRes = PackArt.id("bot_41_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_41_fatal_scared"), "dust" to PackArt.id("bot_41_fatal_dust"), "explode" to PackArt.id("bot_41_fatal_explode"),
            "burrow" to PackArt.id("bot_41_fatal_burrow"), "happy" to PackArt.id("bot_41_fatal_happy"),
        )),
        EnemyAvatar("bot_42", R.drawable.bot_42, PackArt.id("bot_42_cast1"), R.drawable.bot_42_defeated, 0.73f, 0.08f, 0xFFFC5861.toInt(), idleAnimRes = PackArt.id("bot_42_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_42_fatal_scared"), "dust" to PackArt.id("bot_42_fatal_dust"), "explode" to PackArt.id("bot_42_fatal_explode"),
            "burrow" to PackArt.id("bot_42_fatal_burrow"), "happy" to PackArt.id("bot_42_fatal_happy"),
        )),
        EnemyAvatar("bot_43", R.drawable.bot_43, PackArt.id("bot_43_cast1"), R.drawable.bot_43_defeated, 0.27f, 0.70f, 0xFF45EBFA.toInt(), idleAnimRes = PackArt.id("bot_43_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_43_fatal_scared"), "dust" to PackArt.id("bot_43_fatal_dust"), "explode" to PackArt.id("bot_43_fatal_explode"),
            "burrow" to PackArt.id("bot_43_fatal_burrow"), "happy" to PackArt.id("bot_43_fatal_happy"),
        )),
        EnemyAvatar("bot_44", R.drawable.bot_44, PackArt.id("bot_44_cast1"), R.drawable.bot_44_defeated, 0.14f, 0.76f, 0xFFC27BFF.toInt(), idleAnimRes = PackArt.id("bot_44_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_44_fatal_scared"), "dust" to PackArt.id("bot_44_fatal_dust"), "explode" to PackArt.id("bot_44_fatal_explode"),
            "burrow" to PackArt.id("bot_44_fatal_burrow"), "happy" to PackArt.id("bot_44_fatal_happy"),
        )),
        EnemyAvatar("bot_45", R.drawable.bot_45, PackArt.id("bot_45_cast1"), R.drawable.bot_45_defeated, 0.13f, 0.20f, 0xFFE48624.toInt(), idleAnimRes = PackArt.id("bot_45_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_45_fatal_scared"), "dust" to PackArt.id("bot_45_fatal_dust"), "explode" to PackArt.id("bot_45_fatal_explode"),
            "burrow" to PackArt.id("bot_45_fatal_burrow"), "happy" to PackArt.id("bot_45_fatal_happy"),
        )),
        EnemyAvatar("bot_46", R.drawable.bot_46, PackArt.id("bot_46_cast1"), R.drawable.bot_46_defeated, 0.12f, 0.49f, 0xFF7FE6FF.toInt(), idleAnimRes = PackArt.id("bot_46_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_46_fatal_scared"), "dust" to PackArt.id("bot_46_fatal_dust"), "explode" to PackArt.id("bot_46_fatal_explode"),
            "burrow" to PackArt.id("bot_46_fatal_burrow"), "happy" to PackArt.id("bot_46_fatal_happy"),
        )),
        EnemyAvatar("bot_47", R.drawable.bot_47, PackArt.id("bot_47_cast1"), R.drawable.bot_47_defeated, 0.24f, 0.15f, 0xFFFF4FD0.toInt(), idleAnimRes = PackArt.id("bot_47_idle"), female = true, fatalityClips = mapOf(
            "scared" to PackArt.id("bot_47_fatal_scared"), "dust" to PackArt.id("bot_47_fatal_dust"), "explode" to PackArt.id("bot_47_fatal_explode"),
            "burrow" to PackArt.id("bot_47_fatal_burrow"), "happy" to PackArt.id("bot_47_fatal_happy"),
        )),
        EnemyAvatar("bot_48", R.drawable.bot_48, PackArt.id("bot_48_cast1"), R.drawable.bot_48_defeated, 0.16f, 0.66f, 0xFF4DEB8C.toInt(), idleAnimRes = PackArt.id("bot_48_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_48_fatal_scared"), "dust" to PackArt.id("bot_48_fatal_dust"), "explode" to PackArt.id("bot_48_fatal_explode"),
            "burrow" to PackArt.id("bot_48_fatal_burrow"), "happy" to PackArt.id("bot_48_fatal_happy"),
        )),
        EnemyAvatar("bot_49", R.drawable.bot_49, PackArt.id("bot_49_cast1"), R.drawable.bot_49_defeated, 0.21f, 0.17f, 0xFFFF4030.toInt(), idleAnimRes = PackArt.id("bot_49_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_49_fatal_scared"), "dust" to PackArt.id("bot_49_fatal_dust"), "explode" to PackArt.id("bot_49_fatal_explode"),
            "burrow" to PackArt.id("bot_49_fatal_burrow"), "happy" to PackArt.id("bot_49_fatal_happy"),
        )),
        EnemyAvatar("bot_50", R.drawable.bot_50, PackArt.id("bot_50_cast1"), R.drawable.bot_50_defeated, 0.22f, 0.21f, 0xFFFFF0C8.toInt(), idleAnimRes = PackArt.id("bot_50_idle"), fatalityClips = mapOf(
            "scared" to PackArt.id("bot_50_fatal_scared"), "dust" to PackArt.id("bot_50_fatal_dust"), "explode" to PackArt.id("bot_50_fatal_explode"),
            "burrow" to PackArt.id("bot_50_fatal_burrow"), "happy" to PackArt.id("bot_50_fatal_happy"),
        )),
    )

    /** The avatar of the k-th mage (0 = the first), or null if it has none yet. */
    fun forMage(k: Int): EnemyAvatar? = all.getOrNull(k)
}
