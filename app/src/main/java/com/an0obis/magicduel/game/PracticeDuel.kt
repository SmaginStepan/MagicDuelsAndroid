package com.an0obis.magicduel.game

import kotlin.random.Random

/**
 * A practice duel on this phone against the AI, for the wait until another player is found (PVP.md):
 * the same rules and time limit as an online duel, with the AI tapping for the other side. Nothing is
 * sent to the server and nothing counts.
 *
 * The AI plays by the player's rules, from a spell grid of its own. Between casts it takes a moment,
 * like a person; then it glances at [LOOKS] random spells of its grid and casts the more damaging of
 * them, never one that would backfire as the field stands. A player who picks spells with some care
 * beats it about three times in four, much as they beat the ladder's level 11 (PracticeDuelTest).
 */
class PracticeDuel(
    opponentName: String,
    private val random: Random = Random.Default,
) {
    val battle: Battle = Pvp.battle(0, random.nextLong(), longArrayOf(random.nextLong(), random.nextLong()), opponentName)

    /** Battle time of the AI's next tap; its moment to think starts when its cast ends. */
    private var nextTap = Pvp.INTRO_TIME + pause()
    private var casting = false

    fun update(dt: Float) {
        battle.update(dt)
        if (casting && !battle.enemy.isCasting) nextTap = battle.time + pause()
        casting = battle.enemy.isCasting
        if (casting || battle.over || battle.time < nextTap) return
        choose()?.let { battle.apply(Side.ENEMY, it) }
        nextTap = battle.time + pause()
    }

    private fun pause(): Float = MIN_PAUSE + random.nextFloat() * (MAX_PAUSE - MIN_PAUSE)

    /** The AI's next tap, or null if it would rather wait. */
    private fun choose(): PvpInput? {
        if (random.nextFloat() < WALL_CHANCE) {
            val open = Rules.WALL_COLUMNS.filter { battle.canStartWall(Side.ENEMY, it) }
            if (open.isNotEmpty()) return PvpInput.Wall(open.random(random))
        }
        val grid = battle.enemySpells ?: return null
        // Seen from its own side the AI shoots from the left, as the player does.
        val field = battle.board.mirrored()
        val safe = (0 until grid.rows).filterNot { backfires(field, it) }
            .flatMap { row -> (0 until grid.cols).map { Cell(row, it) } }
        if (safe.isEmpty()) return null
        val seen = safe.shuffled(random).take(LOOKS)
        val best = seen.maxByOrNull { damageOf(battle.board.mirrored(), it.row, grid[it.row, it.col]) } ?: return null
        return PvpInput.Cast(best.row, best.col)
    }

    companion object {
        /** How many spells the AI weighs before it casts. */
        private const val LOOKS = 2

        /** How long it waits between a cast and the next tap, in seconds. */
        private const val MIN_PAUSE = 2f
        private const val MAX_PAUSE = 5f

        private const val WALL_CHANCE = 0.08f

        /** True if a shot from the left into [lane] of [field] would bounce back at its caster. */
        internal fun backfires(field: Board, lane: Int): Boolean =
            !field.canInsert(lane, fromLeft = true) && field.firstWall(lane, fromLeft = true) < 0

        /**
         * The damage a shot of [element] from the left into [lane] would do with the field as it stands,
         * chain reactions included. Plays it out on [field].
         */
        internal fun damageOf(field: Board, lane: Int, element: Element): Int {
            val shot = Globe(element)
            val wall = field.firstWall(lane, fromLeft = true)
            if (field.canInsert(lane, fromLeft = true)) {
                if (field.insert(lane, fromLeft = true, shot) == wall) field.removeWall(lane, wall)
            } else {
                field.pushThroughWall(lane, fromLeft = true, shot)
                field.removeWall(lane, wall)
            }
            var damage = 0
            var chain = 0
            while (true) {
                field.applyGravity()
                val matches = field.findMatches()
                if (matches.isEmpty()) return damage
                chain++
                damage += Rules.matchDamage(matches.size, chain)
                field.remove(matches)
                field.breakWallsAround(matches)
            }
        }
    }
}
