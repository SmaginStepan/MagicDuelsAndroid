package com.an0obis.magicduel

import android.annotation.TargetApi
import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.hardware.HardwareBuffer
import android.media.Image
import android.media.ImageReader
import android.net.LocalServerSocket
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import android.widget.FrameLayout
import com.an0obis.magicduel.game.Battle
import com.an0obis.magicduel.game.Board
import com.an0obis.magicduel.game.Caster
import com.an0obis.magicduel.game.Element
import com.an0obis.magicduel.game.Globe
import com.an0obis.magicduel.game.Move
import com.an0obis.magicduel.game.Opponents
import com.an0obis.magicduel.game.Side
import com.an0obis.magicduel.game.Spell
import com.an0obis.magicduel.game.WallSpell
import com.an0obis.magicduel.ui.Art
import com.an0obis.magicduel.ui.Avatars
import com.an0obis.magicduel.ui.ElementPacks
import com.an0obis.magicduel.ui.EnemyAvatars
import com.an0obis.magicduel.ui.GameView
import com.an0obis.magicduel.ui.PackArt
import com.an0obis.magicduel.ui.Sounds
import java.io.OutputStream
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.TimeUnit
import kotlin.math.min

/**
 * Debug builds only: records the store video (tools/art/make-store-video.ps1 drives it).
 *
 * The game animates only by the time each step is given, never by the wall clock, so this plays it one
 * frame at a time: a fixed step, a draw at the video's own size, and the raw picture sent to ffmpeg on
 * the PC. However slow the emulator is, the video comes out smooth and at real game speed. Sounds are
 * logged with their frame ("SOUND ...") and mixed in on the PC.
 *
 * A [Scene] only chooses how a duel stands (who fights, the field, the spells, how far a cast has got);
 * from there the real game plays it.
 */
@TargetApi(29)
class StoreVideoActivity : Activity() {

    /**
     * [board]: the field's rows, F W E A as in [Board.parse], in lower case for globes you shot (they wear
     * your pack). [grid]: your spells, a row of three per lane. [cast]: the spell (row, column) you are
     * casting, [castLeft] seconds before it fires; [tapAt]: or tapped at that second of the scene.
     * [wall]: or the field column you are casting walls into. [bot]: the bot's plan, "W2" (water into lane
     * 2) or "#3" (walls into column 3), its first move [botLeft] seconds from done. [slowAt]: from that
     * second on the game runs at [SLOW] speed.
     */
    private class Scene(
        val bot: Int, val board: List<String>, val grid: List<String>, val seconds: Float,
        val cast: Pair<Int, Int>? = null, val castLeft: Float = 1f, val tapAt: Float = -1f, val wall: Int = -1,
        val plan: List<String>, val botLeft: Float = 6f, val enemyHp: Int = 0, val playerHp: Int = 100,
        val avatar: String = "mage", val name: String = "Merric", val pack: String = "classic",
        val slowAt: Float = Float.MAX_VALUE,
    )

