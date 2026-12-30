package com.an0obis.magicduel.server

import com.an0obis.magicduel.game.Aim
import com.an0obis.magicduel.game.Battle
import com.an0obis.magicduel.game.BattleEvent
import com.an0obis.magicduel.game.Board
import com.an0obis.magicduel.game.Cell
import com.an0obis.magicduel.game.DailyDuel
import com.an0obis.magicduel.game.DailyMage
import com.an0obis.magicduel.game.Element
import com.an0obis.magicduel.game.Move
import com.an0obis.magicduel.game.Rules
import com.an0obis.magicduel.game.Side
import com.an0obis.magicduel.game.Spell
import com.an0obis.magicduel.game.WallSpell
import java.io.File
import java.util.stream.IntStream
import kotlin.random.Random

/**
 * Makes the duels of the day (GAME_RULES.md, "Duel of the day"): a year of them, 52 weeks from Monday to
 * Sunday, each checked by playing it with the game's own rules.
 *   .\gradlew.bat -p server dailyDuels
 * It writes the app's duels (args[0]) and the master's casts for each (args[1], for the tests and the iOS app).
 * args[2]: how many weeks (a few, to try something out), or "keep" (-Pkeep): the duels stay as they are, with the same HP, and
 * only the master's casts are searched for again. For a change of the opponents' speed that should make the duels harder or
 * easier; a duel that no longer has a master's result is replaced by a new one.
 *
 * For each day it makes many starting fields that fit the opponent's theme and keeps the ones where a single
 * spell sets off the biggest chain reaction. With each of the best it plays duels as a beginner would (no walls, no
 * refresh), which gives the opponent's HP: as much as a beginner beats about as often as [Theme.beginnerWins].
 * Then it searches for the master's result, the fewest casts that win, and keeps the duel with the best show; one that
 * clears the field on the way ([Rules.CLEAR_DAMAGE]) counts for more. The fields that fall in then are fixed too.
 */
fun main(args: Array<String>) {
    val kept = if (args.getOrNull(2) == "keep") File(args[0]).readLines().map { DailyDuel.parse(it) } else null
    val days = kept?.size ?: ((args.getOrNull(2)?.toInt() ?: 52) * 7)
    val began = System.nanoTime()
    val made = IntStream.range(0, days).parallel().mapToObj { i ->
        kept?.let { again(it[i], i) ?: make(i).also { new -> println("day $i is new: ${new.duel.line()}") } } ?: make(i)
    }.toList()
    File(args[0]).apply { parentFile.mkdirs() }.writeText(made.joinToString("") { it.duel.line() + "\n" })
    File(args[1]).apply { parentFile.mkdirs() }.writeText(made.joinToString("") { m -> m.play.moves.joinToString(" ") { code(it) } + "\n" })
    for ((mage, all) in made.groupBy { it.duel.mage }) {
        println(
            "%-9s HP %d-%d, par %s, longest chain %s, biggest hit %d on average, field cleared in %d%%, beginners win %d%%".format(
                mage, all.minOf { it.duel.hp }, all.maxOf { it.duel.hp },
                all.groupingBy { it.duel.par }.eachCount().toSortedMap(),
                all.groupingBy { it.play.chain }.eachCount().toSortedMap(),
                all.sumOf { it.play.hit } / all.size, 100 * all.count { it.play.cleared > 0 } / all.size, (100 * all.sumOf { it.beginners } / all.size).toInt(),
            )
        )
    }
    println("${made.size} duels in ${(System.nanoTime() - began) / 1_000_000_000} s")
}

/** What a duel of [mage] looks like: how full the field is, how the opponent plans, and how hard it should be. */
private class Theme(
    val globes: IntRange,
    val walls: IntRange = 0..0,
    /** How many rows may be full at the start: a shot into one backfires, which a beginner can do without. */
    val fullRows: Int = 1,
    /** The chance that a planned move is a wall (never two in a row), and how likely each element is in a shot (fire, water, earth, air). */
    val wallChance: Float = 0.12f,
    val elements: List<Int> = listOf(1, 1, 1, 1),
    val hp: IntRange,
    val beginnerWins: Double = 0.65,
    /** ... within this many seconds. */
    val time: Float = 200f,
)

