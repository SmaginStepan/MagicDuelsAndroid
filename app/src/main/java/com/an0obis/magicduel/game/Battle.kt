package com.an0obis.magicduel.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class Side {
    PLAYER, ENEMY;

    val opponent: Side get() = if (this == PLAYER) ENEMY else PLAYER

    /** Player shots enter the field from the left edge, enemy shots from the right edge. */
    val fromLeft: Boolean get() = this == PLAYER

    /**
     * Bot shots never backfire: into a full row they push anyway, and the globe pushed off the far
     * edge hits the player. Player shots into a full row backfire. If a wall blocks the row (the
     * stretch in front of it is full), anyone's shot pushes anyway and breaks that wall.
     */
    val pushesFullRows: Boolean get() = this == ENEMY
}

data class Shot(val element: Element, val lane: Int)

/**
 * What a caster can cast: a [Spell] that flies into a lane, or a [WallSpell] that conjures walls
 * into a field column.
 */
sealed interface Move

/** An element shot into [Shot.lane]. */
data class Spell(val shot: Shot) : Move {
    constructor(element: Element, lane: Int) : this(Shot(element, lane))
}

/** Walls in every empty cell of field column [column]. */
data class WallSpell(val column: Int) : Move

/**
 * Refresh all (the player's, from level 2): every spell of the grid is replaced. It takes as long as
 * the caster's quickest spell ([Caster.shortestCastTime]).
 */
object RefreshAll : Move

/**
 * A duellist: hit points plus the move currently being cast. Casting a spell into a lane takes
 * [Rules.castTime] of the caster's [baseCastTime] (longer for the top lanes); a wall takes
 * [Rules.wallCastTime], longer than any spell; both times [castScale] (the player's casts are
 * quicker, [Rules.PLAYER_CAST_SCALE], and a bot's [Opponent.castScale]). [laneScale] shrinks the lane part of every cast (late bots).
 */
class Caster(val side: Side, val maxHp: Int, val baseCastTime: Float, val castScale: Float = 1f, val laneScale: Float = 1f) {
    var hp = maxHp
        private set

    /** The move being cast, or null. */
    var castMove: Move? = null
        private set
    private var castT = 0f

    /** The element of the spell being cast (null when casting a wall or nothing). */
    val castElement: Element? get() = (castMove as? Spell)?.shot?.element

    /** The lane of the spell being cast, or -1. */
    val castLane: Int get() = (castMove as? Spell)?.shot?.lane ?: -1

    /** The column of the wall being cast, or -1. */
    val castWallColumn: Int get() = (castMove as? WallSpell)?.column ?: -1

    /** How long the current cast takes in total (it depends on the lane). */
    var castTime = 0f
        private set

    val isCasting: Boolean get() = castMove != null
    val castProgress: Float get() = if (isCasting) (castT / castTime).coerceIn(0f, 1f) else 0f

    /** Seconds since the current cast started (0 when not casting). */
    val castElapsed: Float get() = if (isCasting) castT else 0f

    /** How long casting [move] takes this caster. */
    fun castTimeOf(move: Move): Float = castScale * when (move) {
        is Spell -> Rules.castTime(baseCastTime, move.shot.lane, laneScale)
        is WallSpell -> Rules.wallCastTime(baseCastTime, laneScale)
        RefreshAll -> Rules.shortestCastTime(baseCastTime, laneScale)
    }

    /** This caster's quickest spell cast (into the bottom lane); avatars play their cast clips at this length. */
    val shortestCastTime: Float get() = castScale * Rules.shortestCastTime(baseCastTime, laneScale)

    internal fun startCast(move: Move) {
        castMove = move
        castT = 0f
        castTime = castTimeOf(move)
    }

    internal fun startCast(element: Element, lane: Int) = startCast(Spell(element, lane))

    internal fun cancelCast() {
        castMove = null
        castT = 0f
    }

    /** Advances the cast and returns the move once casting completes. */
    internal fun advance(dt: Float): Move? {
        val move = castMove ?: return null
        castT += dt
        if (castT < castTime) return null
        cancelCast()
        return move
    }

    internal fun takeDamage(amount: Int) {
        hp = (hp - amount).coerceAtLeast(0)
    }
}

class Projectile internal constructor(
    val owner: Side,
    val element: Element,
    val lane: Int,
    val flightTime: Float,
    /** Drawing only: picks the animation variant and loop phase; the globe it becomes keeps it. */
    val look: Int = Random.nextInt(LOOKS),
    /**
     * Drawing only: who made what flies (it wears their element pack). A shot's caster, or for a globe
     * pushed out of a full row ([State.EJECTED]) whoever shot that globe (null for a starting one).
     */
    val maker: Side? = owner,
) {
    /**
     * FLYING to the field, WAITING at its edge while the field is busy, BOUNCING back at its own
     * caster (backfire), EJECTED: a globe pushed out of a full row flying at the caster's opponent.
     */
    enum class State { FLYING, WAITING, BOUNCING, EJECTED, DONE }

    var state = State.FLYING
        internal set
    var flown = 0f
        internal set
    var bounceT = 0f
        internal set
    internal var arrivalOrder = 0L

    val progress: Float get() = (flown / flightTime).coerceIn(0f, 1f)
    val bounceProgress: Float get() = (bounceT / Rules.BACKFIRE_TIME).coerceIn(0f, 1f)
}

/** Things that happened during [Battle.update], for the screen to animate. */
sealed interface BattleEvent {
    data class CastStarted(val side: Side, val element: Element, val lane: Int) : BattleEvent

    /** The player cancelled a cast: nothing was fired and the dissolved spells in [cells] came back. */
    data class CastCancelled(val side: Side, val element: Element, val lane: Int, val cells: List<Cell>) : BattleEvent