    private val scenes = mapOf(
        // A fire shot sets off five fires at the ice queen.
        "duel" to Scene(
            bot = 35, board = listOf(".....", "FE...", "AWFF.", "FFWA.", "FFAA."),
            grid = listOf("WAE", "FWA", "AEF", "EFW", "AFE"), cast = 4 to 1, castLeft = 0.9f, seconds = 3.6f,
            plan = listOf("W2", "A4", "#3", "E1", "W5"),
        ),
        // The whole move: a tap, the cast, three in a row, lightning.
        "match" to Scene(
            bot = 14, board = listOf(".....", ".....", "AE..A", "WFF.A", "AAE.W"),
            grid = listOf("FEW", "WFE", "EWF", "FAE", "WEA"), cast = 4 to 2, tapAt = 0.7f, seconds = 6.2f,
            plan = listOf("F3", "E5", "F1", "#2", "A4"), botLeft = 7.5f,
        ),
        // Earth, then water, then air: a chain of three.
        "chain" to Scene(
            bot = 42, board = listOf(".....", "F.A..", "F.W..", "E.EWA", "AAEWW"),
            grid = listOf("AFW", "WEF", "FAE", "EWA", "WFA"), cast = 3 to 0, castLeft = 0.7f, seconds = 4.6f,
            plan = listOf("F1", "F4", "A2", "#4", "E3"),
        ),
        // Your walls rise and stop the bot's shot.
        "walls" to Scene(
            bot = 45, board = listOf(".....", ".....", "..E..", "WAF.A", "EFWAF"),
            grid = listOf("WAF", "AEW", "FWA", "EFE", "AWF"), wall = 3, castLeft = 0.8f, seconds = 4.2f,
            plan = listOf("F2", "W4", "A1", "E5", "#2"), botLeft = 2.1f,
        ),
        // Other avatars and element packs.
        "dwarf" to Scene(
            bot = 47, board = listOf(".....", "f..A.", "F..aA", "eA.EA", "Ee.Ew"),
            grid = listOf("FAW", "WEA", "AFE", "FWA", "EAF"), cast = 4 to 0, castLeft = 0.45f, seconds = 3f,
            plan = listOf("A2", "F3", "W5", "#3", "E1"), avatar = "dwarf", name = "Borin", pack = "mech",
        ),
        "witch" to Scene(
            bot = 41, board = listOf(".....", "W....", "w.E.e", "e.WaA", "WAeEf"),
            grid = listOf("EAF", "FWE", "AEW", "FAW", "EFA"), cast = 3 to 2, castLeft = 0.45f, seconds = 3f,
            plan = listOf("E4", "W1", "F5", "A2", "#4"), avatar = "witch", name = "Zuri", pack = "grove",
        ),
        // The last blow, and the victory card: slowed down, so it can be read before its buttons come.
        "victory" to Scene(
            bot = 50, board = listOf(".....", "...WW", "A.FWW", "F.WEF", "F.FFA"),
            grid = listOf("EWA", "WFE", "FAW", "AEF", "WAF"), cast = 4 to 2, castLeft = 0.6f, seconds = 5.6f,
            plan = listOf("A3", "F2", "W4", "E1", "#3"), enemyHp = 25, playerHp = 35, slowAt = 2.75f,
        ),
    )

