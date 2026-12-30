package com.an0obis.magicduel.game

/**
 * What a shot of the player's would do, played out on a copy of the field, and from that the best spell
 * to cast (or wall to raise): the tutorial's hand points at it, and the practice AI weighs its spells with the same numbers.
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
        return settle(field)
    }

    /**
     * [damageOf], and the hit for the cleared field on top if the shot leaves too few globes and that counts in the duel
     * ([clears], see [Battle.clearHits]).
     */
    fun worth(field: Board, lane: Int, element: Element, clears: Boolean): Int {
        val damage = damageOf(field, lane, element)
        return if (clears && damage > 0 && field.globeCount <= Rules.FEW_GLOBES) damage + Rules.CLEAR_DAMAGE else damage
    }

    /** Lets [field] fall and explode until it is still; returns the damage of its explosions. */
    private fun settle(field: Board): Int {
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
    fun bestCast(battle: Battle): Cell? = bestCast(battle.board, usable(battle), battle.enemy.hp, battle.clearHits)

    /** The most damage a spell of the player's grid would do at once if cast now (0 while they can't cast). */
    fun bestDamage(battle: Battle): Int = bestDamage(battle.board, usable(battle), battle.clearHits)

    /**
     * The column the player should raise walls in now: the one after which a spell of their grid does the most
     * damage (of equals the leftmost). Null while they can't cast walls anywhere.
     */
    fun bestWall(battle: Battle): Int? {
        val spells = usable(battle)
        return Rules.WALL_COLUMNS.filter { battle.canStartWall(Side.PLAYER, it) }
            .maxByOrNull { bestDamage(battle.board.copy().apply { raiseWalls(it) }, spells, battle.clearHits) }
    }

    /** The field once every shot of the player's still on its way has landed and nothing moves any more. */
    fun settled(battle: Battle): Board {
        val field = battle.board.copy()
        battle.breakingWall?.let { field.removeWall(it.row, it.col) }
        settle(field)
        for (p in battle.projectiles) {
            val coming = p.state == Projectile.State.FLYING || p.state == Projectile.State.WAITING
            if (coming && p.owner == Side.PLAYER && !backfires(field, p.lane)) damageOf(field, p.lane, p.element)
        }
        return field
    }

    /**
     * [elements] from the most to the least useful to shoot into [lane] of [field]: by the damage done at
     * once, then by how many neighbours of one element the shot leaves.
     */
    fun ranked(field: Board, lane: Int, elements: List<Element>): List<Element> {
        if (backfires(field, lane)) return elements
        return elements.map { element ->
            val after = field.copy()
            Triple(element, damageOf(after, lane, element), pairs(after))
        }.sortedWith(compareByDescending<Triple<Element, Int, Int>> { it.second }.thenByDescending { it.third }).map { it.first }
    }

    /** Those of [elements] that would explode nothing if shot into [lane] of [field] (none if every one would). */
    fun duds(field: Board, lane: Int, elements: List<Element>): List<Element> =
        elements.filter { backfires(field, lane) || damageOf(field.copy(), lane, it) == 0 }

    /** The player's spells that can be cast now, each at its place in the grid. */
    private fun usable(battle: Battle): Map<Cell, Element> =
        (0 until battle.spells.rows).flatMap { r -> (0 until battle.spells.cols).map { Cell(r, it) } }
            .filter { battle.canCast(Side.PLAYER, it.row, it.col) }
            .associateWith { battle.spells[it.row, it.col] }

    private fun bestDamage(field: Board, spells: Map<Cell, Element>, clears: Boolean): Int =
        spells.filterKeys { !backfires(field, it.row) }.maxOfOrNull { (cell, e) -> worth(field.copy(), cell.row, e, clears) } ?: 0

    /**
     * The best of [spells] (each at its place in the grid) to cast into [field] against an opponent with
     * [hp] left: the one that does the most damage at once. If none explodes anything, the one that sets
     * up the most damage for the next cast, from the spells that stay in the grid (a cast dissolves its row
     * and column). If that finds nothing either, the one that leaves the most neighbours of one element.
     * Damage past [hp] doesn't count, and of equals the quickest wins: the lowest lane. [clears]: clearing the field counts too.
     */
    fun bestCast(field: Board, spells: Map<Cell, Element>, hp: Int, clears: Boolean = false): Cell? {
        val safe = spells.filterKeys { !backfires(field, it.row) }
        val plans = safe.map { (cell, element) ->
            val after = field.copy()
            Plan(cell, worth(after, cell.row, element, clears).coerceAtMost(hp), after)
        }
        val order = if (plans.any { it.damage > 0 }) compareBy<Plan> { it.damage }
        else compareBy<Plan> { followUp(it, spells, hp, clears) }.thenBy { pairs(it.after) }
        return plans.maxWithOrNull(order.thenBy { it.cell.row })?.cell
    }

    /** A cast tried out: its [damage], and the field [after] it. */
    private class Plan(val cell: Cell, val damage: Int, val after: Board)

    /** The most damage the next cast could do after [plan], from the spells that don't dissolve with it. */
    private fun followUp(plan: Plan, spells: Map<Cell, Element>, hp: Int, clears: Boolean): Int =
        spells.filterKeys { it.row != plan.cell.row && it.col != plan.cell.col && !backfires(plan.after, it.row) }
            .maxOfOrNull { (cell, element) -> worth(plan.after.copy(), cell.row, element, clears).coerceAtMost(hp) } ?: 0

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
