package com.an0obis.magicduel.game

/**
 * What a shot of the player's would do, played out on a copy of the field, and from that the best spell
 * to cast: the tutorial's hand points at it, and the practice AI weighs its spells with the same numbers.
 * Everything here is seen from the left side; for the right side, pass a mirrored field.
 */
object Aim {
    /** True if a shot from the left into [lane] of [field] would bounce back at its caster. */
    fun backfires(field: Board, lane: Int): Boolean =
        !field.canInsert(lane, fromLeft = true) && field.firstWall(lane, fromLeft = true) < 0

    /**
     * The damage a shot of [element] from the left into [lane] would do with the field as it stands,
     * chain reactions included. Plays it out on [field], which is left as the shot leaves it.
     */
    fun damageOf(field: Board, lane: Int, element: Element): Int {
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

    /** The best spell for the player to cast now, or null while they can't cast or every shot would backfire. */
    fun bestCast(battle: Battle): Cell? {
        val cells = (0 until battle.spells.rows).flatMap { r -> (0 until battle.spells.cols).map { Cell(r, it) } }
            .filter { battle.canCast(Side.PLAYER, it.row, it.col) }
        return bestCast(battle.board, cells.associateWith { battle.spells[it.row, it.col] }, battle.enemy.hp)
    }

    /**
     * The best of [spells] (each at its place in the grid) to cast into [field] against an opponent with
     * [hp] left: the one that does the most damage at once. If none explodes anything, the one that sets
     * up the most damage for the next cast, from the spells that stay in the grid (a cast dissolves its row
     * and column). If that finds nothing either, the one that leaves the most neighbours of one element.
     * Damage past [hp] doesn't count, and of equals the quickest wins: the lowest lane.
     */
    fun bestCast(field: Board, spells: Map<Cell, Element>, hp: Int): Cell? {
        val safe = spells.filterKeys { !backfires(field, it.row) }
        val plans = safe.map { (cell, element) ->
            val after = field.copy()
            Plan(cell, damageOf(after, cell.row, element).coerceAtMost(hp), after)
        }
        val order = if (plans.any { it.damage > 0 }) compareBy<Plan> { it.damage }
        else compareBy<Plan> { followUp(it, spells, hp) }.thenBy { pairs(it.after) }
        return plans.maxWithOrNull(order.thenBy { it.cell.row })?.cell
    }

    /** A cast tried out: its [damage], and the field [after] it. */
    private class Plan(val cell: Cell, val damage: Int, val after: Board)

    /** The most damage the next cast could do after [plan], from the spells that don't dissolve with it. */
    private fun followUp(plan: Plan, spells: Map<Cell, Element>, hp: Int): Int =
        spells.filterKeys { it.row != plan.cell.row && it.col != plan.cell.col && !backfires(plan.after, it.row) }
            .maxOfOrNull { (cell, element) -> damageOf(plan.after.copy(), cell.row, element).coerceAtMost(hp) } ?: 0

    /** How many neighbours in [field], side by side or one on the other, share their element. */
    private fun pairs(field: Board): Int {
        var n = 0
        field.forEachGlobe { r, c, g ->
            if (c + 1 < field.cols && field[r, c + 1]?.element == g.element) n++
            if (r + 1 < field.rows && field[r + 1, c]?.element == g.element) n++
        }
        return n
    }
}
