package com.an0obis.magicduel.game

/** What a lesson's hand points at: the best spell to cast ([Aim.bestCast]), the best wall button ([Aim.bestWall]) or Refresh all. */
enum class Point { SPELL, WALL, REFRESH }

/**
 * Short hints that follow what the player actually does. Feed it the battle's events and the frame
 * time; show [hint] when it's not null.
 */
interface Lesson {
    /** The hint to show right now (a string resource name), or null when there is nothing to say. */
    val hint: String?

    /** What the screen should point a hand at right now, or null for no hand. */
    val pointsAt: Point?

    /** True once everything has been taught. */
    val done: Boolean

    fun update(dt: Float)
    fun onEvent(e: BattleEvent)
}

/**
 * The walls lesson, on level 2 (the first duel where walls can be cast). Its duel starts from a prepared
 * field ([battle]) where no spell explodes anything until walls are up, whichever wall button is tapped:
 *  1. the hand points at the best wall button;
 *  2. with the walls up, it points at the spell they make so strong, and a hint explains how walls break;
 *  3. its explosions clear the field ([Rules.FEW_GLOBES]), and a hint explains that and the numbers above the field;
 *  4. the spells that come after that cast fit nothing in the new field, so the hand points at Refresh all, which
 *     brings what the field needs;
 *  5. the hand stays on the best spell until the dummy is beaten.
 * The player is free to do anything else meanwhile; the hand then points at the best move from there.
 *
 * With [walls] false it teaches only Refresh all, in an ordinary duel (for a player who learned walls before
 * it existed, or whose walls duel ended before a refresh: its second and last chance).
 */
class WallTutorial(private val battle: Battle, walls: Boolean = true) : Lesson {
    /** True for the lesson that teaches only Refresh all. */
    val refreshOnly = !walls

    enum class Step { TAP_WALL, WATCH_WALL, USE_WALL, HOW_THEY_BREAK, TAP_REFRESH, WATCH_REFRESH, FINISH, DONE }

    var step = if (walls) Step.TAP_WALL else Step.TAP_REFRESH
        private set
    private var stepTime = 0f

    /** True once the player has done a whole Refresh all during the lesson. */
    var refreshTaught = false
        private set

    /**
     * True once Refresh all needn't be taught again: a refresh was done in the lesson, or the lesson that
     * teaches only Refresh all has ended anyway (it is shown in one duel, not every duel until you refresh).
     */
    val refreshSeen: Boolean get() = refreshTaught || (refreshOnly && done)

    /** How long the hint about the cleared field still shows ([CLEARED], over the step's own), and whether it has come. */
    private var clearedTime = 0f
    private var clearedSeen = false

    /** True while the player could cast and the field is still, and then whether a spell explodes something. */
    private var ready = false
    private var spellFits = false

    /** Before a refresh is suggested, spells that still explode something go first. */
    private val refreshNow: Boolean get() = step == Step.TAP_REFRESH && (refreshOnly || !spellFits)

    override val hint: String?
        get() = if (clearedTime > 0f) CLEARED else when (step) {
            Step.TAP_WALL -> TAP_WALL
            Step.WATCH_WALL -> WATCH_WALL
            Step.USE_WALL -> USE_WALL
            Step.HOW_THEY_BREAK -> HOW_THEY_BREAK
            Step.TAP_REFRESH -> if (refreshNow) TAP_REFRESH else null
            Step.WATCH_REFRESH -> TAP_REFRESH
            Step.FINISH -> if (stepTime < FINISH_HINT_TIME) FINISH else null
            Step.DONE -> null
        }

    override val pointsAt: Point?
        get() = when (step) {
            Step.TAP_WALL -> Point.WALL
            Step.USE_WALL, Step.FINISH -> Point.SPELL
            Step.TAP_REFRESH -> if (refreshNow) Point.REFRESH else Point.SPELL
            else -> null
        }

