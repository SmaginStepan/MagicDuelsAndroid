package com.an0obis.magicduel.game

import kotlin.random.Random

/**
 * Online duels against other players (PVP.md): what the app and the duel server (server/, which
 * compiles this package) share. A duel runs in fixed ticks of [TICK] seconds, on the server and on
 * both phones, fed with the same taps at the same ticks.
 */
object Pvp {
    /**
     * The wire protocol's version: the server refuses ("update") an app with another one. Raised
     * whenever the duel rules change too, since the server and both phones must run the same duel
     * (2: the stalemate draw).
     */
    const val PROTOCOL = 2

    const val TICK_RATE = 60
    const val TICK = 1f / TICK_RATE

    /** Seconds of duel (after the intro) before the higher HP wins, or equal HP draws. */
    const val TIME_LIMIT = 300f

    const val INTRO_TIME = 1.6f

    /** Leagues by shown rating (PVP.md): Bronze 0–999, Silver 1000–1199, Gold 1200–1399, Platinum 1400–1599, Diamond 1600+. */
    val LEAGUE_FLOORS = intArrayOf(0, 1000, 1200, 1400, 1600)

    /** The league (0 Bronze … 4 Diamond) of a shown [rating]. */
    fun league(rating: Int): Int = LEAGUE_FLOORS.indexOfLast { rating >= it }.coerceAtLeast(0)

    /** The other player as an [Opponent]: a mage by the player's rules (the duel itself takes them from [PvpSetup]). */
    fun opponent(name: String): Opponent =
        Opponent(name, AvatarKind.MAGE, hp = Rules.PLAYER_HP, castTime = Rules.PLAYER_CAST_TIME, idleTime = 0f, wallChance = 0f)

    /**
     * The duel as [seat] (0 or 1) sees it: they are [Side.PLAYER], shooting from the left. Seat 0's
     * copy is the server's; seat 1's field is the mirror image. [seeds] are the two seats' spell-grid seeds.
     */
    fun battle(seat: Int, boardSeed: Long, seeds: LongArray, opponentName: String, timeLimit: Float = TIME_LIMIT): Battle {
        require(seat == 0 || seat == 1) { "seat $seat" }
        val start = Board.randomStart(Random(boardSeed), Element.active(Rules.START_ELEMENTS))
        return Battle(
            opponent(opponentName),
            startBoard = if (seat == 0) start else start.mirrored(),
            introTime = INTRO_TIME,
            pvp = PvpSetup(if (seat == 0) Side.PLAYER else Side.ENEMY, seeds[seat], seeds[1 - seat], timeLimit),
        )
    }

    /** The side [seat] plays in the copy of [viewer] (the server's copy is seat 0's). */
    fun sideOf(seat: Int, viewer: Int): Side = if (seat == viewer) Side.PLAYER else Side.ENEMY

    /** A field column as the other seat sees it. */
    fun mirrorColumn(column: Int): Int = Rules.COLS - 1 - column
}

/**
 * A tap in an online duel, applied between two ticks: a spell of the player's own grid, Cancel cast,
 * walls into a field column, Refresh all, or giving up. [key] names it on the wire (PVP.md).
 */
sealed class PvpInput(val key: String) {
    data class Cast(val row: Int, val col: Int) : PvpInput("cast")
    object Cancel : PvpInput("cancel")
    data class Wall(val column: Int) : PvpInput("wall")
    object Refresh : PvpInput("refresh")
    object Surrender : PvpInput("surrender")

    /** The same tap as the other seat sees it: walls go into the mirrored column; the rest is unchanged. */
    fun mirrored(): PvpInput = if (this is Wall) Wall(Pvp.mirrorColumn(column)) else this

    companion object {
        /** The tap named [key] with its numbers ([row] and [col] for a spell, [col] for walls), or null. */
        fun of(key: String, row: Int, col: Int): PvpInput? = when (key) {
            "cast" -> Cast(row, col)
            "cancel" -> Cancel
            "wall" -> Wall(col)
            "refresh" -> Refresh
            "surrender" -> Surrender
            else -> null
        }
    }
}

/**
 * A phone's copy of an online duel: the [battle] as [seat] sees it (it is [Side.PLAYER]), run tick by
 * tick only as far as the server has confirmed ([confirmed]: every tap stamped before that tick has
 * arrived), with each tap applied at the tick the server stamped it. Taps arrive in seat 0's frame.
 */
