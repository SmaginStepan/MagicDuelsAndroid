package com.an0obis.magicduel.ui

import kotlin.random.Random

/**
 * Random mage names, such as Maldor or Zorethas, for players who haven't chosen a name, so the
 * leaderboard isn't full of players called "You" (PrimeTestLab report 12375, M-01 and S-01).
 *
 * A name is a first part, an optional joining vowel and an ending: about 1,600 names, all far shorter
 * than the name limit. Russian gets the same names in Cyrillic.
 */
object MageNames {
    private val STARTS = listOf(
        "Al" to "Ал", "Bel" to "Бел", "Cor" to "Кор", "Dra" to "Дра", "El" to "Эл",
        "Fen" to "Фен", "Gal" to "Гал", "Hal" to "Хал", "Il" to "Ил", "Kel" to "Кел",
        "Lor" to "Лор", "Mal" to "Мал", "Mor" to "Мор", "Nim" to "Ним", "Or" to "Ор",
        "Ral" to "Рал", "Sar" to "Сар", "Thal" to "Тал", "Val" to "Вал", "Zor" to "Зор",
    )
    private val JOINS = listOf("" to "", "a" to "а", "e" to "е", "i" to "и", "o" to "о")
    private val ENDS = listOf(
        "dor" to "дор", "ric" to "рик", "mir" to "мир", "wen" to "вен", "thas" to "тас",
        "ion" to "ион", "dris" to "дрис", "gon" to "гон", "win" to "вин", "ra" to "ра",
        "ius" to "иус", "as" to "ас", "iel" to "иэль", "rin" to "рин", "nor" to "нор",
        "vyn" to "вин", "zar" to "зар", "lith" to "лит", "mund" to "мунд", "eth" to "эт",
    )

    /** A random name in the game's language [language] ("en", "ru" or "es"). */
    fun random(language: String, rnd: Random = Random.Default): String {
        val ru = language == "ru"
        fun pick(parts: List<Pair<String, String>>) = parts[rnd.nextInt(parts.size)].let { if (ru) it.second else it.first }
        val start = pick(STARTS)
        val end = pick(ENDS)
        // No joining vowel before an ending that starts with a vowel (Malion, not Malaion).
        val join = if (end.first().lowercaseChar() in "aeiouаеиоуэ") "" else pick(JOINS)
        return start + join + end
    }
}