private fun theme(mage: DailyMage): Theme = when (mage) {
    DailyMage.BRICTA -> Theme(globes = 9..13, wallChance = 0.8f, hp = 90..260)
    DailyMage.SCORCH -> Theme(globes = 10..14, elements = listOf(7, 1, 1, 1), hp = 90..260)
    DailyMage.GRUMM -> Theme(globes = 10..14, hp = 180..380, time = 330f)
    DailyMage.GLOBBO -> Theme(globes = 16..18, fullRows = 2, hp = 100..290)
    DailyMage.FLEETA -> Theme(globes = 9..13, hp = 60..140)
    DailyMage.MORROW -> Theme(globes = 8..12, walls = 4..6, hp = 80..260)
    DailyMage.TEMPESTA -> Theme(globes = 10..14, elements = listOf(0, 1, 0, 1), hp = 100..300, beginnerWins = 0.5)
}

private val ELEMENTS = Element.active(Rules.START_ELEMENTS)

private const val PLACES = Rules.GRID_ROWS * Rules.GRID_COLS

/** How many spells each place of the grid has before they start again, and how many moves the opponent has. */
private const val DEAL = 12
private const val MOVES = 40

/** How many fields a duel has to fall in when the field is cleared, before they start again. */
private const val REFILLS = 3

private class Made(val duel: DailyDuel, val play: Play, val beginners: Double)

private fun make(index: Int): Made {
    val mage = DailyMage.entries[index % 7]
    val theme = theme(mage)
    var best: Made? = null
    var round = 0
    // A round nearly always finds one; more rounds only if none of its duels was fit.
    while (best == null) {
        val random = Random(20261228L * 1000 + index * 100L + round++)
        val candidates = List(CANDIDATES) { candidate(mage, theme, random) }.mapNotNull { d ->
            val (hp, wins) = fairHp(d, mage, theme, random) ?: return@mapNotNull null
            d.duel(mage, hp) to wins
        }
        for ((duel, wins) in candidates) {
            val play = master(duel) ?: continue
            if (play.casts.size !in PAR) continue
            val made = Made(duel.withPar(play.casts.size), play, wins)
            if (best == null || made.play.show > best.play.show) best = made
        }
        check(round < 40) { "no duel for day $index ($mage)" }
    }
    return best
}

/** [duel] as it is, with the master's result and the beginners' wins found anew; null if the master has none in [PAR]. */
private fun again(duel: DailyDuel, index: Int): Made? {
    val play = master(duel)?.takeIf { it.casts.size in PAR } ?: return null
    val random = Random(20261230L * 1000 + index)
    val wins = (1..BEGINNERS).count { duel.battle().also { b -> beginner(b, random, theme(duel.mage).time) }.enemy.hp <= 0 }
    return Made(duel.withPar(play.casts.size), play, wins.toDouble() / BEGINNERS)
}

private const val CANDIDATES = 24

/** The master needs this many casts: fewer is over too soon, more is hard to see through. */
private val PAR = 3..7

private class Draft(val field: List<String>, val refills: List<List<String>>, val spells: List<String>, val moves: List<Move>)

private fun candidate(mage: DailyMage, theme: Theme, random: Random): Draft {
    val spells = List(PLACES) { String(CharArray(DEAL) { Board.code(ELEMENTS.random(random)) }) }
    // Of many fields, the one where the best spell at the start does the most.
    val field = generateSequence { field(theme, random) }.take(400).maxBy { f ->
        val board = Board.parse(*f.toTypedArray())
        (0 until PLACES).maxOf { p ->
            val lane = p / Rules.GRID_COLS
            if (Aim.backfires(board, lane)) 0 else Aim.damageOf(board.copy(), lane, Board.element(spells[p][0]))
        } + random.nextInt(20)
    }
    // Nobody knows which spells there will be when the field is filled again: the ones where some spell does the most.
    val refills = List(REFILLS) {
        generateSequence { field(theme, random, withWalls = false) }.take(60).maxBy { f ->
            val board = Board.parse(*f.toTypedArray())
            (0 until Rules.ROWS).filterNot { Aim.backfires(board, it) }.maxOf { lane -> ELEMENTS.maxOf { Aim.damageOf(board.copy(), lane, it) } } + random.nextInt(20)
        }
    }
    val moves = ArrayList<Move>()
    val bag = theme.elements.flatMapIndexed { i, n -> List(n) { ELEMENTS[i] } }
    while (moves.size < MOVES) {
        val last = moves.lastOrNull()
        val move = if (last !is WallSpell && random.nextFloat() < theme.wallChance) {
            WallSpell(Rules.WALL_COLUMNS.random(random))
        } else {
            Spell(bag.random(random), random.nextInt(Rules.ROWS))
        }
        moves += move
    }
    return Draft(field, refills, spells, moves)
}

