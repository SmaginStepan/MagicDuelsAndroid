package com.an0obis.magicduel.game

/**
 * The opponents of the duel of the day, one for each weekday (Monday first). They aren't on the ladder:
 * each is built around a theme of its own, which the fields and moves of its duels follow (made by
 * server/src/test/.../DailyMaker.kt). [castTime] and [idleTime] are as for the ladder's mages ([Opponent]),
 * but their casts take a little longer ([Rules.DAILY_CAST_SCALE]).
 */
enum class DailyMage(val englishName: String, val castTime: Float, val idleTime: Float) {
    /** Raises walls every other move. */
    BRICTA("Bricta, the Wall Builder", 3f, 4f),

    /** Casts fire, and little else. */
    SCORCH("Scorch, the Fire Eater", 4f, 6f),

    /** Has by far the most health, and takes his time. */
    GRUMM("Grumm, the Giant", 7f, 8f),

    /** The field is almost full when the duel starts. */
    GLOBBO("Globbo, the Collector", 4f, 6f),

    /** Has little health, but casts quickly. */
    FLEETA("Fleeta, the Swift", 2f, 2.5f),

    /** The field starts with old walls in it. */
    MORROW("Morrow, Warden of the Ruins", 3.5f, 5f),

    /** Sunday's, the hardest: casts only water and air. */
    TEMPESTA("Tempesta, Queen of Storms", 2.5f, 3.5f),
}

/**
 * The duel of one day, the same for every player: its opponent ([mage], with [hp]), the starting [field] (rows
 * of text as in [Board.parse]), the [refills] that fall in one after another each time the field is cleared, the [spells]
 * each place of the grid gets one after another, and the opponent's [moves]. [par] is the master's result: how few casts the best play found needs (DailyMaker).
 */
class DailyDuel(
    val mage: DailyMage,
    val hp: Int,
    val par: Int,
    val field: List<String>,
    val refills: List<List<String>>,
    private val spells: List<String>,
    private val moves: List<Move>,
) {
    /** A fresh start of this duel. */
    fun battle(): Battle = Battle(
        Opponent(mage.englishName, AvatarKind.MAGE, hp, mage.castTime, mage.idleTime, castScale = Rules.DAILY_CAST_SCALE),
        startBoard = Board.parse(*field.toTypedArray()),
        script = DuelScript({ row, col, n -> spells[row * Rules.GRID_COLS + col].let { Board.element(it[n % it.length]) } }, moves, refills),
    )

    /** The same duel with another [par]. */
    fun withPar(par: Int) = DailyDuel(mage, hp, par, field, refills, spells, moves)

    /** This duel as a line of the duels' file, which [parse] reads. */
    fun line(): String = listOf(
        mage.name, "$hp", "$par", field.joinToString("/"), refills.joinToString("|") { it.joinToString("/") }, spells.joinToString("/"),
        moves.joinToString("") { if (it is WallSpell) "#${it.column + 1}" else (it as Spell).shot.let { s -> "${Board.code(s.element)}${s.lane + 1}" } },
    ).joinToString(" ")

    companion object {
        /**
         * Reads a duel: its opponent, HP and par, the field's rows from the top, the refills in the same way with | between
         * them, the spells of the 15 places row by row, and the opponent's moves: the element and lane of a shot ("F3"), or # and the column of a wall ("#2").
         */
        fun parse(line: String): DailyDuel {
            val (mage, hp, par, field, rest) = line.trim().split(' ', limit = 5)
            val (refills, spells, moves) = rest.split(' ')
            return DailyDuel(
                DailyMage.valueOf(mage), hp.toInt(), par.toInt(), field.split('/'), refills.split('|').map { it.split('/') }, spells.split('/'),
                moves.chunked(2) { m -> (m[1] - '1').let { if (m[0] == '#') WallSpell(it) else Spell(Board.element(m[0]), it) } },
            )
        }
    }
}

/**
 * Which duel belongs to which day. [lines] is the duels' file: one duel a line ([DailyDuel.parse]), week after
 * week from Monday to Sunday. Days are epoch days of the phone's date, so everybody's day starts at their own
 * midnight. After the last week the list starts again.
 */
class DailyCalendar(private val lines: List<String>) {
    fun duel(day: Long): DailyDuel = DailyDuel.parse(lines[Math.floorMod(day - FIRST_DAY, lines.size.toLong()).toInt()])

    companion object {
        /** Monday, December 28, 2026: the day of the file's first duel. */
        const val FIRST_DAY = 20815L

        /** Whose day it is; the same as the duel's own opponent, but without the file. */
        fun mage(day: Long): DailyMage = DailyMage.entries[Math.floorMod(day - FIRST_DAY, 7L).toInt()]
    }
}

/**
 * A result in the duel of the day: how many [casts] the win took, and how many [seconds]. Fewer casts are
 * better; of equals, the quicker win. The leaderboard keeps the highest number, so [score] turns it round.
 */
data class DailyResult(val casts: Int, val seconds: Int) : Comparable<DailyResult> {
    val score: Int get() = (MAX_CASTS + 1 - casts.coerceIn(1, MAX_CASTS)) * 1000 + (MAX_SECONDS - seconds.coerceIn(0, MAX_SECONDS))

    /** Better results are greater. */
    override fun compareTo(other: DailyResult): Int = score.compareTo(other.score)

    companion object {
        const val MAX_CASTS = 99
        const val MAX_SECONDS = 999

        fun of(score: Int) = DailyResult(MAX_CASTS + 1 - score / 1000, MAX_SECONDS - score % 1000)
    }
}