    override val done: Boolean get() = step == Step.DONE

    override fun update(dt: Float) {
        stepTime += dt
        clearedTime = (clearedTime - dt).coerceAtLeast(0f)
        val wasReady = ready
        ready = battle.still && !battle.player.isCasting
        if (ready && !wasReady) spellFits = Aim.bestDamage(battle) > 0
        // The hint about breaking walls stays while the shot is cast and explodes, and long enough to be read.
        if (step == Step.HOW_THEY_BREAK && ready && stepTime >= HOW_THEY_BREAK_TIME) {
            advance(if (refreshTaught) Step.FINISH else Step.TAP_REFRESH)
        }
    }

    override fun onEvent(e: BattleEvent) {
        when (e) {
            is BattleEvent.WallCastStarted -> if (e.side == Side.PLAYER && step == Step.TAP_WALL) advance(Step.WATCH_WALL)
            is BattleEvent.WallCastCancelled -> if (e.side == Side.PLAYER && step == Step.WATCH_WALL) advance(Step.TAP_WALL)
            is BattleEvent.WallsRaised -> if (e.side == Side.PLAYER && step == Step.WATCH_WALL) advance(Step.USE_WALL)
            is BattleEvent.CastStarted -> if (e.side == Side.PLAYER) when (step) {
                Step.USE_WALL -> {
                    bringDuds(fieldAfter(e))
                    advance(Step.HOW_THEY_BREAK)
                }
                Step.FINISH -> bringWhatFits(fieldAfter(e))
                else -> Unit
            }
            is BattleEvent.CastCancelled -> if (e.side == Side.PLAYER && step == Step.HOW_THEY_BREAK) advance(Step.USE_WALL)
            is BattleEvent.FieldCleared -> if (e.by == Side.PLAYER && !clearedSeen && step != Step.DONE) {
                clearedSeen = true
                clearedTime = CLEARED_HINT_TIME
            }
            BattleEvent.RefreshStarted -> {
                clearedTime = 0f // the refresh has its own hint
                if (step in REFRESHABLE) {
                    if (!refreshOnly) bringWhatFits(orNext(Aim.settled(battle)))
                    advance(Step.WATCH_REFRESH)
                }
            }
            is BattleEvent.RefreshCancelled -> if (step == Step.WATCH_REFRESH) advance(Step.TAP_REFRESH)
            BattleEvent.RefreshDone -> if (step == Step.WATCH_REFRESH) {
                refreshTaught = true
                advance(if (refreshOnly) Step.DONE else Step.FINISH)
            }
            is BattleEvent.GameOver -> {
                clearedTime = 0f
                advance(Step.DONE)
            }
            else -> Unit
        }
    }

    /** The field once the shot being cast has landed too and everything has settled. */
    private fun fieldAfter(cast: BattleEvent.CastStarted): Board = orNext(orNext(Aim.settled(battle)).also {
        if (!Aim.backfires(it, cast.lane)) Aim.damageOf(it, cast.lane, cast.element)
    })

    /** [field], or the one that takes its place if explosions have left too little of it. */
    private fun orNext(field: Board): Board = if (battle.clearHits && field.globeCount <= Rules.FEW_GLOBES) battle.nextField().copy() else field

    /**
     * The new spells after the cast that used the walls: none that would explode anything right after it, so
     * that Refresh all is what helps next. Only this once: a cast before the refresh brings random ones as usual.
     */
    private fun bringDuds(field: Board) {
        eachUpcoming { r, c ->
            val duds = Aim.duds(field, r, battle.elements)
            if (duds.isNotEmpty()) duds[(r + c) % duds.size] else null
        }
    }

