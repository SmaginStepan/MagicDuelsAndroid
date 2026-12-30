package com.an0obis.magicduel.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Every animation the game looks for in an asset pack is in that pack, and nothing else is shipped there. */
class PackArtTest {
    /** The files in asset pack [pack], without their .webp. */
    private fun files(pack: String): Set<String> =
        File("../$pack/src/main/assets/anim").list().orEmpty().map { it.removeSuffix(".webp") }.toSet()

    private val drawables = File("src/main/res/drawable-nodpi").list().orEmpty().map { it.substringBefore('.') }.toSet()

    private val figures: Set<String> = (
        Avatars.all.flatMap { a -> a.castRes.toList() + listOfNotNull(a.defeatRes, a.reviveRes, a.idleAnimRes) + a.fatalityClips.values } +
            (EnemyAvatars.all + DailyAvatars.all).flatMap { b -> listOfNotNull(b.castRes, b.idleAnimRes) + b.fatalityClips.values }
        ).filter { PackArt.isPacked(it) }.map { PackArt.nameOf(it) }.toSet()

    /** Each element pack's sheets, going by the still pictures of them in the app, as Art.kt does. */
    private val elements: Set<String> = ElementPacks.paid.flatMap { p ->
        drawables.filter { it.startsWith(p.prefix) && it.endsWith("_still") }.map { it.replace("_still", "_anim") } + "${p.prefix}wall_break"
    }.toSet()

    @Test
    fun eachPackHasExactlyTheSheetsTheGameLooksFor() {
        val wanted = (figures + elements).groupBy { PackArt.packOf(it) }.mapValues { it.value.toSet() }
        assertEquals(setOf(PackArt.EXTRAS, PackArt.ENEMIES), wanted.keys)
        for ((pack, names) in wanted) assertEquals(pack, names, files(pack))
    }

    @Test
    fun theFirstRivalsAndTheFreeAvatarComeWithTheApp() {
        (Avatars.MAGE.castRes.toList() + listOf(Avatars.MAGE.defeatRes)).forEach { assertTrue(!PackArt.isPacked(it)) }
        EnemyAvatars.all.take(3).forEach { b -> assertTrue(b.id, !PackArt.isPacked(b.castRes)) }
        assertTrue(PackArt.isPacked(EnemyAvatars.all[3].castRes))
    }

    @Test
    fun everyElementPackHasAStillOfItsGlobesAndShots() {
        for (p in ElementPacks.paid) for (e in listOf("fire", "water", "earth", "air")) for (kind in listOf("orb", "proj")) {
            assertTrue("${p.prefix}${kind}_${e}_still" in drawables)
        }
    }

    @Test
    fun aSheetBelongsToThePackItsNameSays() {
        assertEquals(PackArt.EXTRAS, PackArt.packOf("bot_10_idle"))
        assertEquals(PackArt.ENEMIES, PackArt.packOf("bot_11_cast1"))
        assertEquals(PackArt.EXTRAS, PackArt.packOf("avatar_witch_defeat"))
        assertEquals(PackArt.EXTRAS, PackArt.packOf("grove_orb_fire_anim"))
        assertEquals(PackArt.EXTRAS, PackArt.packOf("day_grumm_cast1"))
    }
}
