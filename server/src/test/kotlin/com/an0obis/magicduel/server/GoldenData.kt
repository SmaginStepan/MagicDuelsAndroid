package com.an0obis.magicduel.server

import com.an0obis.magicduel.game.Battle
import com.an0obis.magicduel.game.EndReason
import com.an0obis.magicduel.game.Pvp
import com.an0obis.magicduel.game.PvpInput
import com.an0obis.magicduel.game.Rules
import com.an0obis.magicduel.game.Side
import com.an0obis.magicduel.game.SpellGrid
import com.an0obis.magicduel.game.apply
import java.io.File
import kotlin.random.Random

/**
 * Golden data for the iOS app's duel engine (ios/ on the ios-port branch, a Swift rewrite of game/):
 * what kotlin.random.Random gives for some seeds, and whole online duels with the state hash after
 * every tick, made by these rules. The Swift engine must reproduce them exactly, or an iPhone's copy of
 * a duel drifts from the server's and the Android player's (PVP.md). Run it again after a change to the
 * duel rules (when Pvp.PROTOCOL goes up):
 *   .\gradlew.bat -p server goldenData
 * It writes testdata/pvp/ at the repository root.
 */
fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "../testdata/pvp")
    out.mkdirs()
    File(out, "random.json").writeText(randomData())
    for ((name, duel) in duels()) {
        File(out, "duel_$name.json").writeText(duel.json())
        println("duel_$name: ${duel.summary()}")
    }
}

private val SEEDS = listOf(0L, 1L, -1L, 42L, 123456789012345L, Long.MIN_VALUE, Long.MAX_VALUE)

internal fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

private fun nums(v: Iterable<Number>) = v.joinToString(",", "[", "]")

internal fun randomData(): String {
    val entries = SEEDS.map { seed ->
        fun fresh() = Random(seed)
        val until = listOf(3, 4, 5, 8).joinToString(",\n      ") { n ->
            val r = fresh()
            "${q(n.toString())}: ${nums(List(100) { r.nextInt(n) })}"
        }
        val shuffles = fresh().let { r -> List(20) { nums(listOf(0, 1, 2, 3).shuffled(r)) } }
        """
        |  {
        |    "seed": ${q(seed.toString())},
        |    "nextInt": ${nums(fresh().let { r -> List(100) { r.nextInt() } })},
        |    "nextIntUntil": {
        |      $until
        |    },
        |    "nextInt_2_7": ${nums(fresh().let { r -> List(100) { r.nextInt(2, 7) } })},
        |    "nextFloatBits": ${nums(fresh().let { r -> List(100) { r.nextFloat().toRawBits() } })},
        |    "shuffled0123": [${shuffles.joinToString(",")}]
        |  }
        """.trimMargin()
    }
    return """
        |{
        |  "about": "kotlin.random.Random(seed) outputs, made by server/src/test/kotlin/com/an0obis/magicduel/server/GoldenData.kt. Each list comes from a fresh Random(seed) (each nextIntUntil list too); within a list the calls follow one another. nextInt_2_7 is nextInt(2, 7): from 2, until 7 (excluded). nextFloatBits are nextFloat().toRawBits(). shuffled0123 are 20 calls of listOf(0, 1, 2, 3).shuffled(random) on one generator. 64-bit seeds are strings.",
        |  "seeds": [
        |${entries.joinToString(",\n")}
        |  ]
        |}
        |""".trimMargin()
}

internal class Tap(val tick: Int, val seat: Int, val input: PvpInput) {
    fun json(): String {
        val (row, col) = when (input) {
            is PvpInput.Cast -> input.row to input.col
            is PvpInput.Wall -> 0 to input.column
            else -> 0 to 0
        }
        return "[$tick,$seat,${q(input.key)},$row,$col]"
    }
}

internal class Duel(
    val boardSeed: Long,
    val seeds: LongArray,
    val timeLimit: Float,
    val startBoard: List<String>,
    val startGrids: List<List<List<String>>>,
    val taps: List<Tap>,
    val hashes: List<Int>,
    val end: Battle,
    val endTick: Int,
) {
    val reason: EndReason? get() = end.endReason
    val keys: Set<String> get() = taps.map { it.input.key }.toSet()

    fun summary() = "${reason} at tick $endTick, winner ${winnerSeat()}, hp ${end.player.hp}/${end.enemy.hp}, " +
        "${taps.size} taps ${taps.groupingBy { it.input.key }.eachCount()}"

    /** The winner's seat: the server's copy is seat 0's, so the player is seat 0. */
    fun winnerSeat(): Int? = when (end.winner) {
        Side.PLAYER -> 0
        Side.ENEMY -> 1
        null -> null
    }

    fun json(): String {
        val grids = startGrids.joinToString(",\n    ", "[\n    ", "\n  ]") { grid ->
            grid.joinToString(", ", "[", "]") { row -> row.joinToString(",", "[", "]") { q(it) } }
        }
        val hashLines = hashes.chunked(Pvp.TICK_RATE).joinToString(",\n    ", "[\n    ", "\n  ]") { it.joinToString(",") }
        return """
            |{
            |  "about": "An online duel run by the game rules, made by server/src/test/kotlin/com/an0obis/magicduel/server/GoldenData.kt. Everything is in seat 0's frame (the server's copy: seat 0 is Side.PLAYER, shooting from the left). Ticks are Pvp.TICK (1/60 s) updates after Pvp.battle(seat 0, boardSeed, seeds, name, timeLimit). taps: [tick, seat, key, row, col], every tap the server accepted, in the order it applied them; a tap stamped n is applied after n ticks (row and col for a cast, col for a wall, 0 when unused). hashes[n] is Battle.stateHash(mirrored = false) after n ticks, before the taps stamped n (one line per second of ticks); seat 1's mirrored copy gives the same hashes with stateHash(mirrored = true). The duel is over after end.tick ticks (and that tick's taps, for a surrender); end.hash is the hash then. startBoard: rows top to bottom, F W E A elements, # wall, . empty. startGrids: seat 0's then seat 1's spell grid, rows top to bottom. 64-bit seeds are strings.",
            |  "protocol": ${Pvp.PROTOCOL},
            |  "boardSeed": ${q(boardSeed.toString())},
            |  "seeds": [${q(seeds[0].toString())},${q(seeds[1].toString())}],
            |  "timeLimit": $timeLimit,
            |  "startBoard": ${startBoard.joinToString(",", "[", "]") { q(it) }},
            |  "startGrids": $grids,
            |  "taps": ${taps.joinToString(",\n    ", "[\n    ", "\n  ]") { it.json() }},
            |  "end": {"tick": $endTick, "reason": ${q(reason.toString())}, "winner": ${winnerSeat()}, "drawn": ${end.drawn}, "hp": [${end.player.hp},${end.enemy.hp}], "hash": ${end.stateHash(false)}},
            |  "hashes": $hashLines
            |}
            |""".trimMargin()
    }
}