    /** [side] started conjuring walls into field column [column]. */
    data class WallCastStarted(val side: Side, val column: Int) : BattleEvent

    /**
     * A wall cast was cancelled: by the player, or by the bot because its column's top cell was
     * taken meanwhile (it goes straight on to its next move).
     */
    data class WallCastCancelled(val side: Side, val column: Int) : BattleEvent

    /** [side]'s wall cast completed; the walls rise as soon as the field is still ([WallsRaised]). */
    data class WallCastDone(val side: Side, val column: Int) : BattleEvent

    /** Walls rose in [cells] (empty if the column had no room). */
    data class WallsRaised(val side: Side, val column: Int, val cells: List<Cell>) : BattleEvent

    /** Walls in [cells] broke: hit by a shot ([byShot]) or next to an explosion. */
    data class WallsBroken(val cells: List<Cell>, val byShot: Boolean) : BattleEvent
    data class Launched(val side: Side, val element: Element, val lane: Int) : BattleEvent
    data class Landed(val side: Side, val element: Element, val row: Int, val col: Int) : BattleEvent
    data class Backfired(val side: Side, val lane: Int) : BattleEvent
    data class BackfireHit(val side: Side, val damage: Int, val element: Element) : BattleEvent
    data class Matched(
        val cells: List<Cell>,
        val elements: List<Element>,
        val target: Side,
        val damage: Int,
        val chain: Int,
    ) : BattleEvent
    data class SpellsRefilled(val cells: List<Cell>) : BattleEvent

    /** You started a Refresh all: every spell dissolves, and its replacement grows during the cast. */
    object RefreshStarted : BattleEvent

    /**
     * You cancelled a Refresh all: the spells in [cells] came back unchanged (a new try brings the
     * same replacements), and Refresh all rests for [Rules.REFRESH_REST].
     */
    data class RefreshCancelled(val cells: List<Cell>) : BattleEvent

    /** Your Refresh all completed: every spell was replaced (a [SpellsRefilled] comes with it). */
    object RefreshDone : BattleEvent

    /** A shot by [by] pushed through a full row; the globe at the far edge flies out at the other side. */
    data class PushedOut(val by: Side, val lane: Int) : BattleEvent

    /** The globe pushed out of the field hit [target]. */
    data class PushOutHit(val target: Side, val damage: Int, val element: Element) : BattleEvent

    /**
     * [by]'s explosions left too few globes: these, [globes] with their [elements], fly at the other side, which takes
     * [damage] more, the [walls] that were left break, and new globes come ([FieldRefilled]).
     */
    data class FieldCleared(
        val by: Side,
        val damage: Int,
        val globes: List<Cell>,
        val elements: List<Element>,
        val walls: List<Cell>,
    ) : BattleEvent

    /** Against a bot the field filled up, with no empty cell left ([Battle.fullFieldLoses]): you lost ([PlayerDown] follows). */
    object FieldFull : BattleEvent

    /** New globes start falling into the empty field. */
    object FieldRefilled : BattleEvent
    data class GameOver(val winner: Side) : BattleEvent

    /**
     * An online duel was drawn ([Battle.drawn]): its time limit came with equal HP, or neither side
     * could cast anything without it backfiring ([EndReason.STALEMATE]).
     */
    object Draw : BattleEvent

    /** You reached 0 HP: the duel pauses until you revive (it starts over). */
    object PlayerDown : BattleEvent
}

/**
 * How a duel ended ([Battle.endReason]). STALEMATE (online, a draw): the field is full of globes, so
 * every shot of either side would backfire and no walls can rise.
 */
enum class EndReason { HP, TIME, SURRENDER, STALEMATE }

/**
 * An online duel against another player (PVP.md): both sides play by the player's rules (100 HP, casts
 * 20% quicker, shots into a full row backfire, walls and Refresh all), each with its own spell grid,
 * with no revive and a time limit. [firstSide] is the side of seat 0, whose moves are handled first
 * within a tick, so the server's copy (seat 0 is [Side.PLAYER]) and seat 1's mirrored copy (seat 1 is
 * [Side.PLAYER] there) stay exact mirror images. [playerSeed] and [enemySeed] seed the two spell grids.
 */
class PvpSetup(
    val firstSide: Side,
    val playerSeed: Long,
    val enemySeed: Long,
    val timeLimit: Float = Pvp.TIME_LIMIT,
)

/**
 * A duel with nothing left to chance (the duel of the day, [DailyDuel]): [dealer] says which spells come to
 * the player's grid, [moves] are the opponent's, and [refills] the fields (as rows of text, see [Board.parse]) that fall in
 * when the field was cleared; moves and refills come one after another and from the start again when they run out.
 * Whatever the player does, the same spells, moves and refills come in the same order.
 */
class DuelScript(val dealer: SpellGrid.Dealer, val moves: List<Move>, val refills: List<List<String>>)

/**
 * One duel. Call [update] every frame. Impacts are resolved one at a time:
 * a projectile that arrives while the field is still moving waits at the edge.
 */