    /**
     * What the lesson's Refresh all brings, and every cast after it: in every row the element that does the most damage there, and in
     * one of its three cells the second best, so there is still something to choose. The field doesn't
     * change by itself, so a cancelled refresh brings the same ones when cast again.
     */
    private fun bringWhatFits(field: Board) {
        val ranked = (0 until battle.spells.rows).map { Aim.ranked(field, it, battle.elements) }
        eachUpcoming { r, c -> ranked[r][if (c == (r + 1) % battle.spells.cols) 1 else 0] }
    }

    /** Lets [choose] decide the new spell of every dissolved cell (null keeps the random one). */
    private inline fun eachUpcoming(choose: (row: Int, col: Int) -> Element?) {
        val spells = battle.spells
        for (r in 0 until spells.rows) for (c in 0 until spells.cols) {
            if (!spells.isAvailable(r, c)) choose(r, c)?.let { spells.setUpcoming(r, c, it) }
        }
    }

    private fun advance(next: Step) {
        step = next
        stepTime = 0f
    }

    companion object {
        /** How long the hint about breaking walls stays at least, from the start of the cast that uses them. */
        const val HOW_THEY_BREAK_TIME = 6.5f
        const val FINISH_HINT_TIME = 8f

        /** How long the hint about the cleared field stays, unless a refresh begins sooner. */
        const val CLEARED_HINT_TIME = 9f

        const val TAP_WALL = "tut_walls_tap"
        const val WATCH_WALL = "tut_walls_watch"
        const val USE_WALL = "tut_walls_use"
        const val HOW_THEY_BREAK = "tut_walls_break"
        const val CLEARED = "tut_cleared"
        const val TAP_REFRESH = "tut_refresh"
        const val FINISH = "tut_refresh_done"

        /** The steps in which a refresh is the one the lesson teaches (not before walls were used). */
        private val REFRESHABLE = setOf(Step.USE_WALL, Step.HOW_THEY_BREAK, Step.TAP_REFRESH)

        /**
         * The second duel (the oak dummy, 130 HP), prepared for the lesson. As it starts, no spell explodes
         * anything: a fire shot into the fourth lane pushes the two fires there apart. Walls in the second
         * column hold it right beside them instead: the fires explode and the waters above drop into a
         * chain, 70 damage in all. That leaves only two earths, so the field is cleared: 30 more. In the field that falls in
         * then ([REFILL]), no spell explodes anything until the refresh, which brings what finishes the dummy.
         * Walls in the other two columns hold the water shot of the first lane on top of the waters (25).
         */
        fun battle(seed: Long = System.nanoTime()): Battle {
            val field = Board.parse(
                ".....",
                "..WW.",
                "..WW.",
                "..FF.",
                "EFWE.",
            )
            val grid = listOf("WAE", "EWF", "AEW", "AFE", "FAW")
            return preparedDuel(Opponents.forLevel(1), seed, field, grid, REFILL)
        }

        /**
         * The field that falls in when the lesson's first one is cleared. None of the spells that are left then explodes
         * anything; the air that the refresh brings into the bottom lane completes three there and sets off a chain of
         * three, more than enough for what the dummy has left.
         */
        val REFILL = listOf(
            ".....",
            ".....",
            "W.F..",
            "AEEF.",
            "AAEF.",
        )
    }
}

/**
 * A light tutorial for the first duel (the target dummy): a few short hints that follow what the
 * player actually does, and a hand on the best spell to cast all through the duel. The duel starts from
 * a prepared field ([battle]), where the first cast explodes whichever spell the player taps.
 */
class Tutorial : Lesson {
    enum class Step { TAP_SPELL, WATCH_SHOT, MAKE_LINE, DAMAGE, DONE }

    var step = Step.TAP_SPELL
        private set
    private var stepTime = 0f
    private var backfireTime = 0f

    /** How many shots of the player's have landed, and whether one has exploded anything yet. */
    private var landed = 0
    private var exploded = false