    private lateinit var game: GameView
    private lateinit var art: Art
    private val main = Handler(Looper.getMainLooper())
    private var w = 0
    private var h = 0
    private var fps = 0
    /** The frame being recorded; -1 between scenes, when sounds are not logged. */
    private var frameNo = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        w = intent.getIntExtra("w", 886)
        h = intent.getIntExtra("h", 1920)
        fps = intent.getIntExtra("fps", 60)
        val names = intent.getStringExtra("scenes")?.split(",") ?: scenes.keys.toList()
        PackArt.start(this)
        game = GameView(this)
        // In the window at the video's size (hardware bitmaps need that), but never resumed: only [run] steps it.
        setContentView(FrameLayout(this).apply { addView(game, FrameLayout.LayoutParams(w, h)) })
        main.postDelayed({ Thread { run(names) }.start() }, 1500)
    }

    /** Runs [body] on the main thread, where the game lives, and waits for its result. */
    private fun <T : Any> onMain(body: () -> T): T {
        val out = SynchronousQueue<Result<T>>()
        main.post { out.put(runCatching(body)) }
        return out.take().getOrThrow()
    }

    private fun run(names: List<String>) {
        try {
            art = field(game, "art")
            val sounds: Sounds = field(game, "sounds")
            sounds.onPlay = { fx, variant, volume, rate -> if (frameNo >= 0) Log.i(TAG, "SOUND $frameNo $fx $variant $volume $rate") }
            val server = LocalServerSocket("storevideo")
            for (name in names) {
                val scene = scenes.getValue(name)
                frameNo = -1
                onMain { stage(scene) }
                warmUp(scene)
                Log.i(TAG, "READY $name ${(scene.seconds * fps).toInt()}")
                server.accept().use { s -> record(scene, s.outputStream) }
                Log.i(TAG, "DONE $name")
            }
            server.close()
        } catch (e: Throwable) {
            Log.e(TAG, "FAILED", e)
        }
        main.post { finish() }
    }

    // ---- setting a scene up ----

    private fun stage(s: Scene) {
        set(game, "safeTop", intent.getIntExtra("top", 0))
        set(game, "safeBottom", intent.getIntExtra("bottom", 0))
        val level = s.bot - 1 + Opponents.dummyCount
        val board = Board.parse(*s.board.map { it.uppercase() }.toTypedArray())
        s.board.forEachIndexed { r, line ->
            line.forEachIndexed { c, ch ->
                val g = board[r, c]
                if (g != null && ch.isLowerCase()) board[r, c] = Globe(g.element, g.look, Side.PLAYER).apply { drawCol = c.toFloat(); drawRow = r.toFloat() }
            }
        }
        val battle = Battle(Opponents.forLevel(level), seed = 7, startBoard = board, introTime = 0f)
        set(battle, "time", 9f) // past the intro banner
        s.grid.forEachIndexed { r, row -> row.forEachIndexed { c, ch -> battle.spells[r, c] = Board.parse("$ch....")[0, 0]!!.element } }
        val plan: ArrayDeque<Move> = field(battle, "plannedMoves")
        plan.clear()
        s.plan.forEach { m ->
            val n = m[1].digitToInt() - 1
            plan += if (m[0] == '#') WallSpell(n) else Spell(Board.parse("${m[0]}....")[0, 0]!!.element, n)
        }
        set(battle, "botWait", 0f)
        if (s.enemyHp > 0) set(battle.enemy, "hp", s.enemyHp)
        set(battle.player, "hp", s.playerHp)

        val avatar = Avatars.byId(s.avatar)
        val pack = ElementPacks.byId(s.pack)
        set(game, "level", level)
        set(game, "ladder", battle)
        set(game, "tutorial", null)
        set(game, "dailyGift", null)
        set(game, "dialog", null)
        set(game, "language", "en")
        set(game, "str", call(game, "localized", "en"))
        set(game, "playerName", s.name)
        set(game, "avatar", avatar)
        set(game, "pack", pack)
        art.pack = pack
        set(game, "screen", field<Any>(game, "screen").javaClass.enumConstants!!.first { it.toString() == "BATTLE" })
        set(game, "lastCastAnim", null)
        set(game, "enemyLastCastAnim", null)
        call(game, "layoutFor", w, h)
        call(game, "prepareDuelArt")
        call(game, "resetEffects")
        // The HP bars start where the HP is, not full.
        for (side in Side.entries) {
            val hp = battle.caster(side).hp.toFloat()
            field<FloatArray>(game, "shownHp")[side.ordinal] = hp
            field<FloatArray>(game, "trailHp")[side.ordinal] = hp
        }
    }

    private val battle: Battle get() = field(game, "ladder")

    /** Waits for the scene's art, then plays its first half second unseen, so nothing pops in on the first frame. */
    private fun warmUp(s: Scene) {
        val a = Avatars.byId(s.avatar)
        val e = EnemyAvatars.all[s.bot - 1]
        waitFor("sheets") {
            art.sheetIfReady(e.castRes) != null && (e.idleAnimRes == null || art.sheetIfReady(e.idleAnimRes, Avatars.IDLE_ROWS) != null) &&
                (a.idleAnimRes == null || art.sheetIfReady(a.idleAnimRes, Avatars.IDLE_ROWS) != null)
        }
        onMain {
            art.image(e.defeatedRes)
            s.cast?.let { cell -> if (s.tapAt < 0f) { cast(cell); leave(battle.player, s.castLeft + PREROLL) } }
            if (s.wall >= 0) { check(battle.tryCastWall(s.wall)); leave(battle.player, s.castLeft + PREROLL) }
        }
        step()
        onMain { leave(battle.enemy, s.botLeft + PREROLL) }
        repeat((PREROLL * fps).toInt() - 1) { step() }
        Thread.sleep(1500) // the globes' and shots' sheets decode in the background
    }

    /** Puts [caster]'s cast [seconds] before it fires. */
    private fun leave(caster: Caster, seconds: Float) = set(caster, "castT", (caster.castTime - seconds).coerceAtLeast(0f))

    // ---- playing and recording ----

    private fun step(speed: Float = 1f) {
        onMain { call(game, "step", speed / fps) ?: Unit }
        // Your cast's sheet is decoded as the cast starts: wait for it instead of standing idle.
        if (battle.player.isCasting) waitFor("cast") { art.avatarCast(field(game, "avatar"), field(game, "castAnim")) != null }
    }

    private fun record(s: Scene, out: OutputStream) {
        val reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 3, HardwareBuffer.USAGE_GPU_COLOR_OUTPUT or HardwareBuffer.USAGE_CPU_READ_OFTEN)
        val row = ByteArray(w * 4)
        val pixels = ByteArray(w * h * 4)
        val tapFrame = if (s.tapAt >= 0f) (s.tapAt * fps).toInt() else -1
        repeat((s.seconds * fps).toInt()) { i ->
            frameNo = i
            if (i == tapFrame) onMain { cast(s.cast!!) }
            step(if (i >= s.slowAt * fps) SLOW else 1f)
            onMain {
                val c = reader.surface.lockHardwareCanvas()
                game.draw(c)
                if (tapFrame >= 0) drawTouch(c, s.cast!!, (i - tapFrame).toFloat() / fps)
                reader.surface.unlockCanvasAndPost(c)
                true
            }
            var image: Image? = null
            waitFor("frame") { image = reader.acquireNextImage(); image != null }
            image!!.use { im ->
                val p = im.planes[0]
                val buf = p.buffer
                if (p.rowStride == w * 4) {
                    buf.get(pixels, 0, min(buf.remaining(), pixels.size))
                } else for (y in 0 until h) {
                    buf.position(y * p.rowStride)
                    buf.get(row)
                    row.copyInto(pixels, y * w * 4)
                }
            }
            out.write(pixels)
        }
        out.flush()
        reader.close()
        frameNo = -1
    }

    /** You tap the spell at [cell]. The spells growing back come from [NEXT], so no lane gets three alike. */
    private fun cast(cell: Pair<Int, Int>) {
        val (row, col) = cell
        check(battle.tryCast(row, col))
        val next: Array<Array<Element?>> = field(battle.spells, "next")
        for (r in next.indices) for (c in next[r].indices) if (next[r][c] != null) next[r][c] = Board.parse("${NEXT[r][c]}....")[0, 0]!!.element
        set(game, "tappedRow", row)
        set(game, "tappedCol", col)
    }

    private val touch = Paint(Paint.ANTI_ALIAS_FLAG)

    /** The finger: a soft white disc that comes down on the spell at [t] = 0 and lifts off as a ring. */
    private fun drawTouch(c: Canvas, cell: Pair<Int, Int>, t: Float) {
        if (t < -0.45f || t > 0.45f) return
        val tile: Float = field(game, "tile")
        val gap: Float = field(game, "tileGap")
        val x = field<Float>(game, "gridLeft") + cell.second * (tile + gap) + tile / 2f
        val y = field<Float>(game, "gridTop") + cell.first * (tile + gap) + tile / 2f
        val down = ((t + 0.45f) / 0.45f).coerceIn(0f, 1f)
        val up = (t / 0.45f).coerceIn(0f, 1f)
        touch.style = Paint.Style.FILL
        touch.color = Color.argb((150 * down * (1f - up)).toInt(), 255, 255, 255)
        c.drawCircle(x, y, tile * (0.62f - 0.24f * down), touch)
        touch.style = Paint.Style.STROKE
        touch.strokeWidth = tile * 0.07f
        touch.color = Color.argb((230 * down * (1f - up)).toInt(), 255, 255, 255)
        c.drawCircle(x, y, tile * (0.62f - 0.24f * down + 0.5f * up), touch)
    }

    private fun waitFor(what: String, ready: () -> Boolean) {
        val until = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (!ready()) {
            if (System.nanoTime() > until) { Log.w(TAG, "gave up waiting for $what"); return }
            Thread.sleep(2)
        }
    }

    // ---- the game's private parts: reached by name, so the only hook the game needs is Sounds.onPlay ----

    private fun declared(o: Any, name: String) = o.javaClass.getDeclaredField(name).apply { isAccessible = true }

    @Suppress("UNCHECKED_CAST")
    private fun <T> field(o: Any, name: String): T = declared(o, name).get(o) as T

    private fun set(o: Any, name: String, value: Any?) = declared(o, name).set(o, value)

    private fun call(o: Any, name: String, vararg args: Any): Any? =
        o.javaClass.declaredMethods.first { it.name == name && it.parameterCount == args.size }.apply { isAccessible = true }.invoke(o, *args)

    private companion object {
        const val TAG = "StoreVideo"
        const val PREROLL = 0.5f
        const val SLOW = 0.4f
        val NEXT = listOf("AFE", "EWA", "FAW", "WEF", "AWE")
    }
}