private fun gridOf(grid: SpellGrid): List<List<String>> = List(grid.rows) { r -> List(grid.cols) { c -> grid[r, c].name } }

/**
 * Plays an online duel the way the server and seat 1's phone do: random taps (each tick, a tap with
 * [tapChance]; casts most of the time), those the server's copy accepts applied to both copies at the
 * same tick. Seat 1's mirrored copy must give the same hash every tick. [surrenderAt]: seat 1 gives up then.
 */
private fun play(seed: Long, tapChance: Float, timeLimit: Float = Pvp.TIME_LIMIT, surrenderAt: Int = -1, castsOnly: Boolean = false): Duel {
    val random = Random(seed)
    val boardSeed = random.nextLong()
    val seeds = longArrayOf(random.nextLong(), random.nextLong())
    val server = Pvp.battle(0, boardSeed, seeds, "B", timeLimit)
    val mirror = Pvp.battle(1, boardSeed, seeds, "A", timeLimit)
    val startBoard = server.board.describe()
    val startGrids = listOf(gridOf(server.spells), gridOf(server.enemySpells!!))
    val taps = ArrayList<Tap>()
    val hashes = ArrayList<Int>()
    val cap = ((timeLimit + Pvp.INTRO_TIME + 5f) * Pvp.TICK_RATE).toInt()
    var n = 0
    while (true) {
        val h = server.stateHash(mirrored = false)
        check(mirror.stateHash(mirrored = true) == h) { "seat copies differ at tick $n (seed $seed)" }
        hashes += h
        if (server.over) break
        check(n < cap) { "no end by tick $cap (seed $seed)" }
        val candidates = ArrayList<Pair<Int, PvpInput>>()
        if (n == surrenderAt) candidates += 1 to PvpInput.Surrender
        while (random.nextFloat() < tapChance && candidates.size < 4) {
            val seat = random.nextInt(2)
            val input = if (castsOnly) PvpInput.Cast(random.nextInt(Rules.GRID_ROWS), random.nextInt(Rules.GRID_COLS))
            else when (random.nextInt(10)) {
                0 -> PvpInput.Cancel
                1 -> PvpInput.Wall(random.nextInt(Rules.COLS))
                2 -> PvpInput.Refresh
                else -> PvpInput.Cast(random.nextInt(Rules.GRID_ROWS), random.nextInt(Rules.GRID_COLS))
            }
            candidates += seat to input
        }
        for ((seat, input) in candidates) {
            if (server.apply(Pvp.sideOf(seat, 0), input)) {
                taps += Tap(n, seat, input)
                check(mirror.apply(Pvp.sideOf(seat, 1), input.mirrored())) { "seat 1's copy refused $input at tick $n" }
            }
        }
        if (server.over) break
        server.update(Pvp.TICK)
        mirror.update(Pvp.TICK)
        n++
    }
    check(server.endReason == mirror.endReason && server.drawn == mirror.drawn)
    return Duel(boardSeed, seeds, timeLimit, startBoard, startGrids, taps, hashes, server, n)
}

/** The first duel from seeds [from]… that [ok] accepts. */
private fun search(from: Long, tries: Int = 5000, make: (Long) -> Duel, ok: (Duel) -> Boolean): Duel {
    for (seed in from until from + tries) {
        val d = make(seed)
        if (ok(d)) return d
    }
    error("no duel found from seed $from")
}

private val ALL_KEYS = setOf("cast", "cancel", "wall", "refresh")

internal fun duels(): List<Pair<String, Duel>> = listOf(
    // Won on HP, with every kind of tap.
    "hp" to search(1000, make = { play(it, 0.04f) }) { it.reason == EndReason.HP && it.keys.containsAll(ALL_KEYS) },
    // Many taps, often several in one tick by both seats.
    "busy" to search(2000, tries = 50, make = { play(it, 0.3f) }) { it.keys.containsAll(ALL_KEYS) },
    // Seat 1 gives up 20 seconds in.
    "surrender" to search(3000, make = { play(it, 0.04f, surrenderAt = 20 * Pvp.TICK_RATE) }) {
        it.reason == EndReason.SURRENDER && it.keys.containsAll(ALL_KEYS)
    },
    // A 30-second time limit decides by HP.
    "time" to search(4000, make = { play(it, 0.02f, timeLimit = 30f) }) { it.reason == EndReason.TIME && !it.end.drawn },
    // The field fills with globes and no line of three: a draw.
    "stalemate" to search(5000, tries = 20000, make = { play(it, 0.05f, castsOnly = true) }) { it.reason == EndReason.STALEMATE },
)