/** A starting field at rest: every column stands on the floor, nothing explodes yet, at most [Theme.fullRows] rows are full. */
private fun field(theme: Theme, random: Random, withWalls: Boolean = true): List<String> {
    while (true) {
        val globes = theme.globes.random(random)
        val walls = if (withWalls && theme.walls.last > 0) theme.walls.random(random) else 0
        val heights = IntArray(Rules.COLS) { 1 }
        var left = globes + walls - Rules.COLS
        while (left > 0) {
            val c = random.nextInt(Rules.COLS)
            if (heights[c] < Rules.ROWS) { heights[c]++; left-- }
        }
        if (heights.min() > theme.fullRows) continue
        val cells = Array(Rules.ROWS) { CharArray(Rules.COLS) { '.' } }
        val used = ArrayList<Cell>()
        for (c in 0 until Rules.COLS) for (r in Rules.ROWS - heights[c] until Rules.ROWS) {
            // Neighbours are often alike, so that explosions reach far.
            val near = listOfNotNull(cells.getOrNull(r)?.getOrNull(c - 1), cells.getOrNull(r - 1)?.getOrNull(c)).filter { it != '.' }
            cells[r][c] = if (near.isNotEmpty() && random.nextFloat() < 0.35f) near.random(random) else Board.code(ELEMENTS.random(random))
            used += Cell(r, c)
        }
        used.shuffled(random).take(walls).forEach { cells[it.row][it.col] = '#' }
        val rows = cells.map { String(it) }
        if (Board.parse(*rows.toTypedArray()).findMatches().isEmpty()) return rows
    }
}

private fun Draft.duel(mage: DailyMage, hp: Int) = DailyDuel(mage, hp, 0, field, refills, spells, moves)

private const val STEP = 1f / 30f

/**
 * The HP a beginner beats about [Theme.beginnerWins] of the time, and how often exactly (in [Theme.time]); null if that is less than
 * the theme's least. The beginner looks at four spells that don't backfire and casts the one that does the most, two to four
 * seconds after the last cast, and never uses walls or Refresh all.
 */
private fun fairHp(draft: Draft, mage: DailyMage, theme: Theme, random: Random): Pair<Int, Double>? {
    val dealt = List(BEGINNERS) {
        val b = draft.duel(mage, ENDLESS).battle()
        beginner(b, random, theme.time)
        ENDLESS - b.enemy.hp
    }
    val hp = theme.hp.filter { it % 10 == 0 }.lastOrNull { hp -> dealt.count { it >= hp } >= theme.beginnerWins * BEGINNERS } ?: return null
    return hp to dealt.count { it >= hp }.toDouble() / BEGINNERS
}

private const val BEGINNERS = 40
private const val ENDLESS = 10_000

private fun beginner(b: Battle, random: Random, time: Float) {
    var pause = 2f
    while (!b.playerDown && !b.over && b.time < time) {
        if (b.player.isCasting) {
            pause = 2f + 2f * random.nextFloat()
        } else if (b.started) {
            pause -= STEP
            if (pause <= 0f) {
                val safe = (0 until PLACES).map { Cell(it / Rules.GRID_COLS, it % Rules.GRID_COLS) }.filterNot { Aim.backfires(b.board, it.row) }
                safe.shuffled(random).take(4).maxByOrNull { Aim.damageOf(b.board.copy(), it.row, b.spells[it.row, it.col]) }?.let { b.tryCast(it.row, it.col) }
            }
        }
        b.update(STEP)
        b.drainEvents()
    }
}

/**
 * A win of the master's: his [casts] (0 to 14 a spell of the grid row by row, 15 to 17 a wall button from the
 * left, 18 Refresh all), the longest chain reaction on the way, the most damage one cast did, and how often he cleared the field.
 */
class Play(val casts: List<Int>, val chain: Int, val hit: Int, val cleared: Int) {
    val moves: List<Int> get() = casts

    /** How good a show it is: long chains, big hits and a cleared field. */
    val show: Int get() = chain * 30 + hit + if (cleared > 0) 60 else 0
}

private const val WALLS = PLACES
private const val REFRESH = PLACES + 3