    /** The hint to show right now (a string resource name), or null when there is nothing to say. */
    override val hint: String?
        get() = when {
            backfireTime > 0f -> BACKFIRE
            step == Step.TAP_SPELL -> TAP_SPELL
            step == Step.WATCH_SHOT -> WATCH_SHOT
            step == Step.MAKE_LINE -> MAKE_LINE
            step == Step.DAMAGE -> DAMAGE
            else -> null
        }

    /** Until the duel ends, also once every hint has been shown. */
    override var pointsAt: Point? = Point.SPELL
        private set
    override val done: Boolean get() = step == Step.DONE

    override fun update(dt: Float) {
        stepTime += dt
        if (backfireTime > 0f) backfireTime = (backfireTime - dt).coerceAtLeast(0f)
        when {
            step == Step.MAKE_LINE && exploded && stepTime >= LINE_HINT_TIME -> advance(Step.DAMAGE)
            step == Step.DAMAGE && stepTime >= DAMAGE_HINT_TIME -> advance(Step.DONE)
        }
    }

    override fun onEvent(e: BattleEvent) {
        when (e) {
            is BattleEvent.CastStarted ->
                if (e.side == Side.PLAYER && step == Step.TAP_SPELL) advance(Step.WATCH_SHOT)
            is BattleEvent.CastCancelled ->
                if (e.side == Side.PLAYER && step == Step.WATCH_SHOT) advance(Step.TAP_SPELL)
            is BattleEvent.Landed -> if (e.side == Side.PLAYER) {
                landed++
                if (step == Step.WATCH_SHOT) advance(Step.MAKE_LINE)
            }
            is BattleEvent.Backfired -> if (e.side == Side.PLAYER) {
                backfireTime = BACKFIRE_HINT_TIME
                if (step == Step.WATCH_SHOT) advance(Step.MAKE_LINE)
            }
            is BattleEvent.Matched -> if (e.target == Side.ENEMY) {
                exploded = true
                // The first shot explodes right as the line hint appears, which says why: that one stays a while.
                if (landed > 1 && step < Step.DAMAGE) advance(Step.DAMAGE)
            }
            is BattleEvent.GameOver -> {
                backfireTime = 0f
                pointsAt = null
                advance(Step.DONE)
            }
            else -> Unit
        }
    }

    private fun advance(next: Step) {
        step = next
        stepTime = 0f
    }

    companion object {
        /** How long the line hint stays once a first line has exploded (a second explosion ends it sooner). */
        const val LINE_HINT_TIME = 7f
        const val DAMAGE_HINT_TIME = 7f
        const val BACKFIRE_HINT_TIME = 4f

        // Hints are string resource names; the screen shows them in the chosen language.
        const val TAP_SPELL = "tut_tap_spell"
        const val WATCH_SHOT = "tut_watch_shot"
        const val MAKE_LINE = "tut_make_line"
        const val DAMAGE = "tut_damage"
        const val BACKFIRE = "tut_backfire"

        /**
         * The first duel, prepared so that every spell of the grid completes a line of three of its own
         * element at once. Each of those lines does 15 damage, so the dummy lasts for more casts. The new
         * spells that come after a cast are random, as in any duel.
         */
        fun battle(seed: Long = System.nanoTime()): Battle {
            val field = Board.parse(
                ".....",
                ".....",
                "F...W",
                "F...W",
                "AA.EE",
            )
            val grid = listOf("WWW", "WWW", "EAE", "AAE", "AFF")
            return preparedDuel(Opponents.forLevel(0), seed, field, grid)
        }
    }
}

/** A duel that starts from [field] and the spells of [grid] (a row of element codes per lane); [refill] falls in when the field is cleared. */
private fun preparedDuel(opponent: Opponent, seed: Long, field: Board, grid: List<String>, refill: List<String>? = null): Battle =
    Battle(opponent, seed, startBoard = field, firstRefill = refill).apply {
        grid.forEachIndexed { r, line -> line.forEachIndexed { c, code -> spells[r, c] = Board.element(code) } }
    }
