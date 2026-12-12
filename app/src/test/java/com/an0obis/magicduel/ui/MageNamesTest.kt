package com.an0obis.magicduel.ui

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MageNamesTest {
    private val nameMax = 14 // GameView.NAME_MAX

    @Test
    fun namesFitTheNameLimitAndAreCapitalised() {
        val rnd = Random(1)
        for (language in listOf("en", "ru", "es")) {
            repeat(2000) {
                val name = MageNames.random(language, rnd)
                assertTrue(name, name.length in 4..nameMax)
                assertTrue(name, name.first().isUpperCase())
                assertTrue(name, name.none { it.isWhitespace() })
            }
        }
    }

    @Test
    fun russianNamesAreCyrillicAndOthersLatin() {
        val rnd = Random(2)
        repeat(500) {
            val ru = MageNames.random("ru", rnd)
            assertTrue(ru, ru.all { it in 'А'..'я' || it == 'ё' })
            val en = MageNames.random("en", rnd)
            assertTrue(en, en.all { it in 'A'..'Z' || it in 'a'..'z' })
        }
    }

    @Test
    fun manyDifferentNames() {
        val rnd = Random(3)
        val names = HashSet<String>()
        repeat(20000) { names += MageNames.random("en", rnd) }
        assertTrue("only ${names.size} names", names.size > 1000)
    }
}