class Battle(
    val opponent: Opponent,
    seed: Long = System.nanoTime(),
    startBoard: Board? = null,
    val introTime: Float = 1.6f,
    /** Set for an online duel against another player (see [PvpSetup]); null for the ladder. */
    val pvp: PvpSetup? = null,
    /** Set for a duel whose spells and opponent's moves are fixed beforehand (see [DuelScript]); null for random ones. */
    val script: DuelScript? = null,
    /** What falls in when the field is cleared the first time (a lesson's; rows of text, see [Board.parse]); null for a random field. */
    private val firstRefill: List<String>? = null,
) {
    /**
     * What the field is doing. FREEZE: a shot that stopped above an empty cell freezes into its globe
     * in place first ([Rules.FREEZE_TIME]); only then does it fall. CLEARED: the field was cleared (or filled up), and the new
     * globes are about to fall in ([clearHits]).
     */
    enum class Phase { IDLE, PUSH, FREEZE, FALL, POP, CLEARED }

    private val random = Random(seed)
    val elements: List<Element> = Element.active(opponent.elementCount)
    val board: Board = startBoard ?: if (clearHits) newField() else Board.randomStart(random, elements)
    val spells = if (pvp == null) SpellGrid(random, elements, script?.dealer) else SpellGrid(Random(pvp.playerSeed), elements)

    /** The other player's spell grid in an online duel (not shown); null against a bot. */
    val enemySpells: SpellGrid? = pvp?.let { SpellGrid(Random(it.enemySeed), elements) }
    val player = Caster(Side.PLAYER, Rules.PLAYER_HP, Rules.PLAYER_CAST_TIME, Rules.PLAYER_CAST_SCALE)
    val enemy = if (pvp == null) Caster(Side.ENEMY, opponent.hp, opponent.castTime, opponent.castScale, opponent.laneScale)
    else Caster(Side.ENEMY, Rules.PLAYER_HP, Rules.PLAYER_CAST_TIME, Rules.PLAYER_CAST_SCALE)

    /** True in an online duel against another player. */
    val isPvp: Boolean get() = pvp != null

    /**
     * Leaving too few globes on the field hits the other side and brings new ones ([Rules.CLEAR_DAMAGE]): on every level
     * but the first ([Opponent.clears]) and in the duel of the day, and not online (both phones and the server would
     * need the rule at the same time).
     */
    val clearHits: Boolean get() = pvp == null && opponent.clears

    /**
     * Against a bot (the ladder, the lessons, the duel of the day) a field with no empty cell left (globes and walls
     * everywhere) loses you the duel at once ([BattleEvent.FieldFull]). Online such a field is a draw instead
     * ([EndReason.STALEMATE]).
     */
    val fullFieldLoses: Boolean get() = pvp == null

    /** True if no cell of the field is empty. */
    private fun fieldFull(): Boolean = (0 until board.rows).all { r -> (0 until board.cols).none { board.isEmpty(r, it) } }

    /**
     * How many more globes have to go until the field is cleared ([clearHits]), 0 if there are few enough; null where
     * that rule doesn't hold. The screen counts it down above the field.
     */
    val globesToClear: Int? get() = if (clearHits) max(0, board.globeCount - Rules.FEW_GLOBES) else null

    /** A random field to begin or go on with where [clearHits] holds: it never has too few globes itself. */
    private fun newField(): Board = generateSequence { Board.randomStart(random, elements) }.first { it.globeCount >= Rules.REFILL_GLOBES }

    /** The sides in the order their moves are handled within an update: seat 0 first in an online duel. */
    private val sideOrder: List<Side> = if (pvp?.firstSide == Side.ENEMY) listOf(Side.ENEMY, Side.PLAYER) else listOf(Side.PLAYER, Side.ENEMY)

    private fun spellsOf(side: Side): SpellGrid = if (side == Side.PLAYER) spells else enemySpells ?: spells

    private val plannedMoves = ArrayDeque<Move>()

    /** How many moves the bot has planned so far. */
    private var planned = 0

    /**
     * The bot's visible plan: its next [Rules.BOT_SEQUENCE_LENGTH] moves (shots, and now and then a
     * wall), generated randomly in advance. The first one is cast next; once it has been cast it
     * leaves the queue and a newly planned move joins at the end.
     */
    val botQueue: List<Move> get() = plannedMoves

    init {
        if (pvp == null && opponent.fires) repeat(Rules.BOT_SEQUENCE_LENGTH) { plannedMoves.addLast(planMove()) }
    }

    /** The bot's next move to plan: the script's, or a random one. */
    private fun planMove(): Move {
        val n = planned++
        return script?.let { it.moves[n % it.moves.size] } ?: randomMove()
    }

    private fun randomMove(): Move =
        if (opponent.wallChance > 0f && random.nextFloat() < opponent.wallChance) WallSpell(Rules.WALL_COLUMNS.random(random))
        else Spell(elements.random(random), random.nextInt(Rules.ROWS))

    /** Wall casts that completed, waiting for the field to be still: (caster, column). */
    private val pendingWalls = ArrayDeque<Pair<Side, Int>>()

    /** The wall a sliding shot is about to break (it breaks when the shot gets there), or null. */
    var breakingWall: Cell? = null
        private set

    private var botWait = opponent.idleTime * 0.5f

    private val flying = ArrayList<Projectile>()
    val projectiles: List<Projectile> get() = flying

    var time = 0f
        private set
    val started: Boolean get() = time >= introTime
    var winner: Side? = null
        private set

    /** True when an online duel ended in a draw (equal HP at its time limit, or a [EndReason.STALEMATE]). */
    var drawn = false
        private set

    /** True while nothing moves on the field and nothing is on its way to it. */
    val still: Boolean get() = phase == Phase.IDLE && flying.isEmpty() && pendingWalls.isEmpty()

    /** True once the duel is decided: someone won, or (online) it was drawn. */
    val over: Boolean get() = winner != null || drawn

    /** How the duel ended, or null while it goes on. */
    var endReason: EndReason? = null
        private set

    /** Seconds left before an online duel's time limit (counted from the end of the intro); 0 against a bot. */
    val timeLeft: Float get() = pvp?.let { max(0f, it.timeLimit - max(0f, time - introTime)) } ?: 0f

    var phase = Phase.IDLE
        private set
    var phaseProgress = 0f
        private set
    private var phaseTime = 0f
    private var phaseDuration = 0f
    private var resolvingSide = Side.PLAYER
    private var chain = 0
    private var popping: Set<Cell> = emptySet()
    private var arrivals = 0L

    // The shot currently sliding through its row (PUSH phase).
    private var pushShot: Globe? = null
    private var pushRow = 0
    private var pushCol = 0
    private var pushFromLeft = true

    private val events = ArrayList<BattleEvent>()

    fun caster(side: Side): Caster = if (side == Side.PLAYER) player else enemy

    fun drainEvents(): List<BattleEvent> {
        if (events.isEmpty()) return emptyList()
        val out = ArrayList(events)
        events.clear()
        return out
    }

    /** The player taps the spell at (row, col). Returns false if it can't be cast right now. */
    fun tryCast(row: Int, col: Int): Boolean = tryCast(Side.PLAYER, row, col)

    /**
     * [side] casts the spell at (row, col) of its own grid (only the player against a bot; either
     * side online). Returns false if it can't be cast right now (see [canCast]).
     */
    fun tryCast(side: Side, row: Int, col: Int): Boolean {
        if (!canCast(side, row, col)) return false
        val element = spellsOf(side).take(row, col)
        caster(side).startCast(element, lane = row)
        events += BattleEvent.CastStarted(side, element, row)
        return true
    }

    /** True if [side] could cast the spell at (row, col) of its grid right now. */
    fun canCast(side: Side, row: Int, col: Int): Boolean {
        if (!canAct(side)) return false
        val grid = spellsOf(side)
        return row in 0 until grid.rows && col in 0 until grid.cols && grid.isAvailable(row, col)
    }

    /**
     * True if [side] may start a move now: the duel has begun and isn't over, and it isn't casting.
     * Against a bot only the player starts moves here (the bot follows its plan).
     */
    private fun canAct(side: Side): Boolean =
        started && !over && !playerDown && !caster(side).isCasting && (side == Side.PLAYER || pvp != null)

    /**
     * The player cancels the move being cast: nothing is fired, and the spells that dissolved when it
     * was tapped come back unchanged, so another spell can be cast right away. A cast can only be
     * cancelled once it has run for [Rules.CANCEL_DELAY]; a cancelled Refresh all rests for
     * [Rules.REFRESH_REST]. Returns false if there was nothing to cancel (yet).
     */
    fun cancelCast(): Boolean = cancelCast(Side.PLAYER)

    /** [side] cancels its cast, as [cancelCast] (the enemy only online). */
    fun cancelCast(side: Side): Boolean {
        if (over || (side == Side.ENEMY && pvp == null)) return false
        val caster = caster(side)
        if (caster.isCasting && caster.castElapsed < Rules.CANCEL_DELAY) return false
        return callOffCast(side)
    }

    /** True if [side] could cancel its cast right now (it has run for [Rules.CANCEL_DELAY]). */
    fun canCancel(side: Side): Boolean {
        val caster = caster(side)
        return !over && caster.isCasting && caster.castElapsed >= Rules.CANCEL_DELAY && (side == Side.PLAYER || pvp != null)
    }

    /**
     * Calls off [side]'s cast at once (cancelled, or you went down). Only the player's spell grid is
     * shown, so only its cells come with the events.
     */
    private fun callOffCast(side: Side = Side.PLAYER): Boolean {
        val caster = caster(side)
        when (val move = caster.castMove) {
            is Spell -> {
                caster.cancelCast()
                val cells = spellsOf(side).restore()
                events += BattleEvent.CastCancelled(side, move.shot.element, move.shot.lane, if (side == Side.PLAYER) cells else emptyList())
            }
            is WallSpell -> {
                caster.cancelCast()
                events += BattleEvent.WallCastCancelled(side, move.column)
            }
            RefreshAll -> {
                caster.cancelCast()
                val cells = spellsOf(side).restore()
                if (side == Side.PLAYER) {
                    refreshRestUntil = time + Rules.REFRESH_REST
                    events += BattleEvent.RefreshCancelled(cells)
                } else {
                    enemyRefreshRestUntil = time + Rules.REFRESH_REST
                }
            }
            null -> return false
        }
        return true
    }

    /** Refresh all unlocks with the walls (from level 2). */
    val refreshUnlocked: Boolean get() = opponent.walls

    /** Until this battle [time], a cancelled Refresh all rests ([Rules.REFRESH_REST]). */
    var refreshRestUntil = 0f
        private set

    /** The same for the other player's Refresh all in an online duel. */
    private var enemyRefreshRestUntil = 0f

    /** True while Refresh all rests after being cancelled. */
    val refreshResting: Boolean get() = time < refreshRestUntil

    /** True if the player could start a Refresh all right now. */
    fun canRefreshAll(): Boolean = canRefreshAll(Side.PLAYER)

    /** True if [side] could start a Refresh all right now (the enemy only online). */
    fun canRefreshAll(side: Side): Boolean =
        refreshUnlocked && canAct(side) && time >= (if (side == Side.PLAYER) refreshRestUntil else enemyRefreshRestUntil)

    /**
     * The player taps Refresh all: every spell dissolves and its replacement grows during a cast as long
     * as your quickest spell; when it completes, all of them are replaced. The replacements are chosen
     * the first time, so a cancelled refresh brings exactly the same ones when cast again.
     * Returns false if it can't be cast right now (see [canRefreshAll]).
     */
    fun tryRefreshAll(): Boolean = tryRefreshAll(Side.PLAYER)

    /** [side] starts a Refresh all of its own grid, as [tryRefreshAll] (the enemy only online). */
    fun tryRefreshAll(side: Side): Boolean {
        if (!canRefreshAll(side)) return false
        spellsOf(side).takeAll()
        caster(side).startCast(RefreshAll)
        if (side == Side.PLAYER) events += BattleEvent.RefreshStarted
        return true
    }

    /**
     * True if walls can be cast into field column [column] at all: walls are unlocked (not on the
     * first duel), [column] is one of [Rules.WALL_COLUMNS] (not an edge column) and its top cell (right
     * below its wall button) is empty.
     */
    fun canRaiseWall(column: Int): Boolean = opponent.walls && column in Rules.WALL_COLUMNS && board.isEmpty(0, column)

    /**
     * True if the player may start walls in [column]: they can be raised there ([canRaiseWall]) and
     * the bot isn't already casting walls into that same column. Otherwise the button is disabled.
     */
    fun canPlayerCastWall(column: Int): Boolean = canCastWall(Side.PLAYER, column)

    /** True if [side] may start walls in [column]: they can rise there and the other side isn't casting walls into it. */
    fun canCastWall(side: Side, column: Int): Boolean = canRaiseWall(column) && caster(side.opponent).castWallColumn != column

    /** True if [side] could start walls in [column] right now ([canCastWall], and it is free to act). */
    fun canStartWall(side: Side, column: Int): Boolean = canAct(side) && column in 0 until board.cols && canCastWall(side, column)

    /**
     * The player taps the wall button above field column [column]: after a long cast, walls rise in
     * every empty cell of that column. Returns false if it can't be cast right now (see [canPlayerCastWall]).
     */
    fun tryCastWall(column: Int): Boolean = tryCastWall(Side.PLAYER, column)

    /** [side] starts walls in [column], as [tryCastWall] (the enemy only online). */
    fun tryCastWall(side: Side, column: Int): Boolean {
        if (!canStartWall(side, column)) return false
        caster(side).startCast(WallSpell(column))
        events += BattleEvent.WallCastStarted(side, column)
        return true
    }

    /**
     * [side] gives up an online duel (it left, or was away too long): the other side wins at once.
     * Returns false against a bot or once the duel is over.
     */
    fun surrender(side: Side): Boolean {
        if (pvp == null || over) return false
        end(side.opponent, EndReason.SURRENDER)
        return true
    }

    /**
     * Against a bot you left the duel while it was on (for another mode, or the app was closed): it counts as lost, and
     * you go down as at 0 HP. Returns false online, once the duel is over or you are down already.
     */
    fun forfeit(): Boolean {
        if (pvp != null || over || playerDown) return false
        hurt(Side.PLAYER, player.hp)
        return true
    }

    /** True while a duel against a bot is on: leaving it now ([forfeit]) would lose it. */
    val inProgress: Boolean get() = pvp == null && started && !over && !playerDown

    fun update(dt: Float) {
        time += dt
        if (!over && !playerDown && started) {
            if (pvp != null) {
                // Online both sides are players; seat 0 goes first, the same on the server and both phones.
                for (side in sideOrder) advanceCast(side, dt)
            } else {
                advanceCast(Side.PLAYER, dt)
                updateBot(dt)
            }
            updateProjectiles(dt)
            if (pvp != null && !over && time - introTime >= pvp.timeLimit) timeUp()
            if (pvp != null && !over && stalemate()) draw(EndReason.STALEMATE)
        } else if (over || playerDown) {
            flying.removeAll { it.state == Projectile.State.DONE }
        }
        updateBoard(dt)
        animateGlobes(dt)
    }

    /** How many casts the player has completed so far: spells, walls and refreshes (cancelled ones don't count). */
    var playerCasts = 0
        private set

    /** Advances [side]'s cast; a completed one fires its shot, starts its walls or refreshes its grid. */
    private fun advanceCast(side: Side, dt: Float) {
        val move = caster(side).advance(dt)
        if (move != null && side == Side.PLAYER) playerCasts++
        when (move) {
            is Spell -> {
                launch(side, move.shot)
                val cells = spellsOf(side).refill()
                if (side == Side.PLAYER) events += BattleEvent.SpellsRefilled(cells)
            }
            is WallSpell -> {
                pendingWalls.addLast(side to move.column)
                events += BattleEvent.WallCastDone(side, move.column)
            }
            RefreshAll -> {
                val cells = spellsOf(side).finishRefreshAll()
                if (side == Side.PLAYER) {
                    events += BattleEvent.SpellsRefilled(cells)
                    events += BattleEvent.RefreshDone
                }
            }
            null -> Unit
        }
    }

    /** An online duel's time is up: the higher HP wins; equal HP is a draw. */
    private fun timeUp() {
        when {
            player.hp > enemy.hp -> end(Side.PLAYER, EndReason.TIME)
            enemy.hp > player.hp -> end(Side.ENEMY, EndReason.TIME)
            else -> draw(EndReason.TIME)
        }
    }

    /** An online duel ends with nobody winning. */
    private fun draw(reason: EndReason) {
        drawn = true
        endReason = reason
        player.cancelCast()
        enemy.cancelCast()
        flying.forEach { it.state = Projectile.State.DONE }
        events += BattleEvent.Draw
    }

    /**
     * Online, true when neither side can cast anything that lands: a shot of either side into any lane
     * would backfire (every row is full of globes, with no wall to break), so no walls can rise either
     * (they only go into empty cells), and Refresh all changes nothing on the field. Checked only once
     * the field is still and every shot has landed or bounced, so their damage counts first.
     */
    private fun stalemate(): Boolean =
        still && Side.entries.all { side -> (0 until board.rows).all { lane -> backfires(side, lane) } } &&
            Rules.WALL_COLUMNS.none(::canRaiseWall)

    /** True if a shot by [side] into [lane] would bounce back at it now (as [resolveImpact] decides). */
    private fun backfires(side: Side, lane: Int): Boolean =
        !board.canInsert(lane, side.fromLeft) && board.firstWall(lane, side.fromLeft) < 0 && !pushesFullRows(side)

    /** Bot shots into a full row push it ([Side.pushesFullRows]); online both sides are players and backfire. */
    private fun pushesFullRows(side: Side): Boolean = pvp == null && side.pushesFullRows

    private fun launch(side: Side, shot: Shot) {
        flying += Projectile(side, shot.element, shot.lane, Rules.FLIGHT_TIME)
        events += BattleEvent.Launched(side, shot.element, shot.lane)
    }

    private fun updateBot(dt: Float) {
        if (plannedMoves.isEmpty()) return
        if (enemy.isCasting) {
            // A wall cast into a column whose top cell has meanwhile been taken (by your walls, say)
            // is pointless: the bot drops it at once and goes straight on to its next move.
            (enemy.castMove as? WallSpell)?.let { wall ->
                if (!canRaiseWall(wall.column)) {
                    enemy.cancelCast()
                    events += BattleEvent.WallCastCancelled(Side.ENEMY, wall.column)
                    plannedMoves.removeFirst()
                    plannedMoves.addLast(planMove())
                    botWait = 0f
                    return
                }
            }
            val move = enemy.advance(dt) ?: return
            when (move) {
                is Spell -> launch(Side.ENEMY, move.shot)
                is WallSpell -> {
                    pendingWalls.addLast(Side.ENEMY to move.column)
                    events += BattleEvent.WallCastDone(Side.ENEMY, move.column)
                }
                RefreshAll -> Unit // the bot never refreshes
            }
            plannedMoves.removeFirst()
            plannedMoves.addLast(planMove())
            botWait = opponent.idleTime
        } else {
            botWait -= dt
            if (botWait <= 0f) {
                // Like the player, the bot can only raise walls in a column whose top cell is free:
                // a planned wall into a blocked column moves to a free one (or becomes a shot).
                (plannedMoves.first() as? WallSpell)?.let { wall ->
                    if (!canRaiseWall(wall.column)) {
                        val free = Rules.WALL_COLUMNS.filter(::canRaiseWall)
                        plannedMoves[0] = when {
                            // In a scripted duel the way out is fixed too: the first free column, or a shot that goes with the wall's column.
                            script != null -> free.firstOrNull()?.let(::WallSpell)
                                ?: Spell(elements[wall.column % elements.size], Rules.ROWS - 1 - wall.column)
                            free.isEmpty() -> Spell(elements.random(random), random.nextInt(Rules.ROWS))
                            else -> WallSpell(free.random(random))
                        }
                    }
                }
                when (val move = plannedMoves.first()) {
                    is Spell -> {
                        enemy.startCast(move)
                        events += BattleEvent.CastStarted(Side.ENEMY, move.shot.element, move.shot.lane)
                    }
                    is WallSpell -> {
                        enemy.startCast(move)
                        events += BattleEvent.WallCastStarted(Side.ENEMY, move.column)
                    }
                    RefreshAll -> Unit
                }
            }
        }
    }

    /** Raises the walls of a completed wall cast (the field is still). */
    private fun raiseWalls(side: Side, column: Int) {
        events += BattleEvent.WallsRaised(side, column, board.raiseWalls(column, side))
    }

    private fun updateProjectiles(dt: Float) {
        for (p in flying) {
            when (p.state) {
                Projectile.State.FLYING -> {
                    p.flown += dt
                    if (p.flown >= p.flightTime) {
                        p.state = Projectile.State.WAITING
                        p.arrivalOrder = arrivals++
                    }
                }
                Projectile.State.BOUNCING -> {
                    p.bounceT += dt
                    if (p.bounceT >= Rules.BACKFIRE_TIME) {
                        p.state = Projectile.State.DONE
                        events += BattleEvent.BackfireHit(p.owner, Rules.BACKFIRE_DAMAGE, p.element)
                        hurt(p.owner, Rules.BACKFIRE_DAMAGE)
                    }
                }
                Projectile.State.EJECTED -> {
                    p.bounceT += dt
                    if (p.bounceT >= Rules.BACKFIRE_TIME) {
                        p.state = Projectile.State.DONE
                        val target = p.owner.opponent
                        events += BattleEvent.PushOutHit(target, Rules.PUSH_OUT_DAMAGE, p.element)
                        hurt(target, Rules.PUSH_OUT_DAMAGE)
                    }
                }
                else -> Unit
            }
        }
        while (phase == Phase.IDLE && !over && !playerDown) {
            // Finished wall casts first: they only fill empty cells and the field stays still.
            pendingWalls.removeFirstOrNull()?.let { (side, column) ->
                raiseWalls(side, column)
                // Walls fill empty cells, so they can fill the field up too.
                loseIfFull()
                continue
            }
            val next = flying.filter { it.state == Projectile.State.WAITING }.minByOrNull { it.arrivalOrder } ?: break
            resolveImpact(next)
        }
        flying.removeAll { it.state == Projectile.State.DONE }
    }

    private fun resolveImpact(p: Projectile) {
        val fromLeft = p.owner.fromLeft
        val full = !board.canInsert(p.lane, fromLeft)
        val wall = board.firstWall(p.lane, fromLeft)
        if (backfires(p.owner, p.lane)) {
            // No free space in a row without walls: your spell strikes you. (In front of a wall the
            // shot pushes anyway, for you and the bot alike, and breaks the wall: see below.)
            p.state = Projectile.State.BOUNCING
            events += BattleEvent.Backfired(p.owner, p.lane)
            return
        }
        p.state = Projectile.State.DONE
        snapshotPositions()
        // The shot enters one cell outside the field edge and slides until it is blocked.
        val shot = Globe(p.element, p.look, p.owner).apply {
            fromCol = if (fromLeft) -1f else board.cols.toFloat()
            fromRow = p.lane.toFloat()
            drawCol = fromCol
            drawRow = fromRow
            inFlight = true
            headingRight = fromLeft
        }
        val col = when {
            full && wall >= 0 -> {
                // Blocked by a wall, but the shot pushes anyway (yours and the bot's): the globes in front of
                // the wall move one cell, the front one breaking into the wall's cell.
                breakingWall = Cell(p.lane, wall)
                board.pushThroughWall(p.lane, fromLeft, shot)
            }
            full -> {
                // Full row, but this caster pushes anyway: the far globe flies out at the opponent.
                breakingWall = null
                val out = board.pushThroughFullRow(p.lane, fromLeft, shot)
                flying += Projectile(p.owner, out.element, p.lane, 0f, out.look, out.owner).apply { state = Projectile.State.EJECTED }
                events += BattleEvent.PushedOut(p.owner, p.lane)
                if (fromLeft) 0 else board.cols - 1
            }
            else -> board.insert(p.lane, fromLeft, shot).also { c ->
                // A shot that stops in a wall's cell has hit it: the wall breaks when the shot gets there.
                breakingWall = if (wall >= 0 && c == wall) Cell(p.lane, wall) else null
            }
        }
        pushShot = shot
        pushRow = p.lane
        pushCol = col
        pushFromLeft = fromLeft
        resolvingSide = p.owner
        chain = 0
        startPhase(Phase.PUSH, max(0.1f, abs(col - shot.fromCol) / Rules.SHOT_SPEED))
    }

    /** The sliding shot stops and freezes into a crystal globe. */
    private fun freezeShot() {
        val shot = pushShot ?: return
        shot.inFlight = false
        shot.freeze = 1f
        events += BattleEvent.Landed(resolvingSide, shot.element, pushRow, pushCol)
        pushShot = null
    }

    private fun startPhase(next: Phase, duration: Float) {
        phase = next
        phaseTime = 0f
        phaseDuration = duration
        phaseProgress = 0f
    }

    private fun updateBoard(dt: Float) {
        if (phase == Phase.IDLE) return
        phaseTime += dt
        phaseProgress = (phaseTime / phaseDuration).coerceAtMost(1f)
        if (phaseTime < phaseDuration) return
        when (phase) {
            Phase.PUSH -> {
                // A shot that stopped over an empty cell freezes in place before it falls, so it never
                // drops in comet form; otherwise the field settles at once.
                breakingWall?.let {
                    board.removeWall(it.row, it.col)
                    events += BattleEvent.WallsBroken(listOf(it), byShot = true)
                    breakingWall = null
                }
                val falls = pushRow + 1 < board.rows && board.isEmpty(pushRow + 1, pushCol)
                freezeShot()
                if (falls) startPhase(Phase.FREEZE, Rules.FREEZE_TIME) else settle()
            }
            Phase.FREEZE -> settle()
            Phase.FALL -> checkMatches()
            Phase.POP -> {
                board.remove(popping)
                // An explosion breaks the walls right beside it in its row.
                val broken = board.breakWallsAround(popping)
                if (broken.isNotEmpty()) events += BattleEvent.WallsBroken(broken, byShot = false)
                popping = emptySet()
                settle()
            }
            Phase.CLEARED -> refill()
            Phase.IDLE -> Unit
        }
    }

    /** Gravity step: anything with empty cells below falls. */
    private fun settle() {
        snapshotPositions()
        if (board.applyGravity()) startPhase(Phase.FALL, Rules.FALL_TIME) else checkMatches()
    }

    private fun checkMatches() {
        val matches = board.findMatches()
        if (matches.isEmpty()) {
            phase = Phase.IDLE
            phaseProgress = 0f
            if (chain > 0 && clearHits && !over && !playerDown && board.globeCount <= Rules.FEW_GLOBES) cleared(resolvingSide)
            else loseIfFull()
            return
        }
        chain++
        val damage = Rules.matchDamage(matches.size, chain)
        val ordered = matches.sortedWith(compareBy({ it.row }, { it.col }))
        val elementsHit = ordered.map { board[it.row, it.col]!!.element }
        ordered.forEach { board[it.row, it.col]!!.popping = true }
        popping = matches
        events += BattleEvent.Matched(ordered, elementsHit, resolvingSide.opponent, damage, chain)
        hurt(resolvingSide.opponent, damage)
        startPhase(Phase.POP, Rules.POP_TIME)
    }

    /**
     * [by]'s explosions left too few globes: the last ones leave the field and hit the other side, and if the duel goes
     * on new globes come.
     */
    private fun cleared(by: Side) {
        val cells = (0 until board.rows).flatMap { r -> (0 until board.cols).map { Cell(r, it) } }
        val globes = cells.filter { board[it.row, it.col] != null }
        events += BattleEvent.FieldCleared(
            by, Rules.CLEAR_DAMAGE, globes, globes.map { board[it.row, it.col]!!.element }, cells.filter { board.isWall(it.row, it.col) },
        )
        board.clear()
        hurt(by.opponent, Rules.CLEAR_DAMAGE)
        if (!over && !playerDown) startPhase(Phase.CLEARED, Rules.CLEAR_TIME)
    }

    /**
     * Against a bot ([fullFieldLoses]) a still field with no empty cell left means you lost: you go down at once, as at
     * 0 HP. Checked before any waiting shot lands, so none backfires or pushes into the full field first.
     */
    private fun loseIfFull() {
        if (!fullFieldLoses || over || playerDown || phase != Phase.IDLE || !fieldFull()) return
        events += BattleEvent.FieldFull
        hurt(Side.PLAYER, player.hp)
    }

    /** How many times the field has been filled again. */
    private var refilled = 0

    /** What falls in next, once someone asked ([nextField]). */
    private var coming: Board? = null

    /**
     * The field that falls in when this one is cleared: the script's or the lesson's, or a random one as at the start of
     * a duel. Asking for it (the lessons do, to bring spells that fit it) doesn't change anything.
     */
    fun nextField(): Board = coming ?: run {
        val rows = script?.let { it.refills[refilled % it.refills.size] } ?: firstRefill?.takeIf { refilled == 0 }
        (rows?.let { Board.parse(*it.toTypedArray()) } ?: newField()).also { coming = it }
    }

    /** New globes fall into the empty field. */
    private fun refill() {
        board.dropIn(nextField())
        coming = null
        refilled++
        chain = 0
        events += BattleEvent.FieldRefilled
        startPhase(Phase.FALL, Rules.REFILL_FALL_TIME)
    }

    private fun hurt(side: Side, amount: Int) {
        if (over || playerDown) return
        val target = caster(side)
        target.takeDamage(amount)
        if (target.hp > 0) return
        if (side == Side.PLAYER && pvp == null) {
            // You are down, not out: the duel pauses until you revive (the screen starts the duel
            // over). Your cast is called off and every shot on its way vanishes.
            callOffCast()
            enemy.cancelCast()
            flying.forEach { it.state = Projectile.State.DONE }
            playerDown = true
            events += BattleEvent.PlayerDown
            return
        }
        // Online there is no revive: 0 HP loses, either side.
        end(side.opponent)
    }

    /**
     * For testing (the screen offers it in debug builds only): the enemy takes all its remaining HP
     * at once, so the round ends in your win exactly as if your last spell had landed. Not online.
     */
    fun debugWin(): Boolean {
        if (!started || over || playerDown || pvp != null) return false
        hurt(Side.ENEMY, enemy.hp)
        return true
    }

    private fun end(winner: Side, reason: EndReason = EndReason.HP) {
        this.winner = winner
        endReason = reason
        player.cancelCast()
        enemy.cancelCast()
        flying.forEach { it.state = Projectile.State.DONE }
        events += BattleEvent.GameOver(winner)
    }

    /**
     * A hash of an online duel's state in seat 0's frame ([mirrored]: this copy is seat 1's, whose
     * field is mirrored), so a phone's copy can be compared with the server's. Uses only what the
     * rules decide (no drawing-only values).
     */
    fun stateHash(mirrored: Boolean): Int {
        var h = 17
        fun mix(v: Int) {
            h = h * 31 + v
        }
        for (r in 0 until board.rows) for (c0 in 0 until board.cols) {
            val c = if (mirrored) board.cols - 1 - c0 else c0
            mix(board[r, c]?.element?.ordinal ?: if (board.isWall(r, c)) 100 else -1)
        }
        for (side in if (mirrored) listOf(Side.ENEMY, Side.PLAYER) else listOf(Side.PLAYER, Side.ENEMY)) {
            val k = caster(side)
            mix(k.hp)
            mix(k.castLane)
            mix(k.castElement?.ordinal ?: -1)
            mix(if (k.castWallColumn < 0 || !mirrored) k.castWallColumn else board.cols - 1 - k.castWallColumn)
            mix(if (k.castMove == RefreshAll) 1 else 0)
            mix(k.castElapsed.toRawBits())
        }
        mix(flying.size)
        mix(phase.ordinal)
        mix(time.toRawBits())
        return h
    }

    /**
     * True while you are at 0 HP and the duel is paused, waiting for the revive (the screen starts a
     * fresh duel at the same level). Nobody casts, nothing flies; the field only settles.
     */
    var playerDown = false
        private set

    private fun snapshotPositions() {
        board.forEachGlobe { r, c, g ->
            g.fromCol = c.toFloat()
            g.fromRow = r.toFloat()
            g.drawCol = g.fromCol
            g.drawRow = g.fromRow
        }
        board.settleWalls()
    }

    /** Where to draw the wall now at ([row], [col]), in rows: it falls with the globes (see [Board.applyGravity]). */
    fun wallDrawRow(row: Int, col: Int): Float {
        if (phase != Phase.FALL) return row.toFloat()
        val from = board.wallFromRow(row, col)
        return from + (row - from) * phaseProgress * phaseProgress
    }

    private fun animateGlobes(dt: Float) {
        val p = phaseProgress
        val shot = pushShot
        if (phase == Phase.PUSH && shot != null) {
            // The shot slides at constant speed; each globe ahead starts moving when the
            // shot (or the globes it already pushes) reaches it, like a train.
            val s = shot.fromCol + (pushCol - shot.fromCol) * p
            board.forEachGlobe { r, c, g ->
                g.drawRow = r.toFloat()
                g.drawCol = when {
                    r != pushRow -> c.toFloat()
                    g === shot -> s
                    pushFromLeft -> max(g.fromCol, s + (c - pushCol))
                    else -> min(g.fromCol, s + (c - pushCol))
                }
                if (g.freeze > 0f) g.freeze = (g.freeze - dt / Rules.FREEZE_TIME).coerceAtLeast(0f)
            }
            return
        }
        val t = if (phase == Phase.FALL) p * p else 1f // accelerate like falling
        val moving = phase == Phase.FALL
        board.forEachGlobe { r, c, g ->
            if (moving) {
                g.drawCol = g.fromCol + (c - g.fromCol) * t
                g.drawRow = g.fromRow + (r - g.fromRow) * t
            } else {
                g.drawCol = c.toFloat()
                g.drawRow = r.toFloat()
            }
            if (g.freeze > 0f) g.freeze = (g.freeze - dt / Rules.FREEZE_TIME).coerceAtLeast(0f)
        }
    }
}