class PvpDuel(
    val seat: Int,
    private val boardSeed: Long,
    private val seeds: LongArray,
    private val opponentName: String,
    private val timeLimit: Float = Pvp.TIME_LIMIT,
) {
    var battle: Battle = Pvp.battle(seat, boardSeed, seeds, opponentName, timeLimit)
        private set

    /** Updates done: the copy is at the server's state of this tick. */
    var tick = 0
        private set

    /** The server's last heartbeat: the copy may run up to this tick. */
    var confirmed = 0
        private set

    /** Taps by stamped tick, each (seat, tap in seat 0's frame), in arrival order. */
    private val taps = HashMap<Int, MutableList<Pair<Int, PvpInput>>>()

    /** Taps this copy could not apply, or got too late: either means it no longer matches the server's. */
    var mismatches = 0
        private set

    /** How many ticks the copy is behind the server's last heartbeat. */
    val behind: Int get() = confirmed - tick

    /** Checksums to send to the server: (tick, hash) once a second of ticks ([takeChecksums]). */
    private val checksums = ArrayList<Pair<Int, Int>>()

    /**
     * The checksums taken since the last call, each (tick, hash). A checksum is taken as the copy
     * reaches a whole second of ticks, before that tick's taps (the server takes its own at the same
     * point: a tap stamped with that tick reaches it later), however early the taps arrived here.
     */
    fun takeChecksums(): List<Pair<Int, Int>> {
        if (checksums.isEmpty()) return emptyList()
        val out = checksums.toList()
        checksums.clear()
        return out
    }

    /** The server sent a tap by [bySeat], stamped [n], in seat 0's frame. */
    fun onTap(n: Int, bySeat: Int, input: PvpInput) {
        if (n < tick) {
            mismatches++
            return
        }
        taps.getOrPut(n) { ArrayList() } += bySeat to input
        applyDue()
    }

    /** A heartbeat: every tap stamped before [n] has been sent. */
    fun onTick(n: Int) {
        if (n > confirmed) confirmed = n
    }

    /** Runs up to [max] ticks, never past [confirmed]; returns how many ran. */
    fun advance(max: Int): Int {
        var done = 0
        applyDue()
        while (tick < confirmed && done < max) {
            battle.update(Pvp.TICK)
            tick++
            done++
            if (tick % Pvp.TICK_RATE == 0) checksums += tick to hash()
            applyDue()
        }
        return done
    }

    private fun applyDue() {
        val due = taps.remove(tick) ?: return
        for ((by, input) in due) {
            val mine = if (seat == 1) input.mirrored() else input
            if (!battle.apply(Pvp.sideOf(by, seat), mine)) mismatches++
        }
    }

    /**
     * Starts the copy over from the server's [log] of taps (after a reconnect) and replays it to tick
     * [n] at once. What happened during the replay is dropped (the screen shows the duel as it is now).
     */
    fun replay(log: List<Triple<Int, Int, PvpInput>>, n: Int) {
        battle = Pvp.battle(seat, boardSeed, seeds, opponentName, timeLimit)
        tick = 0
        confirmed = n
        mismatches = 0
        taps.clear()
        for ((at, by, input) in log) taps.getOrPut(at) { ArrayList() } += by to input
        advance(Int.MAX_VALUE)
        battle.drainEvents()
        checksums.clear() // the server has moved on from those
    }

    /** The copy's state hash in seat 0's frame, to compare with the server's ([Battle.stateHash]). */
    fun hash(): Int = battle.stateHash(mirrored = seat == 1)
}

/** Applies [input] by [side] (an online duel). Returns false if it can't be done right now. */
fun Battle.apply(side: Side, input: PvpInput): Boolean = when (input) {
    is PvpInput.Cast -> tryCast(side, input.row, input.col)
    PvpInput.Cancel -> cancelCast(side)
    is PvpInput.Wall -> tryCastWall(side, input.column)
    PvpInput.Refresh -> tryRefreshAll(side)
    PvpInput.Surrender -> surrender(side)
}

/** True if [side] could do [input] right now (the same checks as [apply], changing nothing). */
fun Battle.allows(side: Side, input: PvpInput): Boolean = when (input) {
    is PvpInput.Cast -> canCast(side, input.row, input.col)
    PvpInput.Cancel -> canCancel(side)
    is PvpInput.Wall -> canStartWall(side, input.column)
    PvpInput.Refresh -> canRefreshAll(side)
    PvpInput.Surrender -> !over
}