fun code(cast: Int): String = when {
    cast < WALLS -> "${cast / Rules.GRID_COLS + 1}${'a' + cast % Rules.GRID_COLS}"
    cast < REFRESH -> "#${Rules.WALL_COLUMNS.first + cast - WALLS + 1}"
    else -> "R"
}

/** Where a line of casts leads: the damage done so far, what the best next spell would do, and the field and spells as text. */
private class Line(val casts: List<Int>, val won: Boolean, val value: Double, val key: String, val chain: Int, val hit: Int, val cleared: Int)

/**
 * The fewest casts that win [duel], as far as a search finds them: from the start it tries every cast and
 * follows the [WIDTH] most promising lines, one cast further each time. The master waits until the field is still
 * and has thought for two seconds, then casts. His casts must also win for a quicker and a slower player ([PACES]), so that
 * the opponent's next move coming a moment sooner or later doesn't spoil them. Of the wins with the fewest casts the best show counts.
 */
private fun master(duel: DailyDuel): Play? {
    var lines = listOf(emptyList<Int>())
    repeat(PAR.last) {
        val next = lines.flatMap { l -> (0..REFRESH).mapNotNull { play(duel, l + it, STEP, THINK) } }
        val wins = next.filter { it.won }.map { Play(it.casts, it.chain, it.hit, it.cleared) }.sortedByDescending { it.show }
        // The search takes bigger steps than the game: at the game's own the casts have to win too.
        wins.firstOrNull { p -> PACES.all { play(duel, p.casts, 1f / 60f, it)?.won == true } }?.let { return it }
        lines = next.filter { !it.won }.sortedByDescending { it.value }.distinctBy { it.key }.take(WIDTH).map { it.casts }
    }
    return null
}

private const val WIDTH = 32
private const val THINK = 2f

/** How long before each cast a quicker or slower player may think, in seconds. */
private val PACES = listOf(1f, 1.5f, 2f, 2.5f, 3f)

/** Plays [casts] in [duel], each after the field has been still for [think] seconds; null if one can't be cast or he goes down. */
private fun play(duel: DailyDuel, casts: List<Int>, step: Float, think: Float): Line? {
    val b = duel.battle()
    var i = 0
    var rest = 0f
    var chain = 0
    var hit = 0
    var hitNow = 0
    var cleared = 0
    while (true) {
        b.update(step)
        for (e in b.drainEvents()) if (e is BattleEvent.Matched && e.target == Side.ENEMY) {
            chain = maxOf(chain, e.chain)
            hitNow = if (e.chain == 1) e.damage else hitNow + e.damage
            hit = maxOf(hit, hitNow)
        } else if (e is BattleEvent.FieldCleared && e.by == Side.PLAYER) {
            cleared++
            hit = maxOf(hit, hitNow + e.damage)
        }
        if (b.winner == Side.PLAYER) return Line(casts.take(i), i == casts.size, 0.0, "", chain, hit, cleared).takeIf { i == casts.size }
        if (b.playerDown || b.time > 240f) return null
        if (!b.started || b.player.isCasting || !b.still) { rest = 0f; continue }
        rest += step
        if (rest < think) continue
        if (i == casts.size) break
        val cast = casts[i++]
        val done = when {
            cast < WALLS -> !Aim.backfires(b.board, cast / Rules.GRID_COLS) && b.tryCast(cast / Rules.GRID_COLS, cast % Rules.GRID_COLS)
            cast < REFRESH -> b.tryCastWall(Rules.WALL_COLUMNS.first + cast - WALLS)
            else -> b.tryRefreshAll()
        }
        if (!done) return null
        rest = 0f
    }
    val left = b.enemy.hp
    // What the best next spell would do, the hit for a cleared field included.
    val soon = (0 until PLACES).filterNot { Aim.backfires(b.board, it / Rules.GRID_COLS) }.maxOfOrNull { p ->
        val after = b.board.copy()
        Aim.damageOf(after, p / Rules.GRID_COLS, b.spells[p / Rules.GRID_COLS, p % Rules.GRID_COLS]) + if (after.globeCount <= Rules.FEW_GLOBES) Rules.CLEAR_DAMAGE else 0
    }?.coerceAtMost(left) ?: 0
    val spells = (0 until PLACES).joinToString("") { Board.code(b.spells[it / Rules.GRID_COLS, it % Rules.GRID_COLS]).toString() }
    return Line(casts, false, duel.hp - left + 0.7 * soon + b.player.hp * 0.05, "$left ${b.board.describe()} $spells", chain, hit, cleared)
}
