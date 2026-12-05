package com.an0obis.magicduel.server

import com.an0obis.magicduel.game.PvpDuel
import com.an0obis.magicduel.game.PvpInput
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The golden data in testdata/pvp (GoldenData.kt), which the iOS app's Swift duel engine is tested against. */
class GoldenDataTest {
    private val dir = File("../testdata/pvp")

    private fun read(name: String) = File(dir, name).readText().replace("\r\n", "\n")

    @Test
    fun goldenDataMatchesTheRules() {
        val stale = "is out of date with the duel rules: run .\\gradlew.bat -p server goldenData, and tell the iOS port"
        assertEquals(randomData(), read("random.json"), "testdata/pvp/random.json $stale")
        for ((name, duel) in duels()) assertEquals(duel.json(), read("duel_$name.json"), "testdata/pvp/duel_$name.json $stale")
    }

    /** A phone of either seat, fed each golden duel's taps, sends the golden hashes and ends the same way. */
    @Test
    fun phonesReplayTheGoldenDuels() {
        val files = dir.listFiles { f -> f.name.startsWith("duel_") }!!
        assertTrue(files.size >= 5)
        for (file in files) {
            val o = Json.parseToJsonElement(file.readText()).jsonObject
            val boardSeed = o["boardSeed"]!!.jsonPrimitive.content.toLong()
            val seeds = o["seeds"]!!.jsonArray.map { it.jsonPrimitive.content.toLong() }.toLongArray()
            val hashes = o["hashes"]!!.jsonArray.map { it.jsonPrimitive.int }
            val end = o["end"]!!.jsonObject
            val endTick = end["tick"]!!.jsonPrimitive.int
            assertEquals(endTick + 1, hashes.size, file.name)
            for (seat in 0..1) {
                val phone = PvpDuel(seat, boardSeed, seeds, "X", o["timeLimit"]!!.jsonPrimitive.float)
                for (t in o["taps"]!!.jsonArray) {
                    val a = t.jsonArray.map { it.jsonPrimitive }
                    phone.onTap(a[0].int, a[1].int, PvpInput.of(a[2].content, a[3].int, a[4].int)!!)
                }
                phone.onTick(endTick)
                phone.advance(Int.MAX_VALUE)
                val sums = phone.takeChecksums()
                assertEquals(endTick / 60, sums.size, "${file.name} seat $seat")
                for ((n, h) in sums) assertEquals(hashes[n], h, "${file.name} seat $seat tick $n")
                assertEquals(0, phone.mismatches, "${file.name} seat $seat")
                assertTrue(phone.battle.over, "${file.name} seat $seat")
                assertEquals(end["hash"]!!.jsonPrimitive.int, phone.hash(), "${file.name} seat $seat")
            }
        }
    }
}
