package com.an0obis.magicduel.server

import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.sql.Connection
import java.sql.DriverManager
import java.util.UUID

/** A player as stored: [rating] is their Elo and shown rating. */
data class PlayerRecord(
    val id: String,
    val name: String,
    val rating: Rating,
    val wins: Int,
    val losses: Int,
    val draws: Int,
)

/** A finished match for the record; [outcome] is "0" or "1" (the winning seat), "draw" or "void". */
class MatchRecord(
    val id: String,
    val players: List<String>,
    val boardSeed: Long,
    val seeds: LongArray,
    val startedAt: Long,
    val endedAt: Long,
    val outcome: String,
    val reason: String,
    val ticks: Int,
    val before: List<Rating>,
    val after: List<Rating>,
    val inputs: String,
    val desyncs: Int,
)

/**
 * The server's SQLite file: players (with a hash of their secret token, never the token) and the
 * record of every match with its taps. One connection, used from the game thread (and the
 * register route), so every method is synchronized.
 */
class Store(path: String) {
    private val db: Connection

    init {
        File(path).absoluteFile.parentFile?.mkdirs()
        db = DriverManager.getConnection("jdbc:sqlite:$path")
        db.createStatement().use { s ->
            s.execute("PRAGMA journal_mode = WAL")
            s.execute(
                """
                CREATE TABLE IF NOT EXISTS players (
                  id          TEXT PRIMARY KEY,
                  token_hash  TEXT NOT NULL,
                  name        TEXT NOT NULL,
                  elo         REAL NOT NULL,
                  shown       REAL NOT NULL,
                  games       INTEGER NOT NULL DEFAULT 0,
                  wins        INTEGER NOT NULL DEFAULT 0,
                  losses      INTEGER NOT NULL DEFAULT 0,
                  draws       INTEGER NOT NULL DEFAULT 0,
                  created_at  INTEGER NOT NULL,
                  last_seen   INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            s.execute(
                """
                CREATE TABLE IF NOT EXISTS matches (
                  id           TEXT PRIMARY KEY,
                  player0      TEXT NOT NULL,
                  player1      TEXT NOT NULL,
                  board_seed   INTEGER NOT NULL,
                  seed0        INTEGER NOT NULL,
                  seed1        INTEGER NOT NULL,
                  started_at   INTEGER NOT NULL,
                  ended_at     INTEGER NOT NULL,
                  -- '0' or '1' (the winning seat), 'draw', or 'void' (no rating change)
                  outcome      TEXT NOT NULL,
                  reason       TEXT NOT NULL,
                  ticks        INTEGER NOT NULL,
                  elo0_before  REAL, elo0_after REAL, shown0_before REAL, shown0_after REAL,
                  elo1_before  REAL, elo1_after REAL, shown1_before REAL, shown1_after REAL,
                  desyncs      INTEGER NOT NULL DEFAULT 0,
                  -- every tap of the match as the server sent it (JSON), to replay it
                  inputs       TEXT NOT NULL
                )
                """.trimIndent(),
            )
            s.execute("CREATE INDEX IF NOT EXISTS idx_matches_p0 ON matches (player0, ended_at)")
            s.execute("CREATE INDEX IF NOT EXISTS idx_matches_p1 ON matches (player1, ended_at)")
            // Two players whose challenge didn't become a duel: they aren't offered to each other again.
            s.execute(
                """
                CREATE TABLE IF NOT EXISTS kept_apart (
                  player0  TEXT NOT NULL,
                  player1  TEXT NOT NULL,
                  since    INTEGER NOT NULL,
                  PRIMARY KEY (player0, player1)
                )
                """.trimIndent(),
            )
        }
    }

    /** The pairs of [keepApart], read once: the game thread asks about them twice a second. */
    private val apart: MutableSet<Pair<String, String>> = db.createStatement().use { s ->
        s.executeQuery("SELECT player0, player1 FROM kept_apart").use { r ->
            generateSequence { if (r.next()) r.getString(1) to r.getString(2) else null }.toHashSet()
        }
    }

    private fun pair(a: String, b: String) = if (a < b) a to b else b to a

    /** True if a challenge between players [a] and [b] has come to nothing before. */
    @Synchronized
    fun keptApart(a: String, b: String): Boolean = pair(a, b) in apart

    /** The challenge between players [a] and [b] came to nothing: they aren't offered to each other again. */
    @Synchronized
    fun keepApart(a: String, b: String, nowS: Long) {
        val (first, second) = pair(a, b)
        if (!apart.add(first to second)) return
        db.prepareStatement("INSERT OR IGNORE INTO kept_apart (player0, player1, since) VALUES (?, ?, ?)").use { p ->
            p.setString(1, first)
            p.setString(2, second)
            p.setLong(3, nowS)
            p.executeUpdate()
        }
    }

    /** A new player named [name]: returns their id and secret token (only its hash is kept). */
    @Synchronized
    fun register(name: String, nowS: Long): Pair<String, String> {
        val id = UUID.randomUUID().toString()
        val token = ByteArray(32).also { random.nextBytes(it) }.joinToString("") { "%02x".format(it) }
        db.prepareStatement(
            "INSERT INTO players (id, token_hash, name, elo, shown, created_at, last_seen) VALUES (?, ?, ?, ?, ?, ?, ?)",
        ).use { p ->
            p.setString(1, id)
            p.setString(2, hash(token))
            p.setString(3, name)
            p.setDouble(4, Ratings.START_ELO)
            p.setDouble(5, 0.0)
            p.setLong(6, nowS)
            p.setLong(7, nowS)
            p.executeUpdate()
        }
        return id to token
    }

    /** The player [id] if [token] is theirs, else null. */
    @Synchronized
    fun auth(id: String, token: String): PlayerRecord? {
        val ok = db.prepareStatement("SELECT token_hash FROM players WHERE id = ?").use { p ->
            p.setString(1, id)
            p.executeQuery().use { r -> r.next() && MessageDigest.isEqual(r.getString(1).toByteArray(), hash(token).toByteArray()) }
        }
        return if (ok) player(id) else null
    }

    @Synchronized
    fun player(id: String): PlayerRecord? =
        db.prepareStatement("SELECT name, elo, shown, games, wins, losses, draws FROM players WHERE id = ?").use { p ->
            p.setString(1, id)
            p.executeQuery().use { r ->
                if (!r.next()) null
                else PlayerRecord(id, r.getString(1), Rating(r.getDouble(2), r.getDouble(3), r.getInt(4)), r.getInt(5), r.getInt(6), r.getInt(7))
            }
        }

    /** [id] came online as [name]. */
    @Synchronized
    fun seen(id: String, name: String, nowS: Long) {
        db.prepareStatement("UPDATE players SET name = ?, last_seen = ? WHERE id = ?").use { p ->
            p.setString(1, name)
            p.setLong(2, nowS)
            p.setString(3, id)
            p.executeUpdate()
        }
    }

    /** Records [m] and, unless it is void, both players' new ratings and results, in one transaction. */
    @Synchronized
    fun saveMatch(m: MatchRecord) {
        db.autoCommit = false
        try {
            db.prepareStatement(
                """
                INSERT INTO matches (id, player0, player1, board_seed, seed0, seed1, started_at, ended_at, outcome, reason, ticks,
                  elo0_before, elo0_after, shown0_before, shown0_after, elo1_before, elo1_after, shown1_before, shown1_after, desyncs, inputs)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            ).use { p ->
                var i = 0
                p.setString(++i, m.id)
                p.setString(++i, m.players[0])
                p.setString(++i, m.players[1])
                p.setLong(++i, m.boardSeed)
                p.setLong(++i, m.seeds[0])
                p.setLong(++i, m.seeds[1])
                p.setLong(++i, m.startedAt)
                p.setLong(++i, m.endedAt)
                p.setString(++i, m.outcome)
                p.setString(++i, m.reason)
                p.setInt(++i, m.ticks)
                for (seat in 0..1) {
                    p.setDouble(++i, m.before[seat].elo)
                    p.setDouble(++i, m.after[seat].elo)
                    p.setDouble(++i, m.before[seat].shown)
                    p.setDouble(++i, m.after[seat].shown)
                }
                p.setInt(++i, m.desyncs)
                p.setString(++i, m.inputs)
                p.executeUpdate()
            }
            if (m.outcome != "void") for (seat in 0..1) {
                val won = m.outcome == "$seat"
                val lost = m.outcome == "${1 - seat}"
                db.prepareStatement(
                    "UPDATE players SET elo = ?, shown = ?, games = ?, wins = wins + ?, losses = losses + ?, draws = draws + ? WHERE id = ?",
                ).use { p ->
                    p.setDouble(1, m.after[seat].elo)
                    p.setDouble(2, m.after[seat].shown)
                    p.setInt(3, m.after[seat].games)
                    p.setInt(4, if (won) 1 else 0)
                    p.setInt(5, if (lost) 1 else 0)
                    p.setInt(6, if (m.outcome == "draw") 1 else 0)
                    p.setString(7, m.players[seat])
                    p.executeUpdate()
                }
            }
            db.commit()
        } catch (e: Exception) {
            db.rollback()
            throw e
        } finally {
            db.autoCommit = true
        }
    }

    /** How many players and matches there are (for /health). */
    @Synchronized
    fun counts(): Pair<Int, Int> = db.createStatement().use { s ->
        val players = s.executeQuery("SELECT COUNT(*) FROM players").use { it.next(); it.getInt(1) }
        val matches = s.executeQuery("SELECT COUNT(*) FROM matches").use { it.next(); it.getInt(1) }
        players to matches
    }

    @Synchronized
    fun close() = db.close()

    companion object {
        private val random = SecureRandom()

        fun hash(token: String): String =
            MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}
