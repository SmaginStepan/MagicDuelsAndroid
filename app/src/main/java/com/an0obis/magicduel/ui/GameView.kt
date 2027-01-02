package com.an0obis.magicduel.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.text.InputFilter
import android.view.WindowManager
import android.widget.EditText
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.format.DateFormat
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import com.an0obis.magicduel.game.Aim
import com.an0obis.magicduel.game.AvatarKind
import com.an0obis.magicduel.game.Battle
import com.an0obis.magicduel.game.BattleEvent
import com.an0obis.magicduel.game.Caster
import com.an0obis.magicduel.game.Board as Field
import com.an0obis.magicduel.game.Cell
import com.an0obis.magicduel.game.DailyCalendar
import com.an0obis.magicduel.game.DailyDuel
import com.an0obis.magicduel.game.DailyMage
import com.an0obis.magicduel.game.DailyResult
import com.an0obis.magicduel.game.Economy
import com.an0obis.magicduel.game.Element
import com.an0obis.magicduel.game.Globe
import com.an0obis.magicduel.game.Lesson
import com.an0obis.magicduel.Analytics
import com.an0obis.magicduel.Billing
import com.an0obis.magicduel.BuildConfig
import com.an0obis.magicduel.R
import com.an0obis.magicduel.Reminder
import com.an0obis.magicduel.net.PvpClient
import com.an0obis.magicduel.net.ScoreClient
import com.an0obis.magicduel.game.Opponent
import com.an0obis.magicduel.game.Opponents
import com.an0obis.magicduel.game.RatingPrompt
import com.an0obis.magicduel.game.PracticeDuel
import com.an0obis.magicduel.game.Projectile
import com.an0obis.magicduel.game.Point
import com.an0obis.magicduel.game.Pvp
import com.an0obis.magicduel.game.PvpDuel
import com.an0obis.magicduel.game.PvpInput
import com.an0obis.magicduel.game.RefreshAll
import com.an0obis.magicduel.game.Rules
import com.an0obis.magicduel.game.Side
import com.an0obis.magicduel.game.Spell
import com.an0obis.magicduel.game.Tutorial
import com.an0obis.magicduel.game.WallSpell
import com.an0obis.magicduel.game.WallTutorial
import org.json.JSONObject
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private object Pal {
    val SKY_TOP = 0xFF0B0A24.toInt()
    val SKY_BOTTOM = 0xFF2A1442.toInt()
    val PANEL = 0xE6130E2A.toInt()
    val PANEL_EDGE = 0xFF3E3170.toInt()
    val TILE = 0xFF231B42.toInt()
    val TILE_EMPTY = 0x991A1433.toInt()
    val CARD = 0xFF1A1236.toInt()
    val TEXT = 0xFFEDE7FF.toInt()
    val TEXT_DIM = 0xFF9C92C8.toInt()
    val PLAYER_HP = 0xFF39D3B0.toInt()
    val ENEMY_HP = 0xFFFF5A6E.toInt()
    val DAMAGE = 0xFFFF8A96.toInt()
    val HP_BACK = 0xFF2A2045.toInt()
    val HP_TRAIL = 0xFFFFF1C9.toInt()
}

/**
 * The whole game screen: draws the duel, runs the frame loop and turns taps into casts.
 * Layout is portrait and scales from one unit [u] (the size of a field cell).
 */
@SuppressLint("ViewConstructor")
class GameView(context: Context) : View(context), Choreographer.FrameCallback {

    /** Magic that hits together, when its first piece arrives; the damage shows [shift] beside its usual place. */
    private class HitGroup(val target: Side, val damage: Int, val shift: Float = 0f) {
        var landed = false
    }

    /**
     * Magic of [element] flying from a burst globe at ([x0], [y0]) to ([x1], [y1]) along a curve bent
     * through ([cx], [cy]); air and lightning zap there in a straight line.
     */
    private class Spark(
        val x0: Float, val y0: Float, val cx: Float, val cy: Float, val x1: Float, val y1: Float,
        val element: Element, val delay: Float, val duration: Float, val hit: HitGroup?, val seed: Int,
    ) {
        var t = 0f
    }

    /** An effect to start [t] seconds from now. */
    private class Later(var t: Float, val run: () -> Unit)

    /** A Midjourney hit burst playing on [side]'s mage ([t] seconds in, [HIT_TIME] long), mirrored if [flip]. */
    private class HitBurst(val side: Side, val element: Element, val flip: Boolean, val spin: Float) { var t = 0f }

    private class FloatText(val text: String, val x: Float, val y: Float, val color: Int, val size: Float, val duration: Float = 1.1f) {
        var t = 0f
    }

    private class Ring(val x: Float, val y: Float, val color: Int, val r0: Float, val r1: Float, val duration: Float) {
        var t = 0f
    }

    /** A wall that just broke at ([x], [y]): it bursts apart over [WALL_BREAK_TIME]. */
    private class BrokenWall(val x: Float, val y: Float, val look: Int, val mine: Boolean) { var t = 0f }

    private class Bolt(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val color: Int) {
        var t = 0f
    }

    private val prefs = context.getSharedPreferences("magic_duel", Context.MODE_PRIVATE)
    private var level = prefs.getInt(KEY_LEVEL, 0).coerceAtLeast(0)
    private var tutorialDone = prefs.getBoolean(KEY_TUTORIAL_DONE, level > 0)

    /** The walls lesson (level 2) has been seen. */
    private var wallTutorialDone = prefs.getBoolean(KEY_WALL_TUTORIAL_DONE, level > 1)

    /** The Refresh all lesson has been seen (it came later than the walls one, so it has its own flag). */
    private var refreshTutorialDone = prefs.getBoolean(KEY_REFRESH_TUTORIAL_DONE, false)
    private var played = prefs.getBoolean(KEY_PLAYED, level > 0)

    /** The ladder's duel (it waits as it was while an online duel is on). */
    private var ladder = Battle(Opponents.forLevel(level))

    /** The duel on screen: the online, the practice or the day's one while it's up, else the ladder's. */
    private val battle: Battle get() = pvpDuel?.battle ?: practice?.battle ?: daily?.battle ?: ladder
    private var tutorial: Lesson? = null
    private val art = Art(context.resources, context.packageName)
    private val sounds = Sounds(context)

    /** The online leaderboard: your best level and name (server settings in local.properties). */
    private val leaderboard = Leaderboard(
        ScoreClient(BuildConfig.SCORE_URL, BuildConfig.SCORE_GAME, BuildConfig.SCORE_API_KEY, BuildConfig.SCORE_SECRET, if (BuildConfig.TRY_OUT) "test-alltime" else "alltime"),
        prefs,
    ) { post(it) }

    /**
     * Online duels against other players (PVP.md; the server's address is in local.properties): the
     * PvP screen and the duel. The other player sees your name, avatar and element pack.
     */
    private val pvp = PvpSession(PvpClient(BuildConfig.PVP_URL, prefs), prefs) {
        JSONObject().put("name", displayName()).put("avatar", avatar.id).put("pack", pack.id)
    }

    /** The online duel on screen (null: the ladder's duel is), and the other player's avatar in it. */
    private var pvpDuel: PvpDuel? = null
    private var pvpAvatar: Avatar = Avatars.all.first()

    /**
     * The practice duel against the AI, while the search for an opponent goes on (PVP.md): it looks like
     * an online duel, but runs on this phone alone. Null when there is none.
     */
    private var practice: PracticeDuel? = null

    /** The online duel was found during practice or in a ladder level: it begins with "Opponent found!". */
    private var foundWhilePlaying = false

    /** The online duel came from a challenge in a ladder level: afterwards that level goes on. */
    private var duelFromLadder = false

    /** The level (as [level]) in which you were last challenged: each level brings one challenge at most. */
    private var challengedAtLevel = -1

    /** The challenge the message on screen is about (it may change to the next player while it's open). */
    private var shownChallenge = 0

    /** The buttons on the practice duel's result card, once it shows (empty until then). */
    private val practiceAgain = RectF()
    private val practiceLeave = RectF()

    /** A duel by the PvP rules is on screen, online or practice, instead of the ladder's. */
    private val versus: Boolean get() = pvpDuel != null || practice != null

    /** A try at the duel of the day ([duel], the one of [day]). */
    private class DailyTry(val day: Long, val duel: DailyDuel) {
        /** The date it began on: with that day it ends ([endOldTry]). */
        val began: Long = LocalDate.now().toEpochDay()

        val battle: Battle = duel.battle()

        /** Once it's won: how, and the essence it brought (0 if today's was already given). */
        var result: DailyResult? = null
        var reward = 0
    }

    /** The try at the duel of the day, on screen or waiting in the menu; null when there is none (the ladder's duel waits meanwhile). */
    private var daily: DailyTry? = null

    /** The duels of the day, your best results in them and their leaderboards. */
    private val dailies = Dailies(context, prefs, leaderboard.playerId, { board ->
        // Debug builds have boards of their own, so that testing never shows up among the players.
        ScoreClient(BuildConfig.SCORE_URL, BuildConfig.SCORE_GAME, BuildConfig.SCORE_API_KEY, BuildConfig.SCORE_SECRET, if (BuildConfig.DEBUG) "test-$board" else board)
    }) { post(it) }

    /**
     * The duel of the day opens when you reach level [DAILY_LEVEL] (and stays open, also after "Restart game").
     * Until then nothing in the game speaks of it.
     */
    private val dailyOpen: Boolean get() = leaderboard.bestLevel >= DAILY_LEVEL

    /** Its card was shown once on its own, so everyone knows about it ([stepDailyIntro]); and it is that first time now. */
    private var dailyIntroSeen = prefs.getBoolean(KEY_DAILY_INTRO, false)
    private var dailyIntro = false

    /** The leaderboard popup shows the day's board (opened from the duel of the day's card), not the ladder's. */
    private var dayBoard = false

    /** You want to be reminded of the next duel of the day ([Reminder]); it works only while the phone allows it. */
    private var remindWanted = prefs.getBoolean(KEY_REMIND, false)

    /**
     * Whether the phone lets the game show notifications, and asking the player for it (or, once refused for good,
     * opening the phone's settings for it); both set by the activity, which also plans the reminders ([remind]).
     */
    var notificationsAllowed: () -> Boolean = { false }
    var askNotifications: (() -> Unit)? = null
    val remind: Boolean get() = remindWanted && notificationsAllowed()

    /** The ladder's lesson, put aside while an online or practice duel or the duel of the day is on. */
    private var ladderTutorial: Lesson? = null

    /**
     * What the lesson's hand is on: a spell of the grid, a wall button (its column) or Refresh all (nothing while
     * it is hidden); which of them the lesson asked for; and how long the hand has been there.
     */
    private var handCell: Cell? = null
    private var handWall: Int? = null
    private var handRefresh = false
    private var handFor: Point? = null
    private var handT = 0f
    private val hand = PointingHand()

    /** Ticks of the online duel due to run now (see stepOnline). */
    private var tickBudget = 0f

    /** Since the online duel's result came, and since its card began to show (0 until then). */
    private var pvpResultAge = 0f
    private var pvpResultT = 0f

    // ---- settings (Options) ----
    /** "en", "ru" or "es"; first time: the phone's language if the game has it, else English. */
    private var language = prefs.getString(KEY_LANGUAGE, null)
        ?: Locale.getDefault().language.takeIf { it in LANGUAGES.map { l -> l.first } } ?: "en"
    private var soundOn = prefs.getBoolean(KEY_SOUND, true)

    /** Other players may challenge you to a duel while you play the ladder ([stepChallenge]). */
    private var challengesOn = prefs.getBoolean(KEY_CHALLENGES, true)
    /** Your name. A player who hasn't chosen one gets a random mage name, so nobody is "You" on the leaderboard. */
    private var playerName = prefs.getString(KEY_NAME, null)?.takeIf { it.isNotBlank() }
        ?: MageNames.random(language).also { prefs.edit().putString(KEY_NAME, it).putBoolean(KEY_NAME_RANDOM, true).apply() }

    /** True while your name is still the random one: the game and the leaderboard ask you to choose. */
    private var nameIsRandom = prefs.getBoolean(KEY_NAME_RANDOM, false)

    /** How far new players get (Firebase; the activity passes on whether the player may be measured). */
    val analytics = Analytics.create(context, prefs)

    /** Spells cast so far in the tutorial duel (told with [Analytics.FIRST_DUEL_LEFT]). */
    private var firstDuelCasts = 0

    /** The name dialog is open: the duel behind it waits. */
    private var naming = false

    /** The paid avatars you have unlocked (by id); the free one is always yours. */
    private val ownedAvatars: MutableSet<String> = HashSet(prefs.getStringSet(KEY_OWNED_AVATARS, null) ?: emptySet())

    private fun owns(a: Avatar): Boolean = !a.paid || a.id in ownedAvatars

    /**
     * Your avatar (Options or a tap on your mage opens "Choose your avatar"). A paid one you haven't
     * unlocked (chosen before avatars had prices) goes back to the free one.
     */
    private var avatar = Avatars.byId(prefs.getString(KEY_AVATAR, null)).let { if (owns(it)) it else Avatars.all.first() }

    /** The element packs you have unlocked (by id); the classic look is always yours. */
    private val ownedPacks: MutableSet<String> = HashSet(prefs.getStringSet(KEY_OWNED_PACKS, null) ?: emptySet())

    private fun ownsPack(p: ElementPack): Boolean = !p.paid || p.id in ownedPacks

    /** The element pack in use: the look of the globes, shots and walls (chosen in the shop). */
    private var pack = ElementPacks.byId(prefs.getString(KEY_PACK, null)).let { if (ownsPack(it)) it else ElementPacks.CLASSIC }

    /** The fatalities you have unlocked (by id); none is free. */
    private val ownedFatalities: MutableSet<String> = HashSet(prefs.getStringSet(KEY_OWNED_FATALITIES, null) ?: emptySet())

    private fun ownsFatality(f: Fatality): Boolean = f.id in ownedFatalities

    /** The fatality "Finish him!" plays: the last one picked in "Choose a fatality" or bought (saved). */
    private var chosenFatality: Fatality? = Fatalities.byId(prefs.getString(KEY_FATALITY, null))

    /** The fatality "Finish him!" plays now: the chosen one if you own it, else the first you own (null: none). */
    private fun defaultFatality(): Fatality? =
        chosenFatality?.takeIf { ownsFatality(it) } ?: Fatalities.all.firstOrNull { ownsFatality(it) }

    /**
     * The fatality playing after a win (null when none): [fatality] is which, [fatalityAt] the [clock]
     * it started at, [fatalityFrom] where the beaten opponent stood (it zooms in from there).
     */
    private var fatality: Fatality? = null
    private var fatalityAt = 0f
    private val fatalityFrom = RectF()
    private val fatalityPlayerFrom = RectF()
    private val fatalityEnemy = RectF()
    private val fatalityPlayer = RectF()

    /** How far the fatality's sounds have got: 0 none yet, 1 the shot launched, 2 it hit (each plays once). */
    private var fatalityCue = 0

    /** The victory card's buttons, once they show: "Finish him!", Skip and "Choose fatality" (empty until then). */
    private val endSkip = RectF()

    /**
     * Shows a full-screen interstitial ad and then runs its argument (set by the activity; null: no ads).
     * "Skip (watch ad)" goes on to the next duel through it.
     */
    var showInterstitial: ((() -> Unit) -> Unit)? = null

    /**
     * Whether Options shows "Privacy choices" next to "Privacy policy" (players asked for ads consent:
     * the EEA, the UK and Switzerland), and what it opens; both set by the activity.
     */
    var privacyOptionsRequired: () -> Boolean = { false }
    var showPrivacyOptions: (() -> Unit)? = null

    /**
     * The shop's essence packs through Google Play (Billing.kt), set by the activity: [buyEssence] opens
     * Play's purchase sheet for a pack (null in debug builds, where packs are free to test with), and
     * [essencePrice] is a pack's price in the player's currency once Play has sent it.
     */
    var buyEssence: ((Int) -> Unit)? = null
    var essencePrice: (Int) -> String? = { null }

    /**
     * Opens Google Play's stars card (In-App Review), set by the activity; null: no card. Asked for only when
     * [rating] says so, right after a win that matters; Play itself decides whether the card really shows.
     */
    var askRating: (() -> Unit)? = null

    /** How often the game has asked for a rating, and when last (saved). */
    private val rating = RatingPrompt(prefs.getInt(KEY_RATING_ASKS, 0), prefs.getLong(KEY_RATING_DAY, RatingPrompt.NEVER))

    /** Set when a duel of the day is won for the first time that day: going back to its card asks for a rating. */
    private var firstDailyWin = false

    /** True once "Skip (watch ad)" was tapped, until the next duel starts: a second tap doesn't skip twice. */
    private var skipping = false

    /** How many times you've skipped a fatality (saved): the first FREE_SKIPS show no ad. */
    private var skipsUsed = prefs.getInt(KEY_SKIPS_USED, 0)
    private val endFinish = RectF()
    private val endChoose = RectF()

    /** Essence (it unlocks avatars and element packs) and the daily gift's streak; saved with the rest. */
    private val economy = Economy(
        prefs.getInt(KEY_ESSENCE, Economy.START_ESSENCE),
        prefs.getLong(KEY_LAST_CLAIM_DAY, Economy.NEVER),
        prefs.getInt(KEY_STREAK_DAY, 0),
        prefs.getLong(KEY_LAST_DUEL_DAY, Economy.NEVER),
        prefs.getLong(KEY_REVIVE_DAY, Economy.NEVER),
        prefs.getInt(KEY_REVIVES_USED, 0),
    )

    /**
     * The day whose next try at the duel of the day is a revive ([payRevive]): a try that day was lost, or left while it
     * was on. [Economy.NEVER] when the next try is free.
     */
    private var dailyLostDay = prefs.getLong(KEY_DAILY_LOST_DAY, Economy.NEVER)

    /** Every purchase (its Play purchase token) whose essence was granted, so none is granted twice. */
    private val grantedPurchases = HashSet(prefs.getStringSet(KEY_PURCHASES, emptySet()) ?: emptySet())

    /** Today's gift, waiting in its popup until you collect it (null when there is none), and its day. */
    private var dailyGift: Economy.Gift? = null
    private var dailyGiftDay = 0L

    /** The essence counter as shown: after a gift or a pack it counts up to the real amount. */
    private var shownEssence = economy.essence.toFloat()

    /** 1 right after essence was added, easing to 0: the counter's crystal flares up. */
    private var essencePulse = 0f

    /** Which of the avatar's three cast animations the current cast plays (picked at random per cast). */
    private var castAnim = 0

    // The pose your avatar was in when its last cast ended, fading into the idle pose (see drawPlayerAvatar).
    private var lastCastAnim: Art.Anim? = null
    private var lastCastFrame = 0
    private var castEndedAt = -1f

    // The same for the bot's sprite (see drawEnemyAvatar).
    private var enemyLastCastAnim: Art.Anim? = null
    private var enemyLastCastFrame = 0
    private var enemyCastEndedAt = -1f

    /** The current opponent's Midjourney avatar: null for the dummies and for mages without one yet. */
    private val enemyAvatar: EnemyAvatar?
        get() = when {
            versus -> null
            daily != null -> DailyAvatars.of(daily!!.duel.mage)
            battle.opponent.kind == AvatarKind.DUMMY -> null
            else -> EnemyAvatars.forMage(Opponents.mageOf(level - Opponents.dummyCount))
        }

    /** The game's texts in [language], whatever language the phone uses. */
    private var str: Resources = localized(language)

    private fun localized(lang: String): Resources {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale(lang))
        return context.createConfigurationContext(config).resources
    }

    private fun s(id: Int, vararg args: Any): String = str.getString(id, *args)

    /** The opponent's name in the chosen language. */
    private fun opponentName(o: Opponent): String = when {
        o === daily?.battle?.opponent -> dailyName(daily!!.duel.mage)
        o.dummyIndex >= 0 -> str.getStringArray(R.array.dummy_names)[o.dummyIndex]
        o.titleIndex >= 0 -> s(R.string.opponent_fmt, str.getStringArray(R.array.mage_titles)[o.titleIndex], str.getStringArray(R.array.mage_names)[o.nameIndex])
        else -> o.name
    }

    /** A name such as "Grumm, the Giant" in the chosen language. */
    private fun dailyName(m: DailyMage): String = str.getStringArray(R.array.daily_names)[m.ordinal]

    /** "Nightmare" for the ladder's first repeat, "Nightmare n" for its n-th after that, else null. */
    private fun nightmareLabel(o: Opponent): String? = when {
        o.nightmare == 1 -> s(R.string.nightmare)
        o.nightmare > 1 -> s(R.string.nightmare_fmt, o.nightmare)
        else -> null
    }

    /**
     * The Nightmare skulls: one per Nightmare, side by side and ending at [right] (centred on [cy],
     * each [size] tall); past [MAX_SKULLS] one skull and "×n". Returns how wide they are (0 off Nightmare).
     */
    private fun drawSkulls(c: Canvas, nightmare: Int, right: Float, cy: Float, size: Float, alpha: Float = 1f, measureOnly: Boolean = false): Float {
        if (nightmare <= 0) return 0f
        val skull = art.image(R.drawable.nightmare_skull)
        val w = size * skull.width / skull.height
        val gap = size * 0.08f
        val count = if (nightmare > MAX_SKULLS) 1 else nightmare
        val tag = if (nightmare > MAX_SKULLS) "×$nightmare" else null
        text.textSize = size * 0.8f
        val tagW = tag?.let { text.measureText(it) + gap } ?: 0f
        val total = count * w + (count - 1) * gap + tagW
        if (measureOnly) return total
        var x = right - total
        bitmapPaint.alpha = (255 * alpha).toInt()
        repeat(count) {
            c.drawBitmap(skull, null, RectF(x, cy - size / 2f, x + w, cy + size / 2f), bitmapPaint)
            x += w + gap
        }
        bitmapPaint.alpha = 255
        if (tag != null) label(c, tag, right, cy + size * 0.28f, size * 0.8f, NIGHTMARE, Paint.Align.RIGHT, alpha)
        return total
    }

    /** Your name as shown in the duel: what you typed in Options or your random mage name ("You" only as a fallback). */
    private fun displayName(): String = playerName.ifBlank { s(R.string.default_name) }

    // ---- screens: the start menu (with small dialogs), the PvP screen and the duel ----
    private enum class Screen { MENU, BATTLE, PVP }
    private enum class Dialog { RESTART, LEADERBOARD, PVP, OPTIONS, AVATAR, PACKS, DAILY, REVIVE, SHOP, UNLOCK, SURRENDER, CHALLENGE, DAY, LEAVE_DAY, FORFEIT }
    private var screen = Screen.MENU
    private var dialog: Dialog? = null

    /** The "Choose your avatar" popup was opened from Options (closing it goes back there). */
    private var avatarFromOptions = false

    /** Where "Choose element pack" was opened from: Options, "Choose your avatar" or the menu (null); closing goes back. */
    private var packsFrom: Dialog? = Dialog.OPTIONS

    /** The avatar in the unlock popup, and the popup it was opened from (closing goes back there). */
    private var unlocking: Avatar? = null
    private var unlockingPack: ElementPack? = null
    private var unlockingFatality: Fatality? = null
    private var unlockFrom: Dialog? = null

    /** The shop's tabs, and the one open (it stays open the next time, except where a button opens a given tab). */
    private enum class ShopTab(val labelRes: Int) {
        ESSENCE(R.string.shop_essence), AVATARS(R.string.shop_avatars), PACKS(R.string.shop_packs), FATALITIES(R.string.shop_fatalities)
    }
    private var shopTab = ShopTab.ESSENCE

    /** Opens the shop on [tab]. */
    private fun openShop(tab: ShopTab) {
        shopTab = tab
        openDialog(Dialog.SHOP)
    }

    /** What the shop last said under the essence packs (a purchase, or why one didn't go through), and when. */
    private var shopNote = ""
    private var shopNoteAt = -10f

    /** Time since you went down (your collapse plays over it). */
    private var downTimer = 0f

    /** How far the revive in its popup has played, in seconds, or -1 while the popup offers it. */
    private var reviveT = -1f
    private var dialogOpenedAt = 0f
    private val menuButtons = LinkedHashMap<String, RectF>()
    private val dialogButtons = LinkedHashMap<String, RectF>()
    private val dialogCard = RectF()
    private val battleMenuButton = RectF()
    // The enemy's name and HP bar: in debug builds a tap there wins the round at once (for testing).
    private val enemyHpRect = RectF()

    /** "Cancel cast" button above your mage; only shown (and tappable) while you are casting. */
    private val cancelCastButton = RectF()

    /** The Refresh all button (from level 2) and its fade (0 hidden, 1 shown). */
    private val refreshButton = RectF()
    private var refreshShow = 1f

    /** The × on the tutorial hint (empty while no hint is shown), and the hints closed with it this duel. */
    private val hintCloseButton = RectF()
    private val closedHints = HashSet<String>()

    /** 1 right after the bot's queue moved up by one spell, easing to 0 (the chips slide left). */
    private var queueShift = 0f

    private var running = false
    private var lastFrameNanos = 0L

    /**
     * Debug builds only, for the store screenshots (MainActivity's `storeShots` launch extra): every
     * match and every shot plays in slow motion, so `adb exec-out screencap` can catch the bursts and
     * the bolts in flight. [slowMo] is the game time still to play slowed.
     */
    var storeShots = false
    private var slowMo = 0f
    private var clock = 0f
    private var endTimer = 0f

    // ---- layout, in pixels ----
    private var u = 1f
    private var left = 0f
    private var right = 0f
    private var fieldLeft = 0f
    private var fieldTop = 0f

    /** Size of a field cell in pixels: [FIELD_SCALE] layout units. */
    private var fu = 1f
    private var enemyTop = 0f
    private var gridLeft = 0f
    private var gridTop = 0f
    private var tile = 0f
    private var tileGap = 0f
    private var playerTop = 0f
    private var playerX = 0f
    private var playerFoot = 0f
    private var playerH = 0f
    private var enemyX = 0f
    private var enemyFoot = 0f
    private var enemyH = 0f
    private var safeTop = 0
    private var safeBottom = 0

    // ---- effects ----
    private val sparks = ArrayList<Spark>()
    private val later = ArrayList<Later>()
    private val effects = Effects()
    private val sparkPos = PointF()
    private val sparkTail = FloatArray(Effects.TAIL_POINTS * 2)
    private val freezing = ArrayList<Globe>()
    private val bursts = ArrayList<HitBurst>()
    private val texts = ArrayList<FloatText>()
    private val rings = ArrayList<Ring>()
    private val bolts = ArrayList<Bolt>()
    /** The number the counter above the field showed last ([drawClearCount]), and 1 fading to 0 after it changed. */
    private var clearCount: Int? = null
    private var clearCountPop = 0f

    /** The number its colour is for: it follows the real one quickly, so that the colours run into each other. */
    private var clearCountShade = 0f
    private val flash = FloatArray(2)
    private val shake = FloatArray(2)
    private val shownHp = FloatArray(2)
    private val trailHp = FloatArray(2)
    private val afterglow = FloatArray(2)
    private val lastCastColor = IntArray(2)
    private val tilePop = Array(Rules.GRID_ROWS) { FloatArray(Rules.GRID_COLS) { 1f } }
    private var tappedRow = -1
    private var tappedCol = -1

    /** The glyph ring style of each side's current cast; every new cast takes the next style. */
    private val ringStyle = IntArray(2) { it }

    /** Walls rising: per field cell, 0..1 as a new wall grows in (negative while it waits its turn). */
    private val wallRise = Array(Rules.ROWS) { FloatArray(Rules.COLS) { 1f } }

    /** How usable each wall button looks, 0..1: it fades to grey (disabled) while its column's top cell is taken. */
    private val wallButtonShow = FloatArray(Rules.COLS) { 1f }
    private val brokenWalls = ArrayList<BrokenWall>()

    /** Time since the training dummy was last hit (its hit animation is playing), or -1. */
    private var dummyHitT = -1f

    // ---- paints ----
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dashed = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD) }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    /** Draws your avatar (alpha fades it, a colour filter flashes it). */
    private val avatarPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    /** Where a tap opens "Choose your avatar" in a duel: the middle of your avatar's frame. */
    private val playerAvatarRect = RectF()

    /** Draws bitmaps in greys only: disabled wall buttons. */
    private val greyPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
    }
    private val sky = Paint()
    private val rect = RectF()
    private val path = Path()
    private val stars = FloatArray(STAR_COUNT * 3)

    init {
        sounds.enabled = soundOn
        art.pack = pack
        val r = Random(7)
        for (i in stars.indices) stars[i] = r.nextFloat()
        startBattle()
        lostWhileClosed()
        pvp.onDuelFound = { startPvpDuel(it) }
        pvp.onNobodyFree = {
            if (screen == Screen.BATTLE && !versus) texts += FloatText(s(R.string.challenge_nobody), width / 2f, challengeNoteY(), Pal.TEXT_DIM, 0.32f * u, 2.6f)
        }
        // After a reconnect the duel is rebuilt as it is now: the effects of the old copy go.
        pvp.onDuelRebuilt = { resetEffects() }
        checkDailyGift()
        setUpAnalytics()
        if (!played) startFirstDuel()
        // The leaderboard gets your level (players from before it existed join with theirs).
        leaderboard.reached(level + 1, displayName())
        dailies.sync(displayName()) // a result from when the phone was offline
    }

    /**
     * The app was closed in the background in the middle of a bot duel ([pause]): that duel counts as lost. The ladder's
     * starts with you down (the revive popup comes), and the next try at that day's duel is a revive.
     */
    private fun lostWhileClosed() {
        val left = prefs.getString(KEY_DUEL_LEFT, null) ?: return
        prefs.edit().remove(KEY_DUEL_LEFT).apply()
        when {
            left == DUEL_LEFT_LADDER -> ladder.forfeit()
            left.startsWith(DUEL_LEFT_DAILY) -> left.removePrefix(DUEL_LEFT_DAILY).toLongOrNull()?.let { dailyLostDay = it }
        }
        save()
    }

    /** Marks a new player's first day, and leaves out what an older player passed long ago. */
    private fun setUpAnalytics() {
        if (!played) analytics.firstDay(LocalDate.now().toEpochDay())
        if (played) analytics.passed(Analytics.FIRST_DUEL)
        if (tutorialDone || level > 0) {
            analytics.passed(Analytics.FIRST_CAST)
            analytics.passed(Analytics.FIRST_EXPLOSION)
            analytics.passed(Analytics.FIRST_DUEL_LEFT)
            analytics.passed(Analytics.TUTORIAL_DONE)
        }
        if (level >= 1) analytics.passed(Analytics.LEVEL_2)
        if (level >= 2) analytics.passed(Analytics.LEVEL_3)
        if (level >= 4) analytics.passed(Analytics.LEVEL_5)
    }

    /** The very first time the app opens, it goes straight into the tutorial duel, not to the menu. */
    private fun startFirstDuel() {
        played = true
        save()
        screen = Screen.BATTLE
        analytics.once(Analytics.FIRST_DUEL)
    }

    /** The tutorial duel is being left (for the menu, or the app closes) before it is won: reported once. */
    private fun leavingFirstDuel() {
        if (screen == Screen.BATTLE && tutorial is Tutorial && !battle.over)
            analytics.once(Analytics.FIRST_DUEL_LEFT, mapOf(Analytics.CASTS to firstDuelCasts.toLong()))
    }

    /**
     * Asks for your name after the first win (once, and only if you haven't chosen one; the box holds your
     * random mage name, and you can change it in Options). Meanwhile everything else waits ([naming]).
     */
    private fun askName() {
        if (!prefs.getBoolean(KEY_NAME_ASKED, false) && nameIsRandom) {
            prefs.edit().putBoolean(KEY_NAME_ASKED, true).apply()
            naming = true
            post { editName(R.string.win_name_title) }
        }
    }

    // ================================================================ lifecycle and loop

    fun resume() {
        if (running) return
        running = true
        sounds.resume()
        checkDailyGift() // the first time the app comes up on a new day
        analytics.opened(LocalDate.now().toEpochDay())
        lastFrameNanos = 0L
        if (artReleased) {
            artReleased = false
            prepareDuelArt()
        }
        // Still here: the duel that was on goes on, nothing was lost.
        prefs.edit().remove(KEY_DUEL_LEFT).apply()
        Choreographer.getInstance().postFrameCallback(this)
        // Back on the PvP screen or in an online duel: connect again (a duel rebuilds from the server's log).
        // Back in a practice duel: connect again to search on (see keepSearching).
        if (screen == Screen.PVP || versus) pvp.open()
    }

    fun pause() {
        leavingFirstDuel()
        // If the app is closed in the background, a bot duel that was on counts as lost at the next start (see init).
        val left = when {
            ladder.inProgress && level >= 2 -> DUEL_LEFT_LADDER
            daily?.battle?.inProgress == true -> DUEL_LEFT_DAILY + daily!!.day
            else -> null
        }
        prefs.edit().putString(KEY_DUEL_LEFT, left).apply()
        running = false
        sounds.pause()
        Choreographer.getInstance().removeFrameCallback(this)
        // In the background the app is offline: a duel pauses for the other player (20 s at most).
        pvp.close()
    }

    /** Set by [releaseArt]: [resume] starts decoding the duel's art again. */
    private var artReleased = false

    /**
     * Frees the decoded images while the game is out of sight (MainActivity.onStop): Google Play
     * limits the bitmap memory an app keeps in the background (see Art.release).
     */
    fun releaseArt() {
        art.release()
        lastCastAnim = null
        enemyLastCastAnim = null
        artReleased = true
        // The memory goes only when the garbage collector next runs, which in the background took 10
        // to 30 seconds. One collection, once the hidden window has let go of its last frame, frees it.
        postDelayed({ if (artReleased) Thread { Runtime.getRuntime().gc() }.start() }, 2000)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        var dt = if (lastFrameNanos == 0L) 0f else ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastFrameNanos = frameTimeNanos
        if (slowMo > 0f) {
            dt *= STORE_SLOW
            slowMo -= dt
        }
        step(dt)
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestApplyInsets()
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        if (Build.VERSION.SDK_INT >= 30) {
            val cut = insets.getInsets(WindowInsets.Type.displayCutout())
            val bars = insets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars())
            safeTop = max(cut.top, bars.top)
            safeBottom = max(cut.bottom, bars.bottom)
        } else if (Build.VERSION.SDK_INT >= 28) {
            safeTop = insets.displayCutout?.safeInsetTop ?: 0
            safeBottom = insets.displayCutout?.safeInsetBottom ?: 0
        }
        if (width > 0) layoutFor(width, height)
        return insets
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        layoutFor(w, h)
    }

    private fun layoutFor(w: Int, h: Int) {
        val availH = (h - safeTop - safeBottom).toFloat()
        val contentUnits = 5f * FIELD_SCALE + 2f * FLIGHT_ZONE
        u = min(w / contentUnits, availH / (17.25f + WALL_BAND))
        fu = u * FIELD_SCALE
        effects.u = fu
        val contentW = u * contentUnits
        left = (w - contentW) / 2f
        right = left + contentW
        fieldLeft = left + FLIGHT_ZONE * u
        enemyTop = safeTop + 0.3f * u

        tile = 1.19f * u
        tileGap = 0.15f * u
        val gridH = 5 * tile + 4 * tileGap
        val gridW = 3 * tile + 2 * tileGap
        gridTop = h - safeBottom - 0.4f * u - gridH
        gridLeft = right - 0.3f * u - gridW
        playerTop = gridTop - 0.95f * u

        // The opponent grows into the room a tall screen leaves between its row and the field (keeping a
        // little gap), up to ENEMY_GROW_MAX: on a short screen it stays as it was. It moves left a bit as
        // it grows, so its wider figure stays on screen.
        val spare = playerTop - (enemyTop + 2.45f * u) - WALL_BAND * u - 5f * fu
        val grow = ((spare - 0.35f * u) * 0.6f).coerceIn(0f, ENEMY_GROW_MAX * u)

        // The wall buttons sit in a band right above the field.
        val enemyBottom = enemyTop + 2.45f * u + grow
        fieldTop = (enemyBottom + WALL_BAND * u + playerTop) / 2f - 2.5f * fu

        playerH = 3.7f * u
        playerX = left + (gridLeft - 0.7f * u - left) / 2f
        playerFoot = gridTop + gridH - 0.15f * u
        enemyH = 2.15f * u + grow
        enemyX = right - 1.2f * u - 0.45f * grow
        enemyFoot = enemyTop + 2.35f * u + grow

        dashed.pathEffect = DashPathEffect(floatArrayOf(0.12f * u, 0.14f * u), 0f)
        sky.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Pal.SKY_TOP, Pal.SKY_BOTTOM, Shader.TileMode.CLAMP)
        text.setShadowLayer(0.08f * u, 0f, 0.03f * u, BLACK)
        // Decode the animation sheets of the elements in play in the background (see Art.preload);
        // as GPU-only bitmaps when this view draws with hardware acceleration.
        art.hardwareBitmaps = isHardwareAccelerated
        art.preload(battle.elements)
        art.prepareAvatarCast(avatar, castAnim)
        prepareSprites()
    }

    private fun resetEffects() {
        sparks.clear(); texts.clear(); rings.clear(); bolts.clear(); later.clear(); effects.clear(); bursts.clear()
        endTimer = 0f
        downTimer = 0f
        reviveT = -1f
        tickBudget = 0f
        pvpResultAge = 0f
        pvpResultT = 0f
        fatality = null
        endSkip.setEmpty()
        endFinish.setEmpty()
        endChoose.setEmpty()
        practiceAgain.setEmpty()
        practiceLeave.setEmpty()
        skipping = false
        handFor = null
        handCell = null
        handWall = null
        handRefresh = false
        tappedRow = -1
        tappedCol = -1
        for (side in Side.entries) {
            val i = side.ordinal
            shownHp[i] = battle.caster(side).maxHp.toFloat()
            trailHp[i] = shownHp[i]
            flash[i] = 0f
            shake[i] = 0f
            afterglow[i] = 0f
        }
        dummyHitT = -1f
        tilePop.forEach { it.fill(1f) }
        wallRise.forEach { it.fill(1f) }
        clearCount = battle.globesToClear
        clearCountPop = 0f
        clearCountShade = (clearCount ?: 0).toFloat()
        brokenWalls.clear()
        closedHints.clear()
        for (col in wallButtonShow.indices) wallButtonShow[col] = if (battle.canPlayerCastWall(col)) 1f else 0f
        queueShift = 0f
    }

    /**
     * Starts decoding the duel's art in the background: the sheets of its elements, the wall break
     * (bots with walls, and online), your next cast and both avatars' sprites.
     */
    private fun prepareDuelArt() {
        art.preload(battle.elements)
        if (versus || battle.opponent.walls) art.prepareWallBreak()
        art.prepareAvatarCast(avatar, castAnim)
        prepareSprites()
    }

    /**
     * Frees the sprite sheets of earlier duels and starts decoding the bot's cast and both idle loops.
     * Your collapse is decoded only once you're losing (see update), since most duels don't need it.
     */
    private fun prepareSprites() {
        // Online, the other player's avatar: its idle loop and one of its casts (its collapse once it's losing).
        val other = if (versus) pvpAvatar else null
        val botCast = enemyAvatar?.castRes ?: other?.castRes?.first()
        val idles = setOfNotNull(enemyAvatar?.idleAnimRes, avatar.idleAnimRes, other?.idleAnimRes)
        art.retainSheets(setOfNotNull(botCast) + idles)
        botCast?.let { art.prepareSheet(it) }
        idles.forEach { art.prepareSheet(it, Avatars.IDLE_ROWS) }
        // Animations in an asset pack whose download Play holds back until the player agrees.
        val wanted = idles + setOfNotNull(botCast, art.packSheet(pack))
        (context as? Activity)?.let { a -> post { PackArt.askIfWaiting(a, wanted) } }
    }

    /**
     * As a cast clip begins, the idle loop (wherever it was) fades out over its first [CLIP_IDLE_FADE]
     * of the clip, so the switch to the clip's first frame (the still pose) doesn't jump.
     */
    private fun fadeIdleOver(c: Canvas, clipT: Float, idleAnim: Int?, still: Bitmap, dst: RectF) {
        if (clipT >= CLIP_IDLE_FADE) return
        val base = avatarPaint.alpha
        avatarPaint.alpha = (base * (1f - clipT / CLIP_IDLE_FADE)).toInt()
        drawIdle(c, idleAnim, still, dst, avatarPaint)
        avatarPaint.alpha = base
    }

    /**
     * A figure standing idle in [dst]: its idle loop [anim] (frames blended so the slow loop runs
     * smoothly) once that sheet is decoded, until then its still idle pose [still].
     */
    private fun drawIdle(c: Canvas, anim: Int?, still: Bitmap, dst: RectF, paint: Paint) {
        val sheet = anim?.let { art.sheetIfReady(it, Avatars.IDLE_ROWS) }
        if (sheet == null) {
            c.drawBitmap(still, null, dst, paint)
            return
        }
        val pos = (clock / Avatars.IDLE_LOOP_TIME % 1f) * sheet.count
        val f = pos.toInt()
        sheet.draw(c, f, dst, paint)
        val blend = pos - f
        if (blend > 0.05f) {
            val base = paint.alpha
            paint.alpha = (base * blend).toInt()
            sheet.draw(c, f + 1, dst, paint) // wraps to the first frame: the loop flows back into it
            paint.alpha = base
        }
    }

    /**
     * A duel skipped with the debug win (a tap on the bot's HP bar in a debug build) skips its lesson too,
     * so the walls and Refresh all hints don't follow you up the ladder.
     */
    private fun skipLesson() {
        when (tutorial) {
            is Tutorial -> tutorialDone = true
            is WallTutorial -> {
                wallTutorialDone = true
                refreshTutorialDone = true
            }
            else -> return
        }
        save()
    }

    /** A fresh duel at the current level; levels 1 and 2 run their lessons until they have been beaten once. */
    private fun startBattle() {
        // After a revive in the duel of the day: another try at it.
        if (daily != null) {
            startDaily()
            return
        }
        val firstDuel = level == 0 && !tutorialDone
        val wallsDuel = level == 1 && !wallTutorialDone
        ladder = when {
            firstDuel -> Tutorial.battle()
            wallsDuel -> WallTutorial.battle()
            else -> Battle(Opponents.forLevel(level))
        }
        prepareDuelArt()
        tutorial = when {
            firstDuel -> Tutorial()
            wallsDuel -> WallTutorial(ladder)
            battle.refreshUnlocked && !refreshTutorialDone -> WallTutorial(ladder, walls = false)
            else -> null
        }
        resetEffects()
    }

    private fun nextBattle() {
        // The duel of the day is won: back to its card, with the result.
        if (daily != null) {
            leaveDaily()
            showDay()
            if (firstDailyWin) {
                firstDailyWin = false
                maybeAskRating()
            }
            return
        }
        val won = battle.winner == Side.PLAYER
        if (won) {
            level++
            leaderboard.reached(level + 1, displayName()) // a new level for the leaderboard
        }
        save()
        startBattle()
        if (won) when (level) {
            1 -> {
                analytics.once(Analytics.LEVEL_2)
                askName() // before the second duel begins (it waits)
            }
            2 -> analytics.once(Analytics.LEVEL_3)
            4 -> analytics.once(Analytics.LEVEL_5)
        }
        if (won && RatingPrompt.afterLevel(level)) maybeAskRating()
    }

    /** Right after a win that matters: Play's stars card, if [rating] says it's time (not while taking store screenshots). */
    private fun maybeAskRating() {
        val ask = askRating ?: return
        if (storeShots) return
        val today = LocalDate.now().toEpochDay()
        if (!rating.due(today)) return
        rating.asked(today)
        save()
        analytics.event(Analytics.RATING_ASKED, mapOf(Analytics.LEVEL to (level + 1).toLong()))
        // A moment later, once the new screen is up; the card pauses the game while it shows (onPause).
        postDelayed({ ask() }, RATING_DELAY_MS)
    }

    private fun save() {
        prefs.edit()
            .putInt(KEY_LEVEL, level)
            .putBoolean(KEY_TUTORIAL_DONE, tutorialDone)
            .putBoolean(KEY_WALL_TUTORIAL_DONE, wallTutorialDone)
            .putBoolean(KEY_REFRESH_TUTORIAL_DONE, refreshTutorialDone)
            .putBoolean(KEY_PLAYED, played)
            .putString(KEY_LANGUAGE, language)
            .putBoolean(KEY_SOUND, soundOn)
            .putBoolean(KEY_CHALLENGES, challengesOn)
            .putString(KEY_NAME, playerName)
            .putBoolean(KEY_NAME_RANDOM, nameIsRandom)
            .putString(KEY_AVATAR, avatar.id)
            .putInt(KEY_ESSENCE, economy.essence)
            .putLong(KEY_LAST_CLAIM_DAY, economy.lastClaimDay)
            .putInt(KEY_STREAK_DAY, economy.streakDay)
            .putLong(KEY_LAST_DUEL_DAY, economy.lastDuelDay)
            .putLong(KEY_REVIVE_DAY, economy.reviveDay)
            .putInt(KEY_REVIVES_USED, economy.revivesUsed)
            .putLong(KEY_DAILY_LOST_DAY, dailyLostDay)
            .putInt(KEY_RATING_ASKS, rating.asks)
            .putLong(KEY_RATING_DAY, rating.lastDay)
            .putBoolean(KEY_DAILY_INTRO, dailyIntroSeen)
            .putBoolean(KEY_REMIND, remindWanted)
            .putStringSet(KEY_OWNED_AVATARS, HashSet(ownedAvatars))
            .putStringSet(KEY_OWNED_PACKS, HashSet(ownedPacks))
            .putStringSet(KEY_OWNED_FATALITIES, HashSet(ownedFatalities))
            .putString(KEY_FATALITY, chosenFatality?.id)
            .putInt(KEY_SKIPS_USED, skipsUsed)
            .putString(KEY_PACK, pack.id)
            .apply()
    }

    /** Puts on avatar [a] (one you own) and saves the choice. */
    private fun chooseAvatar(a: Avatar) {
        avatar = a
        art.prepareAvatarCast(avatar, castAnim)
        prepareSprites()
        save()
    }

    /** Uses element pack [p] (one you own) from now on: its globes, shots and walls, also in this duel. */
    private fun choosePack(p: ElementPack) {
        pack = p
        art.pack = p
        art.preload(battle.elements)
        if (battle.opponent.walls) art.prepareWallBreak() // its own wall break, if it has one
        save()
    }

    /** A tap on an avatar you don't have yet: the unlock popup (closing it goes back to [from]). */
    private fun offerUnlock(a: Avatar, from: Dialog) {
        unlocking = a
        unlockingPack = null
        unlockingFatality = null
        unlockFrom = from
        openDialog(Dialog.UNLOCK)
    }

    /** A tap on an element pack you don't have yet: the unlock popup (closing it goes back to [from]). */
    private fun offerUnlock(p: ElementPack, from: Dialog) {
        unlockingPack = p
        unlocking = null
        unlockingFatality = null
        unlockFrom = from
        openDialog(Dialog.UNLOCK)
    }

    /** A tap on a fatality you don't have yet: the unlock popup (closing it goes back to [from]). */
    private fun offerUnlock(f: Fatality, from: Dialog) {
        unlockingFatality = f
        unlocking = null
        unlockingPack = null
        unlockFrom = from
        openDialog(Dialog.UNLOCK)
    }

    /**
     * Unlocks the avatar, element pack or fatality in the popup for its price, puts it on (a new fatality
     * becomes the one "Finish him!" plays) and goes back to where the popup came from.
     */
    private fun unlockOffered() {
        val a = unlocking
        val p = unlockingPack
        val f = unlockingFatality
        if (!economy.spend(a?.price ?: p?.price ?: f?.price ?: return)) return
        if (a != null) {
            ownedAvatars += a.id
            chooseAvatar(a)
        } else if (p != null) {
            ownedPacks += p.id
            choosePack(p)
        } else if (f != null) {
            ownedFatalities += f.id
            chosenFatality = f
            save()
        }
        essencePulse = 1f
        sounds.play(Sounds.Fx.FREEZE, 0.8f)
        closeDialog()
    }

    // ================================================================ essence: daily gift, revives, shop

    /** Today's gift, if it hasn't been collected: its popup opens as soon as no other popup is open. */
    private fun checkDailyGift() {
        if (dailyGift != null) return
        val today = LocalDate.now().toEpochDay()
        dailyGift = economy.giftFor(today)
        dailyGiftDay = today
    }

    /** Collects today's gift: the essence is added and the menu's counter counts up to it. */
    private fun collectGift() {
        if (dailyGift != null) {
            economy.claim(dailyGiftDay)
            dailyGift = null
            save()
            essencePulse = 1f
            sounds.play(Sounds.Fx.FREEZE, 0.8f)
        }
        dialog = null
    }

    /**
     * Revive: it plays in the popup, then the duel starts over (see stepRevive). The first [Economy.FREE_REVIVES] of a day
     * are free, then each costs [Economy.REVIVE_PRICE] ([payRevive]); in the lessons of levels 1 and 2 they are always free.
     */
    private fun startRevive() {
        if (reviveT >= 0f || !battle.playerDown) return
        if (!reviveFree() && !payRevive()) return
        if (daily != null) dailyLostDay = Economy.NEVER // this revive is the next try
        save()
        reviveT = 0f
        sounds.play(Sounds.Fx.CAST, 0.8f)
    }

    /** True in the lessons of levels 1 and 2: there a revive neither counts nor costs anything. */
    private fun reviveFree(): Boolean = daily == null && level < 2

    /**
     * Counts a revive and pays for it if today's free ones are used up. Without the essence for it the shop opens on its
     * essence packs (the revive popup comes back once it closes) and it returns false.
     */
    private fun payRevive(): Boolean {
        val day = LocalDate.now().toEpochDay()
        val cost = economy.reviveCost(day)
        if (!economy.revive(day)) {
            shopTab = ShopTab.ESSENCE
            openDialog(Dialog.SHOP)
            shopSays(s(R.string.not_enough_essence))
            return false
        }
        if (cost > 0) essencePulse = 1f
        save()
        return true
    }

    /** True while leaving for another mode would lose a bot duel ([forfeitBotDuels]): the ladder's (past the lessons) or a try at the day's is on. */
    private fun botDuelRunning(): Boolean = (ladder.inProgress && level >= 2) || daily?.battle?.inProgress == true

    /** What "Leave" in the [Dialog.FORFEIT] question does, and the popup that "Keep fighting" goes back to. */
    private var pendingForfeit: (() -> Unit)? = null
    private var forfeitFrom: Dialog? = null

    /** Does [go] at once, or, if it would lose a bot duel that is on, asks first ("Keep fighting" goes back to [from]). */
    private fun askBeforeForfeit(from: Dialog?, go: () -> Unit) {
        if (!botDuelRunning()) {
            go()
            return
        }
        pendingForfeit = go
        forfeitFrom = from
        openDialog(Dialog.FORFEIT)
    }

    /**
     * You start another mode (the duel of the day, or the PvP screen) or the app was closed: a bot duel that was on
     * counts as lost. The ladder's waits with you down (the revive popup comes when you go back to it); a try at the
     * day's makes its next try a revive. An accepted challenge is no leaving: the ladder's duel waits as it was.
     */
    private fun forfeitBotDuels() {
        // Not in the lessons of levels 1 and 2, where losing costs nothing anyway.
        if (ladder.inProgress && level >= 2) ladder.forfeit()
        val t = daily ?: return
        if (t.battle.inProgress) {
            t.battle.forfeit()
            dailyLostDay = t.day
        }
        save()
    }

    /**
     * After the revive has played: the duel starts over at the same level (a fresh board, both at
     * full HP, the bot's plan and the intro again), with a flash of your crystal's light.
     */
    private fun restartAfterRevive() {
        reviveT = -1f
        dialog = null
        startBattle()
        val at = chest(Side.PLAYER)
        rings += Ring(at.x, at.y, avatar.glow, 0.3f * u, 2.4f * u, 0.6f)
        // Over your avatar, but kept on screen (it starts 15% larger, see drawTexts).
        val note = s(R.string.revived)
        text.textSize = 0.42f * u
        val half = text.measureText(note) * 1.15f / 2f
        val nx = at.x.coerceIn(0.2f * u + half, width - 0.2f * u - half)
        texts += FloatText(note, nx, at.y - playerH * 0.35f, mix(avatar.glow, WHITE, 0.3f), 0.42f * u, 1.3f)
        afterglow[Side.PLAYER.ordinal] = 1f
        lastCastColor[Side.PLAYER.ordinal] = avatar.glow
        sounds.play(Sounds.Fx.FREEZE, 0.9f)
    }

    /** A pack in the shop: bought through Google Play (Billing.kt), or free in debug builds (to test with). */
    private fun buyPack(amount: Int) {
        val buy = buyEssence
        if (buy != null) {
            buy(amount)
            return
        }
        if (!BuildConfig.DEBUG) {
            shopSays(s(R.string.shop_unavailable))
            return
        }
        economy.add(amount)
        save()
        essencePulse = 1f
        sounds.play(Sounds.Fx.FREEZE, 0.8f)
    }

    /**
     * Grants a bought pack's [amount] essence once per purchase [token]; the token is saved at once together
     * with the essence, so a purchase seen again (a crash before Play consumed it) isn't granted twice.
     * True: granted (now or before), so Billing may consume it.
     */
    fun grantPurchase(token: String, amount: Int): Boolean {
        if (token in grantedPurchases) return true
        grantedPurchases += token
        economy.add(amount)
        prefs.edit()
            .putInt(KEY_ESSENCE, economy.essence)
            .putStringSet(KEY_PURCHASES, HashSet(grantedPurchases))
            .commit()
        essencePulse = 1f
        sounds.play(Sounds.Fx.FREEZE, 0.8f)
        shopSays(s(R.string.shop_bought, amount))
        return true
    }

    /** Says Billing's [note] under the essence packs. */
    fun shopNote(note: Billing.Note) = shopSays(
        s(
            when (note) {
                Billing.Note.PENDING -> R.string.shop_pending
                Billing.Note.UNAVAILABLE -> R.string.shop_unavailable
                Billing.Note.FAILED -> R.string.shop_failed
            }
        )
    )

    private fun shopSays(message: String) {
        shopNote = message
        shopNoteAt = clock
    }

    /** The essence counter counts toward the real amount; today's gift pops up once nothing else is open. */
    private fun stepEssence(dt: Float) {
        val target = economy.essence.toFloat()
        val speed = max(2.5f, abs(target - shownEssence) * 1.6f) * dt
        shownEssence = if (shownEssence < target) min(target, shownEssence + speed) else max(target, shownEssence - speed)
        essencePulse = max(0f, essencePulse - dt / ESSENCE_PULSE_TIME)
        // Not over the PvP screen, an online duel (it doesn't wait), practice or the duel of the day: it shows in
        // the menu. A new player's very first gift waits until they know the game (Economy.firstGiftWaits).
        if (dailyGift != null && dialog == null && screen != Screen.PVP && !versus && (daily == null || screen == Screen.MENU) &&
            !economy.firstGiftWaits(level, screen == Screen.MENU)
        ) openDialog(Dialog.DAILY)
    }

    // ================================================================ the duel of the day

    private fun today(): Long = LocalDate.now().toEpochDay() + dayShift

    /** Debug builds only (MainActivity's `dayShift` launch extra, the arrows of a try-out build): so many days later, to see the other days' duels. */
    var dayShift = 0L

    /**
     * Shows the duel of the day's card once on its own: when a player reaches level [DAILY_LEVEL], before that
     * level's duel begins, or in the menu for a player from before it existed.
     */
    private fun stepDailyIntro() {
        if (dailyIntroSeen || !dailyOpen || dialog != null || naming || versus || daily != null) return
        val betweenLevels = screen == Screen.BATTLE && level > 0 && !battle.started
        if (screen != Screen.MENU && !betweenLevels) return
        dailyIntroSeen = true
        dailyIntro = true
        save()
        openDialog(Dialog.DAY)
    }

    /** Opens the duel of the day's card (a tapped reminder: the activity calls it). */
    fun openDaily() {
        analytics.event(Analytics.REMINDER_OPENED)
        endOldTry()
        // Not over something that waits for an answer, or in the middle of another duel than the ladder's.
        if (!dailyOpen || versus || (daily != null && screen != Screen.MENU) || naming || dialog == Dialog.DAILY || dialog == Dialog.REVIVE) return
        screen = Screen.MENU
        showDay()
    }

    /** Opens the duel of the day's card; if you've won it already, your place on today's board is looked up for it. */
    private fun showDay() {
        dailyIntroSeen = true
        // A try-out build's arrows go back to the day of the duel that waits.
        daily?.let { dayShift = it.day - it.began }
        openDialog(Dialog.DAY)
        if (dailies.best(today()) != null) dailies.open(today(), displayName())
    }

    /** A try that waits in the menu ends with its day: then there is another duel. */
    private fun endOldTry() {
        val t = daily ?: return
        if (screen == Screen.MENU && dialog == null && t.began != LocalDate.now().toEpochDay()) leaveDaily()
    }

    /** Back from the menu into the try that waits there. */
    private fun resumeDaily() {
        dialog = null
        screen = Screen.BATTLE
    }

    /** A try at today's duel begins (a second one brings no more essence, but maybe a better result). It takes the place of one that waits. */
    private fun startDaily() {
        val day = today()
        // The ladder's duel, or a try that was on and that this one replaces, counts as lost.
        forfeitBotDuels()
        // After a lost try today the next one is a revive.
        if (dailyLostDay == day && !payRevive()) return
        dailyLostDay = Economy.NEVER
        save()
        if (daily == null) ladderTutorial = tutorial
        dailyIntro = false
        daily = DailyTry(day, dailies.duel(day))
        analytics.event(Analytics.DAILY_STARTED)
        showVersus()
    }

    /** Today's duel is won: your result counts at once, and the first win of the day brings its essence. */
    private fun dailyWon(t: DailyTry) {
        val b = t.battle
        val result = DailyResult(b.playerCasts.coerceAtLeast(1), (b.time - b.introTime).toInt())
        t.result = result
        if (dailies.best(t.day) == null) {
            analytics.event(Analytics.DAILY_WON, mapOf(Analytics.CASTS to result.casts.toLong()))
            firstDailyWin = true
        }
        dailies.won(t.day, result, displayName())
        t.reward = economy.wonDuel(t.day)
        save()
    }

    /** The try at the duel of the day ends, won or not: the menu, and the ladder's duel is back as it was. */
    private fun leaveDaily() {
        val reward = daily?.reward ?: 0
        daily = null
        tutorial = ladderTutorial
        ladderTutorial = null
        dialog = null
        screen = Screen.MENU
        lastCastAnim = null
        enemyLastCastAnim = null
        if (battle.opponent.walls) art.prepareWallBreak()
        prepareSprites()
        resetEffects()
        if (reward > 0) {
            essencePulse = 1f
            sounds.play(Sounds.Fx.FREEZE, 0.8f)
        }
    }

    /** "Remind me" (on the card or in Options): on, asking the phone's leave if it's needed, or off again. */
    private fun toggleRemind() {
        if (remind) {
            remindWanted = false
        } else {
            remindWanted = true
            if (notificationsAllowed()) analytics.event(Analytics.REMINDER_ON) else askNotifications?.invoke()
        }
        save()
    }

    /** The player answered the phone's question about notifications. */
    fun notificationsAnswered() {
        if (remind) analytics.event(Analytics.REMINDER_ON)
    }

    /** "7 h 42 min" or "42 min": how long today's duel is still on. */
    private fun untilNextDaily(): String {
        val now = LocalDateTime.now()
        val minutes = Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay()).toMinutes().toInt() + 1
        return if (minutes >= 60) s(R.string.hours_fmt, minutes / 60, minutes % 60) else s(R.string.minutes_fmt, minutes)
    }

    private fun casts(n: Int): String = str.getQuantityString(R.plurals.casts, n, n)

    private fun DailyResult.text(): String = casts(casts) + " · " + clock(seconds)

    private fun clock(seconds: Int): String = "%d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)

    /**
     * Down at 0 HP: once your collapse has played, the revive popup opens. A revive plays in it, then
     * the popup closes and the duel starts over.
     */
    private fun stepRevive(dt: Float) {
        if (!battle.playerDown) return
        if (dialog == null && downTimer >= DEFEAT_ANIM_TIME + REVIVE_OFFER_DELAY) {
            reviveT = -1f
            openDialog(Dialog.REVIVE)
        }
        if (dialog == Dialog.REVIVE && reviveT >= 0f) {
            reviveT += dt
            if (reviveT >= REVIVE_ANIM_TIME + REVIVE_HOLD) restartAfterRevive()
        }
    }

    /** From a ladder duel or the duel of the day to the menu; the duel waits. */
    private fun leaveForMenu() {
        // Once the duel of the day is won or lost there is nothing to wait for.
        if (daily != null && (battle.over || battle.playerDown)) {
            leaveDaily()
            return
        }
        leavingFirstDuel()
        screen = Screen.MENU
    }

    /** "Restart game": back to level 1, tutorial included. */
    private fun restartGame() {
        if (daily != null) leaveDaily()
        level = 0
        tutorialDone = false
        wallTutorialDone = false
        refreshTutorialDone = false
        played = true
        save()
        startBattle()
        dialog = null
        screen = Screen.BATTLE
    }

    /**
     * Android back: close a dialog, or leave the duel or the PvP screen for the menu; in an online duel
     * it asks whether to give up (after the result, back to where it came from); a practice duel goes back to
     * the PvP screen, where the search goes on. Returns false to let the app close.
     */
    fun onBack(): Boolean = when {
        // The revive popup steps back to the menu (it opens again in the duel), unless a revive is playing.
        dialog == Dialog.REVIVE -> {
            if (reviveT < 0f) {
                dialog = null
                if (daily != null) leaveDaily() else screen = Screen.MENU
            }
            true
        }
        dialog != null -> { closeDialog(); true }
        pvpDuel != null -> {
            if (pvp.result != null) finishPvpDuel() else openDialog(Dialog.SURRENDER)
            true
        }
        practice != null -> { backToPvpScreen(); true }
        screen == Screen.PVP -> { leavePvp(); true }
        screen == Screen.BATTLE -> { leaveForMenu(); true }
        else -> false
    }

    // ================================================================ PvP: the PvP screen and online duels

    /** "PvP duel" in the menu: the PvP screen (or, in a build without the server's address, "coming soon"). */
    private fun openPvp() {
        if (!pvp.configured) {
            openDialog(Dialog.PVP)
            return
        }
        screen = Screen.PVP
        pvp.open()
    }

    /** Back from the PvP screen to the menu: out of the queue and offline. */
    private fun leavePvp() {
        pvp.cancel()
        pvp.close()
        screen = Screen.MENU
    }

    /**
     * Duel challenges (PVP.md): from level [CHALLENGE_LEVEL] on, once a level's fight is on, the server may
     * offer you to another player who is playing too, with the message "X is challenging you to a duel".
     * One a level at most. After a yes the level goes on until the other player agrees; then the online duel
     * takes its place, and the level waits as it was. Runs every frame, whatever is on screen.
     */
    private fun stepChallenge() {
        val inLevel = challengesOn && pvp.configured && level + 1 >= CHALLENGE_LEVEL && screen == Screen.BATTLE && !versus && daily == null
        if (inLevel) {
            val fighting = battle.started && !battle.over && !battle.playerDown
            val waiting = pvp.challenge?.accepted == true
            when {
                waiting -> Unit // also over the victory card and into the next level
                !fighting -> pvp.retract()
                challengedAtLevel == level -> if (pvp.challenge == null) pvp.leaveLadder()
                dialog == null && !naming -> pvp.offer()
            }
        } else if (pvpDuel == null) {
            pvp.leaveLadder()
        }
        val asked = pvp.challenge?.takeIf { inLevel && !it.accepted }
        when {
            asked == null -> if (dialog == Dialog.CHALLENGE) dialog = null
            dialog == null && !naming || dialog == Dialog.CHALLENGE && shownChallenge != asked.id -> {
                challengedAtLevel = level
                shownChallenge = asked.id
                openDialog(Dialog.CHALLENGE)
                sounds.play(Sounds.Fx.REFRESH, 0.9f)
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
        }
    }

    /** Your answer to the challenge on screen. */
    private fun answerChallenge(yes: Boolean) {
        pvp.answer(yes)
        dialog = null
    }

    /** Where notes about a challenge stand: above the wall buttons, like the hints. */
    private fun challengeNoteY(): Float = wallButtonRect(Rules.WALL_COLUMNS.first, RectF()).top - 0.35f * u

    /** After your yes: who the level is waiting for, while it goes on. */
    private fun drawChallengeWait(c: Canvas) {
        val name = pvp.challenge?.takeIf { it.accepted }?.name ?: return
        if (versus || tutorial?.hint != null) return
        val note = s(R.string.challenge_waiting_fmt, name)
        val y = challengeNoteY()
        text.textSize = 0.3f * u
        val half = min(text.measureText(note), width - 2f * u) / 2f + 0.3f * u
        rect.set(width / 2f - half, y - 0.42f * u, width / 2f + half, y + 0.22f * u)
        fill.color = withAlpha(Pal.CARD, 235)
        c.drawRoundRect(rect, 0.32f * u, 0.32f * u, fill)
        fitLabel(c, note, width / 2f, y, 0.3f * u, width - 2f * u, GOLD, Paint.Align.CENTER)
    }

    /** A duel was found: the duel screen shows it (over a practice duel, which ends), the other player's avatar on the right. */
    private fun startPvpDuel(d: PvpDuel) {
        if (!versus && daily == null) ladderTutorial = tutorial
        duelFromLadder = screen == Screen.BATTLE && !versus
        foundWhilePlaying = practice != null || duelFromLadder
        // Time to see "Opponent found!" before it begins.
        if (foundWhilePlaying) pvp.readyDelay = FOUND_NOTE_MS
        practice = null
        pvpDuel = d
        pvpAvatar = Avatars.byId(pvp.opp?.avatar)
        showVersus()
        if (foundWhilePlaying) {
            sounds.play(Sounds.Fx.REFRESH, 0.9f)
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    /** "Practise against AI" while the search goes on, or once more after a practice duel: a new one begins. */
    private fun startPractice() {
        if (!versus && daily == null) ladderTutorial = tutorial
        practice = PracticeDuel(s(R.string.practice_ai))
        pvpAvatar = Avatars.all.random()
        showVersus()
        analytics.event(Analytics.PVP_PRACTICE)
    }

    /** The duel screen shows the online or practice duel or the duel of the day that was just set up. */
    private fun showVersus() {
        tutorial = null
        dialog = null
        screen = Screen.BATTLE
        lastCastAnim = null
        enemyLastCastAnim = null
        prepareDuelArt()
        resetEffects()
    }

    /**
     * Practising means still waiting for an opponent, but the server forgets a search when the connection
     * drops (a bad network, or the app went to the background): join the queue again once it's back.
     */
    private fun keepSearching() {
        if (pvp.stage == PvpSession.Stage.LOBBY && pvp.connected && pvp.others >= 0) pvp.play()
    }

    /** The result card was closed: back to the PvP screen, or to the ladder level the challenge came in. */
    private fun finishPvpDuel() {
        pvp.leaveDuel()
        pvpDuel = null
        val toLadder = duelFromLadder
        backToPvpScreen()
        if (toLadder) {
            pvp.close() // the next level offers itself again
            screen = Screen.BATTLE
        }
    }

    /** An online or practice duel is over or was left: the PvP screen (the ladder's duel waits as it was). */
    private fun backToPvpScreen() {
        practice = null
        foundWhilePlaying = false
        duelFromLadder = false
        pvp.readyDelay = 0L
        // (A duel of the day that waits has no lesson, and the ladder's stays put aside.)
        if (daily == null) {
            tutorial = ladderTutorial
            ladderTutorial = null
        }
        dialog = null
        screen = Screen.PVP
        lastCastAnim = null
        enemyLastCastAnim = null
        if (battle.opponent.walls) art.prepareWallBreak()
        prepareSprites()
        resetEffects()
    }

    /** The privacy policy (Options), in the phone's browser. */
    private fun openPrivacyPolicy() {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(PRIVACY_URL)))
        } catch (e: Exception) {
            // No browser: nothing to do.
        }
    }

    /** Invite friends: the phone's share sheet with a line about the game and its store link. */
    private fun invite() {
        val link = "https://play.google.com/store/apps/details?id=${context.packageName}"
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, s(R.string.pvp_invite_text, s(R.string.app_name), link))
        try {
            context.startActivity(Intent.createChooser(send, s(R.string.pvp_invite)))
        } catch (e: Exception) {
            // No app to share with: nothing to do.
        }
    }

    /**
     * Your tap in the duel: online it goes to the server, which applies it for both players (it shows
     * once it comes back); in the ladder and in practice it goes straight into the duel. True if it was taken.
     */
    private fun act(input: PvpInput): Boolean = if (pvpDuel != null) pvp.tap(input) else when (input) {
        is PvpInput.Cast -> battle.tryCast(input.row, input.col)
        PvpInput.Cancel -> battle.cancelCast()
        is PvpInput.Wall -> battle.tryCastWall(input.column)
        PvpInput.Refresh -> battle.tryRefreshAll()
        PvpInput.Surrender -> false
    }

    /**
     * Runs the online duel's copy at 60 ticks a second as far as the server's heartbeats allow. It keeps
     * a few ticks behind the newest one, so unevenly arriving packets still give smooth motion; it
     * speeds up when it falls behind and jumps after a long hitch. Once a second of ticks it sends a checksum.
     */
    private fun stepOnline(d: PvpDuel, dt: Float) {
        val behind = d.behind
        val rate = when {
            behind > 40 -> 3f
            behind > 12 -> 1.5f
            behind < 3 -> 0.85f
            else -> 1f
        }
        tickBudget += dt * Pvp.TICK_RATE * rate
        val n = if (behind > 4 * Pvp.TICK_RATE) behind - 6 else min(tickBudget.toInt(), behind)
        tickBudget = (tickBudget - n).coerceIn(0f, 2f)
        if (n > 0) {
            d.advance(n)
            pvp.sendChecksums(d)
        }
    }

    // ================================================================ simulation step

    private fun step(dt: Float) {
        clock += dt
        stepEssence(dt)
        stepDailyIntro()
        endOldTry()
        if (screen == Screen.BATTLE) {
            stepRevive(dt)
            stepFatality()
        }
        stepChallenge()
        // The duel waits while the menu, or a popup over the duel ("Choose your avatar"), is open; an
        // online duel goes on whatever is open (the other player doesn't wait).
        val online = pvpDuel
        val solo = practice
        if (solo != null) keepSearching()
        if (screen != Screen.BATTLE || ((dialog != null || naming) && online == null)) return
        when {
            online != null -> stepOnline(online, dt)
            solo != null -> solo.update(dt)
            else -> battle.update(dt)
        }
        for (event in battle.drainEvents()) onEvent(event)
        // Your collapse is only needed if you lose: decode it once you're down to half your HP.
        if (battle.player.hp * 2 <= battle.player.maxHp) art.prepareSheet(avatar.defeatRes)
        // The same for the other player's collapse.
        if (versus && battle.enemy.hp * 2 <= battle.enemy.maxHp) art.prepareSheet(pvpAvatar.defeatRes)
        if (solo != null && battle.over && sparks.isEmpty()) pvpResultT += dt
        if (online != null) {
            // Giving up makes no sense once it's over.
            if (dialog == Dialog.SURRENDER && (battle.over || pvp.result != null)) dialog = null
            // The result card shows once the duel's last magic has landed here (or at once when the
            // duel was called off or ended while this phone was away; or if this copy is stuck).
            val r = pvp.result
            if (r != null) {
                pvpResultAge += dt
                if ((battle.over && sparks.isEmpty()) || r.outcome == "void" || r.outcome == "gone" || pvpResultAge > PVP_RESULT_WAIT) pvpResultT += dt
            }
        }
        tutorial?.update(dt)
        updateHand(dt)
        (tutorial as? WallTutorial)?.let { t ->
            // The walls lesson is seen once it ends; the Refresh all part once a refresh was done in it
            // (if the duel ends first, the next duel teaches just Refresh all, once).
            if (t.done && !wallTutorialDone) {
                wallTutorialDone = true
                save()
            }
            if (t.refreshSeen && !refreshTutorialDone) {
                refreshTutorialDone = true
                save()
            }
        }
        queueShift = max(0f, queueShift - dt / QUEUE_SHIFT_TIME)
        val toClear = battle.globesToClear
        if (toClear != clearCount) {
            clearCount = toClear
            clearCountPop = 1f
        }
        clearCountPop = max(0f, clearCountPop - dt / CLEAR_COUNT_POP_TIME)
        if (toClear != null) clearCountShade += (toClear - clearCountShade).coerceIn(-CLEAR_COUNT_SHADE_SPEED * dt, CLEAR_COUNT_SHADE_SPEED * dt)

        // Copy first: a delayed effect may schedule another one.
        for (l in later.toList()) {
            l.t -= dt
            if (l.t <= 0f) {
                later.remove(l)
                l.run()
            }
        }
        val it = sparks.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.t += dt
            if (s.t >= s.delay + s.duration) {
                // The first piece of magic to arrive deals the damage; each one bursts on impact.
                var first = false
                s.hit?.let { group ->
                    if (!group.landed) {
                        group.landed = true
                        first = true
                        onHit(group.target, group.damage, group.shift)
                        hitBurst(group.target, s.element)
                        sounds.hit(s.element)
                    }
                }
                if (effects.travelsAsBolt(s.element)) effects.zap(s.element, s.x0, s.y0, s.x1, s.y1)
                effects.impact(s.element, s.x1, s.y1, if (first) 1f else 0.45f)
                it.remove()
            } else if (s.t >= s.delay) {
                sparkAt(s, sparkPos)
                effects.trail(s.element, sparkPos.x, sparkPos.y, dt)
            }
        }
        shedFromShots(dt)
        bursts.removeAll { b -> b.t += dt; b.t >= HIT_TIME }
        for (row in wallRise) for (c in row.indices) if (row[c] < 1f) row[c] = min(1f, row[c] + dt / WALL_RISE_TIME)
        for (col in wallButtonShow.indices) {
            // Usable: free below and not the bot's wall column; your own wall cast keeps its button lit.
            val usable = battle.player.castWallColumn == col || battle.canPlayerCastWall(col)
            val target = if (usable) 1f else 0f
            wallButtonShow[col] += (target - wallButtonShow[col]).coerceIn(-dt / WALL_BUTTON_FADE, dt / WALL_BUTTON_FADE)
        }
        brokenWalls.removeAll { b -> b.t += dt; b.t >= WALL_BREAK_TIME }
        // Refresh all shows once unlocked, and hides while it rests after a cancel.
        val refreshTarget = if (battle.refreshUnlocked && !battle.refreshResting) 1f else 0f
        refreshShow += (refreshTarget - refreshShow).coerceIn(-dt / REFRESH_FADE, dt / REFRESH_FADE)
        effects.update(dt)
        texts.removeAll { t -> t.t += dt; t.t >= t.duration }
        rings.removeAll { r -> r.t += dt; r.t >= r.duration }
        bolts.removeAll { b -> b.t += dt; b.t >= BOLT_TIME }
        for (i in 0..1) {
            flash[i] = max(0f, flash[i] - dt * 3f)
            shake[i] = max(0f, shake[i] - dt * 3.5f)
            afterglow[i] = max(0f, afterglow[i] - dt * 3f)
        }
        for (row in tilePop) for (c in row.indices) row[c] = min(1f, row[c] + dt * 4f)
        if (dummyHitT >= 0f) {
            dummyHitT += dt
            if (dummyHitT * DUMMY_HIT_FPS >= Art.DUMMY_HIT_FRAMES) dummyHitT = -1f
        }

        for (side in Side.entries) {
            val i = side.ordinal
            val hp = battle.caster(side).hp.toFloat()
            if (sparks.none { s -> s.hit?.target == side }) shownHp[i] = min(shownHp[i], hp)
            trailHp[i] = if (trailHp[i] > shownHp[i]) {
                max(shownHp[i], trailHp[i] - dt * max(25f, (trailHp[i] - shownHp[i]) * 2.5f))
            } else {
                shownHp[i]
            }
        }
        if (battle.over && sparks.isEmpty()) endTimer += dt
        // Your collapse starts as the last magic hits you.
        if ((battle.playerDown || battle.winner == Side.ENEMY) && sparks.isEmpty()) downTimer += dt
    }

    private fun onEvent(e: BattleEvent) {
        tutorial?.onEvent(e)
        // The bot's queue slides on whenever its first move is done with: fired, walls cast, or dropped.
        val botMoveDone = when (e) {
            is BattleEvent.Launched -> e.side == Side.ENEMY
            is BattleEvent.WallCastDone -> e.side == Side.ENEMY
            is BattleEvent.WallCastCancelled -> e.side == Side.ENEMY
            else -> false
        }
        if (botMoveDone) queueShift = 1f
        if (e is BattleEvent.GameOver && e.winner == Side.PLAYER) daily?.let { dailyWon(it) }
        if (e is BattleEvent.GameOver && e.winner == Side.PLAYER && tutorial is Tutorial) {
            tutorialDone = true
            save()
            analytics.once(Analytics.TUTORIAL_DONE)
            analytics.passed(Analytics.FIRST_DUEL_LEFT) // won without ever leaving it
        }
        if (tutorial is Tutorial) when (e) {
            is BattleEvent.CastStarted -> if (e.side == Side.PLAYER) {
                firstDuelCasts++
                analytics.once(Analytics.FIRST_CAST)
            }
            is BattleEvent.Matched -> if (e.target == Side.ENEMY) analytics.once(Analytics.FIRST_EXPLOSION)
            else -> Unit
        }
        when (e) {
            // Tapping a spell: a plain, quiet button click (the bot taps nothing, so it is silent).
            is BattleEvent.CastStarted -> {
                if (e.side == Side.PLAYER) {
                    sounds.play(Sounds.Fx.CAST, MENU_CLICK_VOLUME)
                    castAnim = Random.nextInt(avatar.castRes.size) // one of the avatar's three casts
                    art.prepareAvatarCast(avatar, castAnim)
                }
                ringStyle[e.side.ordinal] = (ringStyle[e.side.ordinal] + 1) % Art.CAST_RING_STYLES
            }
            // Online, the other player's cancel: a quiet note under their panel.
            is BattleEvent.CastCancelled -> if (e.side == Side.ENEMY) {
                afterglow[Side.ENEMY.ordinal] = 0f
                texts += FloatText(s(R.string.cancelled), left + 0.72f * u, enemyTop + 2.05f * u, Pal.TEXT_DIM, 0.26f * u, 0.8f)
            } else {
                sounds.play(Sounds.Fx.UI_BACK, 0.8f)
                // The dissolved spells pop back in; the staff lowers without a shot.
                e.cells.forEach { tilePop[it.row][it.col] = 0f }
                tappedRow = -1
                tappedCol = -1
                afterglow[Side.PLAYER.ordinal] = 0f
                // Starts below where the button was, so it fades out before reaching your HP bar
                // (no note when the cast ended because you went down).
                if (!battle.playerDown) texts += FloatText(s(R.string.cancelled), cancelCastButton.centerX(), cancelCastButton.bottom + 0.1f * u, Pal.TEXT_DIM, 0.32f * u, 0.8f)
            }
            is BattleEvent.WallCastStarted -> {
                if (e.side == Side.PLAYER) {
                    sounds.play(Sounds.Fx.CAST, MENU_CLICK_VOLUME)
                    castAnim = Random.nextInt(avatar.castRes.size)
                    art.prepareAvatarCast(avatar, castAnim)
                }
                ringStyle[e.side.ordinal] = (ringStyle[e.side.ordinal] + 1) % Art.CAST_RING_STYLES
            }
            is BattleEvent.WallCastCancelled -> {
                afterglow[e.side.ordinal] = 0f
                if (e.side == Side.PLAYER) {
                    if (!battle.playerDown) {
                        sounds.play(Sounds.Fx.UI_BACK, 0.8f)
                        texts += FloatText(s(R.string.cancelled), cancelCastButton.centerX(), cancelCastButton.bottom + 0.1f * u, Pal.TEXT_DIM, 0.32f * u, 0.8f)
                    }
                } else {
                    // The bot's wall had nowhere to go: a quiet note under its queue, by the dropped move.
                    texts += FloatText(s(R.string.cancelled), left + 0.72f * u, enemyTop + 2.05f * u, Pal.TEXT_DIM, 0.26f * u, 0.8f)
                }
            }
            is BattleEvent.WallCastDone -> Unit
            // New walls grow in from the bottom of the column up.
            is BattleEvent.WallsRaised -> {
                afterglow[e.side.ordinal] = 1f
                lastCastColor[e.side.ordinal] = WALL_COLOR
                // A shimmer of magic as the glass panes appear.
                if (e.cells.isNotEmpty()) sounds.play(Sounds.Fx.FREEZE, 0.4f)
                val lowest = e.cells.maxOfOrNull { it.row } ?: 0
                e.cells.forEach { wallRise[it.row][it.col] = -(lowest - it.row) * WALL_RISE_STAGGER / WALL_RISE_TIME }
            }
            // A wall is magic crystal: it shatters into shards with a flash of its light, and its own
            // sound: a heavy glass crash with an icy shatter on top (not the globes' lighter pop).
            is BattleEvent.WallsBroken -> shatter(e.cells)
            is BattleEvent.Launched -> {
                // The bot's drawn (vector) mage shoots a bolt line from its staff to the lane; the avatars'
                // cast animations (yours and a bot's Midjourney one) already throw the magic, so no line.
                if (e.side == Side.ENEMY && enemyAvatar == null && !versus) {
                    val from = staffTip(e.side)
                    bolts += Bolt(from.x, from.y, startX(e.side), laneY(e.lane), art.color(e.element))
                }
                afterglow[e.side.ordinal] = 1f
                lastCastColor[e.side.ordinal] = art.color(e.element)
                sounds.launch(e.element, 0.55f)
                if (storeShots) slowMo = max(slowMo, STORE_SLOW_SHOT)
            }
            // Elements with a freeze clip show the shot freezing (drawFreeze); the others get a frost ring.
            is BattleEvent.Landed -> {
                sounds.play(Sounds.Fx.FREEZE, 0.5f)
                if (art.freeze(e.element, e.side == Side.PLAYER) == null) rings += Ring(
                    cellX(e.col.toFloat()), cellY(e.row.toFloat()),
                    mix(art.color(e.element), WHITE, 0.65f), 0.25f * fu, 0.8f * fu, 0.35f,
                )
            }
            is BattleEvent.Backfired -> texts += FloatText(s(R.string.backfire), endX(e.side), laneY(e.lane) - 0.45f * u, Pal.ENEMY_HP, 0.38f * u, 0.9f)
            is BattleEvent.BackfireHit -> {
                onHit(e.side, e.damage)
                hitBurst(e.side, e.element)
                sounds.hit(e.element)
                chest(e.side).let { effects.impact(e.element, it.x, it.y, 0.8f) }
            }
            is BattleEvent.Matched -> {
                spawnMatch(e)
                sounds.play(Sounds.Fx.POP, 0.8f)
                if (storeShots) slowMo = max(slowMo, STORE_SLOW_MATCH)
            }
            is BattleEvent.FieldCleared -> spawnCleared(e)
            BattleEvent.FieldFull -> spawnFieldFull()
            BattleEvent.FieldRefilled -> sounds.play(Sounds.Fx.REFRESH, 0.6f)
            // The grown symbols pop into buttons; the cast spell's own tile is swapped at once.
            is BattleEvent.SpellsRefilled -> e.cells.forEach {
                tilePop[it.row][it.col] = if (it.row == tappedRow && it.col == tappedCol) 1f else 0f
            }
            // Refresh all: like a spell cast without a shot; every new spell grows in the grid meanwhile.
            BattleEvent.RefreshStarted -> {
                sounds.play(Sounds.Fx.CAST, MENU_CLICK_VOLUME)
                castAnim = Random.nextInt(avatar.castRes.size)
                art.prepareAvatarCast(avatar, castAnim)
                ringStyle[Side.PLAYER.ordinal] = (ringStyle[Side.PLAYER.ordinal] + 1) % Art.CAST_RING_STYLES
            }
            is BattleEvent.RefreshCancelled -> {
                sounds.play(Sounds.Fx.UI_BACK, 0.8f)
                e.cells.forEach { tilePop[it.row][it.col] = 0f }
                afterglow[Side.PLAYER.ordinal] = 0f
                refreshShow = 0f // it rests (hidden) for a moment
                if (!battle.playerDown) texts += FloatText(s(R.string.cancelled), cancelCastButton.centerX(), cancelCastButton.bottom + 0.1f * u, Pal.TEXT_DIM, 0.32f * u, 0.8f)
            }
            BattleEvent.RefreshDone -> {
                afterglow[Side.PLAYER.ordinal] = 1f
                lastCastColor[Side.PLAYER.ordinal] = REFRESH_COLOR
                sounds.play(Sounds.Fx.REFRESH, 0.9f)
            }
            is BattleEvent.PushedOut -> texts += FloatText(
                s(R.string.pushed_out), cellX(if (e.by == Side.ENEMY) 0f else 4f), laneY(e.lane) - 0.55f * u, Pal.DAMAGE, 0.36f * u, 0.9f,
            )
            is BattleEvent.PushOutHit -> {
                onHit(e.target, e.damage)
                hitBurst(e.target, e.element)
                sounds.hit(e.element)
                chest(e.target).let { effects.impact(e.element, it.x, it.y, 0.8f) }
            }
            // A defeat sounds as you go down (online there is no going down: it sounds as you lose);
            // giving up afterwards is quiet.
            is BattleEvent.GameOver -> when {
                e.winner == Side.PLAYER -> sounds.play(Sounds.Fx.WIN)
                versus -> sounds.play(Sounds.Fx.LOSE)
            }
            BattleEvent.Draw -> Unit
            is BattleEvent.PlayerDown -> {
                downTimer = 0f
                // A lost try at the duel of the day: the next one is a revive.
                daily?.let { dailyLostDay = it.day; save() }
                sounds.play(Sounds.Fx.LOSE)
                // The revive popup plays the revive (or, without one, the collapse backwards).
                art.prepareSheet(avatar.defeatRes)
                avatar.reviveRes?.let { art.prepareSheet(it) }
            }
        }
    }

    /**
     * Matched globes burst in their element's way (flames, splash, rocks, lightning, smoke), then
     * their magic flies at the target: fireballs, water orbs, hurled rocks; air zaps as lightning.
     */
    private fun spawnMatch(e: BattleEvent.Matched) {
        val target = chest(e.target)
        val group = HitGroup(e.target, e.damage)
        val spread = 0.3f * u
        e.cells.forEachIndexed { i, cell ->
            val x = cellX(cell.col.toFloat())
            val y = cellY(cell.row.toFloat())
            val el = e.elements[i]
            // The burst comes as the swelling globe fades (see drawGlobes).
            later += Later(Rules.POP_TIME * 0.45f + i * 0.02f) { effects.explode(el, x, y) }
            val bolt = effects.travelsAsBolt(el)
            repeat(if (el == Element.EARTH) 2 else 1) { k ->
                val tx = target.x + (Random.nextFloat() * 2f - 1f) * spread
                val ty = target.y + (Random.nextFloat() * 2f - 1f) * spread
                val delay = Rules.POP_TIME * 0.6f + i * 0.05f + k * 0.07f
                if (bolt) {
                    sparks += Spark(x, y, (x + tx) / 2f, (y + ty) / 2f, tx, ty, el, delay, ZAP_TIME, group, Random.nextInt())
                } else {
                    val dx = tx - x
                    val dy = ty - y
                    val len = max(1f, hypot(dx, dy))
                    val bend = (if ((i + k) % 2 == 0) 1f else -1f) * (1.2f + Random.nextFloat()) * u
                    val mx = (x + tx) / 2f - dy / len * bend
                    val my = (y + ty) / 2f + dx / len * bend
                    sparks += Spark(x, y, mx, my, tx, ty, el, delay, 0.55f + Random.nextFloat() * 0.15f, group, Random.nextInt())
                }
            }
        }
        if (e.chain >= 2) {
            texts += FloatText(s(R.string.chain_fmt, e.chain), fieldLeft + 2.5f * fu, fieldTop + 2.3f * fu, GOLD, 0.6f * u, 1.2f)
        }
    }

    /** The walls in [cells] have broken. */
    private fun shatter(cells: List<Cell>) {
        sounds.play(Sounds.Fx.WALL_BREAK, 1f)
        sounds.play(Sounds.Fx.WALL_SHARDS, 0.55f)
        cells.forEach {
            val x = cellX(it.col.toFloat())
            val y = cellY(it.row.toFloat())
            brokenWalls += BrokenWall(x, y, battle.board.wallLook(it.row, it.col), battle.board.wallOwner(it.row, it.col) == Side.PLAYER)
            rings += Ring(x, y, mix(WALL_COLOR, WHITE, 0.4f), 0.2f * fu, 0.75f * fu, 0.3f)
        }
    }

    /**
     * The field was cleared: a wave of light runs over it, and the last globes burst and fly at the other mage (or, if
     * none was left, magic of every element gathered from all round the field). Walls that were left shatter.
     */
    private fun spawnCleared(e: BattleEvent.FieldCleared) {
        val target = chest(e.by.opponent)
        // It arrives just after the magic of the explosion that cleared the field, its damage beside that one's.
        val group = HitGroup(e.by.opponent, e.damage, if (e.by == Side.PLAYER) -1.3f * u else 1.3f * u)
        val color = if (e.by == Side.PLAYER) GOLD else Pal.DAMAGE
        val cx = fieldLeft + 2.5f * fu
        val cy = fieldTop + 2.5f * fu
        rings += Ring(cx, cy, color, 0.4f * fu, 3.4f * fu, 0.7f)
        later += Later(0.12f) { rings += Ring(cx, cy, color, 0.2f * fu, 2.6f * fu, 0.6f) }
        fun fly(i: Int, x: Float, y: Float, el: Element, angle: Float) {
            val tx = target.x + (Random.nextFloat() * 2f - 1f) * 0.3f * u
            val ty = target.y + (Random.nextFloat() * 2f - 1f) * 0.3f * u
            // Each starts outward, so that they fan out before they meet at the mage.
            val mx = (x + tx) / 2f + cos(angle) * 2f * u
            val my = (y + ty) / 2f + sin(angle) * 2f * u
            sparks += Spark(x, y, mx, my, tx, ty, el, 0.4f + i * 0.03f, if (effects.travelsAsBolt(el)) ZAP_TIME else 0.6f, group, Random.nextInt())
        }
        if (e.globes.isEmpty()) repeat(CLEAR_SPARKS) { i ->
            val angle = 2f * PI.toFloat() * i / CLEAR_SPARKS
            fly(i, cx + cos(angle) * 1.5f * fu, cy + sin(angle) * 1.5f * fu, battle.elements[i % battle.elements.size], angle)
        }
        e.globes.forEachIndexed { i, cell ->
            val x = cellX(cell.col.toFloat())
            val y = cellY(cell.row.toFloat())
            effects.explode(e.elements[i], x, y)
            repeat(3) { k -> fly(i * 3 + k, x, y, e.elements[i], 2f * PI.toFloat() * (k + Random.nextFloat()) / 3f) }
        }
        if (e.walls.isNotEmpty()) shatter(e.walls)
        texts += FloatText(s(R.string.field_cleared), cx, fieldTop + 3.4f * fu, color, 0.6f * u, 1.6f)
        sounds.play(Sounds.Fx.LAUNCH, 0.9f)
    }

    /** Against a bot the field filled up and you lost: a red wave runs over it and says so (you go down next). */
    private fun spawnFieldFull() {
        val cx = fieldLeft + 2.5f * fu
        val cy = fieldTop + 2.5f * fu
        rings += Ring(cx, cy, Pal.DAMAGE, 0.4f * fu, 3.4f * fu, 0.7f)
        later += Later(0.12f) { rings += Ring(cx, cy, Pal.DAMAGE, 0.2f * fu, 2.6f * fu, 0.6f) }
        texts += FloatText(s(R.string.field_full), cx, fieldTop + 2.5f * fu, Pal.ENEMY_HP, 0.5f * u, 2.5f)
    }

    /**
     * Magic of [element] hits [side]: its Midjourney burst (a fiery blast, a splash, shattering rock,
     * a lightning strike) plays over the mage, randomly turned and mirrored so repeated hits differ.
     */
    private fun hitBurst(side: Side, element: Element) {
        if (art.hit(element) == null) return
        bursts += HitBurst(side, element, Random.nextBoolean(), Random.nextFloat() * 50f - 25f)
    }

    /** Size of a hit burst on [side]'s mage, in pixels: a bit wider than the mage is tall for the small enemy. */
    private fun hitSize(side: Side): Int =
        ((if (side == Side.PLAYER) playerH * 0.85f else enemyH * 1.1f)).toInt().coerceAtLeast(8)

    /**
     * Hit bursts over the mages: the clip starts at the blast's peak, so it pops in (growing from
     * 55% over the first tenth), keeps spreading outward (30% more by the end) and fades out over
     * the last third.
     */
    private fun drawHitBursts(c: Canvas) {
        for (b in bursts) {
            val size = hitSize(b.side)
            val anim = art.hit(b.element) ?: continue
            val k = (b.t / HIT_TIME).coerceIn(0f, 1f)
            val at = chest(b.side)
            val grow = (0.55f + 0.45f * easeOut(min(1f, k / 0.1f))) * (1f + 0.3f * k)
            c.save()
            c.translate(at.x, at.y)
            c.rotate(b.spin)
            c.scale(if (b.flip) -grow else grow, grow)
            rect.set(-size / 2f, -size / 2f, size / 2f, size / 2f)
            bitmapPaint.alpha = (255 * (1f - smooth01((k - 0.67f) / 0.33f))).toInt()
            anim.draw(c, min(anim.count - 1, (k * anim.count).toInt()), rect, bitmapPaint)
            c.restore()
        }
        bitmapPaint.alpha = 255
    }

    private fun onHit(side: Side, damage: Int, shift: Float = 0f) {
        val i = side.ordinal
        shownHp[i] = max(battle.caster(side).hp.toFloat(), shownHp[i] - damage)
        flash[i] = 1f
        // The training dummy plays its hit reaction (restarting if it is hit again).
        if (side == Side.ENEMY && battle.opponent.kind == AvatarKind.DUMMY) dummyHitT = 0f
        shake[i] = 1f
        val h = if (side == Side.PLAYER) playerH else enemyH
        val c = chest(side)
        texts += FloatText("-$damage", c.x + shift, c.y - h * 0.45f, if (side == Side.PLAYER) Pal.DAMAGE else GOLD, 0.6f * u)
        if (side == Side.PLAYER) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    // ================================================================ input

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (action != MotionEvent.ACTION_DOWN && action != MotionEvent.ACTION_POINTER_DOWN) return true
        val x = event.getX(event.actionIndex)
        val y = event.getY(event.actionIndex)
        // Popups (also "Choose your avatar" over the duel) take every tap while they're open.
        if (screen == Screen.MENU || dialog != null) {
            onMenuTap(x, y)
            return true
        }
        if (screen == Screen.PVP) {
            onPvpTap(x, y)
            return true
        }
        val online = pvpDuel != null
        if (RectF(battleMenuButton).apply { inset(-0.2f * u, -0.2f * u) }.contains(x, y)) {
            // Online the button gives up (it asks first); in practice it goes back to the PvP screen.
            if (practice != null) {
                backToPvpScreen()
                sounds.play(Sounds.Fx.UI_BACK, 0.8f)
            } else if (!online) {
                leaveForMenu()
            } else if (pvp.result == null && !battle.over) {
                openDialog(Dialog.SURRENDER)
                sounds.play(Sounds.Fx.UI_CLICK, 0.8f)
            }
            return true
        }
        if (online) {
            // After an online duel a tap on its result card goes back to the PvP screen (or your ladder level).
            if (pvp.result != null && pvpResultT > PVP_CARD_FADE + TAP_DELAY) finishPvpDuel()
            if (battle.over || pvp.result != null) return true
        }
        if (practice != null && battle.over) {
            when {
                practiceAgain.contains(x, y) -> startPractice()
                practiceLeave.contains(x, y) -> backToPvpScreen()
                else -> return true
            }
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            sounds.play(Sounds.Fx.UI_CLICK, 0.8f)
            return true
        }
        if (battle.playerDown) return true // the revive popup is coming
        if (battle.winner != null) {
            when {
                // A fatality plays to its end; then a tap goes on to the next duel.
                fatality != null -> if (clock - fatalityAt > FATALITY_DONE) nextBattle()
                endTimer <= endCardDelay() + TAP_DELAY -> Unit
                // After a win you can finish the opponent, pick another fatality or go on: the buttons, not a tap anywhere.
                !endFinish.isEmpty -> {
                    val hit = when {
                        endFinish.contains(x, y) -> { finishTapped(); true }
                        endChoose.contains(x, y) -> { openShop(ShopTab.FATALITIES); true }
                        endSkip.contains(x, y) -> { skipTapped(); true }
                        else -> false
                    }
                    if (hit) {
                        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        sounds.play(Sounds.Fx.UI_CLICK, 0.8f)
                    }
                }
                else -> nextBattle()
            }
            return true
        }
        if (BuildConfig.DEBUG && enemyHpRect.contains(x, y)) {
            if (practice != null) {
                battle.surrender(Side.ENEMY)
            } else if (battle.debugWin()) {
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                skipLesson()
            }
            return true
        }
        if (hintCloseButton.contains(x, y)) {
            closeHint()
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            return true
        }
        if (battle.player.isCasting && RectF(cancelCastButton).apply { inset(-0.15f * u, -0.15f * u) }.contains(x, y)) {
            // Before Rules.CANCEL_DELAY the button isn't there yet: the tap does nothing.
            if (act(PvpInput.Cancel)) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            return true
        }
        // Refresh all (from level 2): every spell is replaced after a short cast.
        if (battle.refreshUnlocked && refreshShow > 0.5f && RectF(refreshButton).apply { inset(-0.12f * u, -0.12f * u) }.contains(x, y)) {
            if (act(PvpInput.Refresh)) {
                tappedRow = -1
                tappedCol = -1
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
            return true
        }
        // A tap on your mage opens "Choose your avatar" (the duel pauses meanwhile; not online, where it doesn't, or in practice).
        if (!versus && playerAvatarRect.contains(x, y)) {
            avatarFromOptions = false
            openDialog(Dialog.AVATAR)
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            sounds.play(Sounds.Fx.UI_CLICK, 0.8f)
            return true
        }
        for (col in Rules.WALL_COLUMNS) {
            if (!battle.canPlayerCastWall(col)) continue // its button is disabled
            if (!wallButtonRect(col, rect).apply { inset(-0.08f * u, -0.12f * u) }.contains(x, y)) continue
            if (act(PvpInput.Wall(col))) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            return true
        }
        if (x < gridLeft || y < gridTop) return true
        val stepSize = tile + tileGap
        val col = ((x - gridLeft) / stepSize).toInt()
        val row = ((y - gridTop) / stepSize).toInt()
        if (row !in 0 until Rules.GRID_ROWS || col !in 0 until Rules.GRID_COLS) return true
        if (act(PvpInput.Cast(row, col))) {
            tappedRow = row
            tappedCol = col
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
        return true
    }

    private fun onMenuTap(x: Float, y: Float) {
        val open = dialog
        if (open != null) {
            // The dialog's buttons sit where the menu's buttons were: ignore a quick double tap,
            // so "Restart game" can't be confirmed by accident. A challenge opens in the middle of a fight,
            // right under your taps: it waits a little longer.
            if (clock - dialogOpenedAt < if (open == Dialog.CHALLENGE) CHALLENGE_TAP_GUARD else DIALOG_TAP_GUARD) return
            val hit = dialogButtons.entries.firstOrNull { it.value.contains(x, y) }?.key
            when {
                hit == "restart" -> restartGame()
                hit == "cancel" -> openDialog(Dialog.OPTIONS) // the restart question comes from Options
                hit == "give_up" -> {
                    pvp.surrender()
                    dialog = null
                }
                hit == "keep" -> dialog = null
                hit == "challenge_yes" -> answerChallenge(true)
                hit == "challenge_no" -> answerChallenge(false)
                hit == "ok" || hit == "close" -> closeDialog()
                hit == "lb_retry" -> if (dayBoard) dailies.open(today(), displayName()) else leaderboard.open(displayName())
                hit == "day_before" -> dayShift--
                hit == "day_after" -> dayShift++
                hit == "day_fight" -> askBeforeForfeit(Dialog.DAY) { startDaily() }
                hit == "day_resume" -> resumeDaily()
                hit == "forfeit_yes" -> {
                    val go = pendingForfeit
                    pendingForfeit = null
                    dialog = null
                    go?.invoke()
                }
                hit == "forfeit_no" -> closeDialog()
                hit == "day_leave" -> {
                    // Leaving a try that was on for the ladder counts as losing it.
                    daily?.let { if (it.battle.inProgress) { it.battle.forfeit(); dailyLostDay = it.day; save() } }
                    leaveDaily()
                    screen = Screen.BATTLE
                }
                hit == "day_board" -> openDayBoard()
                hit == "remind" -> toggleRemind()
                hit == "avatar_open" -> {
                    avatarFromOptions = true
                    openDialog(Dialog.AVATAR)
                }
                hit != null && hit.startsWith("avatar_") -> {
                    val a = Avatars.byId(hit.removePrefix("avatar_"))
                    if (owns(a)) {
                        chooseAvatar(a)
                        closeDialog()
                    } else {
                        offerUnlock(a, Dialog.AVATAR)
                    }
                }
                // An avatar in the shop: unlock it, or put on one you own.
                hit != null && hit.startsWith("skin_") -> {
                    val a = Avatars.byId(hit.removePrefix("skin_"))
                    if (owns(a)) chooseAvatar(a) else offerUnlock(a, Dialog.SHOP)
                }
                // An element pack in the shop: unlock it, or use one you own.
                hit != null && hit.startsWith("epack_") -> {
                    val p = ElementPacks.byId(hit.removePrefix("epack_"))
                    if (ownsPack(p)) choosePack(p) else offerUnlock(p, Dialog.SHOP)
                }
                // "Choose element pack": put on one you own (back where it was opened), or unlock it.
                hit == "packs_open" -> {
                    packsFrom = open ?: Dialog.OPTIONS
                    openDialog(Dialog.PACKS)
                }
                hit != null && hit.startsWith("packpick_") -> {
                    val p = ElementPacks.byId(hit.removePrefix("packpick_"))
                    if (ownsPack(p)) {
                        choosePack(p)
                        closeDialog()
                    } else {
                        offerUnlock(p, Dialog.PACKS)
                    }
                }
                // A fatality in the shop: one you own becomes the one "Finish him!" plays; a locked one opens its unlock popup.
                hit != null && hit.startsWith("fatalshop_") -> {
                    val f = Fatalities.byId(hit.removePrefix("fatalshop_"))
                    if (f != null) {
                        if (ownsFatality(f)) {
                            chosenFatality = f
                            save()
                        } else {
                            offerUnlock(f, Dialog.SHOP)
                        }
                    }
                }
                hit == "unlock" -> unlockOffered()
                hit == "unlock_cancel" -> closeDialog()
                hit == "unlock_shop" -> openShop(ShopTab.ESSENCE) // short of essence: where it's sold
                hit != null && hit.startsWith("shoptab_") -> shopTab = ShopTab.valueOf(hit.removePrefix("shoptab_"))
                hit == "sound" -> {
                    soundOn = !soundOn
                    sounds.enabled = soundOn
                    save()
                }
                hit == "challenges" -> {
                    challengesOn = !challengesOn
                    save()
                }
                hit == "name" -> editName()
                hit == "privacy_policy" -> openPrivacyPolicy()
                hit == "privacy_choices" -> showPrivacyOptions?.invoke()
                hit == "restart_open" -> openDialog(Dialog.RESTART)
                hit != null && hit.startsWith("lang_") -> setLanguage(hit.removePrefix("lang_"))
                hit == "collect" -> collectGift()
                hit == "revive" -> startRevive()
                hit != null && hit.startsWith("pack_") -> buyPack(hit.removePrefix("pack_").toInt())
                // The daily gift, the revive popup and a challenge wait for their buttons.
                open == Dialog.DAILY || open == Dialog.REVIVE || open == Dialog.CHALLENGE -> Unit
                // A tap outside the card closes it ("coming soon" cards close on any tap).
                open == Dialog.SHOP || open == Dialog.UNLOCK -> if (!dialogCard.contains(x, y)) closeDialog()
                open == Dialog.RESTART -> if (!dialogCard.contains(x, y)) openDialog(Dialog.OPTIONS)
                open == Dialog.FORFEIT -> if (!dialogCard.contains(x, y)) closeDialog()
                open == Dialog.OPTIONS -> if (!dialogCard.contains(x, y)) dialog = null
                open == Dialog.AVATAR || open == Dialog.PACKS -> if (!dialogCard.contains(x, y)) closeDialog()
                open == Dialog.LEADERBOARD || open == Dialog.DAY -> if (!dialogCard.contains(x, y)) closeDialog()
                else -> dialog = null
            }
            if (hit != null) {
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                sounds.play(if (hit == "sound" || hit == "remind" || hit.startsWith("lang_") || hit.startsWith("shoptab_")) Sounds.Fx.UI_TOGGLE else Sounds.Fx.UI_CLICK, 0.8f)
            }
            return
        }
        when (menuButtons.entries.firstOrNull { it.value.contains(x, y) }?.key) {
            // "Single play" while the duel of the day waits: it asks first.
            "continue" -> if (daily != null) dialog = Dialog.LEAVE_DAY else screen = Screen.BATTLE
            "leaderboard" -> openLeaderboard()
            "pvp" -> askBeforeForfeit(null) {
                forfeitBotDuels()
                openPvp()
            }
            "day" -> showDay()
            "options" -> dialog = Dialog.OPTIONS
            "shop" -> dialog = Dialog.SHOP
            // The essence counter opens the shop on its essence packs.
            "essence" -> {
                shopTab = ShopTab.ESSENCE
                dialog = Dialog.SHOP
            }
            // The four globes under the title: "Choose element pack" (closing it goes back to the menu).
            "packs" -> {
                packsFrom = null
                dialog = Dialog.PACKS
            }
            else -> return
        }
        if (dialog != null) dialogOpenedAt = clock
        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        // Main menu buttons: a quiet click, so the menu stays calm.
        sounds.play(Sounds.Fx.UI_MENU, MENU_CLICK_VOLUME)
    }

    /** The PvP screen's buttons: back to the menu, Play, "Practise against AI" and Cancel (the search), and Invite friends. */
    private fun onPvpTap(x: Float, y: Float) {
        when (menuButtons.entries.firstOrNull { it.value.contains(x, y) }?.key) {
            "back" -> leavePvp()
            "play" -> {
                pvp.play()
                if (pvp.stage == PvpSession.Stage.SEARCHING) analytics.event(Analytics.PVP_ATTEMPT, mapOf(Analytics.OTHERS to pvp.others.toLong()))
            }
            "practice" -> startPractice()
            "search_cancel" -> pvp.cancel()
            "invite" -> invite()
            else -> return
        }
        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        sounds.play(Sounds.Fx.UI_MENU, MENU_CLICK_VOLUME)
    }

    // ================================================================ geometry

    private fun cellX(col: Float) = fieldLeft + (col + 0.5f) * fu
    private fun cellY(row: Float) = fieldTop + (row + 0.5f) * fu
    private fun laneY(lane: Int) = cellY(lane.toFloat())
    private fun startX(side: Side) = if (side == Side.PLAYER) left + 0.5f * u else right - 0.5f * u
    /** Where a shot reaches the field: one cell outside the edge, where it starts sliding in. */
    private fun endX(side: Side) = if (side == Side.PLAYER) fieldLeft - 0.5f * fu else fieldLeft + 5.5f * fu
    private fun chest(side: Side) =
        if (side == Side.PLAYER) PointF(playerX, playerFoot - playerH * 0.5f) else PointF(enemyX, enemyFoot - enemyH * 0.5f)

    private fun staffTip(side: Side): PointF = when {
        side == Side.PLAYER -> avatarFrame(RectF(), playerX).let { PointF(it.left + avatar.tipX * it.width(), it.top + avatar.tipY * it.height()) }
        else -> enemyAvatar?.let { a -> enemyFrame(RectF(), enemyX, a).let { PointF(it.left + a.tipX * it.width(), it.top + a.tipY * it.height()) } }
            ?: art.mageOrb(enemyX, enemyFoot, enemyH, false, 1f)
    }

    // ================================================================ drawing

    override fun onDraw(c: Canvas) {
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), sky)
        drawStars(c)
        if (screen == Screen.MENU) {
            drawMenu(c)
            return
        }
        if (screen == Screen.PVP) {
            drawPvpScreen(c)
            return
        }
        drawEnemyPanel(c)
        drawEnemyAvatar(c)
        drawField(c)
        drawWallButtons(c)
        drawClearCount(c)
        drawWalls(c)
        drawGlobes(c)
        drawRings(c)
        drawProjectiles(c)
        drawPlayerPanel(c)
        drawPlayerAvatar(c)
        drawCancelCast(c)
        drawRefreshButton(c)
        drawSpellGrid(c)
        drawPendingTap(c)
        drawBolts(c)
        drawSparks(c)
        drawHitBursts(c)
        drawTexts(c)
        drawHand(c)
        drawTutorial(c)
        drawChallengeWait(c)
        drawBanner(c)
        when {
            pvpDuel != null -> drawPvpOverlay(c)
            practice != null -> drawPracticeResult(c)
            else -> drawEndOverlay(c)
        }
        drawFatality(c)
        dialog?.let { drawDialog(c, it) } // "Choose your avatar" over the paused duel
    }

    private fun label(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, align: Paint.Align, alpha: Float = 1f) {
        text.textSize = size
        text.color = withAlpha(color, (255 * alpha.coerceIn(0f, 1f)).toInt())
        text.textAlign = align
        c.drawText(s, x, y, text)
    }

    /** [label] at [size], shrunk if needed so it is no wider than [maxWidth] (a long name on a card). */
    private fun fitLabel(c: Canvas, s: String, x: Float, y: Float, size: Float, maxWidth: Float, color: Int, align: Paint.Align) {
        text.textSize = size
        label(c, s, x, y, size * min(1f, maxWidth / max(1f, text.measureText(s))), color, align)
    }

    private fun drawStars(c: Canvas) {
        for (i in 0 until STAR_COUNT) {
            val x = stars[i * 3] * width
            val y = stars[i * 3 + 1] * height
            val k = stars[i * 3 + 2]
            val twinkle = 0.5f + 0.5f * sin(clock * (1f + k * 2f) + k * 20f)
            fill.color = withAlpha(WHITE, (30 + 110 * k * twinkle).toInt())
            c.drawCircle(x, y, (0.015f + 0.03f * k) * u, fill)
        }
    }

    private fun drawHpBar(c: Canvas, x: Float, y: Float, w: Float, h: Float, side: Side, color: Int) {
        val full = battle.caster(side).maxHp.toFloat()
        val i = side.ordinal
        val r = h / 2f
        rect.set(x, y, x + w, y + h)
        fill.color = Pal.HP_BACK
        c.drawRoundRect(rect, r, r, fill)
        if (trailHp[i] > 0f) {
            rect.set(x, y, x + w * (trailHp[i] / full), y + h)
            fill.color = Pal.HP_TRAIL
            c.drawRoundRect(rect, r, r, fill)
        }
        if (shownHp[i] > 0f) {
            rect.set(x, y, x + w * (shownHp[i] / full), y + h)
            fill.color = mix(color, WHITE, flash[i] * 0.5f)
            c.drawRoundRect(rect, r, r, fill)
        }
        rect.set(x, y, x + w, y + h)
        stroke.color = withAlpha(WHITE, 60)
        stroke.strokeWidth = 0.03f * u
        c.drawRoundRect(rect, r, r, stroke)
    }

    private fun drawEnemyPanel(c: Canvas) {
        val x = left + 0.35f * u
        val w = min(5f * u, enemyX - 1.5f * u - x)
        // Long titles ("Grand Archmage …") shrink so they never run into the HP number.
        val hpText = "${ceil(shownHp[Side.ENEMY.ordinal]).toInt()}"
        text.textSize = 0.3f * u
        val hpWidth = text.measureText(hpText)
        text.textSize = 0.38f * u
        val nameWidth = text.measureText(opponentName(battle.opponent))
        // In a Nightmare its skulls sit just before the HP number, by the bar.
        val skullSize = 0.36f * u
        val skullsRight = x + w - hpWidth - 0.15f * u
        val skullsW = drawSkulls(c, battle.opponent.nightmare, skullsRight, enemyTop + 0.3f * u, skullSize, measureOnly = true)
        drawSkulls(c, battle.opponent.nightmare, skullsRight, enemyTop + 0.3f * u, skullSize)
        val room = w - hpWidth - 0.25f * u - if (skullsW > 0f) skullsW + 0.15f * u else 0f
        val nameSize = if (nameWidth > room) 0.38f * u * room / nameWidth else 0.38f * u
        label(c, opponentName(battle.opponent), x, enemyTop + 0.42f * u, nameSize, Pal.TEXT, Paint.Align.LEFT)
        label(c, hpText, x + w, enemyTop + 0.42f * u, 0.3f * u, Pal.TEXT_DIM, Paint.Align.RIGHT)
        drawHpBar(c, x, enemyTop + 0.56f * u, w, 0.26f * u, Side.ENEMY, Pal.ENEMY_HP)
        enemyHpRect.set(x - 0.2f * u, enemyTop, x + w + 0.2f * u, enemyTop + 0.95f * u)

        val chipsTop = enemyTop + 1.08f * u
        if (versus) {
            drawPvpOpponentInfo(c, x, w, chipsTop)
            return
        }
        if (battle.botQueue.isEmpty()) {
            label(c, s(R.string.dummy_info), x, chipsTop + 0.42f * u, 0.27f * u, Pal.TEXT_DIM, Paint.Align.LEFT)
            return
        }
        val chip = 0.74f * u
        val gap = 0.14f * u
        val rr = 0.14f * u
        // The bot's plan: the first spell is cast next. When it has been cast, the queue slides left
        // and a newly planned spell fades in at the end.
        val slide = 1f - easeOut(1f - queueShift)
        battle.botQueue.forEachIndexed { i, move ->
            val cx = x + (i + slide) * (chip + gap)
            val next = i == 0
            val shot = (move as? Spell)?.shot
            val col = shot?.let { art.color(it.element) } ?: WALL_COLOR
            rect.set(cx, chipsTop, cx + chip, chipsTop + chip)
            val fadeIn = if (i == battle.botQueue.lastIndex) 1f - queueShift else 1f
            // The spell being cast sits in its glyph ring (behind the chips, so the next one covers its edge).
            if (next && battle.enemy.isCasting) {
                art.drawCastRing(
                    c, ringStyle[Side.ENEMY.ordinal], rect.centerX(), rect.centerY(), chip * CAST_RING_SIZE,
                    col, battle.enemy.castProgress, clock,
                )
            }
            bitmapPaint.alpha = ((if (next) 255 else 170) * fadeIn).toInt()
            val size = chip.toInt().coerceAtLeast(8)
            c.drawBitmap(if (shot != null) art.button(shot.element, size) else art.wallButton(size), null, rect, bitmapPaint)
            bitmapPaint.alpha = 255
            if (next) {
                stroke.strokeWidth = 0.06f * u
                stroke.color = col
                c.drawRoundRect(rect, rr, rr, stroke)
            }
            // A spell shows its lane; a wall shows the field column it drops into.
            val tag = if (shot != null) "${shot.lane + 1}" else "↓${(move as WallSpell).column + 1}"
            label(c, tag, cx + chip - 0.1f * u, chipsTop + chip - 0.08f * u, 0.26f * u, WHITE, Paint.Align.RIGHT, fadeIn)
        }
    }

    /**
     * Under the other player's HP bar in an online duel: what they are casting (its button in its glyph
     * ring, with the lane or the field column), and on the right their league crest and rating. In
     * practice the same for the AI, with the search that goes on in place of the crest.
     */
    private fun drawPvpOpponentInfo(c: Canvas, x: Float, w: Float, top: Float) {
        val chip = 0.74f * u
        val e = battle.enemy
        val move = e.castMove
        if (move != null && !battle.over) {
            val shot = (move as? Spell)?.shot
            val col = when {
                shot != null -> art.color(shot.element)
                move is WallSpell -> WALL_COLOR
                else -> REFRESH_COLOR
            }
            rect.set(x, top, x + chip, top + chip)
            art.drawCastRing(c, ringStyle[Side.ENEMY.ordinal], rect.centerX(), rect.centerY(), chip * CAST_RING_SIZE, col, e.castProgress, clock)
            val size = chip.toInt().coerceAtLeast(8)
            val img = when {
                shot != null -> art.button(shot.element, size)
                move is WallSpell -> art.wallButton(size)
                else -> art.refreshButton(size)
            }
            c.drawBitmap(img, null, rect, bitmapPaint)
            stroke.strokeWidth = 0.06f * u
            stroke.color = col
            c.drawRoundRect(rect, 0.14f * u, 0.14f * u, stroke)
            val tag = when {
                shot != null -> "${shot.lane + 1}"
                move is WallSpell -> "↓${move.column + 1}"
                else -> null
            }
            if (tag != null) label(c, tag, rect.right - 0.1f * u, rect.bottom - 0.08f * u, 0.26f * u, WHITE, Paint.Align.RIGHT)
        }
        val cy = top + chip / 2f
        if (practice != null) {
            val r = 0.15f * u
            rect.set(x + w - 2 * r, cy - r, x + w, cy + r)
            stroke.color = GOLD
            stroke.strokeWidth = 0.05f * u
            c.drawArc(rect, (clock * 300f) % 360f, 260f, false, stroke)
            fitLabel(c, searchText(), x + w - 2 * r - 0.15f * u, cy + 0.1f * u, 0.28f * u, w - chip - 2 * r - 0.45f * u, Pal.TEXT_DIM, Paint.Align.RIGHT)
            return
        }
        val o = pvp.opp ?: return
        val icon = 0.85f * u
        val rating = "${o.rating}"
        text.textSize = 0.34f * u
        val tw = text.measureText(rating)
        label(c, rating, x + w, cy + 0.12f * u, 0.34f * u, Pal.TEXT, Paint.Align.RIGHT)
        val ix = x + w - tw - 0.1f * u - icon
        c.drawBitmap(art.image(leagueIcon(o.league)), null, RectF(ix, cy - icon / 2f, ix + icon, cy + icon / 2f), bitmapPaint)
    }

    /** Where the other player's avatar is drawn in an online duel, standing on [enemyFoot] centred on [x]. */
    private fun opponentFrame(out: RectF, x: Float): RectF {
        val img = art.avatarIdle(pvpAvatar)
        val h = enemyH * PVP_OPPONENT_SCALE * pvpAvatar.scale
        val w = h * img.width / img.height
        out.set(x - w / 2f, enemyFoot - h, x + w / 2f, enemyFoot)
        return out
    }

    /**
     * The other player in an online duel: their own avatar, mirrored to face you, with its idle loop,
     * one of its casts while they cast (it ends with the throw as the shot leaves), white hit flashes,
     * and its collapse when you win.
     */
    private fun drawOpponentAvatar(c: Canvas) {
        val a = pvpAvatar
        val e = battle.enemy
        val lost = battle.winner == Side.PLAYER
        val defeat = if (lost) art.sheetIfReady(a.defeatRes) else null
        val fade = if (lost) smooth01(endTimer / 0.8f) else 0f
        val k = if (defeat == null) fade else 0f
        val x = enemyX + sin(clock * 55f) * shake[1] * 0.08f * u
        val frame = opponentFrame(RectF(), x)
        c.save()
        c.scale(-1f, 1f, frame.centerX(), 0f) // facing left, towards you
        if (k > 0f) c.rotate(-DEFEAT_TILT * k, frame.centerX(), frame.bottom)
        val castSheet = if (e.isCasting && !battle.over) art.sheetIfReady(a.castRes.first()) else null
        val clipT = if (castSheet != null) castClipT(e, e.shortestCastTime) else 0f
        drawAvatarShade(c, frame, 1f - 0.6f * fade)
        avatarPaint.alpha = (255 * (1f - 0.6f * k)).toInt()
        avatarPaint.colorFilter = if (flash[1] > 0.01f) PorterDuffColorFilter(withAlpha(WHITE, (170 * flash[1]).toInt()), PorterDuff.Mode.SRC_ATOP) else null
        val anim = if (clipT > 0f) castSheet else null
        if (defeat != null) {
            drawClip(c, defeat, endTimer / DEFEAT_ANIM_TIME, frame, avatarPaint)
            enemyLastCastAnim = null
        } else if (anim != null) {
            enemyLastCastFrame = drawClip(c, anim, clipT, frame, avatarPaint)
            fadeIdleOver(c, clipT, a.idleAnimRes, art.avatarIdle(a), frame)
            enemyLastCastAnim = anim
            enemyCastEndedAt = -1f
        } else {
            drawIdle(c, a.idleAnimRes, art.avatarIdle(a), frame, avatarPaint)
            // After the cast (or a cancel) its last pose fades into the idle one.
            val last = enemyLastCastAnim
            if (last != null) {
                if (enemyCastEndedAt < 0f) enemyCastEndedAt = clock
                val r = (clock - enemyCastEndedAt) / AVATAR_SETTLE_TIME
                if (r >= 1f || battle.over) {
                    enemyLastCastAnim = null
                } else {
                    val base = avatarPaint.alpha
                    avatarPaint.alpha = (base * (1f - smooth01(r))).toInt()
                    last.draw(c, enemyLastCastFrame, frame, avatarPaint)
                    avatarPaint.alpha = base
                }
            }
        }
        avatarPaint.colorFilter = null
        avatarPaint.alpha = 255
        c.restore()
    }

    private fun drawEnemyAvatar(c: Canvas) {
        if (versus) {
            drawOpponentAvatar(c)
            return
        }
        val lost = battle.winner == Side.PLAYER
        val k = if (lost) smooth01(endTimer / 0.8f) else 0f
        if (battle.opponent.kind == AvatarKind.DUMMY) {
            // The Midjourney sprite: its own hit animation when struck, no extra shaking.
            val frame = if (dummyHitT >= 0f) (dummyHitT * DUMMY_HIT_FPS).toInt() else -1
            art.drawDummySprite(c, enemyX, enemyFoot, enemyH * DUMMY_SPRITE_SCALE, frame, flash[1], DEFEAT_TILT * k, 1f - 0.6f * k, if (k > 0f) -1f else clock)
            return
        }
        val x = enemyX + sin(clock * 55f) * shake[1] * 0.08f * u
        val e = battle.enemy
        val castColor = castColor(e) ?: if (afterglow[1] > 0f) lastCastColor[1] else null
        val cast = if (e.isCasting) e.castProgress else afterglow[1]
        val sprite = enemyAvatar
        if (sprite == null) {
            art.drawMage(c, x, enemyFoot, enemyH, false, battle.opponent.robeColor, true, castColor, cast, clock, flash[1], DEFEAT_TILT * k, 1f - 0.6f * k)
            return
        }
        drawEnemySprite(c, sprite, x)
    }

    /** Where a bot's sprite is drawn, standing on [enemyFoot] centred on [x]. */
    private fun enemyFrame(out: RectF, x: Float, a: EnemyAvatar): RectF {
        val img = art.image(a.idleRes)
        val h = enemyH * ENEMY_AVATAR_SCALE * a.scale
        val w = h * img.width / img.height
        out.set(x - w / 2f, enemyFoot - h, x + w / 2f, enemyFoot)
        return out
    }

    /**
     * A bot's Midjourney avatar, facing left. Like yours, its cast animation lasts as long as its
     * quickest cast (but at most BOT_CAST_ANIM_MAX, so it never crawls) and ends as the shot leaves;
     * afterwards it settles back into the idle pose. Hits flash it white and shake it. When you win it sinks into its defeated pose (the
     * last frame of its collapse, so the same figure in the same place).
     */
    private fun drawEnemySprite(c: Canvas, a: EnemyAvatar, x: Float) {
        val e = battle.enemy
        val frame = enemyFrame(RectF(), x, a)
        val h = frame.height()
        val beaten = if (battle.winner == Side.PLAYER) smooth01(endTimer / ENEMY_DEFEAT_FADE) else 0f
        // Like yours, the clip lasts as long as the bot's quickest cast (but at most BOT_CAST_ANIM_MAX:
        // bots cast slowly) and ends as the shot leaves; until it starts the bot keeps its idle loop.
        val castSheet = if (e.isCasting && battle.winner == null) art.sheetIfReady(a.castRes) else null
        val clipT = if (castSheet != null) castClipT(e, min(e.shortestCastTime, BOT_CAST_ANIM_MAX)) else 0f
        drawAvatarShade(c, frame, 1f - 0.5f * beaten)
        avatarPaint.alpha = 255
        avatarPaint.colorFilter = if (flash[1] > 0.01f) PorterDuffColorFilter(withAlpha(WHITE, (170 * flash[1]).toInt()), PorterDuff.Mode.SRC_ATOP) else null
        val anim = if (clipT > 0f) castSheet else null
        if (anim != null) {
            enemyLastCastFrame = drawClip(c, anim, clipT, frame, avatarPaint)
            fadeIdleOver(c, clipT, a.idleAnimRes, art.image(a.idleRes), frame)
            enemyLastCastAnim = anim
            enemyCastEndedAt = -1f
        } else {
            if (beaten < 1f) {
                avatarPaint.alpha = (255 * (1f - beaten)).toInt()
                drawIdle(c, a.idleAnimRes, art.image(a.idleRes), frame, avatarPaint)
            }
            if (beaten > 0f) {
                avatarPaint.alpha = (255 * beaten).toInt()
                c.drawBitmap(art.image(a.defeatedRes), null, frame, avatarPaint)
            }
            avatarPaint.alpha = 255
            val last = enemyLastCastAnim
            if (last != null) {
                if (enemyCastEndedAt < 0f) enemyCastEndedAt = clock
                val r = (clock - enemyCastEndedAt) / AVATAR_SETTLE_TIME
                if (r >= 1f || battle.winner != null) {
                    enemyLastCastAnim = null
                } else {
                    avatarPaint.alpha = (255 * (1f - smooth01(r))).toInt()
                    last.draw(c, enemyLastCastFrame, frame, avatarPaint)
                    avatarPaint.alpha = 255
                }
            }
        }
        avatarPaint.colorFilter = null
    }

    /**
     * A soft dark shade behind an avatar in [frame] (black in the middle, fading out), so the figure and
     * its magic stand out from the field behind it. [strength] dims it (as the figure falls or fades).
     */
    private fun drawAvatarShade(c: Canvas, frame: RectF, strength: Float) {
        val h = frame.height()
        fill.shader = RadialGradient(
            frame.centerX(), frame.top + h * 0.5f, h * 0.55f,
            withAlpha(BLACK, (AVATAR_SHADE_ALPHA * strength).toInt()), withAlpha(BLACK, 0), Shader.TileMode.CLAMP,
        )
        c.drawCircle(frame.centerX(), frame.top + h * 0.5f, h * 0.55f, fill)
        fill.shader = null
    }

    /**
     * How far (0 to 1) [caster]'s cast clip is, for a clip [length] seconds long that ends as the cast
     * completes: 0 until the last [length] seconds of a longer cast (the avatar stands still).
     */
    private fun castClipT(caster: Caster, length: Float): Float {
        val remaining = (1f - caster.castProgress) * caster.castTime
        return (1f - remaining / length).coerceIn(0f, 1f)
    }

    /**
     * Draws the point [t] (0 to 1) of [anim] into [dst]: between two frames the next one fades in over
     * the current one, so 48 close frames read as motion, not a slideshow. Returns the nearest frame.
     */
    private fun drawClip(c: Canvas, anim: Art.Anim, t: Float, dst: RectF, paint: Paint): Int {
        val pos = t.coerceIn(0f, 1f) * (anim.count - 1)
        val f = pos.toInt()
        anim.draw(c, f, dst, paint)
        val blend = pos - f
        if (blend > 0.05f && f + 1 < anim.count) {
            val base = paint.alpha
            paint.alpha = (base * blend).toInt()
            anim.draw(c, f + 1, dst, paint)
            paint.alpha = base
        }
        return min(anim.count - 1, f + if (blend >= 0.5f) 1 else 0)
    }

    private fun drawField(c: Canvas) {
        val fr = fieldLeft + 5f * fu
        val fb = fieldTop + 5f * fu
        dashed.color = withAlpha(WHITE, 34)
        dashed.strokeWidth = 0.035f * u
        for (lane in 0 until Rules.ROWS) {
            val y = laneY(lane)
            c.drawLine(left + 0.55f * u, y, fieldLeft - 0.2f * u, y, dashed)
            c.drawLine(fr + 0.2f * u, y, right - 0.55f * u, y, dashed)
            label(c, "${lane + 1}", left + 0.2f * u, y + 0.1f * u, 0.28f * u, Pal.TEXT_DIM, Paint.Align.CENTER)
            label(c, "${lane + 1}", right - 0.2f * u, y + 0.1f * u, 0.28f * u, Pal.TEXT_DIM, Paint.Align.CENTER)
        }
        // Telegraph: the lane a caster is aiming at lights up.
        for (side in Side.entries) {
            val caster = battle.caster(side)
            val element = caster.castElement ?: continue
            val y = laneY(caster.castLane)
            val col = art.color(element)
            val pulse = 0.5f + 0.5f * sin(clock * 10f)
            val x0 = if (side == Side.PLAYER) left + 0.4f * u else fr + 0.14f * u
            val x1 = if (side == Side.PLAYER) fieldLeft - 0.14f * u else right - 0.4f * u
            rect.set(x0, y - 0.4f * u, x1, y + 0.4f * u)
            fill.color = withAlpha(col, (25 + 50 * caster.castProgress * pulse).toInt())
            c.drawRoundRect(rect, 0.2f * u, 0.2f * u, fill)
            drawChevrons(c, (x0 + x1) / 2f, y, side == Side.PLAYER, col, caster.castProgress)
            drawCountdown(c, (x0 + x1) / 2f, y + 0.4f * u, col, caster.castTime * (1f - caster.castProgress) + Rules.FLIGHT_TIME)
        }
        rect.set(fieldLeft - 0.14f * u, fieldTop - 0.14f * u, fr + 0.14f * u, fb + 0.14f * u)
        fill.color = Pal.PANEL
        c.drawRoundRect(rect, 0.3f * u, 0.3f * u, fill)
        stroke.color = Pal.PANEL_EDGE
        stroke.strokeWidth = 0.05f * u
        c.drawRoundRect(rect, 0.3f * u, 0.3f * u, stroke)
        fill.color = withAlpha(WHITE, 12)
        for (r in 0 until Rules.ROWS) for (col in 0 until Rules.COLS) {
            c.drawCircle(cellX(col.toFloat()), cellY(r.toFloat()), 0.36f * fu, fill)
        }
        // Telegraph: the column a caster is raising walls in glows, with the seconds until the walls
        // rise at its top (the top cell is always empty while walls are cast into the column).
        for (side in Side.entries) {
            val caster = battle.caster(side)
            val column = caster.castWallColumn
            if (column < 0) continue
            val pulse = 0.5f + 0.5f * sin(clock * 10f)
            val x0 = fieldLeft + column * fu
            rect.set(x0 + 0.04f * fu, fieldTop + 0.02f * fu, x0 + 0.96f * fu, fb - 0.02f * fu)
            fill.color = withAlpha(WALL_COLOR, (14 + 40 * caster.castProgress * pulse).toInt())
            c.drawRoundRect(rect, 0.2f * u, 0.2f * u, fill)
            drawCountdown(c, rect.centerX(), rect.top + 0.2f * u, WALL_COLOR, caster.castTime * (1f - caster.castProgress))
        }
    }

    /** Where the wall button of field column [col] is: centred over the column, just above the field. */
    private fun wallButtonRect(col: Int, out: RectF): RectF {
        val cx = cellX(col.toFloat())
        val half = WALL_BUTTON * u / 2f
        val cy = fieldTop - 0.3f * u - half
        out.set(cx - half, cy - half, cx + half, cy + half)
        return out
    }

    /**
     * How many more globes have to go until the field is cleared ([Battle.globesToClear]): the same plain number on both
     * sides of the wall buttons, over the two edge columns. While there are many it stays in the background, gray and half
     * see-through; as they get fewer it turns green, yellow and at last dark red ([CLEAR_COUNT_COLORS]), and solid. It
     * lights up and pops a little whenever it changes, and glows while the lesson explains it ([WallTutorial.CLEARED]).
     */
    private fun drawClearCount(c: Canvas) {
        val n = battle.globesToClear ?: return
        val size = CLEAR_COUNT_SIZE * u * (1f + 0.3f * clearCountPop * clearCountPop)
        val explained = tutorial?.hint == WallTutorial.CLEARED
        val stops = CLEAR_COUNT_COLORS
        val shade = clearCountShade.coerceIn(stops.last().first, stops.first().first)
        val next = stops.indexOfFirst { shade >= it.first }.coerceAtLeast(1)
        val (from, fromColor) = stops[next - 1]
        val (to, toColor) = stops[next]
        val color = mix(fromColor, toColor, (from - shade) / (from - to))
        val near = (stops.first().first - shade) / (stops.first().first - stops.last().first)
        val rest = CLEAR_COUNT_ALPHA + (1f - CLEAR_COUNT_ALPHA) * near
        val alpha = if (explained) 0.75f + 0.25f * sin(clock * 5f) else rest + (1f - rest) * clearCountPop
        val y = wallButtonRect(0, rect).centerY() + 0.36f * size
        for (col in listOf(0, battle.board.cols - 1)) label(c, "$n", cellX(col.toFloat()), y, size, color, Paint.Align.CENTER, alpha)
    }

    /**
     * The three wall buttons over the middle columns 2–4 ([Rules.WALL_COLUMNS]; none on the first duel).
     * A button is disabled, grey and faded, while the cell right below it is taken by a wall or a globe.
     * Like the spell grid, they dim while you cast; the wall being cast keeps its button in a glyph
     * ring. The bot's wall cast rings its column's button too.
     */
    private fun drawWallButtons(c: Canvas) {
        if (!battle.opponent.walls) return // walls are locked on the first duel
        val p = battle.player
        val locked = p.isCasting || !battle.started || battle.winner != null
        val size = (WALL_BUTTON * u).toInt().coerceAtLeast(8)
        for (col in Rules.WALL_COLUMNS) {
            // 1 = usable; fades to 0 (grey and see-through, disabled) while the cell below is taken or
            // the bot is casting walls into this column (its ring shows around the grey button).
            val show = smooth01(wallButtonShow[col])
            wallButtonRect(col, rect)
            for (side in Side.entries) {
                val caster = battle.caster(side)
                if (caster.castWallColumn != col) continue
                art.drawCastRing(
                    c, ringStyle[side.ordinal], rect.centerX(), rect.centerY(), rect.width() * CAST_RING_SIZE,
                    if (side == Side.PLAYER) WALL_COLOR else Pal.ENEMY_HP, caster.castProgress, clock,
                )
            }
            if (show < 1f) {
                greyPaint.alpha = (WALL_BUTTON_DISABLED_ALPHA * (1f - show)).toInt()
                c.drawBitmap(art.wallButton(size), null, rect, greyPaint)
            }
            if (show <= 0.01f) continue
            bitmapPaint.alpha = (show * when {
                p.castWallColumn == col -> 230
                locked -> 130
                else -> 255
            }).toInt()
            c.drawBitmap(art.wallButton(size), null, rect, bitmapPaint)
        }
        bitmapPaint.alpha = 255
    }

    /**
     * The walls on the field, arcane crystal bricks (a random variant each): a new wall grows in
     * (overshooting a little) with a flash, a standing one shimmers, and a broken one shatters into
     * four flying shards.
     */
    private fun drawWalls(c: Canvas) {
        val board = battle.board
        val size = (WALL_TILE * fu).toInt().coerceAtLeast(8)
        for (r in 0 until board.rows) for (col in 0 until board.cols) {
            if (!board.isWall(r, col)) continue
            val k = wallRise[r][col]
            if (k <= 0f) continue
            val scale = if (k < 1f) easeOutBack(k) else 1f
            val half = size * scale / 2f
            val x = cellX(col.toFloat())
            val y = cellY(battle.wallDrawRow(r, col)) // walls fall with the globes
            rect.set(x - half, y - half, x + half, y + half)
            // Standing walls shimmer gently, each in its own rhythm.
            val shimmer = 0.9f + 0.1f * sin(clock * 2.6f + r * 1.7f + col * 2.3f)
            bitmapPaint.alpha = (255 * min(1f, k * 2f) * shimmer).toInt()
            c.drawBitmap(art.wallBlock(size, board.wallLook(r, col), board.wallOwner(r, col) == Side.PLAYER), null, rect, bitmapPaint)
            if (k < 1f) {
                // A flash of conjuring light as it appears.
                fill.color = withAlpha(WALL_COLOR, (110 * (1f - k)).toInt())
                c.drawRoundRect(rect, 0.06f * size, 0.06f * size, fill)
            }
        }
        // A broken wall shatters (a Midjourney clip, art/walls/PROMPTS.md): its crystal bricks crumble into
        // shards that fly out past the cell, as the clip grows from the wall's size. The clip starts from
        // one of the wall looks, so the wall's own look fades out over its first frames. Your own walls
        // break in your element pack's way (its own clip, art/packs/PROMPTS.md).
        for (b in brokenWalls) {
            val clip = art.wallBreak(b.mine)
            val k = b.t / WALL_BREAK_TIME
            if (clip != null) {
                val half = size * (1f + WALL_BREAK_GROW * easeOut(k)) / 2f
                rect.set(b.x - half, b.y - half, b.x + half, b.y + half)
                bitmapPaint.alpha = (255 * (1f - smooth01((k - 0.8f) / 0.2f))).toInt()
                drawClip(c, clip, k, rect, bitmapPaint)
            }
            // The wall itself (all of it while the clip is still decoding) fades out.
            val wall = if (clip != null) 1f - smooth01(k / 0.2f) else 1f - k
            if (wall > 0f) {
                rect.set(b.x - size / 2f, b.y - size / 2f, b.x + size / 2f, b.y + size / 2f)
                bitmapPaint.alpha = (255 * wall).toInt()
                c.drawBitmap(art.wallBlock(size, b.look, b.mine), null, rect, bitmapPaint)
            }
        }
        bitmapPaint.alpha = 255
    }

    /** The colour of what [caster] is casting: its element's, or the walls' crystal blue. */
    private fun castColor(caster: Caster): Int? = when {
        caster.castElement != null -> art.color(caster.castElement!!)
        caster.castWallColumn >= 0 -> WALL_COLOR
        caster.castMove == RefreshAll -> REFRESH_COLOR
        else -> null
    }

    /**
     * The seconds [eta] until a shot reaches the field: a small, quiet number at the bottom edge
     * ([bottom]) of the glowing lane strip, in a soft tint of the element's colour. No background,
     * border or animation, so it informs without pulling the eye. Wall casts show one too, at the top
     * of their glowing column: the seconds until the walls rise.
     */
    private fun drawCountdown(c: Canvas, cx: Float, bottom: Float, color: Int, eta: Float) {
        val size = 0.21f * u
        label(
            c, String.format(Locale.US, "%.1f", eta), cx, bottom - 0.06f * u, size,
            mix(color, WHITE, 0.55f), Paint.Align.CENTER, 0.75f,
        )
    }

    private fun drawChevrons(c: Canvas, cx: Float, cy: Float, pointRight: Boolean, color: Int, k: Float, alpha: Float = 1f) {
        val d = if (pointRight) 1f else -1f
        val spacing = 0.3f * u
        val drift = ((clock * 1.5f) % 1f) * spacing
        stroke.color = withAlpha(color, ((120 + 135 * k) * alpha).toInt())
        stroke.strokeWidth = 0.06f * u
        for (i in -1..1) {
            val x = cx + (i * spacing + drift - spacing / 2f) * d
            path.reset()
            path.moveTo(x - 0.1f * u * d, cy - 0.16f * u)
            path.lineTo(x + 0.06f * u * d, cy)
            path.lineTo(x - 0.1f * u * d, cy + 0.16f * u)
            c.drawPath(path, stroke)
        }
    }

    private fun drawGlobes(c: Canvas) {
        val size = (0.9f * fu).toInt().coerceAtLeast(8)
        val popping = battle.phase == Battle.Phase.POP
        freezing.clear()
        battle.board.forEachGlobe { _, _, g ->
            if (g.inFlight) {
                // Still a projectile sliding through the row; it freezes into a globe when it stops.
                drawShot(c, g.element, cellX(g.drawCol), cellY(g.drawRow), if (g.headingRight) 1f else -1f, 0f, g.look, mine = g.owner == Side.PLAYER)
                return@forEachGlobe
            }
            var scale = 1f
            var alpha = 1f
            val mine = g.owner == Side.PLAYER // your globes wear your element pack
            val hasFreeze = g.freeze > 0f && art.freeze(g.element, mine) != null
            if (g.popping && popping) {
                val p = battle.phaseProgress
                scale = 1f + 0.45f * p
                alpha = 1f - p
            } else if (hasFreeze) {
                // The shot is freezing into this globe (drawn on top, below): the globe shows through
                // only at the end of the clip.
                alpha = smooth01((1f - g.freeze - 0.6f) / 0.4f)
                freezing += g
            }
            // Globes falling into a cleared field come into sight at its upper edge.
            if (g.drawRow < 0f) alpha *= (1f + g.drawRow).coerceAtLeast(0f)
            val x = cellX(g.drawCol)
            val y = cellY(g.drawRow)
            val half = size * scale / 2f
            rect.set(x - half, y - half, x + half, y + half)
            bitmapPaint.alpha = (255 * alpha).toInt()
            if (alpha > 0f) art.drawGlobe(c, g.element, rect, animFrame(g.look), g.look, bitmapPaint, mine)
            if (g.freeze > 0f && !hasFreeze) {
                // No freeze animation for this element: a white flash fades off the new globe.
                fill.color = withAlpha(0xFFE8F6FF.toInt(), (190 * g.freeze).toInt())
                c.drawCircle(x, y, half * 0.9f, fill)
            }
        }
        // Freezing shots go over the other globes: the icy tail reaches back along the row.
        for (g in freezing) drawFreeze(c, g)
        bitmapPaint.alpha = 255
    }

    /** Height of the freeze clip; its globe matches the field's globes (see [Art.freezeFrames]). */
    private fun freezeHeight() = ((0.9f * fu).toInt().coerceAtLeast(8) / Art.FREEZE_GLOBE).toInt()

    /**
     * The Midjourney clip of shot [g] freezing into its crystal globe: frost runs over the comet, its
     * tail shatters into ice dust and the head hardens into the globe. Played once over
     * [Rules.FREEZE_TIME]; it fades out at the end as the real globe takes over. The sheet is built so
     * the comet starts at the flying comet's head size and grows smoothly into the globe in place
     * (tools/art/anim-sheets.ps1); at first the live comet is drawn over it and fades out.
     */
    private fun drawFreeze(c: Canvas, g: Globe) {
        val anim = art.freeze(g.element, g.owner == Side.PLAYER) ?: return
        val t = 1f - g.freeze
        val h = freezeHeight().toFloat()
        val w = h * anim.aspect
        val x = cellX(g.drawCol)
        val y = cellY(g.drawRow)
        c.save()
        c.translate(x, y)
        // The clip's globe sits half a frame height in from its right edge; enemy shots face left.
        if (!g.headingRight) c.scale(-1f, 1f)
        rect.set(h / 2f - w, -h / 2f, h / 2f, h / 2f)
        bitmapPaint.alpha = (255 * smooth01(t / 0.15f) * (1f - smooth01((t - 0.8f) / 0.2f))).toInt()
        anim.draw(c, min(anim.count - 1, (t * anim.count).toInt()), rect, bitmapPaint)
        c.restore()
        // The live comet keeps moving at first and fades out as the frost takes over (the clip starts
        // at the flying comet's head size, see tools/art/anim-sheets.ps1).
        val live = 1f - smooth01(t / 0.35f)
        if (live > 0f) drawShot(c, g.element, x, y, if (g.headingRight) 1f else -1f, 0f, g.look, live, g.owner == Side.PLAYER)
        bitmapPaint.alpha = 255
    }

    private fun drawRings(c: Canvas) {
        for (r in rings) {
            val k = r.t / r.duration
            stroke.color = withAlpha(r.color, (220 * (1f - k)).toInt())
            stroke.strokeWidth = 0.07f * u * (1f - k) + 0.01f * u
            c.drawCircle(r.x, r.y, r.r0 + (r.r1 - r.r0) * easeOut(k), stroke)
        }
    }

    /**
     * Draws the flying-projectile image with its head at ([x], [y]), travelling in the direction
     * ([dx], [dy]): the image (head on the right, tail on the left) is mirrored and turned to face
     * that way. No extra motion is added here — the only animation is the projectile's own loop,
     * whose head is locked in place, so the head moves exactly as the caller moves it.
     */
    private fun drawShot(c: Canvas, e: Element, x: Float, y: Float, dx: Float, dy: Float, look: Int, alpha: Float = 1f, mine: Boolean = true) {
        val anim = art.projectile(e, look, mine)
        val h = SHOT_HEIGHT * fu
        val w = h * anim.aspect
        // The head's centre sits SHOT_HEAD_INSET image heights in from the right edge (room for spray ahead).
        val headInset = h * SHOT_HEAD_INSET
        c.save()
        c.translate(x, y)
        val degrees = if (dx < 0f) {
            c.scale(-1f, 1f)
            Math.toDegrees(atan2(dy.toDouble(), (-dx).toDouble())).toFloat()
        } else {
            Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        }
        if (degrees != 0f) c.rotate(degrees)
        rect.set(headInset - w, -h / 2f, headInset, h / 2f)
        bitmapPaint.alpha = (255 * alpha.coerceIn(0f, 1f)).toInt()
        anim.draw(c, animFrame(look, COMET_FPS), rect, bitmapPaint)
        bitmapPaint.alpha = 255
        c.restore()
    }

    /**
     * The current frame of a looping Midjourney animation. Each globe or shot starts at its own point
     * in the loop (from its [look]), so neighbouring globes don't flicker in sync.
     */
    private fun animFrame(look: Int, fps: Float = ANIM_FPS): Int = (clock * fps).toInt() + look % (Art.ANIM_COLS * Art.ANIM_ROWS)

    /**
     * Comets in the lanes (and sliding into the field) shed bits of their element just behind the
     * head: embers, drops, pebbles and dust, electric sparks. Drawn with the other effects.
     */
    private fun shedFromShots(dt: Float) {
        val behind = 0.3f * fu
        for (p in battle.projectiles) {
            val dir = if (p.owner.fromLeft) 1f else -1f
            val mine = p.maker == Side.PLAYER // your shots (and your globes pushed out) wear your element pack
            val laneY = laneY(p.lane)
            val x = when (p.state) {
                Projectile.State.FLYING -> startX(p.owner) + (endX(p.owner) - startX(p.owner)) * p.progress
                Projectile.State.WAITING -> endX(p.owner)
                else -> continue
            }
            effects.trail(p.element, x - dir * behind, laneY, dt * SHED_RATE)
            effects.crackle(p.element, x, laneY, dir, dt, CRACKLE_RATE)
            effects.windStreaks(p.element, x, laneY, dir, dt, WIND_RATE)
        }
        battle.board.forEachGlobe { _, _, g ->
            if (!g.inFlight) return@forEachGlobe
            val dir = if (g.headingRight) 1f else -1f
            effects.trail(g.element, cellX(g.drawCol) - dir * behind, cellY(g.drawRow), dt * SHED_RATE)
            effects.crackle(g.element, cellX(g.drawCol), cellY(g.drawRow), dir, dt, CRACKLE_RATE)
            effects.windStreaks(g.element, cellX(g.drawCol), cellY(g.drawRow), dir, dt, WIND_RATE)
        }
    }

    private fun drawProjectiles(c: Canvas) {
        for (p in battle.projectiles) {
            val sx = startX(p.owner)
            val ex = endX(p.owner)
            val laneY = laneY(p.lane)
            val dir = if (p.owner.fromLeft) 1f else -1f
            val mine = p.maker == Side.PLAYER // your shots (and your globes pushed out) wear your element pack
            // Every path is a straight line travelled at constant speed; the projectile's own loop is
            // its only animation (it fades in during the first moment, without moving or growing).
            when (p.state) {
                Projectile.State.FLYING -> drawShot(
                    c, p.element, sx + (ex - sx) * p.progress, laneY, dir, 0f, p.look, min(1f, p.flown / SHOT_FADE_IN), mine,
                )
                // The field is still moving: the shot holds at its edge until it can slide in.
                Projectile.State.WAITING -> drawShot(c, p.element, ex, laneY, dir, 0f, p.look, mine = mine)
                Projectile.State.BOUNCING -> {
                    // Backfire: the shot turns around and flies straight at its own caster.
                    val target = chest(p.owner)
                    val t = p.bounceProgress
                    drawShot(
                        c, p.element, ex + (target.x - ex) * t, laneY + (target.y - laneY) * t,
                        target.x - ex, target.y - laneY, p.look, mine = mine,
                    )
                }
                Projectile.State.EJECTED -> {
                    // A crystal globe shoved off the far edge of a full row flies straight at the opponent.
                    val target = chest(p.owner.opponent)
                    val from = cellX(if (p.owner.fromLeft) 4f else 0f)
                    val t = p.bounceProgress
                    val x = from + (target.x - from) * t
                    val y = laneY + (target.y - laneY) * t
                    val half = (0.9f * fu).toInt().coerceAtLeast(8) / 2f
                    rect.set(x - half, y - half, x + half, y + half)
                    art.drawGlobe(c, p.element, rect, animFrame(p.look), p.look, bitmapPaint, mine)
                }
                Projectile.State.DONE -> Unit
            }
        }
    }

    private fun drawPlayerPanel(c: Canvas) {
        val x = left + 0.35f * u
        // From level 2 the bar is shorter, to leave room for the Refresh all button on its right.
        // From level 2 the bar ends before the Refresh all button, which sits by the level title.
        placeRefreshButton()
        val w = (if (battle.refreshUnlocked) refreshButton.left - 0.2f * u else gridLeft - 0.9f * u) - x
        // A long name shrinks so it never runs into the HP number.
        val name = displayName()
        text.textSize = 0.38f * u
        val room = w - 1.0f * u
        val nameSize = 0.38f * u * min(1f, room / max(1f, text.measureText(name)))
        label(c, name, x, playerTop + 0.32f * u, nameSize, Pal.TEXT, Paint.Align.LEFT)
        label(c, "${ceil(shownHp[Side.PLAYER.ordinal]).toInt()}", x + w, playerTop + 0.32f * u, 0.3f * u, Pal.TEXT_DIM, Paint.Align.RIGHT)
        drawHpBar(c, x, playerTop + 0.46f * u, w, 0.26f * u, Side.PLAYER, Pal.PLAYER_HP)

        // "Menu" button at the top right of the player panel, with the level next to it.
        // Everything here is scaled by MENU_SCALE (1.5 = 50% bigger than the original design).
        val k = MENU_SCALE
        val bw = 1.6f * u * k
        val bh = 0.56f * u * k
        val bx1 = right - 0.3f * u
        val by0 = playerTop
        battleMenuButton.set(bx1 - bw, by0, bx1, by0 + bh)
        fill.color = Pal.TILE
        c.drawRoundRect(battleMenuButton, bh / 2f, bh / 2f, fill)
        stroke.color = Pal.PANEL_EDGE
        stroke.strokeWidth = 0.035f * u * k
        c.drawRoundRect(battleMenuButton, bh / 2f, bh / 2f, stroke)
        val ix = battleMenuButton.left + 0.36f * u * k
        val iy = battleMenuButton.centerY()
        if (versus) {
            // Online the button gives up (it asks first), in practice it leaves; the time left stands next to it.
            val title = s(if (practice != null) R.string.practice_leave else R.string.give_up)
            val size = 0.28f * u * k
            text.textSize = size
            val fit = size * min(1f, (bw - 0.3f * u) / text.measureText(title))
            label(c, title, battleMenuButton.centerX(), iy + fit * 0.36f, fit, Pal.TEXT, Paint.Align.CENTER)
        } else {
            stroke.color = Pal.TEXT
            stroke.strokeWidth = 0.045f * u * k
            for (i in -1..1) c.drawLine(ix - 0.13f * u * k, iy + i * 0.1f * u * k, ix + 0.13f * u * k, iy + i * 0.1f * u * k, stroke)
            label(c, s(R.string.menu), battleMenuButton.left + 0.6f * u * k, iy + 0.1f * u * k, 0.28f * u * k, Pal.TEXT, Paint.Align.LEFT)
        }
        val hurry = versus && battle.started && battle.timeLeft < PVP_HURRY_TIME
        label(c, panelTag(), battleMenuButton.left - MENU_LABEL_GAP * u, iy + 0.13f * u * k, 0.26f * u * k, if (hurry) Pal.ENEMY_HP else Pal.TEXT_DIM, Paint.Align.RIGHT)
    }

    /** The title next to the duel's Menu button: the level, the time left in an online or practice duel ("4:59"), or your casts in the duel of the day. */
    private fun panelTag(): String {
        if (daily != null) return casts(battle.playerCasts)
        if (!versus) return s(R.string.level_fmt, level + 1)
        return clock(ceil(battle.timeLeft).toInt())
    }

    /**
     * "Cancel cast" button above your mage's head. It exists only while a cast is in progress: it fades
     * in once the cast has run for [Rules.CANCEL_DELAY] (no cancelling on a reflex) and is gone as soon
     * as the cast is fired or cancelled.
     */
    private fun drawCancelCast(c: Canvas) {
        val p = battle.player
        val w = 3.0f * u
        val h = 0.8f * u
        val top = playerTop + 1.15f * u
        cancelCastButton.set(playerX - w / 2f, top, playerX + w / 2f, top + h)
        if (!p.isCasting || battle.winner != null || p.castElapsed < Rules.CANCEL_DELAY) return
        val a = min(1f, (p.castElapsed - Rules.CANCEL_DELAY) / CANCEL_FADE_IN)
        val r = h / 2f
        fill.color = withAlpha(Pal.CARD, (235 * a).toInt())
        c.drawRoundRect(cancelCastButton, r, r, fill)
        stroke.color = withAlpha(Pal.ENEMY_HP, (255 * a).toInt())
        stroke.strokeWidth = 0.045f * u
        c.drawRoundRect(cancelCastButton, r, r, stroke)
        // ✕ drawn as two lines, then the label.
        val cx = cancelCastButton.left + 0.45f * u
        val cy = cancelCastButton.centerY()
        val s = 0.14f * u
        stroke.strokeWidth = 0.06f * u
        c.drawLine(cx - s, cy - s, cx + s, cy + s, stroke)
        c.drawLine(cx + s, cy - s, cx - s, cy + s, stroke)
        label(c, s(R.string.cancel_cast), cancelCastButton.left + 0.8f * u, cy + 0.12f * u, 0.34f * u, Pal.TEXT, Paint.Align.LEFT, a)
    }

    /**
     * Where the Refresh all button goes: just left of the level title next to the Menu button (whatever
     * the title's length), a little lower than it.
     */
    private fun placeRefreshButton() {
        val k = MENU_SCALE
        val menuLeft = right - 0.3f * u - 1.6f * u * k
        text.textSize = 0.26f * u * k
        // Online the clock's width is taken as "0:00", and the duel of the day's as "10 casts", so the button doesn't shift as they change.
        val titleLeft = menuLeft - MENU_LABEL_GAP * u - text.measureText(if (versus) "0:00" else if (daily != null) casts(10) else panelTag())
        val size = REFRESH_BUTTON * u
        val cx = titleLeft - REFRESH_GAP * u - size / 2f
        val cy = playerTop + 0.28f * u * k + REFRESH_DROP * u // a little below the title's line
        refreshButton.set(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f)
    }

    /**
     * Refresh all (from level 2): a stone button like the wall buttons (art/buttons/PROMPTS.md), between
     * your HP bar (shorter for it) and the level title. Usable when you aren't
     * casting; greyed while you cast something else; while it is being cast its glyph ring fills (the new
     * spells grow in the grid). After a cancel it hides for [Rules.REFRESH_REST].
     */
    private fun drawRefreshButton(c: Canvas) {
        placeRefreshButton()
        val size = refreshButton.width()
        val bx = refreshButton.centerX()
        val by = refreshButton.centerY()
        if (!battle.refreshUnlocked) return
        val a = smooth01(refreshShow)
        if (a <= 0f) return
        val p = battle.player
        val casting = p.castMove == RefreshAll
        val usable = casting || battle.canRefreshAll()
        if (casting) art.drawCastRing(c, ringStyle[Side.PLAYER.ordinal], bx, by, size * 1.3f, REFRESH_COLOR, p.castProgress, clock)
        val img = art.refreshButton(size.toInt().coerceAtLeast(8))
        if (usable) {
            bitmapPaint.alpha = (255 * a).toInt()
            c.drawBitmap(img, null, refreshButton, bitmapPaint)
            bitmapPaint.alpha = 255
        } else {
            greyPaint.alpha = (WALL_BUTTON_DISABLED_ALPHA * a).toInt()
            c.drawBitmap(img, null, refreshButton, greyPaint)
        }
    }

    // ================================================================ tutorial, menu and dialogs

    /** Splits [s] into lines that fit [maxWidth] at text size [size]. */
    private fun wrap(s: String, size: Float, maxWidth: Float): List<String> {
        text.textSize = size
        val lines = ArrayList<String>()
        var line = ""
        for (word in s.split(' ')) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (line.isEmpty() || text.measureText(candidate) <= maxWidth) line = candidate
            else {
                lines += line
                line = word
            }
        }
        if (line.isNotEmpty()) lines += line
        return lines
    }

    /**
     * The tutorial's current hint, in a card above the wall buttons (over the field), with a × in its corner
     * that closes it (the lesson carries on, and its next hint shows as usual).
     */
    private fun drawTutorial(c: Canvas) {
        hintCloseButton.setEmpty()
        val t = tutorial ?: return
        val key = t.hint?.takeIf { it !in closedHints } ?: return
        val hint = str.getString(str.getIdentifier(key, "string", context.packageName))
        if (!battle.started || battle.winner != null || battle.playerDown) return
        val pulse = 0.5f + 0.5f * sin(clock * 5f)
        val size = 0.28f * u
        val lineH = 0.38f * u
        val pad = 0.2f * u
        val x0 = left + 0.3f * u
        val x1 = right - 0.3f * u
        val lines = wrap(hint, size, x1 - x0 - 2 * pad - HINT_CLOSE * u)
        // Above the wall buttons (over the field), clear of the board and of your panel.
        val bottom = wallButtonRect(Rules.WALL_COLUMNS.first, RectF()).top - 0.15f * u
        val top = bottom - (lines.size * lineH + 2 * pad - 0.06f * u)
        rect.set(x0, top, x1, bottom)
        fill.color = withAlpha(Pal.CARD, 235)
        c.drawRoundRect(rect, 0.22f * u, 0.22f * u, fill)
        stroke.color = withAlpha(GOLD, (110 + 80 * pulse).toInt())
        stroke.strokeWidth = 0.035f * u
        c.drawRoundRect(rect, 0.22f * u, 0.22f * u, stroke)
        lines.forEachIndexed { i, s -> label(c, s, x0 + pad, top + pad + (i + 0.78f) * lineH, size, Pal.TEXT, Paint.Align.LEFT) }
        // The × in the top right corner; its tap area is a little bigger than the cross.
        val cx = x1 - pad - 0.12f * u
        val cy = top + pad + 0.14f * u
        val arm = 0.11f * u
        stroke.color = Pal.TEXT_DIM
        stroke.strokeWidth = 0.045f * u
        c.drawLine(cx - arm, cy - arm, cx + arm, cy + arm, stroke)
        c.drawLine(cx - arm, cy + arm, cx + arm, cy - arm, stroke)
        hintCloseButton.set(cx - 0.4f * u, cy - 0.4f * u, cx + 0.4f * u, cy + 0.4f * u)
    }

    /**
     * Keeps the lesson's hand on what it points at: the best spell to cast, the best wall button (the best
     * spell while no column is free) or Refresh all. It shows only while you can cast and the field is
     * still: nothing changes the field then, so the best move is worked out once each time.
     */
    private fun updateHand(dt: Float) {
        val point = tutorial?.pointsAt?.takeIf { battle.still && !battle.player.isCasting }
        if (point != handFor) {
            handFor = point
            handCell = null
            handWall = null
            handT = 0f
        }
        if (handCell == null && handWall == null) {
            if (point == Point.WALL) handWall = Aim.bestWall(battle)
            if (point == Point.SPELL || (point == Point.WALL && handWall == null)) handCell = Aim.bestCast(battle)
        }
        handRefresh = point == Point.REFRESH && battle.canRefreshAll()
        handT = if (handCell != null || handWall != null || handRefresh) handT + dt else 0f
    }

    /** The lesson's hand tapping the spell or the button it points at, with a gold frame around that. */
    private fun drawHand(c: Canvas) {
        val cell = handCell
        val wall = handWall
        stroke.strokeWidth = 0.08f * u
        // On the right column it comes from the left, so the screen's edge doesn't cut it off.
        var side = 1f
        val show = smooth01(handT / HAND_FADE)
        stroke.color = withAlpha(GOLD, (show * (170 + 80 * sin(clock * 5f))).toInt())
        when {
            cell != null -> {
                rect.set(0f, 0f, tile, tile)
                rect.offset(gridLeft + cell.col * (tile + tileGap), gridTop + cell.row * (tile + tileGap))
                if (cell.col == Rules.GRID_COLS - 1) side = -1f
            }
            wall != null -> wallButtonRect(wall, rect)
            handRefresh -> rect.set(refreshButton)
            else -> return
        }
        val cx = rect.centerX()
        val cy = rect.centerY()
        if (cell != null || wall != null) {
            rect.inset(-0.05f * u, -0.05f * u)
            c.drawRoundRect(rect, 0.24f * u, 0.24f * u, stroke)
        } else {
            rect.inset(-0.12f * u, -0.12f * u)
            c.drawOval(rect, stroke) // Refresh all is a round disc
        }
        hand.draw(c, cx + side * 0.1f * u, cy + 0.12f * u, HAND_SIZE * u, side, handT, show)
    }

    /** Closes the hint on screen: it stays closed for the rest of this duel. */
    private fun closeHint() {
        tutorial?.hint?.let { closedHints += it }
        hintCloseButton.setEmpty()
    }

    private fun drawButton(c: Canvas, r: RectF, title: String, sub: String?, primary: Boolean, small: Boolean, danger: Boolean = false, titleSize: Float? = null) {
        val rr = 0.25f * u
        fill.color = if (primary) mix(Pal.CARD, GOLD, 0.12f) else Pal.CARD
        c.drawRoundRect(r, rr, rr, fill)
        stroke.color = when {
            danger -> Pal.ENEMY_HP
            primary -> GOLD
            else -> Pal.PANEL_EDGE
        }
        stroke.strokeWidth = (if (primary) 0.05f else 0.035f) * u
        c.drawRoundRect(r, rr, rr, stroke)
        val wanted = when {
            titleSize != null -> titleSize
            small -> 0.3f * u
            primary -> 0.46f * u
            else -> 0.38f * u
        }
        // A title too long for the button (a long translation) shrinks to fit.
        text.textSize = wanted
        val size = wanted * min(1f, (r.width() - 0.25f * u) / text.measureText(title))
        val color = when {
            danger -> Pal.ENEMY_HP
            primary -> GOLD
            else -> Pal.TEXT
        }
        if (sub == null) {
            label(c, title, r.centerX(), r.centerY() + size * 0.35f, size, color, Paint.Align.CENTER)
        } else {
            label(c, title, r.centerX(), r.centerY() - 0.04f * u, size, color, Paint.Align.CENTER)
            label(c, sub, r.centerX(), r.centerY() + size * 0.85f, (if (small) 0.22f else 0.26f) * u, Pal.TEXT_DIM, Paint.Align.CENTER)
        }
    }

    /**
     * Start menu: your essence in the top right corner, Continue (or Start), the duel of the day (once it's open)
     * and PvP duel as big rows, then a row of three: leaderboard, shop and options.
     */
    private fun drawMenu(c: Canvas) {
        val cx = width / 2f
        val contentH = (if (dailyOpen) 12.6f else 11f) * u
        val availH = height - safeTop - safeBottom
        val top = safeTop + max(0.6f * u, (availH - contentH) * 0.4f)
        val titleY = top + 1.1f * u
        label(c, s(R.string.app_name), cx, titleY, 1.05f * u, GOLD, Paint.Align.CENTER)
        label(c, s(R.string.tagline), cx, titleY + 0.7f * u, 0.34f * u, Pal.TEXT_DIM, Paint.Align.CENTER)

        val elements = Element.active(Rules.START_ELEMENTS)
        val gs = (1.2f * u).toInt().coerceAtLeast(8)
        val gap = 0.3f * u
        val rowW = elements.size * gs + (elements.size - 1) * gap
        var gx = cx - rowW / 2f
        val gy = titleY + 1.3f * u
        for (e in elements) {
            val bob = sin(clock * 2f + e.ordinal) * 0.07f * u
            rect.set(gx, gy + bob, gx + gs, gy + gs + bob)
            art.drawGlobe(c, e, rect, animFrame(e.ordinal * 5), 0, bitmapPaint)
            gx += gs + gap
        }

        menuButtons.clear()
        // The globes wear your element pack; a tap on them opens "Choose element pack".
        menuButtons["packs"] = RectF(cx - rowW / 2f - 0.2f * u, gy - 0.2f * u, cx + rowW / 2f + 0.2f * u, gy + gs + 0.2f * u)
        val bw = min(width - 1.8f * u, 6.6f * u)
        val bx = cx - bw / 2f
        var by = gy + gs + 1.0f * u
        val opponent = Opponents.forLevel(level)
        val sub = s(R.string.level_fmt, level + 1) + " · " + opponentName(opponent) +
            (nightmareLabel(opponent)?.let { " · $it" } ?: "") +
            if (level == 0 && !tutorialDone) " · " + s(R.string.tutorial_tag) else ""
        val cont = RectF(bx, by, bx + bw, by + 1.25f * u)
        // While a duel of the day waits, "Continue" could mean either: this one is the ladder's.
        drawButton(c, cont, s(if (daily != null) R.string.single_play else R.string.continue_game), sub, primary = daily == null, small = false)
        menuButtons["continue"] = cont
        by = cont.bottom + 0.35f * u
        if (dailyOpen) {
            val dayRow = RectF(bx, by, bx + bw, by + 1.25f * u)
            drawDayRow(c, dayRow)
            menuButtons["day"] = dayRow
            by = dayRow.bottom + 0.35f * u
        }
        // PvP duel: a row as big as Continue, with your league crest and rating once you have played
        // (it says "soon" in a build without the server's address).
        val pvpRow = RectF(bx, by, bx + bw, by + 1.25f * u)
        val rating = pvp.savedRating
        val pvpSub = when {
            !pvp.configured -> s(R.string.soon)
            rating >= 0 -> leagueName(Pvp.league(rating)) + " · " + rating
            else -> s(R.string.pvp_sub)
        }
        drawButton(c, pvpRow, s(R.string.pvp_duel), pvpSub, primary = false, small = false)
        if (pvp.configured && rating >= 0) {
            val icon = 0.95f * u
            val iy = pvpRow.centerY() - icon / 2f
            c.drawBitmap(art.image(leagueIcon(Pvp.league(rating))), null, RectF(pvpRow.left + 0.2f * u, iy, pvpRow.left + 0.2f * u + icon, iy + icon), bitmapPaint)
        }
        menuButtons["pvp"] = pvpRow
        by = pvpRow.bottom + 0.55f * u
        val sgap = 0.25f * u
        val sw = (bw - 2 * sgap) / 3f
        listOf(
            "leaderboard" to R.string.leaderboard,
            "shop" to R.string.shop,
            "options" to R.string.options,
        ).forEachIndexed { i, (id, title) ->
            val r = RectF(bx + i * (sw + sgap), by, bx + i * (sw + sgap) + sw, by + 0.9f * u)
            drawButton(c, r, s(title), null, primary = false, small = true)
            menuButtons[id] = r
        }
        drawEssenceCounter(c)
        dialog?.let { drawDialog(c, it) }
    }

    /**
     * The menu's row for the duel of the day: its opponent with their picture and what winning brings, or once you've
     * won it your result and when the next one comes. While a try waits, it says how far that one is.
     */
    private fun drawDayRow(c: Canvas, r: RectF) {
        val waiting = daily
        val day = waiting?.day ?: today()
        val mage = DailyCalendar.mage(day)
        val due = economy.duelRewardDue(day)
        val lit = due || waiting != null
        val best = dailies.best(day)
        val sub = when {
            waiting != null -> s(R.string.day_waits_fmt, casts(waiting.battle.playerCasts))
            best != null -> best.text() + " · " + s(R.string.day_next_fmt, untilNextDaily())
            else -> dailyName(mage)
        }
        val rr = 0.25f * u
        fill.color = if (lit) mix(Pal.CARD, DailyAvatars.of(mage).glow, 0.16f) else Pal.CARD
        c.drawRoundRect(r, rr, rr, fill)
        stroke.color = if (lit) mix(Pal.PANEL_EDGE, DailyAvatars.of(mage).glow, 0.55f + 0.35f * sin(clock * 3f)) else Pal.PANEL_EDGE
        stroke.strokeWidth = (if (lit) 0.05f else 0.035f) * u
        c.drawRoundRect(r, rr, rr, stroke)
        // The opponent's head and shoulders, looking out of the row's left end.
        val img = art.image(DailyAvatars.of(mage).idleRes)
        val head = DailyAvatars.head(mage)
        val side = (img.height * HEAD_SHARE).toInt()
        val from = (head.x * img.width - side / 2f).toInt().coerceIn(0, img.width - side)
        val top = (head.y * img.height - side * 0.45f).toInt().coerceAtLeast(0)
        c.save()
        path.reset()
        path.addRoundRect(RectF(r.left + 0.08f * u, r.top + 0.08f * u, r.left + 1.17f * u, r.bottom - 0.08f * u), 0.2f * u, 0.2f * u, Path.Direction.CW)
        c.clipPath(path)
        c.drawBitmap(img, Rect(from, top, from + side, top + side), RectF(r.left + 0.08f * u, r.top + 0.08f * u, r.left + 1.17f * u, r.top + 1.17f * u), bitmapPaint)
        c.restore()
        val x0 = r.left + 1.4f * u
        val x1 = r.right - if (due) 1.25f * u else 0.3f * u
        fitLabel(c, s(R.string.day_title), (x0 + x1) / 2f, r.centerY() - 0.04f * u, 0.38f * u, x1 - x0, Pal.TEXT, Paint.Align.CENTER)
        fitLabel(c, sub, (x0 + x1) / 2f, r.centerY() + 0.34f * u, 0.26f * u, x1 - x0, Pal.TEXT_DIM, Paint.Align.CENTER)
        if (due) drawAmount(c, "+${Economy.DUEL_REWARD}", r.right - 0.25f * u, r.centerY() + 0.14f * u, 0.4f * u, GOLD, Paint.Align.RIGHT, glow = 0.5f + 0.5f * sin(clock * 3f))
    }

    /**
     * The duel of the day's card: whose day it is, their picture and the field the duel starts with, what the first win
     * brings, the master's result to beat and yours, then Fight (or, while a try waits, Start over and Continue), today's
     * leaderboard and "Remind me".
     */
    private fun drawDay(c: Canvas) {
        val day = today()
        val duel = dailies.duel(day)
        val a = DailyAvatars.of(duel.mage)
        val best = dailies.best(day)
        val due = economy.duelRewardDue(day)
        val w = min(width - 1.0f * u, 7.8f * u)
        val pad = 0.35f * u
        val inner = w - 2 * pad
        val picH = 3.3f * u
        val about = wrap(str.getStringArray(R.array.daily_abouts)[duel.mage.ordinal], 0.28f * u, inner)
        val intro = if (dailyIntro) wrap(s(R.string.day_intro), 0.28f * u, inner) else emptyList()
        val lineH = 0.5f * u
        val introH = if (intro.isEmpty()) 0.42f * u else intro.size * 0.38f * u + 0.12f * u
        val h = 1.15f * u + introH + picH + 0.72f * u + about.size * 0.38f * u + 0.2f * u + 3 * lineH + 0.25f * u + 1.05f * u + 0.2f * u + 0.75f * u + pad
        val card = drawCard(c, w, h, s(R.string.day_title))
        val cx = card.centerX()
        val x0 = card.left + pad
        val x1 = card.right - pad
        if (BuildConfig.TRY_OUT) {
            // Arrows to the day before and after, on both sides of the title.
            for ((id, x, sign) in listOf(Triple("day_before", x0 + 0.45f * u, "‹"), Triple("day_after", x1 - 0.45f * u, "›"))) {
                val r = RectF(x - 0.45f * u, card.top + 0.22f * u, x + 0.45f * u, card.top + 1.02f * u)
                drawButton(c, r, sign, null, primary = true, small = false, titleSize = 0.7f * u)
                dialogButtons[id] = r
            }
        }
        var y = card.top + 1.15f * u
        if (intro.isEmpty()) {
            val locale = Locale(language)
            val date = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale))
            label(c, date, cx, y + 0.2f * u, 0.28f * u, Pal.TEXT_DIM, Paint.Align.CENTER)
        } else {
            intro.forEachIndexed { i, line -> label(c, line, cx, y + 0.24f * u + i * 0.38f * u, 0.28f * u, Pal.TEXT, Paint.Align.CENTER) }
        }
        y += introH

        // The opponent on the left in their own light, the starting field on the right.
        val pic = RectF(x0, y, x1 - picH - 0.2f * u, y + picH)
        fill.color = withAlpha(BLACK, 90)
        c.drawRoundRect(pic, 0.25f * u, 0.25f * u, fill)
        fill.shader = RadialGradient(pic.centerX(), pic.top + picH * 0.5f, picH * 0.65f, withAlpha(a.glow, 100), withAlpha(a.glow, 0), Shader.TileMode.CLAMP)
        c.drawRoundRect(pic, 0.25f * u, 0.25f * u, fill)
        fill.shader = null
        val won = best != null
        val image = if (won) a.defeatedRes else a.idleRes
        val src = art.opaqueBounds(image)
        val room = RectF(pic).apply { inset(0.12f * u, 0.12f * u) }
        // Beaten, they kneel as small as they do in the duel.
        val full = room.height() / art.opaqueBounds(a.idleRes).height()
        val k = min(full, room.width() / src.width())
        c.drawBitmap(art.image(image), src, RectF(cxOf(room, src.width() * k), room.bottom - src.height() * k, cxOf(room, src.width() * k) + src.width() * k, room.bottom), bitmapPaint)
        stroke.color = withAlpha(a.glow, 140)
        stroke.strokeWidth = 0.035f * u
        c.drawRoundRect(pic, 0.25f * u, 0.25f * u, stroke)
        drawSmallField(c, dayField(day, duel), RectF(x1 - picH, y, x1, y + picH))
        y += picH

        fitLabel(c, dailyName(duel.mage), cx, y + 0.55f * u, 0.42f * u, inner, mix(a.glow, WHITE, 0.45f), Paint.Align.CENTER)
        y += 0.72f * u
        about.forEachIndexed { i, line -> label(c, line, cx, y + 0.24f * u + i * 0.38f * u, 0.28f * u, Pal.TEXT_DIM, Paint.Align.CENTER) }
        y += about.size * 0.38f * u + 0.2f * u

        val lx = x0 + 0.15f * u
        val rx = x1 - 0.15f * u
        val half = (rx - lx) * 0.5f
        fitLabel(c, s(R.string.day_reward), lx, y + 0.35f * u, 0.3f * u, half * 1.4f, Pal.TEXT, Paint.Align.LEFT)
        if (due) {
            drawAmount(c, "+${Economy.DUEL_REWARD}", rx, y + 0.35f * u, 0.34f * u, GOLD, Paint.Align.RIGHT, glow = 0.5f + 0.5f * sin(clock * 4f))
        } else {
            // Already collected: a green tick.
            stroke.color = Pal.PLAYER_HP
            stroke.strokeWidth = 0.07f * u
            path.reset(); path.moveTo(rx - 0.42f * u, y + 0.24f * u); path.lineTo(rx - 0.28f * u, y + 0.38f * u); path.lineTo(rx, y + 0.08f * u)
            c.drawPath(path, stroke)
        }
        y += lineH
        label(c, s(R.string.day_master), lx, y + 0.35f * u, 0.3f * u, Pal.TEXT, Paint.Align.LEFT)
        label(c, casts(duel.par), rx, y + 0.35f * u, 0.3f * u, Pal.TEXT, Paint.Align.RIGHT)
        y += lineH
        label(c, s(R.string.day_yours), lx, y + 0.35f * u, 0.3f * u, Pal.TEXT, Paint.Align.LEFT)
        val yours = when {
            best == null -> "—"
            dailies.place > 0 -> s(R.string.day_place_fmt, best.text(), dailies.place)
            else -> best.text()
        }
        fitLabel(c, yours, rx, y + 0.35f * u, 0.3f * u, half * 1.35f, if (best != null) GOLD else Pal.TEXT_DIM, Paint.Align.RIGHT)
        y += lineH + 0.25f * u

        val fight = RectF(x0, y, x1, y + 1.05f * u)
        val waiting = daily?.takeIf { it.day == day }
        if (waiting != null) {
            fight.right = x0 + (inner - 0.2f * u) * 0.4f
            drawButton(c, fight, s(R.string.day_restart), null, primary = false, small = true)
            val resume = RectF(fight.right + 0.2f * u, y, x1, y + 1.05f * u)
            drawButton(c, resume, s(R.string.continue_game), casts(waiting.battle.playerCasts), primary = true, small = false)
            dialogButtons["day_resume"] = resume
        } else {
            val next = if (best != null) s(R.string.day_next_fmt, untilNextDaily()) else null
            drawButton(c, fight, s(if (best != null) R.string.day_again else R.string.day_fight), next, primary = best == null, small = false)
        }
        dialogButtons["day_fight"] = fight
        y += 1.05f * u + 0.2f * u
        val gap = 0.2f * u
        val bw = (inner - 2 * gap) / 3f
        val board = RectF(x0, y, x0 + bw, y + 0.75f * u)
        val bell = RectF(x0 + bw + gap, y, x0 + 2 * bw + gap, y + 0.75f * u)
        val close = RectF(x1 - bw, y, x1, y + 0.75f * u)
        drawButton(c, board, s(R.string.leaderboard), null, primary = false, small = true)
        drawButton(c, bell, s(if (remind) R.string.remind_is_on else R.string.remind_me), null, primary = !remind && best != null, small = true)
        drawButton(c, close, s(if (dailyIntro) R.string.day_later else R.string.close), null, primary = false, small = true)
        dialogButtons["day_board"] = board
        dialogButtons["remind"] = bell
        dialogButtons["close"] = close
    }

    /** The left edge of something [w] wide in the middle of [r]. */
    private fun cxOf(r: RectF, w: Float): Float = r.centerX() - w / 2f

    /** The starting field of today's duel, for its card (its globes and walls keep their looks while it's shown). */
    private var dayFieldShown: Pair<Long, Field>? = null
    private fun dayField(day: Long, duel: DailyDuel): Field =
        dayFieldShown?.takeIf { it.first == day }?.second ?: Field.parse(*duel.field.toTypedArray()).also { dayFieldShown = day to it }

    /** A small picture of [field] in [r]. */
    private fun drawSmallField(c: Canvas, field: Field, r: RectF) {
        fill.color = Pal.PANEL
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, fill)
        stroke.color = Pal.PANEL_EDGE
        stroke.strokeWidth = 0.035f * u
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, stroke)
        val pad = 0.12f * u
        val cell = (r.width() - 2 * pad) / field.cols
        for (row in 0 until field.rows) for (col in 0 until field.cols) {
            val x = r.left + pad + (col + 0.5f) * cell
            val y = r.top + pad + (row + 0.5f) * cell
            val g = field[row, col]
            val half = cell * (if (g != null) 0.45f else 0.47f)
            rect.set(x - half, y - half, x + half, y + half)
            when {
                g != null -> art.drawGlobe(c, g.element, rect, animFrame(g.look), g.look, bitmapPaint, mine = false)
                field.isWall(row, col) -> c.drawBitmap(art.wallBlock((WALL_TILE * fu).toInt().coerceAtLeast(8), field.wallLook(row, col), false), null, rect, bitmapPaint)
                else -> {
                    fill.color = withAlpha(WHITE, 14)
                    c.drawCircle(x, y, cell * 0.12f, fill)
                }
            }
        }
    }

    /** Your essence in the menu's top right corner: the crystal and the count. A tap opens the shop. */
    private fun drawEssenceCounter(c: Canvas) {
        val size = 0.4f * u
        val amount = "${(shownEssence + 0.5f).toInt()}"
        text.textSize = size
        val w = text.measureText(amount) + size * 0.95f + 0.55f * u
        val r = RectF(width - 0.35f * u - w, safeTop + 0.35f * u, width - 0.35f * u, safeTop + 0.35f * u + 0.75f * u)
        fill.color = withAlpha(Pal.CARD, 220)
        c.drawRoundRect(r, r.height() / 2f, r.height() / 2f, fill)
        stroke.color = withAlpha(mix(ESSENCE, Pal.PANEL_EDGE, 0.5f - 0.5f * essencePulse), 230)
        stroke.strokeWidth = 0.035f * u
        c.drawRoundRect(r, r.height() / 2f, r.height() / 2f, stroke)
        drawAmount(c, amount, r.centerX(), r.centerY() + size * 0.36f, size, Pal.TEXT, Paint.Align.CENTER, glow = essencePulse)
        menuButtons["essence"] = RectF(r).apply { inset(-0.2f * u, -0.2f * u) }
    }

    /**
     * The essence crystal: a glowing two-tone gem [size] tall centred on ([cx], [cy]); [glow] (0..1)
     * makes its halo flare.
     */
    private fun drawGem(c: Canvas, cx: Float, cy: Float, size: Float, alpha: Float = 1f, glow: Float = 0f) {
        val a = (255 * alpha.coerceIn(0f, 1f)).toInt()
        val hw = size * 0.36f
        val top = cy - size / 2f
        val bottom = cy + size / 2f
        val belt = cy - size * 0.12f
        val halo = size * (0.8f + 0.6f * glow)
        fill.shader = RadialGradient(cx, cy, halo, withAlpha(ESSENCE, ((60 + 130 * glow) * alpha).toInt()), withAlpha(ESSENCE, 0), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, halo, fill)
        fill.shader = null
        // The lit left side, the shaded right side and the bright crown on top.
        path.reset(); path.moveTo(cx, top); path.lineTo(cx - hw, belt); path.lineTo(cx, bottom); path.close()
        fill.color = withAlpha(ESSENCE_LIGHT, a)
        c.drawPath(path, fill)
        path.reset(); path.moveTo(cx, top); path.lineTo(cx + hw, belt); path.lineTo(cx, bottom); path.close()
        fill.color = withAlpha(ESSENCE_DARK, a)
        c.drawPath(path, fill)
        path.reset(); path.moveTo(cx, top); path.lineTo(cx - hw, belt); path.lineTo(cx + hw, belt); path.close()
        fill.color = withAlpha(WHITE, (120 * alpha).toInt())
        c.drawPath(path, fill)
        stroke.color = withAlpha(mix(ESSENCE, WHITE, 0.6f), a)
        stroke.strokeWidth = size * 0.05f
        path.reset(); path.moveTo(cx, top); path.lineTo(cx + hw, belt); path.lineTo(cx, bottom); path.lineTo(cx - hw, belt); path.close()
        c.drawPath(path, stroke)
        c.drawLine(cx - hw, belt, cx + hw, belt, stroke)
    }

    /** [s] (an amount) followed by the essence crystal, aligned on [x] as a whole. */
    private fun drawAmount(
        c: Canvas, s: String, x: Float, baseline: Float, size: Float, color: Int, align: Paint.Align,
        alpha: Float = 1f, glow: Float = 0f,
    ) {
        text.textSize = size
        val tw = text.measureText(s)
        val gap = size * 0.22f
        val gw = size * 0.7f
        val total = tw + gap + gw
        val x0 = when (align) {
            Paint.Align.LEFT -> x
            Paint.Align.RIGHT -> x - total
            else -> x - total / 2f
        }
        label(c, s, x0, baseline, size, color, Paint.Align.LEFT, alpha)
        drawGem(c, x0 + tw + gap + gw / 2f, baseline - size * 0.36f, size * 0.95f, alpha, glow)
    }

    /** A popup card [w] × [h] in the middle of the screen with its gold [title]; returns the card. */
    private fun drawCard(c: Canvas, w: Float, h: Float, title: String): RectF {
        val cx = width / 2f
        val cy = height / 2f
        dialogCard.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        fill.color = Pal.CARD
        c.drawRoundRect(dialogCard, 0.35f * u, 0.35f * u, fill)
        stroke.color = GOLD
        stroke.strokeWidth = 0.05f * u
        c.drawRoundRect(dialogCard, 0.35f * u, 0.35f * u, stroke)
        fitLabel(c, title, cx, dialogCard.top + 0.85f * u, 0.46f * u, w - 0.7f * u, GOLD, Paint.Align.CENTER)
        return dialogCard
    }

    /**
     * The daily gift, on the first launch of the day: the seven days of the streak (the days behind
     * you ticked off, today's lit up), today's essence and streak bonus, their total and Collect.
     */
    private fun drawDaily(c: Canvas) {
        val gift = dailyGift ?: return
        val w = min(width - 1.0f * u, 7.8f * u)
        val pad = 0.35f * u
        val chipGap = 0.12f * u
        val chipW = (w - 2 * pad - 6 * chipGap) / Economy.STREAK_DAYS
        val chipH = chipW * 1.6f
        val lineH = 0.52f * u
        val hint = wrap(s(R.string.daily_hint), 0.26f * u, w - 2 * pad)
        val h = 1.3f * u + 0.5f * u + chipH + 0.35f * u + 3 * lineH + 0.2f * u + hint.size * 0.36f * u + 0.3f * u + 0.9f * u + pad
        val card = drawCard(c, w, h, s(R.string.daily_title))
        val cx = card.centerX()
        var y = card.top + 1.3f * u
        label(c, s(R.string.daily_streak_fmt, gift.streakDay), cx, y + 0.15f * u, 0.3f * u, Pal.TEXT_DIM, Paint.Align.CENTER)
        y += 0.5f * u
        val pulse = 0.5f + 0.5f * sin(clock * 4f)
        for (d in 1..Economy.STREAK_DAYS) {
            val x = card.left + pad + (d - 1) * (chipW + chipGap)
            val r = RectF(x, y, x + chipW, y + chipH)
            val past = d < gift.streakDay
            val today = d == gift.streakDay
            fill.color = if (today) mix(Pal.CARD, GOLD, 0.16f) else withAlpha(BLACK, if (past) 110 else 70)
            c.drawRoundRect(r, 0.18f * u, 0.18f * u, fill)
            stroke.color = if (today) withAlpha(GOLD, (170 + 85 * pulse).toInt()) else withAlpha(WHITE, 40)
            stroke.strokeWidth = (if (today) 0.05f else 0.03f) * u
            c.drawRoundRect(r, 0.18f * u, 0.18f * u, stroke)
            val dim = if (past) 0.45f else 1f
            label(c, "$d", r.centerX(), r.top + 0.33f * u, 0.24f * u, if (today) GOLD else Pal.TEXT_DIM, Paint.Align.CENTER)
            drawGem(c, r.centerX(), r.centerY() + 0.02f * u, chipW * 0.42f, dim, if (today) pulse else 0f)
            label(c, "+${Economy.DAILY_ESSENCE + Economy.STREAK_BONUS[d - 1]}", r.centerX(), r.bottom - 0.15f * u, 0.26f * u, if (today) GOLD else Pal.TEXT, Paint.Align.CENTER, dim)
            if (past) {
                // A tick over the days already collected.
                stroke.color = Pal.PLAYER_HP
                stroke.strokeWidth = 0.06f * u
                val tx = r.centerX()
                val ty = r.centerY()
                val k = chipW * 0.2f
                path.reset(); path.moveTo(tx - k, ty); path.lineTo(tx - k * 0.25f, ty + k * 0.75f); path.lineTo(tx + k * 1.1f, ty - k * 0.8f)
                c.drawPath(path, stroke)
            }
        }
        y += chipH + 0.35f * u
        val x0 = card.left + pad + 0.2f * u
        val x1 = card.right - pad - 0.2f * u
        label(c, s(R.string.daily_base), x0, y + 0.35f * u, 0.3f * u, Pal.TEXT, Paint.Align.LEFT)
        drawAmount(c, "+${gift.base}", x1, y + 0.35f * u, 0.3f * u, Pal.TEXT, Paint.Align.RIGHT)
        y += lineH
        label(c, s(R.string.daily_bonus), x0, y + 0.35f * u, 0.3f * u, Pal.TEXT, Paint.Align.LEFT)
        drawAmount(c, "+${gift.bonus}", x1, y + 0.35f * u, 0.3f * u, if (gift.bonus > 0) Pal.TEXT else Pal.TEXT_DIM, Paint.Align.RIGHT)
        y += lineH
        stroke.color = withAlpha(GOLD, 90)
        stroke.strokeWidth = 0.025f * u
        c.drawLine(x0, y + 0.02f * u, x1, y + 0.02f * u, stroke)
        label(c, s(R.string.daily_total), x0, y + 0.42f * u, 0.36f * u, GOLD, Paint.Align.LEFT)
        drawAmount(c, "+${gift.total}", x1, y + 0.42f * u, 0.38f * u, GOLD, Paint.Align.RIGHT, glow = pulse)
        y += lineH + 0.2f * u
        hint.forEachIndexed { i, line -> label(c, line, cx, y + 0.26f * u + i * 0.36f * u, 0.26f * u, Pal.TEXT_DIM, Paint.Align.CENTER) }
        val by = card.bottom - pad - 0.9f * u
        val collect = RectF(cx - 1.8f * u, by, cx + 1.8f * u, by + 0.9f * u)
        drawButton(c, collect, s(R.string.collect), null, primary = true, small = false)
        dialogButtons["collect"] = collect
    }

    /**
     * The revive popup, after your collapse: your fallen avatar and Revive (the only way on; free for the first ones of a
     * day, then for essence, see [startRevive]). It
     * plays here: the avatar rises in a glow of its crystal's colour, then the duel starts over.
     */
    private fun drawRevive(c: Canvas) {
        val w = min(width - 1.2f * u, 7.4f * u)
        val pad = 0.35f * u
        val picH = 4.6f * u
        val playing = reviveT >= 0f
        val day = LocalDate.now().toEpochDay()
        val cost = if (reviveFree()) 0 else economy.reviveCost(day)
        val msg = wrap(
            when {
                reviveFree() -> s(R.string.revive_msg)
                cost > 0 -> s(R.string.revive_msg_paid, cost)
                else -> s(R.string.revive_msg_free, economy.freeRevivesLeft(day))
            },
            0.3f * u, w - 2 * pad,
        )
        val h = 1.3f * u + picH + 0.3f * u + msg.size * 0.42f * u + 0.35f * u + 0.9f * u + pad
        val card = drawCard(c, w, h, s(if (playing) R.string.reviving else R.string.revive_title))
        val cx = card.centerX()
        val pic = RectF(card.left + pad, card.top + 1.3f * u, card.right - pad, card.top + 1.3f * u + picH)
        fill.color = withAlpha(BLACK, 90)
        c.drawRoundRect(pic, 0.25f * u, 0.25f * u, fill)
        val t = if (playing) (reviveT / REVIVE_ANIM_TIME).coerceIn(0f, 1f) else 0f
        // The glow swells as the avatar rises and settles once it stands.
        val light = if (playing) 0.35f + 0.65f * sin(PI.toFloat() * min(1f, t * 1.15f)).coerceAtLeast(0f) + 0.25f * smooth01((reviveT - REVIVE_ANIM_TIME) / REVIVE_HOLD) else 0.25f
        fill.shader = RadialGradient(pic.centerX(), pic.bottom - picH * 0.4f, picH * 0.6f, withAlpha(avatar.glow, (40 + 110 * light).toInt()), withAlpha(avatar.glow, 0), Shader.TileMode.CLAMP)
        c.drawRoundRect(pic, 0.25f * u, 0.25f * u, fill)
        fill.shader = null
        c.save()
        c.clipRect(pic)
        val idle = art.avatarIdle(avatar)
        val fh = picH * 0.98f
        val fw = fh * idle.width / idle.height
        val frame = RectF(pic.centerX() - fw / 2f, pic.bottom - fh, pic.centerX() + fw / 2f, pic.bottom)
        avatarPaint.alpha = 255
        avatarPaint.colorFilter = null
        val defeat = art.sheetIfReady(avatar.defeatRes)
        val rise = avatar.reviveRes?.let { art.sheetIfReady(it) }
        when {
            playing && t >= 1f -> c.drawBitmap(idle, null, frame, avatarPaint)
            playing && rise != null -> drawClip(c, rise, t, frame, avatarPaint)
            // Without its own revive clip the avatar plays its collapse backwards.
            playing && defeat != null -> drawClip(c, defeat, 1f - t, frame, avatarPaint)
            // Neither clip is there (its asset pack is still on its way): the fallen pose fades into the idle one.
            playing -> {
                avatarPaint.alpha = (255 * (1f - t)).toInt()
                c.drawBitmap(art.image(avatar.defeatedRes), null, frame, avatarPaint)
                avatarPaint.alpha = (255 * t).toInt()
                c.drawBitmap(idle, null, frame, avatarPaint)
            }
            defeat != null -> defeat.draw(c, defeat.count - 1, frame, avatarPaint)
            else -> c.drawBitmap(art.image(avatar.defeatedRes), null, frame, avatarPaint)
        }
        avatarPaint.alpha = 255
        if (playing) {
            // Motes of light drifting up around the figure.
            for (i in 0 until 18) {
                val k = (i * 0.6180339f) % 1f
                val p = (reviveT * 0.55f + i * 0.137f) % 1f
                val mx = pic.centerX() + (k - 0.5f) * fw * 0.9f + sin(reviveT * 2f + i) * 0.1f * u
                val my = pic.bottom - p * picH
                fill.color = withAlpha(mix(avatar.glow, WHITE, 0.4f), (200 * sin(PI.toFloat() * p) * min(1f, light)).toInt())
                c.drawCircle(mx, my, (0.03f + 0.04f * k) * u, fill)
            }
        }
        c.restore()
        stroke.color = withAlpha(GOLD, 120)
        stroke.strokeWidth = 0.035f * u
        c.drawRoundRect(pic, 0.25f * u, 0.25f * u, stroke)
        val y = pic.bottom + 0.3f * u
        msg.forEachIndexed { i, line -> label(c, line, cx, y + 0.3f * u + i * 0.42f * u, 0.3f * u, Pal.TEXT, Paint.Align.CENTER) }
        if (playing) return
        val by = card.bottom - pad - 0.9f * u
        val go = RectF(cx - 1.8f * u, by, cx + 1.8f * u, by + 0.9f * u)
        drawButton(c, go, s(R.string.revive), if (cost > 0) s(R.string.revive_cost_fmt, cost) else null, primary = true, small = false)
        dialogButtons["revive"] = go
    }

    /**
     * The shop, in four tabs: essence packs (bought through Google Play, Billing.kt; free to test in debug
     * builds), then the paid avatars, element packs and fatalities, unlocked with essence, standard ones
     * before premium, three cards to a row. The card is as tall as the fullest tab, so it doesn't jump
     * when you switch. Your essence shows in the corner.
     */
    private fun drawShop(c: Canvas) {
        val w = min(width - 1.2f * u, 7.6f * u)
        val pad = 0.35f * u
        val gap = 0.25f * u
        val cols = 3
        val cardW = (w - 2 * pad - (cols - 1) * gap) / cols
        val avatars = Avatars.paid.sortedBy { it.price }
        val packs = ElementPacks.paid.sortedBy { it.price }
        val fatals = Fatalities.all
        val essenceH = cardW * 1.3f
        val avatarH = cardW * 1.6f
        val packH = cardW * 1.3f
        val fatalH = cardW * 1.6f
        fun gridH(n: Int, cardH: Float): Float {
            val rows = max(1, (n + cols - 1) / cols)
            return rows * cardH + (rows - 1) * gap
        }
        val contentH = maxOf(essenceH + 0.55f * u, gridH(avatars.size, avatarH), gridH(packs.size, packH), gridH(fatals.size, fatalH))
        val tabH = 0.72f * u
        val h = 1.3f * u + tabH + 0.35f * u + contentH + 0.35f * u + 0.8f * u + pad
        val card = drawCard(c, w, h, s(R.string.shop))
        val cx = card.centerX()
        drawAmount(c, "${(shownEssence + 0.5f).toInt()}", card.right - pad, card.top + 0.8f * u, 0.34f * u, Pal.TEXT, Paint.Align.RIGHT, glow = essencePulse)

        // The tabs.
        val tabs = ShopTab.entries
        val tabGap = 0.12f * u
        val tabW = (w - 2 * pad - (tabs.size - 1) * tabGap) / tabs.size
        val tabTop = card.top + 1.3f * u
        tabs.forEachIndexed { i, tab ->
            val x = card.left + pad + i * (tabW + tabGap)
            val r = RectF(x, tabTop, x + tabW, tabTop + tabH)
            val on = tab == shopTab
            fill.color = if (on) mix(Pal.CARD, GOLD, 0.18f) else withAlpha(BLACK, 80)
            c.drawRoundRect(r, 0.2f * u, 0.2f * u, fill)
            stroke.color = if (on) GOLD else Pal.PANEL_EDGE
            stroke.strokeWidth = (if (on) 0.05f else 0.03f) * u
            c.drawRoundRect(r, 0.2f * u, 0.2f * u, stroke)
            // Long names shrink to fit their tab.
            val name = s(tab.labelRes)
            text.textSize = 0.27f * u
            val room = tabW - 0.16f * u
            val size = 0.27f * u * min(1f, room / text.measureText(name))
            label(c, name, r.centerX(), r.centerY() + size * 0.35f, size, if (on) GOLD else Pal.TEXT_DIM, Paint.Align.CENTER)
            dialogButtons["shoptab_${tab.name}"] = r
        }

        // The open tab's cards, three to a row.
        val top = tabTop + tabH + 0.35f * u
        fun cell(i: Int, cardH: Float): RectF {
            val x = card.left + pad + (i % cols) * (cardW + gap)
            val y = top + (i / cols) * (cardH + gap)
            return RectF(x, y, x + cardW, y + cardH)
        }
        when (shopTab) {
            ShopTab.ESSENCE -> {
                SHOP_PACKS.forEachIndexed { i, amount ->
                    val r = cell(i, essenceH)
                    drawEssencePackCard(c, i, amount, r)
                    dialogButtons["pack_$amount"] = r
                }
                // What the last tap on a pack came to, fading after a while; a long message shrinks to fit.
                val note = 1f - smooth01((clock - shopNoteAt - 2.4f) / 0.4f)
                if (note > 0f && shopNote.isNotEmpty()) {
                    text.textSize = 0.26f * u
                    val size = 0.26f * u * min(1f, (w - 2 * pad) / text.measureText(shopNote))
                    label(c, shopNote, cx, top + essenceH + 0.4f * u, size, GOLD, Paint.Align.CENTER, note)
                }
            }
            ShopTab.AVATARS -> avatars.forEachIndexed { i, a ->
                val r = cell(i, avatarH)
                drawShopAvatarCard(c, a, r)
                dialogButtons["skin_${a.id}"] = r
            }
            // A tap uses a pack you own, or opens the unlock popup (the classic look is chosen in Options).
            ShopTab.PACKS -> packs.forEachIndexed { i, p ->
                val r = cell(i, packH)
                drawPackCard(c, p, r, 0.24f * u)
                dialogButtons["epack_${p.id}"] = r
            }
            ShopTab.FATALITIES -> fatals.forEachIndexed { i, f ->
                val r = cell(i, fatalH)
                drawFatalityCard(c, f, r)
                dialogButtons["fatalshop_${f.id}"] = r
            }
        }
        val by = card.bottom - pad - 0.8f * u
        val close = RectF(cx - 1.4f * u, by, cx + 1.4f * u, by + 0.8f * u)
        drawButton(c, close, s(R.string.close), null, primary = false, small = true)
        dialogButtons["close"] = close
    }

    /** Essence pack [i] ([amount] essence) on card [r]: one, two or three crystals (the bigger the pack, the bigger the pile). */
    private fun drawEssencePackCard(c: Canvas, i: Int, amount: Int, r: RectF) {
        val cw = r.width()
        val ch = r.height()
        fill.color = withAlpha(BLACK, 90)
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, fill)
        fill.shader = RadialGradient(r.centerX(), r.top + ch * 0.38f, cw * 0.6f, withAlpha(ESSENCE, 50 + 25 * i), withAlpha(ESSENCE, 0), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, fill)
        fill.shader = null
        val gy = r.top + ch * 0.36f
        val gs = cw * 0.34f
        when (i) {
            0 -> drawGem(c, r.centerX(), gy, gs * 1.15f)
            1 -> {
                drawGem(c, r.centerX() - gs * 0.3f, gy + gs * 0.08f, gs)
                drawGem(c, r.centerX() + gs * 0.3f, gy - gs * 0.05f, gs * 1.1f)
            }
            else -> {
                drawGem(c, r.centerX() - gs * 0.45f, gy + gs * 0.12f, gs * 0.9f)
                drawGem(c, r.centerX() + gs * 0.45f, gy + gs * 0.12f, gs * 0.9f)
                drawGem(c, r.centerX(), gy - gs * 0.08f, gs * 1.15f)
            }
        }
        label(c, "$amount", r.centerX(), r.top + ch * 0.72f, 0.46f * u, Pal.TEXT, Paint.Align.CENTER)
        // Its price from Google Play ("···" until Play has sent it), or "Free · test" in debug builds.
        val free = buyEssence == null && BuildConfig.DEBUG
        val price = if (free) s(R.string.shop_free_test) else essencePrice(amount)
        label(c, price ?: "···", r.centerX(), r.bottom - 0.2f * u, 0.24f * u, if (free) Pal.PLAYER_HP else if (price != null) GOLD else Pal.TEXT_DIM, Paint.Align.CENTER)
        stroke.color = withAlpha(ESSENCE, 110)
        stroke.strokeWidth = 0.035f * u
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, stroke)
    }

    /**
     * Paid avatar [a] on card [r] in the shop: the figure on its crystal's light, its name, and its price
     * (or Chosen / Owned once unlocked; a tap on one you own puts it on).
     */
    private fun drawShopAvatarCard(c: Canvas, a: Avatar, r: RectF) {
        fill.color = withAlpha(BLACK, 90)
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, fill)
        val owned = owns(a)
        fill.shader = RadialGradient(r.centerX(), r.top + r.height() * 0.4f, r.width() * 0.62f, withAlpha(a.glow, 70), withAlpha(a.glow, 0), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, fill)
        fill.shader = null
        val src = art.opaqueBounds(a.idleRes)
        var ih = r.height() - 1.05f * u
        var iw = ih * src.width() / src.height()
        val maxW = r.width() - 0.16f * u
        if (iw > maxW) { ih *= maxW / iw; iw = maxW }
        val iy = r.top + 0.12f * u + (r.height() - 1.05f * u - ih)
        bitmapPaint.alpha = if (owned) 255 else 150
        c.drawBitmap(art.avatarIdle(a), src, RectF(r.centerX() - iw / 2f, iy, r.centerX() + iw / 2f, iy + ih), bitmapPaint)
        bitmapPaint.alpha = 255
        // A long name (Dwarf Mechanic) shrinks to keep a margin inside the card (PrimeTestLab 12375 M-02).
        fitLabel(c, s(a.nameRes), r.centerX(), r.bottom - 0.58f * u, 0.26f * u, r.width() - 0.3f * u, Pal.TEXT, Paint.Align.CENTER)
        val chosen = a.id == avatar.id
        when {
            chosen -> label(c, s(R.string.avatar_chosen), r.centerX(), r.bottom - 0.18f * u, 0.24f * u, GOLD, Paint.Align.CENTER)
            owned -> label(c, s(R.string.avatar_owned), r.centerX(), r.bottom - 0.18f * u, 0.24f * u, Pal.TEXT_DIM, Paint.Align.CENTER)
            else -> drawAmount(c, "${a.price}", r.centerX(), r.bottom - 0.17f * u, 0.3f * u, GOLD, Paint.Align.CENTER)
        }
        stroke.color = if (chosen) GOLD else withAlpha(a.glow, 120)
        stroke.strokeWidth = (if (chosen) 0.06f else 0.035f) * u
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, stroke)
    }

    /**
     * Element pack [p] on card [r] (in the shop and in "Choose element pack"): its four globes two by
     * two on its light, its name, and under it Chosen, Owned or its price. One you don't own is dimmed;
     * the one in use is outlined in gold. [ts] is the text size; the rest scales with it.
     */
    private fun drawPackCard(c: Canvas, p: ElementPack, r: RectF, ts: Float = 0.24f * u) {
        val k = ts / (0.24f * u)
        fill.color = withAlpha(BLACK, 90)
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, fill)
        fill.shader = RadialGradient(r.centerX(), r.top + r.height() * 0.38f, r.width() * 0.62f, withAlpha(p.glow, 60), withAlpha(p.glow, 0), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, fill)
        fill.shader = null
        val owned = ownsPack(p)
        // Its four globes, two by two, in the room above the text.
        val room = r.height() - 1.05f * u * k
        val gs = min((r.width() - 0.45f * u) / 2f, room / 2f)
        val gx0 = r.centerX() - gs - 0.04f * u
        val gy0 = r.top + max(0.12f * u, (room - 2 * gs - 0.08f * u) / 2f)
        bitmapPaint.alpha = if (owned) 255 else 170
        Element.active(Rules.START_ELEMENTS).take(4).forEachIndexed { i, e ->
            val gx = gx0 + (i % 2) * (gs + 0.08f * u)
            val gy = gy0 + (i / 2) * (gs + 0.08f * u)
            art.packGlobe(p, e)?.draw(c, animFrame(e.ordinal * 5), RectF(gx, gy, gx + gs, gy + gs), bitmapPaint)
        }
        bitmapPaint.alpha = 255
        fitLabel(c, s(p.nameRes), r.centerX(), r.bottom - 0.58f * u * k, ts, r.width() - 0.3f * u * k, Pal.TEXT, Paint.Align.CENTER)
        val chosen = p.id == pack.id
        when {
            chosen -> label(c, s(R.string.avatar_chosen), r.centerX(), r.bottom - 0.18f * u * k, ts, GOLD, Paint.Align.CENTER)
            owned -> label(c, s(R.string.avatar_owned), r.centerX(), r.bottom - 0.18f * u * k, ts, Pal.TEXT_DIM, Paint.Align.CENTER)
            else -> drawAmount(c, "${p.price}", r.centerX(), r.bottom - 0.17f * u * k, 0.3f * u * k, GOLD, Paint.Align.CENTER)
        }
        stroke.color = if (chosen) GOLD else withAlpha(p.glow, 120)
        stroke.strokeWidth = (if (chosen) 0.06f else 0.035f) * u
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, stroke)
    }

    /**
     * Element pack [p]'s look in [area]: its four globes in a row (animated), and under them one of its
     * walls next to a flying shot.
     */
    private fun drawPackPreview(c: Canvas, p: ElementPack, area: RectF) {
        val elements = Element.active(Rules.START_ELEMENTS)
        val gap = 0.12f * area.width() / elements.size
        val gs = min((area.width() - 0.4f * u - gap * (elements.size - 1)) / elements.size, area.height() * 0.42f)
        val gy = area.top + 0.2f * u
        var gx = area.centerX() - (gs * elements.size + gap * (elements.size - 1)) / 2f
        for (e in elements) {
            val anim = art.packGlobe(p, e)
            if (anim != null) anim.draw(c, animFrame(e.ordinal * 5), RectF(gx, gy, gx + gs, gy + gs), bitmapPaint)
            gx += gs + gap
        }
        val rowTop = gy + gs + 0.25f * u
        val ws = min(area.bottom - 0.2f * u - rowTop, area.width() * 0.3f)
        val shot = art.packShot(p, Element.FIRE)
        val shotH = ws * 0.9f
        val shotW = min(shotH * (shot?.aspect ?: 2f), area.width() - ws - 0.9f * u)
        val left = area.centerX() - (ws + 0.3f * u + shotW) / 2f
        c.drawBitmap(art.packWall(p, ws.toInt().coerceAtLeast(8)), null, RectF(left, rowTop, left + ws, rowTop + ws), bitmapPaint)
        if (shot != null) {
            val sx = left + ws + 0.3f * u
            val sy = rowTop + (ws - shotH) / 2f
            shot.draw(c, animFrame(3), RectF(sx, sy, sx + shotW, sy + shotH), bitmapPaint)
        }
    }

    /**
     * Unlocking a paid avatar or element pack: the avatar's figure on its crystal's light (or the pack's
     * globes, a wall and a flying shot), its price and the essence you have, with Cancel and Unlock.
     * Short of essence, a note says where to get more and Shop replaces Unlock.
     */
    private fun drawUnlock(c: Canvas) {
        val a = unlocking
        val p = unlockingPack
        val f = unlockingFatality
        if (a == null && p == null && f == null) return
        val price = a?.price ?: p?.price ?: f!!.price
        val glow = a?.glow ?: p?.glow ?: f!!.glow
        val w = min(width - 1.6f * u, 6.8f * u)
        val pad = 0.35f * u
        val picH = 3.8f * u
        val enough = economy.essence >= price
        val note = if (enough) emptyList() else wrap(s(R.string.not_enough_essence), 0.28f * u, w - 2 * pad)
        val h = 1.3f * u + picH + 0.25f * u + 0.6f * u + 0.45f * u + note.size * 0.38f * u + 0.35f * u + 0.85f * u + pad
        val title = if (f != null) s(R.string.unlock_fatality_fmt, s(f.nameRes)) else s(R.string.unlock_title_fmt, s(a?.nameRes ?: p!!.nameRes))
        val card = drawCard(c, w, h, title)
        val cx = card.centerX()
        val pic = RectF(card.left + pad, card.top + 1.3f * u, card.right - pad, card.top + 1.3f * u + picH)
        fill.color = withAlpha(BLACK, 90)
        c.drawRoundRect(pic, 0.25f * u, 0.25f * u, fill)
        fill.shader = RadialGradient(pic.centerX(), pic.top + picH * 0.45f, picH * 0.6f, withAlpha(glow, 90), withAlpha(glow, 0), Shader.TileMode.CLAMP)
        c.drawRoundRect(pic, 0.25f * u, 0.25f * u, fill)
        fill.shader = null
        if (a != null) {
            val src = art.opaqueBounds(a.idleRes)
            val ih = picH - 0.3f * u
            val iw = ih * src.width() / src.height()
            c.drawBitmap(art.avatarIdle(a), src, RectF(cx - iw / 2f, pic.top + 0.15f * u, cx + iw / 2f, pic.top + 0.15f * u + ih), bitmapPaint)
        } else if (p != null) {
            drawPackPreview(c, p, pic)
        } else if (f != null) {
            drawFatalityPreview(c, f, RectF(pic).apply { inset(0.15f * u, 0.15f * u) })
        }
        stroke.color = withAlpha(glow, 140)
        stroke.strokeWidth = 0.035f * u
        c.drawRoundRect(pic, 0.25f * u, 0.25f * u, stroke)
        var y = pic.bottom + 0.25f * u
        drawAmount(c, "$price", cx, y + 0.48f * u, 0.5f * u, GOLD, Paint.Align.CENTER)
        y += 0.6f * u
        drawAmount(c, s(R.string.you_have_fmt, (shownEssence + 0.5f).toInt()), cx, y + 0.34f * u, 0.28f * u, Pal.TEXT_DIM, Paint.Align.CENTER, glow = essencePulse)
        y += 0.45f * u
        note.forEachIndexed { i, line -> label(c, line, cx, y + 0.3f * u + i * 0.38f * u, 0.28f * u, Pal.TEXT, Paint.Align.CENTER) }
        val by = card.bottom - pad - 0.85f * u
        val half = (w - 2 * pad - 0.3f * u) / 2f
        val cancel = RectF(card.left + pad, by, card.left + pad + half, by + 0.85f * u)
        val go = RectF(card.right - pad - half, by, card.right - pad, by + 0.85f * u)
        drawButton(c, cancel, s(R.string.cancel), null, primary = false, small = true)
        dialogButtons["unlock_cancel"] = cancel
        drawButton(c, go, s(if (enough) R.string.unlock else R.string.shop), null, primary = true, small = true)
        dialogButtons[if (enough) "unlock" else "unlock_shop"] = go
    }

    private fun openDialog(d: Dialog) {
        dialog = d
        dialogOpenedAt = clock
    }

    /**
     * Closes the open popup: the restart question and an avatar choice opened from Options go back to
     * Options, the element pack choice to where it was opened (Options or the avatar choice); closing the
     * daily gift collects it, and closing a challenge says no.
     * The revive popup stays until you revive (Back steps out to the menu).
     */
    private fun closeDialog() {
        if (dialog == Dialog.DAILY) {
            collectGift()
            return
        }
        if (dialog == Dialog.CHALLENGE) {
            answerChallenge(false)
            return
        }
        if (dialog == Dialog.DAY) dailyIntro = false
        dialog = when {
            dialog == Dialog.LEADERBOARD && dayBoard -> Dialog.DAY
            dialog == Dialog.RESTART -> Dialog.OPTIONS
            dialog == Dialog.FORFEIT -> forfeitFrom.also { pendingForfeit = null }
            dialog == Dialog.AVATAR && avatarFromOptions -> Dialog.OPTIONS
            dialog == Dialog.PACKS -> packsFrom
            dialog == Dialog.UNLOCK -> unlockFrom
            dialog == Dialog.REVIVE -> Dialog.REVIVE
            else -> null
        }
        if (dialog != null) dialogOpenedAt = clock
    }

    private fun setLanguage(code: String) {
        language = code
        str = localized(code)
        save()
    }

    /**
     * Opens the leaderboard. While your name is still the random one, it asks you to choose first, every
     * time; Save or Cancel, the board opens after, and a skipped question leaves your random mage name,
     * never "You" (PrimeTestLab reports 12026 M-03 and 12375 M-01).
     */
    private fun openLeaderboard() {
        fun show() {
            dayBoard = false
            dialog = Dialog.LEADERBOARD
            leaderboard.open(displayName())
        }
        if (nameIsRandom) editName(R.string.leaderboard_name_title) { show() } else show()
    }

    /** Today's board, from the duel of the day's card (closing it goes back there). It asks for a name like [openLeaderboard]. */
    private fun openDayBoard() {
        fun show() {
            dayBoard = true
            openDialog(Dialog.LEADERBOARD)
            dailies.open(today(), displayName())
        }
        if (nameIsRandom) editName(R.string.leaderboard_name_title) { show() } else show()
    }

    /**
     * Your name, typed on the phone's keyboard in a small system dialog under the title [title] (the
     * question after the first win, the leaderboard's question, or just "Your name"). A counter
     * under the box shows how many of the [NAME_MAX] letters are used. The box starts with your current
     * name; Save keeps it as your chosen name, and Save with an empty box keeps the name you had. A duel
     * behind the dialog waits. [then] runs once the dialog closes, however it closes.
     */
    private fun editName(title: Int = R.string.your_name, then: (() -> Unit)? = null) {
        val counter = android.widget.TextView(context).apply {
            gravity = android.view.Gravity.END
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
            alpha = 0.6f
        }
        val input = EditText(context).apply {
            setSingleLine()
            filters = arrayOf(InputFilter.LengthFilter(NAME_MAX))
            hint = s(R.string.name_hint)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(t: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(t: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(t: android.text.Editable?) {
                    counter.text = "${t?.length ?: 0}/$NAME_MAX"
                }
            })
            setText(playerName)
            setSelection(text.length)
        }
        val box = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            val m = (0.25f * u).toInt()
            setPadding(m, m / 2, m, 0)
            addView(input)
            addView(counter)
        }
        val d = AlertDialog.Builder(context)
            .setTitle(s(title))
            .setView(box)
            .setPositiveButton(s(R.string.save)) { _, _ ->
                val typed = input.text.toString().trim().take(NAME_MAX)
                if (typed.isNotEmpty()) {
                    playerName = typed
                    if (nameIsRandom) analytics.once(Analytics.NAME_CHOSEN)
                    nameIsRandom = false
                }
                save()
                leaderboard.sync(displayName()) // the leaderboard shows the new name
                dailies.sync(displayName())
            }
            .setNegativeButton(s(R.string.cancel), null)
            .setOnDismissListener {
                naming = false
                then?.invoke()
            }
            .create()
        naming = true
        d.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
        d.show()
        input.requestFocus()
    }

    /**
     * Options: language, sound effects, duel challenges and (once the duel of the day is open) the reminder on/off,
     * your name, avatar and element pack, the privacy policy (and "Privacy choices" where ads need consent), and "Restart game" (with its own confirmation).
     * Changes apply and are saved at once.
     */
    private fun drawOptions(c: Canvas) {
        val w = min(width - 1.6f * u, 7f * u)
        val pad = 0.35f * u
        val rowH = 0.8f * u
        val avatarH = 3.6f * u
        val packH = 1.3f * u
        val creditH = 0.45f * u
        val rows = 2 + (if (pvp.configured) 1 else 0) + (if (dailyOpen) 1 else 0) // sound, duel challenges, the reminder, name
        val h = 1.25f * u + 0.45f * u + rowH + 0.35f * u + rows * (rowH + 0.3f * u) + avatarH + 0.3f * u + packH + 0.3f * u + 0.25f * u +
            rowH + 0.3f * u + rowH + 0.35f * u + rowH + creditH + pad
        val cx = width / 2f
        val cy = height / 2f
        dialogCard.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        val card = dialogCard
        fill.color = Pal.CARD
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, fill)
        stroke.color = GOLD
        stroke.strokeWidth = 0.05f * u
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, stroke)
        label(c, s(R.string.options), cx, card.top + 0.85f * u, 0.5f * u, GOLD, Paint.Align.CENTER)
        val x0 = card.left + pad
        val x1 = card.right - pad
        var y = card.top + 1.25f * u

        // Language: one button per language, the chosen one highlighted.
        label(c, s(R.string.language), x0, y + 0.3f * u, 0.28f * u, Pal.TEXT_DIM, Paint.Align.LEFT)
        y += 0.45f * u
        val gap = 0.2f * u
        val lw = (x1 - x0 - 2 * gap) / 3f
        LANGUAGES.forEachIndexed { i, (code, name) ->
            val r = RectF(x0 + i * (lw + gap), y, x0 + i * (lw + gap) + lw, y + rowH)
            drawButton(c, r, name, null, primary = code == language, small = true)
            dialogButtons["lang_$code"] = r
        }
        y += rowH + 0.35f * u

        // Sound effects, duel challenges and the reminder on/off, and your name: a label on the left, a button on the right.
        val bw = 2.6f * u
        label(c, s(R.string.sound_effects), x0, y + rowH / 2f + 0.1f * u, 0.3f * u, Pal.TEXT, Paint.Align.LEFT)
        val sound = RectF(x1 - bw, y, x1, y + rowH)
        drawButton(c, sound, s(if (soundOn) R.string.on else R.string.off), null, primary = soundOn, small = true)
        dialogButtons["sound"] = sound
        y += rowH + 0.3f * u
        if (pvp.configured) {
            label(c, s(R.string.duel_challenges), x0, y + rowH / 2f + 0.1f * u, 0.3f * u, Pal.TEXT, Paint.Align.LEFT)
            val duels = RectF(x1 - bw, y, x1, y + rowH)
            drawButton(c, duels, s(if (challengesOn) R.string.on else R.string.off), null, primary = challengesOn, small = true)
            dialogButtons["challenges"] = duels
            y += rowH + 0.3f * u
        }
        if (dailyOpen) {
            fitLabel(c, s(R.string.remind_option), x0, y + rowH / 2f + 0.1f * u, 0.3f * u, x1 - x0 - bw - 0.2f * u, Pal.TEXT, Paint.Align.LEFT)
            val reminder = RectF(x1 - bw, y, x1, y + rowH)
            drawButton(c, reminder, s(if (remind) R.string.on else R.string.off), null, primary = remind, small = true)
            dialogButtons["remind"] = reminder
            y += rowH + 0.3f * u
        }
        label(c, s(R.string.your_name), x0, y + rowH / 2f + 0.1f * u, 0.3f * u, Pal.TEXT, Paint.Align.LEFT)
        val name = RectF(x1 - bw, y, x1, y + rowH)
        drawButton(c, name, displayName(), null, primary = false, small = true)
        dialogButtons["name"] = name
        y += rowH + 0.3f * u
        // Your avatar: the full figure on a card (name below, a soft glow in its colour); a tap opens
        // "Choose your avatar".
        label(c, s(R.string.avatar), x0, y + rowH / 2f + 0.1f * u, 0.3f * u, Pal.TEXT, Paint.Align.LEFT)
        val av = RectF(x1 - bw, y, x1, y + avatarH)
        fill.color = withAlpha(BLACK, 90)
        c.drawRoundRect(av, 0.25f * u, 0.25f * u, fill)
        fill.shader = RadialGradient(av.centerX(), av.top + avatarH * 0.42f, bw * 0.65f, withAlpha(avatar.glow, 70), withAlpha(avatar.glow, 0), Shader.TileMode.CLAMP)
        c.drawRoundRect(av, 0.25f * u, 0.25f * u, fill)
        fill.shader = null
        val img = art.avatarIdle(avatar)
        val ih = avatarH - 0.7f * u
        val src = art.opaqueBounds(avatar.idleRes) // the figure, without the frame's empty room
        val iw = ih * src.width() / src.height()
        rect.set(av.centerX() - iw / 2f, av.top + 0.08f * u, av.centerX() + iw / 2f, av.top + 0.08f * u + ih)
        c.drawBitmap(img, src, rect, bitmapPaint)
        label(c, s(avatar.nameRes), av.centerX(), av.bottom - 0.25f * u, 0.3f * u, Pal.TEXT, Paint.Align.CENTER)
        stroke.color = withAlpha(GOLD, 150)
        stroke.strokeWidth = 0.04f * u
        c.drawRoundRect(av, 0.25f * u, 0.25f * u, stroke)
        dialogButtons["avatar_open"] = av
        y += avatarH + 0.3f * u
        drawPackRow(c, x0, x1, y, packH, bw)
        y += packH + 0.3f * u + 0.25f * u

        // The privacy policy (opens in the browser) and, for players asked for ads consent, "Privacy
        // choices" to change that answer: one row, split in two when both are there.
        val choices = privacyOptionsRequired()
        val policy = RectF(x0, y, if (choices) cx - gap / 2f else x1, y + rowH)
        drawButton(c, policy, s(R.string.privacy_policy), null, primary = false, small = true)
        dialogButtons["privacy_policy"] = policy
        if (choices) {
            val options = RectF(cx + gap / 2f, y, x1, y + rowH)
            drawButton(c, options, s(R.string.privacy_choices), null, primary = false, small = true)
            dialogButtons["privacy_choices"] = options
        }
        y += rowH + 0.3f * u

        val restart = RectF(x0, y, x1, y + rowH)
        drawButton(c, restart, s(R.string.restart_game), null, primary = false, small = true, danger = true)
        dialogButtons["restart_open"] = restart
        y += rowH + 0.35f * u
        val close = RectF(cx - 1.4f * u, y, cx + 1.4f * u, y + rowH)
        drawButton(c, close, s(R.string.close), null, primary = false, small = true)
        dialogButtons["close"] = close
        // The spell launch sounds are CC BY 4.0, which asks for this credit (see audio/SOUNDS.md).
        val credit = s(R.string.sound_credit)
        text.textSize = 0.22f * u
        val creditSize = 0.22f * u * min(1f, (x1 - x0) / text.measureText(credit))
        label(c, credit, cx, y + rowH + creditH * 0.75f, creditSize, Pal.TEXT_DIM, Paint.Align.CENTER)
    }

    /**
     * The "Element pack" row (in Options and in "Choose your avatar"): the label from [x0], and on the
     * right, [bw] wide and [packH] tall, a small card in the pack's colour with the four globes of the
     * pack you use and its name. A tap opens "Choose element pack".
     */
    private fun drawPackRow(c: Canvas, x0: Float, x1: Float, y: Float, packH: Float, bw: Float) {
        label(c, s(R.string.element_pack), x0, y + packH / 2f + 0.1f * u, 0.3f * u, Pal.TEXT, Paint.Align.LEFT)
        val pk = RectF(x1 - bw, y, x1, y + packH)
        fill.color = withAlpha(BLACK, 90)
        c.drawRoundRect(pk, 0.25f * u, 0.25f * u, fill)
        fill.shader = RadialGradient(pk.centerX(), pk.top + packH * 0.35f, bw * 0.6f, withAlpha(pack.glow, 70), withAlpha(pack.glow, 0), Shader.TileMode.CLAMP)
        c.drawRoundRect(pk, 0.25f * u, 0.25f * u, fill)
        fill.shader = null
        val elements = Element.active(Rules.START_ELEMENTS).take(4)
        val gg = 0.06f * u
        val gs = min((bw - 0.3f * u - gg * (elements.size - 1)) / elements.size, packH - 0.62f * u)
        var gx = pk.centerX() - (gs * elements.size + gg * (elements.size - 1)) / 2f
        for (e in elements) {
            art.packGlobe(pack, e)?.draw(c, animFrame(e.ordinal * 5), RectF(gx, pk.top + 0.12f * u, gx + gs, pk.top + 0.12f * u + gs), bitmapPaint)
            gx += gs + gg
        }
        label(c, s(pack.nameRes), pk.centerX(), pk.bottom - 0.2f * u, 0.27f * u, Pal.TEXT, Paint.Align.CENTER)
        stroke.color = withAlpha(GOLD, 150)
        stroke.strokeWidth = 0.04f * u
        c.drawRoundRect(pk, 0.25f * u, 0.25f * u, stroke)
        dialogButtons["packs_open"] = pk
    }

    /**
     * "Choose your avatar": a card per avatar in a grid of two, each with its idle pose and name: the
     * free one marked Free, the paid ones you haven't unlocked dimmed with their price. Yours is outlined
     * in gold. They come in price order: the free one, the standard ones, then premium. A tap on one you own picks it and closes the
     * popup; on a locked one it opens the unlock popup. Under the grid, the "Element pack" row opens
     * "Choose element pack" (closing that comes back here).
     */
    private fun drawAvatarPicker(c: Canvas) {
        val w = min(width - 1.2f * u, 7.6f * u)
        val pad = 0.35f * u
        val gap = 0.3f * u
        val cols = 2
        val cardW = (w - 2 * pad - (cols - 1) * gap) / cols
        val cardH = cardW * 1.45f
        val avatars = Avatars.all.sortedBy { it.price }
        val slots = avatars.size
        val rows = (slots + cols - 1) / cols
        val packH = 1.3f * u
        val h = 1.3f * u + rows * cardH + (rows - 1) * gap + 0.35f * u + packH + 0.35f * u + 0.8f * u + pad
        val cx = width / 2f
        val cy = height / 2f
        dialogCard.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        val card = dialogCard
        fill.color = Pal.CARD
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, fill)
        stroke.color = GOLD
        stroke.strokeWidth = 0.05f * u
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, stroke)
        label(c, s(R.string.choose_avatar), cx, card.top + 0.85f * u, 0.46f * u, GOLD, Paint.Align.CENTER)
        val top = card.top + 1.3f * u
        for (i in 0 until slots) {
            val col = i % cols
            val row = i / cols
            val r = RectF(card.left + pad + col * (cardW + gap), top + row * (cardH + gap), 0f, 0f)
            r.right = r.left + cardW
            r.bottom = r.top + cardH
            fill.color = withAlpha(BLACK, 90)
            c.drawRoundRect(r, 0.25f * u, 0.25f * u, fill)
            val a = avatars[i]
            // Soft light behind the figure, in the colour of its crystal.
            fill.shader = RadialGradient(r.centerX(), r.top + cardH * 0.45f, cardW * 0.6f, withAlpha(a.glow, 70), withAlpha(a.glow, 0), Shader.TileMode.CLAMP)
            c.drawRoundRect(r, 0.25f * u, 0.25f * u, fill)
            fill.shader = null
            val img = art.avatarIdle(a)
            val ih = cardH - 0.75f * u
            val src = art.opaqueBounds(a.idleRes)
            val iw = ih * src.width() / src.height()
            rect.set(r.centerX() - iw / 2f, r.top + 0.1f * u, r.centerX() + iw / 2f, r.top + 0.1f * u + ih)
            // One you haven't unlocked is dimmed, with its price in the corner (a tap opens the unlock popup).
            val owned = owns(a)
            bitmapPaint.alpha = if (owned) 255 else 150
            c.drawBitmap(img, src, rect, bitmapPaint)
            bitmapPaint.alpha = 255
            fitLabel(c, s(a.nameRes), r.centerX(), r.bottom - 0.3f * u, 0.3f * u, r.width() - 0.3f * u, Pal.TEXT, Paint.Align.CENTER)
            when {
                !a.paid -> label(c, s(R.string.avatar_free), r.right - 0.15f * u, r.top + 0.35f * u, 0.22f * u, Pal.TEXT_DIM, Paint.Align.RIGHT)
                !owned -> drawAmount(c, "${a.price}", r.right - 0.15f * u, r.top + 0.42f * u, 0.3f * u, GOLD, Paint.Align.RIGHT)
            }
            val chosen = a.id == avatar.id
            stroke.color = if (chosen) GOLD else withAlpha(WHITE, 40)
            stroke.strokeWidth = (if (chosen) 0.07f else 0.03f) * u
            c.drawRoundRect(r, 0.25f * u, 0.25f * u, stroke)
            dialogButtons["avatar_${a.id}"] = r
        }
        val py = top + rows * cardH + (rows - 1) * gap + 0.35f * u
        drawPackRow(c, card.left + pad, card.right - pad, py, packH, cardW)
        val by = py + packH + 0.35f * u
        val close = RectF(cx - 1.4f * u, by, cx + 1.4f * u, by + 0.8f * u)
        drawButton(c, close, s(R.string.close), null, primary = false, small = true)
        dialogButtons["close"] = close
    }

    /**
     * "Choose element pack" (from Options or "Choose your avatar"): a card per pack in a grid of two, as
     * in the shop: its globes, name and Chosen, Owned or price, in price order (standard before premium). A tap on
     * one you own puts it on and goes back where the picker came from; on a locked one it opens the
     * unlock popup.
     */
    private fun drawPackPicker(c: Canvas) {
        val w = min(width - 1.2f * u, 7.6f * u)
        val pad = 0.35f * u
        val gap = 0.3f * u
        val cols = 2
        val cardW = (w - 2 * pad - (cols - 1) * gap) / cols
        val cardH = cardW * 1.2f
        val packs = ElementPacks.all.sortedBy { it.price }
        val slots = packs.size
        val rows = (slots + cols - 1) / cols
        val h = 1.3f * u + rows * cardH + (rows - 1) * gap + 0.35f * u + 0.8f * u + pad
        val card = drawCard(c, w, h, s(R.string.choose_pack))
        val cx = card.centerX()
        val top = card.top + 1.3f * u
        for (i in 0 until slots) {
            val x = card.left + pad + (i % cols) * (cardW + gap)
            val y = top + (i / cols) * (cardH + gap)
            val r = RectF(x, y, x + cardW, y + cardH)
            val p = packs[i]
            drawPackCard(c, p, r, 0.3f * u)
            dialogButtons["packpick_${p.id}"] = r
        }
        val by = top + rows * cardH + (rows - 1) * gap + 0.35f * u
        val close = RectF(cx - 1.4f * u, by, cx + 1.4f * u, by + 0.8f * u)
        drawButton(c, close, s(R.string.close), null, primary = false, small = true)
        dialogButtons["close"] = close
    }

    /**
     * Fatality [f] on card [r] in the shop: its picture on its colour's light, its name, and Chosen (the
     * one "Finish him!" plays, outlined in gold), Owned or its price under it. One you don't own is
     * dimmed. [ts] is the name's text size; the rest scales with it.
     */
    private fun drawFatalityCard(c: Canvas, f: Fatality, r: RectF, ts: Float = 0.26f * u) {
        val k = ts / (0.26f * u)
        fill.color = withAlpha(BLACK, 90)
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, fill)
        fill.shader = RadialGradient(r.centerX(), r.top + r.height() * 0.42f, r.width() * 0.62f, withAlpha(f.glow, 80), withAlpha(f.glow, 0), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, fill)
        fill.shader = null
        val owned = ownsFatality(f)
        bitmapPaint.alpha = if (owned) 255 else 170
        drawFatalityPreview(c, f, RectF(r.left + 0.08f * u, r.top + 0.12f * u, r.right - 0.08f * u, r.bottom - 0.9f * u * k))
        bitmapPaint.alpha = 255
        // A long name shrinks to fit the card.
        val name = s(f.nameRes)
        text.textSize = ts
        val nameSize = ts * min(1f, (r.width() - 0.16f * u) / text.measureText(name))
        label(c, name, r.centerX(), r.bottom - 0.55f * u * k, nameSize, Pal.TEXT, Paint.Align.CENTER)
        val chosen = owned && f == defaultFatality()
        when {
            chosen -> label(c, s(R.string.avatar_chosen), r.centerX(), r.bottom - 0.17f * u * k, 0.24f * u * k, GOLD, Paint.Align.CENTER)
            owned -> label(c, s(R.string.avatar_owned), r.centerX(), r.bottom - 0.17f * u * k, 0.24f * u * k, Pal.TEXT_DIM, Paint.Align.CENTER)
            else -> drawAmount(c, "${f.price}", r.centerX(), r.bottom - 0.16f * u * k, 0.3f * u * k, GOLD, Paint.Align.CENTER)
        }
        stroke.color = if (chosen) GOLD else withAlpha(f.glow, 120)
        stroke.strokeWidth = (if (chosen) 0.06f else 0.035f) * u
        c.drawRoundRect(r, 0.25f * u, 0.25f * u, stroke)
    }

    /** Fatality [f]'s picture (an opponent caught in it), as large as fits in [area], centred. */
    private fun drawFatalityPreview(c: Canvas, f: Fatality, area: RectF) {
        val src = art.opaqueBounds(f.previewRes)
        var h = area.height()
        var w = h * src.width() / src.height()
        if (w > area.width()) { h *= area.width() / w; w = area.width() }
        val top = area.top + (area.height() - h) / 2f
        c.drawBitmap(art.image(f.previewRes), src, RectF(area.centerX() - w / 2f, top, area.centerX() + w / 2f, top + h), bitmapPaint)
    }

    /**
     * The leaderboard: rank, name and highest level of the top 10. Your row is highlighted in gold,
     * and if you're further down it follows after a gap, between your neighbours. While loading, or
     * when the server can't be reached, a short message shows instead (with Retry after an error).
     */
    private fun drawLeaderboard(c: Canvas) {
        val lb: ScoreBoard = if (dayBoard) dailies else leaderboard
        val rowH = 0.62f * u
        val ready = lb.state == Leaderboard.State.READY
        val rows = if (ready) lb.top.size + (if (lb.mine.isNotEmpty()) lb.mine.size + 1 else 0) else 0
        val bodyH = if (ready && rows > 0) 0.55f * u + rows * rowH else 1.6f * u
        val w = min(width - 1.2f * u, 7.6f * u)
        val h = 1.3f * u + bodyH + 0.35f * u + 0.8f * u + 0.35f * u
        val cx = width / 2f
        val cy = height / 2f
        dialogCard.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        val card = dialogCard
        fill.color = Pal.CARD
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, fill)
        stroke.color = GOLD
        stroke.strokeWidth = 0.05f * u
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, stroke)
        fitLabel(c, s(if (dayBoard) R.string.day_title else R.string.leaderboard), cx, card.top + 0.85f * u, 0.46f * u, w - 0.8f * u, GOLD, Paint.Align.CENTER)
        val x0 = card.left + 0.35f * u
        val x1 = card.right - 0.35f * u
        var y = card.top + 1.3f * u
        val message = when {
            lb.state == Leaderboard.State.UNAVAILABLE -> s(R.string.lb_unavailable)
            lb.state == Leaderboard.State.ERROR -> s(R.string.lb_error)
            !ready -> s(R.string.lb_loading)
            rows == 0 -> s(R.string.lb_empty)
            else -> null
        }
        if (message != null) {
            wrap(message, 0.3f * u, w - 0.8f * u).forEachIndexed { i, line ->
                label(c, line, cx, y + 0.6f * u + i * 0.42f * u, 0.3f * u, Pal.TEXT_DIM, Paint.Align.CENTER)
            }
        } else {
            // Column headings: rank, player, level.
            val rankX = x0 + 0.75f * u
            val nameX = x0 + 1.0f * u
            label(c, "#", rankX, y + 0.3f * u, 0.24f * u, Pal.TEXT_DIM, Paint.Align.RIGHT)
            label(c, s(R.string.lb_player), nameX, y + 0.3f * u, 0.24f * u, Pal.TEXT_DIM, Paint.Align.LEFT)
            label(c, s(if (dayBoard) R.string.lb_casts else R.string.lb_level), x1 - 0.1f * u, y + 0.3f * u, 0.24f * u, Pal.TEXT_DIM, Paint.Align.RIGHT)
            y += 0.55f * u
            fun row(e: com.an0obis.magicduel.net.ScoreEntry) {
                val me = e.playerId == lb.playerId
                if (me) {
                    rect.set(x0, y, x1, y + rowH - 0.06f * u)
                    fill.color = withAlpha(GOLD, 40)
                    c.drawRoundRect(rect, 0.15f * u, 0.15f * u, fill)
                }
                val col = if (me) GOLD else Pal.TEXT
                val base = y + rowH * 0.62f
                label(c, "${e.rank}", rankX, base, 0.3f * u, col, Paint.Align.RIGHT)
                text.textSize = 0.3f * u
                var name = e.name
                val value = if (dayBoard) DailyResult.of(e.score).let { "${it.casts} · ${clock(it.seconds)}" } else "${e.score}"
                val room = x1 - (if (dayBoard) 2.0f else 1.3f) * u - nameX
                while (name.length > 1 && text.measureText(name) > room) name = name.dropLast(1)
                if (name != e.name) name = name.dropLast(1) + "…"
                label(c, name, nameX, base, 0.3f * u, col, Paint.Align.LEFT)
                label(c, value, x1 - 0.1f * u, base, 0.3f * u, col, Paint.Align.RIGHT)
                y += rowH
            }
            lb.top.forEach(::row)
            if (lb.mine.isNotEmpty()) {
                label(c, "⋯", cx, y + rowH * 0.6f, 0.3f * u, Pal.TEXT_DIM, Paint.Align.CENTER)
                y += rowH
                lb.mine.forEach(::row)
            }
        }
        val by = card.bottom - 0.35f * u - 0.8f * u
        if (lb.state == Leaderboard.State.ERROR) {
            val half = (w - 0.9f * u) / 2f
            val retry = RectF(card.left + 0.3f * u, by, card.left + 0.3f * u + half, by + 0.8f * u)
            val close = RectF(card.right - 0.3f * u - half, by, card.right - 0.3f * u, by + 0.8f * u)
            drawButton(c, retry, s(R.string.lb_retry), null, primary = true, small = true)
            drawButton(c, close, s(R.string.close), null, primary = false, small = true)
            dialogButtons["lb_retry"] = retry
            dialogButtons["close"] = close
        } else {
            val close = RectF(cx - 1.4f * u, by, cx + 1.4f * u, by + 0.8f * u)
            drawButton(c, close, s(R.string.close), null, primary = false, small = true)
            dialogButtons["close"] = close
        }
    }

    private fun drawDialog(c: Canvas, d: Dialog) {
        dialogButtons.clear()
        fill.color = withAlpha(BLACK, 170)
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill)
        if (d == Dialog.OPTIONS) {
            drawOptions(c)
            return
        }
        if (d == Dialog.AVATAR) {
            drawAvatarPicker(c)
            return
        }
        if (d == Dialog.PACKS) {
            drawPackPicker(c)
            return
        }
        if (d == Dialog.LEADERBOARD) {
            drawLeaderboard(c)
            return
        }
        when (d) {
            Dialog.DAILY -> return drawDaily(c)
            Dialog.REVIVE -> return drawRevive(c)
            Dialog.SHOP -> return drawShop(c)
            Dialog.UNLOCK -> return drawUnlock(c)
            Dialog.DAY -> return drawDay(c)
            else -> Unit
        }
        val (title, message) = when (d) {
            Dialog.RESTART -> s(R.string.restart_q) to s(R.string.restart_msg)
            Dialog.SURRENDER -> s(R.string.give_up_q) to s(R.string.give_up_msg)
            Dialog.LEAVE_DAY -> s(R.string.day_leave_q) to s(if (daily?.battle?.inProgress == true) R.string.day_leave_lost_msg else R.string.day_leave_msg)
            Dialog.FORFEIT -> s(R.string.forfeit_q) to s(R.string.forfeit_msg)
            Dialog.CHALLENGE -> s(R.string.challenge_title) to s(R.string.challenge_msg_fmt, pvp.challenge?.name ?: "")
            else -> s(R.string.pvp_title) to s(R.string.pvp_msg)
        }
        val w = min(width - 1.6f * u, 7f * u)
        val lines = wrap(message, 0.32f * u, w - 0.8f * u)
        val h = 1.2f * u + lines.size * 0.46f * u + 1.6f * u
        val cx = width / 2f
        val cy = height / 2f
        dialogCard.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        val card = dialogCard
        fill.color = Pal.CARD
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, fill)
        stroke.color = GOLD
        stroke.strokeWidth = 0.05f * u
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, stroke)
        fitLabel(c, title, cx, card.top + 0.9f * u, 0.5f * u, w - 0.6f * u, GOLD, Paint.Align.CENTER)
        lines.forEachIndexed { i, s -> label(c, s, cx, card.top + 1.55f * u + i * 0.46f * u, 0.32f * u, Pal.TEXT, Paint.Align.CENTER) }
        val bTop = card.bottom - 1.1f * u
        if (d == Dialog.RESTART || d == Dialog.SURRENDER || d == Dialog.LEAVE_DAY || d == Dialog.FORFEIT) {
            val half = (w - 0.9f * u) / 2f
            val yes = RectF(card.left + 0.3f * u, bTop, card.left + 0.3f * u + half, bTop + 0.8f * u)
            val no = RectF(card.right - 0.3f * u - half, bTop, card.right - 0.3f * u, bTop + 0.8f * u)
            val (yesText, yesId, noId) = when (d) {
                Dialog.RESTART -> Triple(R.string.restart, "restart", "cancel")
                Dialog.LEAVE_DAY -> Triple(R.string.day_leave, "day_leave", "day_resume")
                Dialog.FORFEIT -> Triple(R.string.day_leave, "forfeit_yes", "forfeit_no")
                else -> Triple(R.string.give_up, "give_up", "keep")
            }
            drawButton(c, yes, s(yesText), null, primary = false, small = true, danger = true)
            drawButton(c, no, s(if (d == Dialog.RESTART) R.string.cancel else R.string.keep_fighting), null, primary = false, small = true)
            dialogButtons[yesId] = yes
            dialogButtons[noId] = no
        } else if (d == Dialog.CHALLENGE) {
            val half = (w - 0.9f * u) / 2f
            val no = RectF(card.left + 0.3f * u, bTop, card.left + 0.3f * u + half, bTop + 0.8f * u)
            val yes = RectF(card.right - 0.3f * u - half, bTop, card.right - 0.3f * u, bTop + 0.8f * u)
            // No answer counts as no: that button counts the seconds down.
            drawButton(c, no, s(R.string.no) + "  ${pvp.challengeLeft}", null, primary = false, small = true)
            drawButton(c, yes, s(R.string.yes), null, primary = true, small = true)
            dialogButtons["challenge_no"] = no
            dialogButtons["challenge_yes"] = yes
        } else {
            val ok = RectF(cx - 1.4f * u, bTop, cx + 1.4f * u, bTop + 0.8f * u)
            drawButton(c, ok, s(R.string.ok), null, primary = false, small = true)
            dialogButtons["ok"] = ok
        }
    }

    /** Where your avatar's frame is drawn, standing on [playerFoot] centred on [x]. */
    private fun avatarFrame(out: RectF, x: Float): RectF {
        val img = art.avatarIdle(avatar)
        val h = playerH * AVATAR_SCALE * avatar.scale
        val w = h * img.width / img.height
        out.set(x - w / 2f, playerFoot - h, x + w / 2f, playerFoot)
        return out
    }

    /**
     * Your avatar (Midjourney sprite). While you cast, one of its three cast animations (48 frames)
     * plays, always as long as your quickest cast (into lane 5) and ending with the throw as the shot
     * leaves; in a longer cast the figure stands still until the clip starts. Neighbouring frames are
     * blended so the motion stays smooth. A soft dark shade behind it (no
     * light) makes it and its magic stand out. Hits flash it white and shake it; on defeat it
     * plays its collapse animation and stays in the defeated pose.
     */
    private fun drawPlayerAvatar(c: Canvas) {
        val lost = battle.winner == Side.ENEMY || battle.playerDown
        // Going down, the avatar plays its collapse (over DEFEAT_ANIM_TIME, then holds the last, defeated
        // pose); if that sheet isn't decoded yet it topples backwards and fades instead.
        val defeat = if (lost) art.sheetIfReady(avatar.defeatRes) else null
        val fade = if (lost) smooth01(downTimer / 0.8f) else 0f
        val k = if (defeat == null) fade else 0f
        val p = battle.player
        val x = playerX + sin(clock * 55f) * shake[0] * 0.08f * u
        avatarFrame(playerAvatarRect, playerX).inset(playerAvatarRect.width() * 0.2f, 0f)
        val frame = avatarFrame(RectF(), x)
        val h = frame.height()
        c.save()
        if (k > 0f) c.rotate(-DEFEAT_TILT * k, frame.centerX(), frame.bottom)
        // The cast clip always lasts as long as your quickest cast and ends with the throw as the shot
        // leaves; in a longer cast the avatar stands still until the clip starts.
        // Until the clip starts (a cast longer than your quickest one) the idle loop keeps playing.
        val castSheet = if (p.isCasting && !lost) art.avatarCast(avatar, castAnim) else null
        val clipT = if (castSheet != null) castClipT(p, p.shortestCastTime) else 0f
        drawAvatarShade(c, frame, 1f - 0.6f * fade)
        avatarPaint.alpha = (255 * (1f - 0.6f * k)).toInt()
        avatarPaint.colorFilter = if (flash[0] > 0.01f) PorterDuffColorFilter(withAlpha(WHITE, (170 * flash[0]).toInt()), PorterDuff.Mode.SRC_ATOP) else null
        val anim = if (clipT > 0f) castSheet else null
        if (defeat != null) {
            drawClip(c, defeat, downTimer / DEFEAT_ANIM_TIME, frame, avatarPaint)
            lastCastAnim = null
        } else if (anim != null) {
            lastCastFrame = drawClip(c, anim, clipT, frame, avatarPaint)
            fadeIdleOver(c, clipT, avatar.idleAnimRes, art.avatarIdle(avatar), frame)
            lastCastAnim = anim
            castEndedAt = -1f
        } else {
            drawIdle(c, avatar.idleAnimRes, art.avatarIdle(avatar), frame, avatarPaint)
            // The clip ends on the throw, not in the idle pose: after the cast (or a cancel) the last
            // pose fades into the idle one over AVATAR_SETTLE_TIME.
            val last = lastCastAnim
            if (last != null) {
                if (castEndedAt < 0f) castEndedAt = clock
                val r = (clock - castEndedAt) / AVATAR_SETTLE_TIME
                if (r >= 1f || battle.winner != null) {
                    lastCastAnim = null
                } else {
                    val base = avatarPaint.alpha
                    avatarPaint.alpha = (base * (1f - smooth01(r))).toInt()
                    last.draw(c, lastCastFrame, frame, avatarPaint)
                    avatarPaint.alpha = base
                }
            }
        }
        avatarPaint.colorFilter = null
        c.restore()
    }

    /** Online, the spell you tapped glows while your tap travels to the server and back. */
    private fun drawPendingTap(c: Canvas) {
        if (pvpDuel == null) return
        val p = pvp.pending as? PvpInput.Cast ?: return
        val x0 = gridLeft + p.col * (tile + tileGap)
        val y0 = gridTop + p.row * (tile + tileGap)
        rect.set(x0, y0, x0 + tile, y0 + tile)
        rect.inset(-0.04f * u, -0.04f * u)
        stroke.color = withAlpha(GOLD, (190 + 65 * sin(clock * 18f)).toInt())
        stroke.strokeWidth = 0.08f * u
        c.drawRoundRect(rect, 0.22f * u, 0.22f * u, stroke)
    }

    // ================================================================ PvP screen, online duel overlays and result

    private fun leagueName(league: Int): String = str.getStringArray(R.array.league_names)[league.coerceIn(0, LEAGUE_ICONS.lastIndex)]

    private fun leagueIcon(league: Int): Int = LEAGUE_ICONS[league.coerceIn(0, LEAGUE_ICONS.lastIndex)]

    private fun leagueColor(league: Int): Int = LEAGUE_COLORS[league.coerceIn(0, LEAGUE_COLORS.lastIndex)]

    /**
     * The PvP screen: your league crest (glowing in its colour), league and rating, your wins, losses and
     * draws, and how far the next league is; at the bottom Play with how many opponents are online, or
     * (nobody else here) the message, Play and Invite friends, or the search with "Practise against AI"
     * and Cancel, or the connection state.
     */
    private fun drawPvpScreen(c: Canvas) {
        menuButtons.clear()
        val cx = width / 2f
        val top = safeTop.toFloat()

        // Back to the menu, top left.
        val back = RectF(0.35f * u, top + 0.35f * u, 0.35f * u + 2.3f * u, top + 0.35f * u + 0.75f * u)
        fill.color = withAlpha(Pal.CARD, 220)
        c.drawRoundRect(back, back.height() / 2f, back.height() / 2f, fill)
        stroke.color = Pal.PANEL_EDGE
        stroke.strokeWidth = 0.035f * u
        c.drawRoundRect(back, back.height() / 2f, back.height() / 2f, stroke)
        stroke.color = Pal.TEXT
        stroke.strokeWidth = 0.06f * u
        val ax = back.left + 0.42f * u
        val ay = back.centerY()
        c.drawLine(ax + 0.12f * u, ay - 0.18f * u, ax - 0.06f * u, ay, stroke)
        c.drawLine(ax - 0.06f * u, ay, ax + 0.12f * u, ay + 0.18f * u, stroke)
        label(c, s(R.string.menu), back.left + 0.7f * u, ay + 0.11f * u, 0.32f * u, Pal.TEXT, Paint.Align.LEFT)
        menuButtons["back"] = RectF(back).apply { inset(-0.2f * u, -0.2f * u) }

        val bottom = height - safeBottom.toFloat()
        val bw = min(width - 1.8f * u, 6.6f * u)
        val buttonTop = bottom - 3.3f * u
        // The crest and the texts under it fill the room above the buttons.
        val roomTop = top + 1.4f * u
        val roomBottom = buttonTop - 1.9f * u
        label(c, s(R.string.pvp_duel), cx, roomTop + 0.4f * u, 0.8f * u, GOLD, Paint.Align.CENTER)

        val me = pvp.me
        val rating = me?.rating ?: pvp.savedRating.coerceAtLeast(0)
        val league = Pvp.league(rating)
        val color = leagueColor(league)
        val textsH = 3.6f * u
        val iconSize = min(min(5f * u, width * 0.55f), roomBottom - roomTop - 1.1f * u - textsH).coerceAtLeast(2f * u)
        val iconTop = roomTop + 1.0f * u + (roomBottom - roomTop - 1.0f * u - textsH - iconSize) / 2f
        val iconCy = iconTop + iconSize / 2f + sin(clock * 1.6f) * 0.06f * u
        val halo = iconSize * (0.62f + 0.04f * sin(clock * 2.2f))
        fill.shader = RadialGradient(cx, iconCy, halo, withAlpha(color, 90), withAlpha(color, 0), Shader.TileMode.CLAMP)
        c.drawCircle(cx, iconCy, halo, fill)
        fill.shader = null
        c.drawBitmap(art.image(leagueIcon(league)), null, RectF(cx - iconSize / 2f, iconCy - iconSize / 2f, cx + iconSize / 2f, iconCy + iconSize / 2f), bitmapPaint)

        var y = iconTop + iconSize + 0.75f * u
        label(c, leagueName(league), cx, y, 0.52f * u, mix(color, WHITE, 0.25f), Paint.Align.CENTER)
        y += 1.15f * u
        label(c, "$rating", cx, y, 0.9f * u, Pal.TEXT, Paint.Align.CENTER)
        y += 0.5f * u
        label(c, s(R.string.pvp_rating), cx, y, 0.3f * u, Pal.TEXT_DIM, Paint.Align.CENTER)
        y += 0.6f * u
        if (me != null) label(c, s(R.string.pvp_record_fmt, me.wins, me.losses, me.draws), cx, y, 0.3f * u, Pal.TEXT_DIM, Paint.Align.CENTER)
        // How far the next league is: a bar from this league's floor to the next one's.
        y += 0.45f * u
        val barW = min(bw, 5f * u)
        val bar = RectF(cx - barW / 2f, y, cx + barW / 2f, y + 0.16f * u)
        if (league < Pvp.LEAGUE_FLOORS.lastIndex) {
            val floor = Pvp.LEAGUE_FLOORS[league]
            val next = Pvp.LEAGUE_FLOORS[league + 1]
            val k = ((rating - floor).toFloat() / (next - floor)).coerceIn(0f, 1f)
            fill.color = Pal.HP_BACK
            c.drawRoundRect(bar, bar.height() / 2f, bar.height() / 2f, fill)
            if (k > 0f) {
                fill.color = color
                c.drawRoundRect(RectF(bar.left, bar.top, bar.left + bar.width() * k, bar.bottom), bar.height() / 2f, bar.height() / 2f, fill)
            }
            label(c, s(R.string.pvp_next_fmt, leagueName(league + 1), next), cx, bar.bottom + 0.42f * u, 0.27f * u, Pal.TEXT_DIM, Paint.Align.CENTER)
        } else {
            label(c, s(R.string.pvp_top_league), cx, bar.bottom + 0.2f * u, 0.3f * u, color, Paint.Align.CENTER)
        }

        // The bottom: Play, the search, the message with Play and Invite friends, or the connection.
        val button = RectF(cx - bw / 2f, buttonTop, cx + bw / 2f, buttonTop + 1.25f * u)
        val second = RectF(button.left, button.bottom + 0.25f * u, button.right, button.bottom + 1.2f * u)
        val pulse = 0.6f + 0.4f * sin(clock * 4f)
        when {
            pvp.updateNeeded -> wrap(s(R.string.pvp_update), 0.34f * u, bw).forEachIndexed { i, line ->
                label(c, line, cx, button.top + 0.4f * u + i * 0.48f * u, 0.34f * u, Pal.TEXT, Paint.Align.CENTER)
            }
            !pvp.connected || pvp.others < 0 -> {
                val note = s(if (pvp.failing) R.string.pvp_offline else R.string.pvp_connecting)
                wrap(note, 0.34f * u, bw).forEachIndexed { i, line ->
                    label(c, line, cx, button.centerY() + i * 0.48f * u, 0.34f * u, Pal.TEXT_DIM, Paint.Align.CENTER, pulse)
                }
            }
            pvp.stage == PvpSession.Stage.SEARCHING -> {
                // A turning arc and the time searched, then practice for the wait and Cancel.
                val ty = button.top - 0.75f * u
                label(c, searchText(), cx, ty, 0.36f * u, Pal.TEXT, Paint.Align.CENTER)
                val r = 0.32f * u
                rect.set(cx - r, ty - 1.25f * u - r, cx + r, ty - 1.25f * u + r)
                stroke.color = color
                stroke.strokeWidth = 0.07f * u
                c.drawArc(rect, (clock * 300f) % 360f, 260f, false, stroke)
                drawButton(c, button, s(R.string.practice_start), null, primary = true, small = false)
                menuButtons["practice"] = button
                drawButton(c, second, s(R.string.cancel), null, primary = false, small = false)
                menuButtons["search_cancel"] = second
            }
            pvp.others == 0 -> {
                // Nobody else is here: the message, Play (to wait in the queue, practising) and Invite friends.
                val lines = wrap(s(R.string.pvp_alone), 0.33f * u, bw)
                lines.forEachIndexed { i, line ->
                    label(c, line, cx, button.top - 0.35f * u - (lines.size - 1 - i) * 0.46f * u, 0.33f * u, Pal.TEXT, Paint.Align.CENTER)
                }
                drawButton(c, button, s(R.string.pvp_play), null, primary = true, small = false, titleSize = 0.56f * u)
                menuButtons["play"] = button
                drawButton(c, second, s(R.string.pvp_invite), null, primary = false, small = false)
                menuButtons["invite"] = second
            }
            else -> {
                drawButton(c, button, s(R.string.pvp_play), null, primary = true, small = false, titleSize = 0.56f * u)
                menuButtons["play"] = button
                label(c, s(R.string.pvp_online_fmt, pvp.others), cx, button.bottom + 0.55f * u, 0.3f * u, Pal.TEXT_DIM, Paint.Align.CENTER)
            }
        }
        dialog?.let { drawDialog(c, it) }
    }

    /** "Searching for an opponent…  0:42", or "Connecting…" while the search is off for lack of a connection. */
    private fun searchText(): String {
        if (pvp.stage != PvpSession.Stage.SEARCHING) return s(R.string.pvp_connecting)
        val secs = ((android.os.SystemClock.elapsedRealtime() - pvp.searchSince) / 1000L).toInt()
        return s(R.string.pvp_searching) + "  %d:%02d".format(Locale.ROOT, secs / 60, secs % 60)
    }

    /**
     * Over an online duel: the result card once it's over; before that, a band across the field while
     * the duel waits (for the other player to load or come back, or for this phone to reconnect), or as
     * it takes the place of a practice duel.
     */
    private fun drawPvpOverlay(c: Canvas) {
        val r = pvp.result
        if (r != null && pvpResultT > 0f) {
            drawPvpResult(c, r)
            return
        }
        val away = pvp.opponentAwayLeft
        val note = when {
            r != null || battle.over -> return
            pvp.reconnecting -> s(R.string.pvp_reconnecting)
            away >= 0 -> s(R.string.pvp_opponent_away_fmt, away)
            !pvp.started -> s(if (foundWhilePlaying) R.string.pvp_found else R.string.pvp_waiting)
            else -> return
        }
        val cy = fieldTop + 2.5f * fu
        fill.color = withAlpha(BLACK, 170)
        c.drawRect(0f, cy - 0.65f * u, width.toFloat(), cy + 0.65f * u, fill)
        label(c, note, width / 2f, cy + 0.14f * u, 0.4f * u, Pal.TEXT, Paint.Align.CENTER, 0.7f + 0.3f * sin(clock * 4f))
    }

    /**
     * An online duel's result: your league crest, Victory / Defeated / Draw / "Duel called off", why it
     * ended, and your rating counting from before to after (with a note when your league changed). A
     * win pops in over a sunburst with confetti. A tap goes back to the PvP screen (or your ladder level).
     */
    private fun drawPvpResult(c: Canvas, r: PvpSession.Result) {
        val t = pvpResultT
        val k = smooth01(t / PVP_CARD_FADE)
        fill.color = withAlpha(BLACK, (150 * k).toInt())
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill)
        val won = r.outcome == "win"
        val (title, titleColor) = when (r.outcome) {
            "win" -> s(R.string.victory) to GOLD
            "loss" -> s(R.string.defeated) to Pal.ENEMY_HP
            "draw" -> s(R.string.pvp_draw) to Pal.TEXT
            "void" -> s(R.string.pvp_void) to Pal.TEXT_DIM
            else -> s(R.string.pvp_over) to Pal.TEXT
        }
        val other = pvp.opp?.name ?: ""
        val why = when {
            r.outcome == "void" -> s(R.string.pvp_why_void)
            r.outcome == "gone" -> s(R.string.pvp_why_you_left)
            r.reason == "time" -> s(if (r.outcome == "draw") R.string.pvp_why_time_draw else R.string.pvp_why_time)
            r.reason == "stalemate" -> s(R.string.pvp_why_stalemate)
            r.reason == "surrender" -> if (won) s(R.string.pvp_why_gave_up_fmt, other) else s(R.string.pvp_why_you_gave_up)
            r.reason == "disconnect" -> if (won) s(R.string.pvp_why_left_fmt, other) else s(R.string.pvp_why_you_left)
            else -> s(if (won) R.string.beaten_fmt else R.string.wins_fmt, other)
        }
        val leagueAfter = Pvp.league(r.after)
        val leagueBefore = Pvp.league(r.before)
        val accent = leagueColor(leagueAfter)
        val cx = width / 2f
        val cy = fieldTop + 2.5f * fu
        val icon = 2.1f * u
        val card = RectF(left + 0.6f * u, cy - 3.3f * u, right - 0.6f * u, cy + 2.9f * u)
        if (won) drawSunburst(c, cx, card.centerY(), k, accent)
        c.save()
        if (won) {
            val pop = if (t < POP_TIME) 0.7f + 0.3f * backOut(t / POP_TIME) else 1f
            c.scale(pop, pop, cx, card.centerY())
        }
        fill.color = withAlpha(Pal.CARD, (240 * k).toInt())
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, fill)
        stroke.color = withAlpha(if (won) mix(GOLD, WHITE, 0.25f + 0.25f * sin(clock * 3f)) else GOLD, (200 * k).toInt())
        stroke.strokeWidth = 0.05f * u
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, stroke)

        val iconTop = card.top + 0.3f * u
        bitmapPaint.alpha = (255 * k).toInt()
        c.drawBitmap(art.image(leagueIcon(leagueAfter)), null, RectF(cx - icon / 2f, iconTop, cx + icon / 2f, iconTop + icon), bitmapPaint)
        bitmapPaint.alpha = 255
        var y = iconTop + icon + 0.85f * u
        val titleSize = if (won) 0.8f * u * (1f + 0.04f * sin(clock * 3.2f)) else 0.8f * u
        label(c, title, cx, y, titleSize, titleColor, Paint.Align.CENTER, k)
        if (won) drawTwinkles(c, cx, y - 0.25f * u, card.width() * 0.42f, 0.55f * u, k, accent)
        y += 0.65f * u
        text.textSize = 0.34f * u
        val room = card.width() - 0.6f * u
        val whySize = 0.34f * u * min(1f, room / max(1f, text.measureText(why)))
        label(c, why, cx, y, whySize, Pal.TEXT, Paint.Align.CENTER, k)
        y += 0.75f * u
        // The rating counts up (or down) from before to after.
        val count = smooth01((t - PVP_CARD_FADE) / 1.2f)
        val shown = (r.before + (r.after - r.before) * count).toInt()
        val delta = r.after - r.before
        val deltaText = when {
            delta > 0 -> " (+$delta)"
            delta < 0 -> " ($delta)"
            else -> ""
        }
        val ratingColor = when {
            delta > 0 -> GOLD
            delta < 0 -> Pal.ENEMY_HP
            else -> Pal.TEXT_DIM
        }
        label(c, s(R.string.pvp_rating_fmt, r.before, shown) + deltaText, cx, y, 0.38f * u, ratingColor, Paint.Align.CENTER, k)
        if (leagueAfter != leagueBefore) {
            y += 0.6f * u
            val up = leagueAfter > leagueBefore
            val note = s(if (up) R.string.pvp_promoted_fmt else R.string.pvp_demoted_fmt, leagueName(leagueAfter))
            label(c, note, cx, y, 0.36f * u, if (up) mix(accent, WHITE, 0.3f) else Pal.TEXT_DIM, Paint.Align.CENTER, k * count)
        }
        if (t > PVP_CARD_FADE + TAP_DELAY) {
            label(c, s(R.string.tap_continue), cx, card.bottom - 0.35f * u, 0.3f * u, Pal.TEXT_DIM, Paint.Align.CENTER, k * (0.6f + 0.4f * sin(clock * 4f)))
        }
        c.restore()
        if (won) {
            drawConfetti(c, card, t, accent, seed = 0)
            drawConfetti(c, card, t - 0.9f, accent, seed = 1)
        }
    }

    /**
     * A practice duel's result: Victory / Defeated / Draw, that it doesn't count, the search that still
     * goes on, and "Practise again" or Leave (the PvP screen).
     */
    private fun drawPracticeResult(c: Canvas) {
        val t = pvpResultT
        if (t <= 0f) return
        val k = smooth01(t / PVP_CARD_FADE)
        fill.color = withAlpha(BLACK, (150 * k).toInt())
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill)
        val won = battle.winner == Side.PLAYER
        val cx = width / 2f
        val cy = fieldTop + 2.5f * fu
        val card = RectF(left + 0.6f * u, cy - 2.6f * u, right - 0.6f * u, cy + 2.6f * u)
        if (won) drawSunburst(c, cx, card.centerY(), k, GOLD)
        fill.color = withAlpha(Pal.CARD, (240 * k).toInt())
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, fill)
        stroke.color = withAlpha(GOLD, (200 * k).toInt())
        stroke.strokeWidth = 0.05f * u
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, stroke)
        val (title, color) = when {
            won -> s(R.string.victory) to GOLD
            battle.drawn -> s(R.string.pvp_draw) to Pal.TEXT
            else -> s(R.string.defeated) to Pal.ENEMY_HP
        }
        val room = card.width() - 0.6f * u
        label(c, title, cx, card.top + 1.05f * u, 0.8f * u, color, Paint.Align.CENTER, k)
        fitLabel(c, s(R.string.practice_note), cx, card.top + 1.7f * u, 0.34f * u, room, withAlpha(Pal.TEXT, (255 * k).toInt()), Paint.Align.CENTER)
        fitLabel(c, searchText(), cx, card.top + 2.25f * u, 0.3f * u, room, withAlpha(Pal.TEXT_DIM, (255 * k).toInt()), Paint.Align.CENTER)
        // The buttons come a moment later, so a tap meant for the duel doesn't hit one.
        if (t < PVP_CARD_FADE + DIALOG_TAP_GUARD) return
        practiceAgain.set(card.left + 0.35f * u, card.bottom - 2.55f * u, card.right - 0.35f * u, card.bottom - 1.45f * u)
        practiceLeave.set(card.left + 0.35f * u, card.bottom - 1.2f * u, card.right - 0.35f * u, card.bottom - 0.35f * u)
        drawButton(c, practiceAgain, s(R.string.practice_again), null, primary = true, small = false)
        drawButton(c, practiceLeave, s(R.string.practice_leave), null, primary = false, small = false)
    }

    private fun drawSpellGrid(c: Canvas) {
        val spells = battle.spells
        val caster = battle.player
        val locked = caster.isCasting || !battle.started || battle.winner != null || battle.playerDown
        val rr = 0.2f * u
        for (r in 0 until spells.rows) {
            val y0 = gridTop + r * (tile + tileGap)
            val cy = y0 + tile / 2f
            val bx = gridLeft - 0.36f * u
            fill.color = Pal.TILE
            c.drawCircle(bx, cy, 0.24f * u, fill)
            label(c, "${r + 1}", bx, cy + 0.1f * u, 0.28f * u, Pal.TEXT_DIM, Paint.Align.CENTER)
            for (col in 0 until spells.cols) {
                val x0 = gridLeft + col * (tile + tileGap)
                rect.set(x0, y0, x0 + tile, y0 + tile)
                if (!spells.isAvailable(r, col)) {
                    fill.color = Pal.TILE_EMPTY
                    c.drawRoundRect(rect, rr, rr, fill)
                    // The new spell is already chosen: its element symbol grows slowly during the cast
                    // and becomes a button when the cast completes (SpellsRefilled pops it in).
                    val next = spells.upcoming(r, col) ?: continue
                    if (r == tappedRow && col == tappedCol && caster.isCasting) continue // the cast button, drawn below
                    drawUpcoming(c, next, rect.centerX(), rect.centerY(), caster.castProgress)
                    continue
                }
                val element = spells[r, col]
                val pop = tilePop[r][col]
                val scale = if (pop < 1f) easeOutBack(pop) else 1f
                c.save()
                c.scale(scale, scale, rect.centerX(), rect.centerY())
                bitmapPaint.alpha = if (locked) 130 else 255
                c.drawBitmap(art.button(element, tile.toInt().coerceAtLeast(8)), null, rect, bitmapPaint)
                bitmapPaint.alpha = 255
                c.restore()
            }
        }
        // The spell being cast stays as it is in its tile while a progress ring fills around it; its
        // replacement shows only when the cast completes (no growing symbol here).
        val element = caster.castElement
        if (element != null && tappedRow >= 0) {
            val x0 = gridLeft + tappedCol * (tile + tileGap)
            val y0 = gridTop + tappedRow * (tile + tileGap)
            rect.set(x0 + 0.08f * u, y0 + 0.08f * u, x0 + tile - 0.08f * u, y0 + tile - 0.08f * u)
            art.drawCastRing(
                c, ringStyle[Side.PLAYER.ordinal], rect.centerX(), rect.centerY(), tile * CAST_RING_SIZE,
                art.color(element), caster.castProgress, clock,
            )
            bitmapPaint.alpha = 230
            c.drawBitmap(art.button(element, tile.toInt().coerceAtLeast(8)), null, rect, bitmapPaint)
            bitmapPaint.alpha = 255
        }
    }

    /**
     * A spell that is coming: just its glowing element symbol, no button, growing from a small seed
     * to most of the tile as the cast progresses ([p] 0..1).
     */
    private fun drawUpcoming(c: Canvas, e: Element, cx: Float, cy: Float, p: Float) {
        val size = tile * (0.24f + 0.62f * easeOut(p))
        bitmapPaint.alpha = (150 + 105 * p).toInt()
        art.drawSymbol(c, e, cx, cy, size, bitmapPaint)
        bitmapPaint.alpha = 255
    }

    private fun drawBolts(c: Canvas) {
        for (b in bolts) {
            val t = (b.t / BOLT_TIME).coerceIn(0f, 1f)
            val tail = max(0f, t - 0.45f)
            val hx = b.x0 + (b.x1 - b.x0) * t
            val hy = b.y0 + (b.y1 - b.y0) * t
            val tx = b.x0 + (b.x1 - b.x0) * tail
            val ty = b.y0 + (b.y1 - b.y0) * tail
            stroke.color = withAlpha(b.color, 200)
            stroke.strokeWidth = 0.14f * u
            c.drawLine(tx, ty, hx, hy, stroke)
            stroke.color = withAlpha(WHITE, 230)
            stroke.strokeWidth = 0.05f * u
            c.drawLine(tx, ty, hx, hy, stroke)
        }
    }

    /**
     * Where spark [s] is now (or [ago] seconds ago): speeding up along its curve, or (lightning)
     * zapping straight at a steady pace.
     */
    private fun sparkAt(s: Spark, out: PointF, ago: Float = 0f) {
        val t = ((s.t - ago - s.delay) / s.duration).coerceIn(0f, 1f)
        val e = if (effects.travelsAsBolt(s.element)) t else t * t
        val a = 1f - e
        out.set(
            a * a * s.x0 + 2f * a * e * s.cx + e * e * s.x1,
            a * a * s.y0 + 2f * a * e * s.cy + e * e * s.y1,
        )
    }

    /** Element particles (bursts, trails, impacts), then the magic in flight on top. */
    private fun drawSparks(c: Canvas) {
        effects.draw(c)
        for (s in sparks) {
            if (s.t < s.delay) continue
            for (i in 0 until Effects.TAIL_POINTS) {
                sparkAt(s, sparkPos, i * Effects.TAIL_STEP)
                sparkTail[i * 2] = sparkPos.x
                sparkTail[i * 2 + 1] = sparkPos.y
            }
            effects.drawTravel(c, s.element, s.x0, s.y0, sparkTail, s.t - s.delay, s.seed)
        }
    }

    private fun drawTexts(c: Canvas) {
        for (t in texts) {
            val k = t.t / t.duration
            // Stay fully visible, then fade out over the last 40 %.
            val alpha = 1f - smooth01((k - 0.6f) / 0.4f)
            label(c, t.text, t.x, t.y - 0.9f * u * k, t.size * (1f + 0.15f * (1f - k)), t.color, Paint.Align.CENTER, alpha)
        }
    }

    /**
     * The level's title card as every duel starts (a new level, a retry, a revive): the opponent's
     * figure on a soft light, "Level X" and its name. It pops in, stays through the intro (nobody casts
     * yet) and fades as the duel begins.
     */
    private fun drawBanner(c: Canvas) {
        val t = battle.time
        val intro = battle.introTime
        if (t > intro + BANNER_FADE) return
        val a = if (t < intro) smooth01(t / BANNER_POP) else 1f - (t - intro) / BANNER_FADE
        val pop = 0.9f + 0.1f * easeOut(min(1f, t / BANNER_POP))
        val cx = fieldLeft + 2.5f * fu
        val cy = fieldTop + 2.5f * fu
        val imgH = 2.5f * u
        val nightmare = nightmareLabel(battle.opponent)
        // Online: the other player's league and rating under their name (the AI of a practice duel has none).
        val online = versus
        val standing = if (online) pvp.opp?.let { leagueName(it.league) + " · " + it.rating } else null
        val h = 0.3f * u + imgH + 1.6f * u + if (nightmare != null || standing != null) 0.6f * u else 0f
        val top = cy - h / 2f
        c.save()
        c.scale(pop, pop, cx, cy)
        rect.set(left + 0.4f * u, top, right - 0.4f * u, top + h)
        fill.color = withAlpha(0xFF0B0820.toInt(), (225 * a).toInt())
        c.drawRoundRect(rect, 0.3f * u, 0.3f * u, fill)
        stroke.color = withAlpha(GOLD, (170 * a).toInt())
        stroke.strokeWidth = 0.04f * u
        c.drawRoundRect(rect, 0.3f * u, 0.3f * u, stroke)
        val foot = top + 0.3f * u + imgH
        val o = battle.opponent
        val sprite = enemyAvatar
        val glow = when {
            online -> pvpAvatar.glow
            o.kind == AvatarKind.DUMMY -> BANNER_DUMMY_GLOW
            sprite != null -> sprite.glow
            else -> mix(o.robeColor, WHITE, 0.3f)
        }
        val gy = foot - imgH * 0.45f
        fill.shader = RadialGradient(cx, gy, imgH * 0.65f, withAlpha(glow, (80 * a).toInt()), withAlpha(glow, 0), Shader.TileMode.CLAMP)
        c.drawCircle(cx, gy, imgH * 0.65f, fill)
        fill.shader = null
        when {
            // Their avatar, trimmed to the figure and mirrored to face you.
            online -> {
                val src = art.opaqueBounds(pvpAvatar.idleRes)
                val w = imgH * src.width() / src.height()
                bitmapPaint.alpha = (255 * a).toInt()
                c.save()
                c.scale(-1f, 1f, cx, 0f)
                c.drawBitmap(art.image(pvpAvatar.idleRes), src, RectF(cx - w / 2f, foot - imgH, cx + w / 2f, foot), bitmapPaint)
                c.restore()
                bitmapPaint.alpha = 255
            }
            o.kind == AvatarKind.DUMMY -> art.drawDummySprite(c, cx, foot, imgH * 0.95f, -1, 0f, 0f, a)
            sprite != null -> {
                // Trimmed to the figure (bot frames keep room for their magic).
                val src = art.opaqueBounds(sprite.idleRes)
                val w = imgH * src.width() / src.height()
                bitmapPaint.alpha = (255 * a).toInt()
                c.drawBitmap(art.image(sprite.idleRes), src, RectF(cx - w / 2f, foot - imgH, cx + w / 2f, foot), bitmapPaint)
                bitmapPaint.alpha = 255
            }
            else -> art.drawMage(c, cx, foot, imgH * 0.9f, false, o.robeColor, true, null, 0f, clock, 0f, 0f, a)
        }
        val title = when {
            practice != null -> s(R.string.practice)
            online -> s(R.string.pvp_duel)
            daily != null -> s(R.string.day_title)
            else -> s(R.string.level_fmt, level + 1)
        }
        // A long title ("Duel of the day" in another language) shrinks to fit the card.
        text.textSize = 0.7f * u
        label(c, title, cx, foot + 0.8f * u, 0.7f * u * min(1f, (rect.width() - 0.6f * u) / text.measureText(title)), GOLD, Paint.Align.CENTER, a)
        label(c, opponentName(o), cx, foot + 1.32f * u, 0.38f * u, Pal.TEXT, Paint.Align.CENTER, a)
        if (standing != null) label(c, standing, cx, foot + 1.95f * u, 0.36f * u, leagueColor(pvp.opp?.league ?: 0), Paint.Align.CENTER, a)
        if (nightmare != null) {
            // "Nightmare n" with its skulls, centred under the name.
            val size = 0.42f * u
            text.textSize = 0.4f * u
            val tw = text.measureText(nightmare)
            val sw = drawSkulls(c, o.nightmare, 0f, 0f, size, measureOnly = true)
            val x0 = cx - (sw + 0.2f * u + tw) / 2f
            drawSkulls(c, o.nightmare, x0 + sw, foot + 1.86f * u, size, a)
            label(c, nightmare, x0 + sw + 0.2f * u, foot + 2.0f * u, 0.4f * u, NIGHTMARE, Paint.Align.LEFT, a)
        }
        c.restore()
    }

    /**
     * When the end card starts fading in. Only a win ends a duel now (going down always leads to the
     * revive), so it's the same for every end card.
     */
    private fun endCardDelay(): Float = END_CARD_DELAY

    /**
     * The defeated pose shown on the end card: the beaten opponent's when you win (the dummies share
     * one), your avatar's when you lose; null for a mage without an avatar yet.
     */
    private fun endCardImage(won: Boolean): Int? = when {
        !won -> avatar.defeatedRes
        battle.opponent.kind == AvatarKind.DUMMY -> R.drawable.dummy_defeated
        else -> enemyAvatar?.defeatedRes
    }

    /**
     * The end card: Victory (and whom you beat) or Defeated (and who won), and above it the loser's
     * defeated pose, trimmed to the figure and fitted into a band END_IMAGE_H tall. A win pops in
     * with a bounce over a turning sunburst, throws two bursts of confetti and twinkles.
     */
    private fun drawEndOverlay(c: Canvas) {
        val winner = battle.winner ?: return
        val t = endTimer - endCardDelay()
        // A fatality starting fades the card out.
        val leave = if (fatality != null) smooth01((clock - fatalityAt) / 0.3f) else 0f
        val k = smooth01(t / 0.5f) * (1f - leave)
        if (k <= 0f) return
        fill.color = withAlpha(BLACK, (150 * k).toInt())
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill)
        val won = winner == Side.PLAYER
        val image = endCardImage(won)
        val cx = width / 2f
        val cy = fieldTop + 2.5f * fu
        val imageBottom = cy - 1.2f * u
        val top = if (image != null) imageBottom - (END_IMAGE_H + 0.25f) * u else cy - 1.6f * u
        // A win you can finish has two rows of buttons (big "Finish him!", then Continue and "Choose fatality"), so its card is taller.
        val finishable = won && canFinish()
        val card = RectF(left + 0.6f * u, top, right - 0.6f * u, cy + (if (finishable) 1.73f + FINISH_BUTTON_H else 1.6f) * u)
        val accent = enemyAvatar?.glow ?: GOLD
        if (won) drawSunburst(c, cx, card.centerY(), k, accent)

        c.save()
        if (won) {
            // Pops in from 70% with a little overshoot.
            val pop = if (t < POP_TIME) 0.7f + 0.3f * backOut(t / POP_TIME) else 1f
            c.scale(pop, pop, cx, card.centerY())
        }
        fill.color = withAlpha(Pal.CARD, (240 * k).toInt())
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, fill)
        stroke.color = withAlpha(if (won) mix(GOLD, WHITE, 0.25f + 0.25f * sin(clock * 3f)) else GOLD, (200 * k).toInt())
        stroke.strokeWidth = 0.05f * u
        c.drawRoundRect(card, 0.35f * u, 0.35f * u, stroke)
        if (image != null) {
            val src = art.opaqueBounds(image)
            val maxW = card.width() - 1f * u
            var h = END_IMAGE_H * u
            var w = h * src.width() / src.height()
            if (w > maxW) { h *= maxW / w; w = maxW }
            val dst = RectF(cx - w / 2f, imageBottom - h, cx + w / 2f, imageBottom)
            avatarPaint.alpha = (255 * k).toInt()
            avatarPaint.colorFilter = null
            c.drawBitmap(art.image(image), src, dst, avatarPaint)
            avatarPaint.alpha = 255
        }
        if (won) {
            // "Victory!" breathes gently, with stars twinkling around it.
            val titleSize = 0.8f * u * (1f + 0.04f * sin(clock * 3.2f))
            label(c, s(R.string.victory), cx, cy - 0.45f * u, titleSize, GOLD, Paint.Align.CENTER, k)
            drawTwinkles(c, cx, cy - 0.7f * u, card.width() * 0.42f, 0.55f * u, k, accent)
        } else {
            label(c, s(R.string.defeated), cx, cy - 0.45f * u, 0.8f * u, Pal.ENEMY_HP, Paint.Align.CENTER, k)
        }
        // Whom you beat (or who beat you); long titles shrink to fit the card.
        val subtitle = daily?.result?.text() ?: (s(if (won) R.string.beaten_fmt else R.string.wins_fmt, opponentName(battle.opponent)) +
            (nightmareLabel(battle.opponent)?.let { " · $it" } ?: ""))
        text.textSize = 0.36f * u
        val room = card.width() - 0.6f * u
        val subWidth = text.measureText(subtitle)
        val subSize = if (subWidth > room) 0.36f * u * room / subWidth else 0.36f * u
        label(c, subtitle, cx, cy + 0.35f * u, subSize, Pal.TEXT, Paint.Align.CENTER, k)
        if (endTimer > endCardDelay() + TAP_DELAY && fatality == null) {
            if (finishable) {
                // A big "Finish him!" across the card (your fatality's name under it); under it, two small
                // buttons: go on, or choose another fatality.
                val x0 = card.left + 0.35f * u
                val x1 = card.right - 0.35f * u
                val by = cy + 0.65f * u
                endFinish.set(x0, by, x1, by + FINISH_BUTTON_H * u)
                val sy = endFinish.bottom + 0.18f * u
                val half = (x1 - x0 - 0.25f * u) / 2f
                endSkip.set(x0, sy, x0 + half, sy + 0.6f * u)
                endChoose.set(x1 - half, sy, x1, sy + 0.6f * u)
                drawButton(c, endFinish, finishLabel(), defaultFatality()?.let { s(it.nameRes) }, primary = true, small = false, danger = true, titleSize = 0.62f * u)
                drawButton(c, endSkip, s(if (freeSkips() > 0) R.string.skip_free else R.string.skip), null, primary = false, small = true)
                drawButton(c, endChoose, s(R.string.choose_fatality_btn), null, primary = false, small = true)
            } else {
                label(c, s(R.string.tap_continue), cx, cy + 1.05f * u, 0.3f * u, Pal.TEXT_DIM, Paint.Align.CENTER, k * (0.6f + 0.4f * sin(clock * 4f)))
            }
        }
        c.restore()
        if (won) {
            drawConfetti(c, card, t, accent, seed = 0)
            drawConfetti(c, card, t - 0.9f, accent, seed = 1)
        }
    }

    // ================================================================ fatality

    /** Whether this win offers "Finish him!": only over a beaten mage with its avatar (not the training dummies). */
    private fun canFinish(): Boolean = battle.winner == Side.PLAYER && battle.opponent.kind == AvatarKind.MAGE && enemyAvatar != null

    /** "Finish him!" or "Finish her!". */
    private fun finishLabel(): String = s(if (enemyAvatar?.female == true) R.string.finish_her else R.string.finish_him)

    /** "Skip (watch ad)": an interstitial ad, then the next duel (at once if no ad is ready). */
    private fun skipTapped() {
        if (skipping) return
        skipping = true
        val show = showInterstitial
        if (freeSkips() > 0) {
            // One of your first FREE_SKIPS: no ad.
            skipsUsed++
            save()
            nextBattle()
        } else if (show == null) {
            nextBattle()
        } else {
            show { post { if (skipping && battle.winner != null) nextBattle() } }
        }
    }

    /** How many of your first FREE_SKIPS skips (no ad) are left. */
    private fun freeSkips(): Int = (FREE_SKIPS - skipsUsed).coerceAtLeast(0)

    /**
     * "Finish him!": plays your fatality (the last one you picked or bought) straight away; with none of
     * your own the shop opens, where they're sold. "Choose fatality" under it picks another.
     */
    private fun finishTapped() {
        val f = defaultFatality()
        if (f == null) openShop(ShopTab.FATALITIES) else startFatality(f)
    }

    /** Starts fatality [f] on the opponent you just beat (the next duel waits until it has played). */
    private fun startFatality(f: Fatality) {
        val a = enemyAvatar ?: return
        fatality = f
        fatalityAt = clock
        fatalityCue = 0
        enemyFrame(fatalityFrom, enemyX, a)
        avatarFrame(fatalityPlayerFrom, playerX)
        fatalityStage(fatalityEnemy, fatalityPlayer)
        endSkip.setEmpty()
        endFinish.setEmpty()
        endChoose.setEmpty()
        // Decode its clips and effect now: they're needed in a second or two.
        a.fatalityClips[SCARED_CLIP]?.let { art.prepareSheet(it, Avatars.FATALITY_ROWS) }
        f.ending.clip?.let { a.fatalityClips[it] }?.let { art.prepareSheet(it, Avatars.FATALITY_ROWS) }
        f.effect?.sheetRes?.let { art.prepareSheet(it, Avatars.FATALITY_ROWS) }

        art.prepareAvatarCast(avatar, castAnim)
    }

    /** The fatality's sounds and buzz, each once: the shot leaving your hand, then the hit. */
    private fun stepFatality() {
        val f = fatality ?: return
        val t = clock - fatalityAt
        if (fatalityCue < 1 && t >= FATALITY_IMPACT - FATALITY_FLY) {
            fatalityCue = 1
            sounds.play(
                when (f.effect) {
                    Effect.FLAMES -> Sounds.Fx.LAUNCH_FIRE
                    Effect.LIGHTNING -> Sounds.Fx.LAUNCH_LIGHTNING
                    Effect.ROCKS -> Sounds.Fx.LAUNCH_EARTH
                    Effect.WATER -> Sounds.Fx.LAUNCH_WATER
                    Effect.FLOWERS, Effect.SHEEP, null -> Sounds.Fx.LAUNCH
                },
            )
        }
        if (fatalityCue < 2 && t >= FATALITY_IMPACT) {
            fatalityCue = 2
            sounds.play(
                when (f.effect) {
                    Effect.FLAMES -> Sounds.Fx.HIT_FIRE
                    Effect.LIGHTNING -> Sounds.Fx.HIT_AIR
                    Effect.ROCKS -> Sounds.Fx.WALL_BREAK
                    Effect.WATER -> Sounds.Fx.HIT_WATER
                    Effect.FLOWERS -> Sounds.Fx.REFRESH
                    Effect.SHEEP, null -> Sounds.Fx.POP
                },
            )
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    /**
     * Where the two stand in the fatality: the beaten opponent large and a little right of the middle,
     * your avatar on the left, both on one ground line, as tall as the screen's width lets them be side by side.
     */
    private fun fatalityStage(enemyOut: RectF, playerOut: RectF) {
        val eAspect = fatalityFrom.width() / fatalityFrom.height()
        val pAspect = fatalityPlayerFrom.width() / fatalityPlayerFrom.height()
        val eScale = enemyAvatar?.scale ?: 1f
        val pScale = avatar.scale
        val s = min(height * 0.4f, width * 1.04f / (pAspect * pScale + eAspect * eScale))
        val foot = height * 0.64f
        val eh = s * eScale
        val ew = eh * eAspect
        val eRight = min(width - 0.02f * width, width * 0.5f + ew * 0.85f)
        enemyOut.set(eRight - ew, foot - eh, eRight, foot)
        val ph = s * pScale
        val pw = ph * pAspect
        playerOut.set(0.01f * width, foot - ph, 0.01f * width + pw, foot)
    }

    /**
     * The fatality, over the won duel: the screen darkens, the beaten opponent zooms in a little right
     * of the middle and your avatar steps in on the left. The opponent looks up terrified while you cast;
     * your shot flies (the fatality's element, or a spell orb), and as it lands the fatality's effect plays
     * in front of the opponent and the opponent meets its ending (its own Midjourney clips, or drawn in
     * code). The remains fade away (the sheep and the spared opponent stay). Then a tap goes on.
     */
    private fun drawFatality(c: Canvas) {
        val f = fatality ?: return
        val a = enemyAvatar ?: return
        val t = clock - fatalityAt
        val z = smooth01(t / FATALITY_ZOOM)
        fill.color = withAlpha(BLACK, (235 * z).toInt())
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill)
        val enemy = lerpRect(fatalityFrom, fatalityEnemy, z, RectF())
        val player = lerpRect(fatalityPlayerFrom, fatalityPlayer, z, RectF())
        val fig = figureIn(a.defeatedRes, enemy)
        val bt = ((t - FATALITY_IMPACT) / FATALITY_ENDING).coerceIn(0f, 1f)
        val landed = t >= FATALITY_IMPACT

        // The fatality's light on the ground under the opponent, strongest at the hit.
        if (landed) {
            val heat = sin(PI.toFloat() * min(1f, bt * 1.25f)).coerceAtLeast(0f)
            val r = enemy.width() * 0.9f
            fill.shader = RadialGradient(fig.centerX(), fig.bottom - fig.height() * 0.3f, r, withAlpha(f.glow, (110 * heat).toInt()), withAlpha(f.glow, 0), Shader.TileMode.CLAMP)
            c.drawCircle(fig.centerX(), fig.bottom - fig.height() * 0.3f, r, fill)
            fill.shader = null
        }

        drawFatalityOpponent(c, f, a, enemy, t, bt)
        drawFatalityEffect(c, f, enemy, fig, t)
        drawFatalityCaster(c, player, t)

        // The shot: from your staff to the opponent's chest.
        val fly = (t - FATALITY_IMPACT + FATALITY_FLY) / FATALITY_FLY
        if (fly in 0f..1f) {
            val sx = player.left + avatar.tipX * player.width()
            val sy = player.top + avatar.tipY * player.height()
            val tx = fig.centerX()
            val ty = fig.top + fig.height() * 0.45f
            val k = fly * fly * (3f - 2f * fly)
            val x = sx + (tx - sx) * k
            val y = sy + (ty - sy) * k
            val shot = f.shot
            if (shot != null) {
                c.save()
                c.scale(FATALITY_SHOT_SCALE, FATALITY_SHOT_SCALE, x, y)
                drawShot(c, shot, x, y, tx - sx, ty - sy, 0)
                c.restore()
            } else {
                drawSpellOrb(c, x, y, tx - sx, ty - sy, f.glow)
            }
        }
        // The hit: a flash in the fatality's colour where it lands.
        val flash = 1f - (t - FATALITY_IMPACT) / 0.4f
        if (landed && flash > 0f) {
            val cx = fig.centerX()
            val cy = fig.top + fig.height() * 0.45f
            val r = enemy.width() * (0.35f + 0.4f * (1f - flash))
            fill.shader = RadialGradient(cx, cy, r, intArrayOf(withAlpha(mix(f.glow, WHITE, 0.75f), (230 * flash).toInt()), withAlpha(f.glow, (160 * flash).toInt()), withAlpha(f.glow, 0)), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, r, fill)
            fill.shader = null
        }

        if (t > FATALITY_DONE) {
            val k = smooth01((t - FATALITY_DONE) / 0.4f)
            label(c, s(R.string.tap_continue), width / 2f, height * 0.8f, 0.34f * u, Pal.TEXT_DIM, Paint.Align.CENTER, k * (0.6f + 0.4f * sin(clock * 4f)))
        }
    }

    /**
     * The beaten opponent in the fatality [f]: its defeated pose while it zooms in, then its scared clip
     * until the shot lands, then its ending clip; either drawn in code where it has no clip. The ending's
     * last frame, the remains, fades out over FATALITY_FADE unless the fatality keeps them.
     */
    private fun drawFatalityOpponent(c: Canvas, f: Fatality, a: EnemyAvatar, dst: RectF, t: Float, bt: Float) {
        val gone = if (f.keepsRemains) 0f else smooth01((t - FATALITY_IMPACT - FATALITY_ENDING) / FATALITY_FADE)
        if (gone >= 1f) return
        avatarPaint.colorFilter = null
        avatarPaint.alpha = (255 * (1f - gone)).toInt()
        when {
            t < FATALITY_ZOOM -> c.drawBitmap(art.image(a.defeatedRes), null, dst, avatarPaint)
            t < FATALITY_IMPACT -> {
                val st = (t - FATALITY_ZOOM) / FATALITY_SCARED
                val clip = a.fatalityClips[SCARED_CLIP]?.let { art.sheetIfReady(it, Avatars.FATALITY_ROWS) }
                if (clip != null) drawClip(c, clip, st, dst, avatarPaint) else drawCodeScared(c, a.defeatedRes, dst, st)
            }
            else -> {
                val clip = f.ending.clip?.let { a.fatalityClips[it] }?.let { art.sheetIfReady(it, Avatars.FATALITY_ROWS) }
                if (clip != null) {
                    // The ending starts a little later than the scared clip ends (its getting-up is cut):
                    // the scared clip's last frame fades into it.
                    val scared = a.fatalityClips[SCARED_CLIP]?.let { art.sheetIfReady(it, Avatars.FATALITY_ROWS) }
                    val blend = smooth01((t - FATALITY_IMPACT) / FATALITY_BLEND)
                    val base = avatarPaint.alpha
                    if (scared != null && blend < 1f) {
                        avatarPaint.alpha = (base * (1f - blend)).toInt()
                        scared.draw(c, scared.count - 1, dst, avatarPaint)
                        avatarPaint.alpha = (base * blend).toInt()
                    }
                    drawClip(c, clip, bt, dst, avatarPaint)
                    avatarPaint.alpha = base
                } else {
                    when (f.ending) {
                        Ending.DUST -> drawCodeDust(c, a.defeatedRes, dst, bt)
                        Ending.EXPLODE -> drawCodeExplode(c, a.defeatedRes, dst, bt)
                        Ending.BURROW -> drawCodeBurrow(c, a.defeatedRes, dst, bt)
                        Ending.HAPPY -> drawCodeHappy(c, a.defeatedRes, dst, bt)
                        Ending.SHEEP -> drawVanish(c, a.defeatedRes, dst, bt)
                    }
                }
            }
        }
        avatarPaint.alpha = 255
    }

    /**
     * Fatality [f]'s effect in front of the opponent, from the moment the shot lands: its clip drawn over
     * the opponent's frame [enemy] ([Effect.scale] times it, from the ground up, centred on the figure
     * [fig]). A loop fades in, plays and fades out after FATALITY_EFFECT seconds (the flames rise from the
     * ground as they start); a one-shot clip (the flowers, the sheep's puff) plays once and holds its last frame.
     */
    private fun drawFatalityEffect(c: Canvas, f: Fatality, enemy: RectF, fig: RectF, t: Float) {
        val e = f.effect ?: return
        val et = t - FATALITY_IMPACT + 0.05f
        if (et < 0f) return
        val out = if (e.oneShot) 1f else 1f - smooth01((et - FATALITY_EFFECT) / 0.5f)
        if (out <= 0f) return
        val sheet = art.sheetIfReady(e.sheetRes, Avatars.FATALITY_ROWS) ?: return
        val h = enemy.height() * e.scale
        val w = h * sheet.aspect
        val bottom = enemy.bottom
        val dst = RectF(fig.centerX() - w / 2f, bottom - h, fig.centerX() + w / 2f, bottom)
        val rises = e == Effect.FLAMES
        val fadeIn = if (e.oneShot) 1f else smooth01(et / 0.25f)
        bitmapPaint.alpha = (255 * out * (if (rises) 1f else fadeIn)).toInt()
        c.save()
        if (rises) c.clipRect(dst.left - w, bottom - h * smooth01(et / 0.35f), dst.right + w, bottom + h)
        if (e.oneShot) drawClip(c, sheet, et / e.playTime, dst, bitmapPaint) else drawLoop(c, sheet, et / e.playTime, dst, bitmapPaint)
        c.restore()
        bitmapPaint.alpha = 255
    }

    /** A looping clip at [phase] (whole loops; the fraction is how far in), neighbouring frames blended. */
    private fun drawLoop(c: Canvas, anim: Art.Anim, phase: Float, dst: RectF, paint: Paint) {
        val pos = (phase - kotlin.math.floor(phase)) * anim.count
        val f = pos.toInt()
        anim.draw(c, f, dst, paint)
        val blend = pos - f
        if (blend > 0.05f) {
            val base = paint.alpha
            paint.alpha = (base * blend).toInt()
            anim.draw(c, f + 1, dst, paint) // wraps around to the first frame
            paint.alpha = base
        }
    }

    /**
     * Your avatar in the fatality: idle as it steps in and while the opponent cowers, then its cast clip
     * (the one prepared for your next cast) ending on the throw as the shot leaves, then back to idle.
     */
    private fun drawFatalityCaster(c: Canvas, dst: RectF, t: Float) {
        avatarPaint.colorFilter = null
        avatarPaint.alpha = 255
        val castStart = FATALITY_IMPACT - FATALITY_FLY - FATALITY_CAST
        val clipT = (t - castStart) / FATALITY_CAST
        val cast = art.avatarCast(avatar, castAnim)
        when {
            cast == null || clipT <= 0f -> drawIdle(c, avatar.idleAnimRes, art.avatarIdle(avatar), dst, avatarPaint)
            clipT < 1f -> {
                drawClip(c, cast, clipT, dst, avatarPaint)
                fadeIdleOver(c, clipT, avatar.idleAnimRes, art.avatarIdle(avatar), dst)
            }
            else -> {
                // After the throw the last pose fades into the idle one.
                drawIdle(c, avatar.idleAnimRes, art.avatarIdle(avatar), dst, avatarPaint)
                val r = (t - castStart - FATALITY_CAST) / AVATAR_SETTLE_TIME
                if (r < 1f) {
                    avatarPaint.alpha = (255 * (1f - smooth01(r))).toInt()
                    cast.draw(c, cast.count - 1, dst, avatarPaint)
                    avatarPaint.alpha = 255
                }
            }
        }
    }

    /** The scared look drawn in code: the defeated pose trembling and cowering a little. [st] runs 0 to 1. */
    private fun drawCodeScared(c: Canvas, image: Int, dst: RectF, st: Float) {
        val fear = smooth01(st / 0.15f)
        val shake = sin(clock * 70f) * 0.03f * u * fear
        c.save()
        c.translate(shake, 0f)
        c.scale(1f, 1f - 0.04f * fear, dst.centerX(), dst.bottom)
        c.drawBitmap(art.image(image), null, dst, avatarPaint)
        c.restore()
    }

    /**
     * Turning to dust, drawn in code: the figure greys like stone, then shatters from the head down into
     * grey shards that fly out and fall. [bt] runs 0 to 1.
     */
    private fun drawCodeDust(c: Canvas, image: Int, dst: RectF, bt: Float) {
        val fig = figureIn(image, dst)
        val base = avatarPaint.alpha / 255f
        val stone = smooth01(bt / 0.35f)
        val crumble = smooth01((bt - 0.35f) / 0.5f)
        val cut = fig.top + fig.height() * 1.05f * crumble
        if (cut < fig.bottom) {
            c.save()
            c.clipRect(dst.left - dst.width(), cut, dst.right + dst.width(), dst.bottom + dst.height())
            avatarPaint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1f - stone) })
            c.drawBitmap(art.image(image), null, dst, avatarPaint)
            avatarPaint.colorFilter = null
            c.restore()
        }
        for (i in 0 until 30) {
            val start = 0.35f + 0.5f * hash01(i, 120)
            val life = (bt - start) / 0.4f
            if (life !in 0f..1f) continue
            val x0 = fig.left + fig.width() * hash01(i, 121)
            val y0 = fig.top + fig.height() * (start - 0.35f) / 0.5f
            val vx = (hash01(i, 122) - 0.5f) * fig.width() * 0.8f
            val x = x0 + vx * life
            val y = y0 - fig.height() * 0.15f * life + fig.height() * 0.6f * life * life
            val r = (0.05f + 0.06f * hash01(i, 123)) * u
            fill.color = withAlpha(if (i % 3 == 0) 0xFF9A9A9A.toInt() else 0xFF6E6E70.toInt(), (240 * (1f - life * life) * base).toInt())
            c.save()
            c.rotate(life * 360f * (hash01(i, 124) - 0.5f), x, y)
            c.drawRect(x - r, y - r * 0.7f, x + r, y + r * 0.7f, fill)
            c.restore()
        }
    }

    /**
     * Bursting apart, drawn in code: the figure swells and reddens, then bursts into a splatter of red
     * drops flying out and falling, with a red mist that fades. [bt] runs 0 to 1.
     */
    private fun drawCodeExplode(c: Canvas, image: Int, dst: RectF, bt: Float) {
        val fig = figureIn(image, dst)
        val base = avatarPaint.alpha / 255f
        val red = 0xFFD8434A.toInt()
        val pop = 0.32f
        if (bt < pop) {
            val k = bt / pop
            val m = (255 * (1f - 0.35f * k)).toInt()
            avatarPaint.colorFilter = android.graphics.LightingColorFilter(android.graphics.Color.rgb(255, m, m), android.graphics.Color.rgb((80 * k).toInt(), 0, 0))
            c.save()
            c.translate(sin(clock * 80f) * 0.05f * u * k, 0f)
            c.scale(1f + 0.08f * k, 1f + 0.08f * k, fig.centerX(), fig.bottom)
            c.drawBitmap(art.image(image), null, dst, avatarPaint)
            c.restore()
            avatarPaint.colorFilter = null
            return
        }
        val life = (bt - pop) / (1f - pop)
        // The mist: soft red puffs that spread and fade.
        for (i in 0 until 8) {
            val a = i * (2f * PI.toFloat() / 8f) + hash01(i, 130)
            val d = fig.width() * 0.45f * smooth01(life / 0.4f)
            val x = fig.centerX() + cos(a) * d
            val y = fig.centerY() + sin(a) * d * 0.7f + fig.height() * 0.2f * life
            fill.color = withAlpha(0xFFE07A80.toInt(), (150 * (1f - life) * base).toInt())
            c.drawCircle(x, y, fig.width() * (0.18f + 0.12f * life), fill)
        }
        // The drops: thrown out, then falling.
        for (i in 0 until 34) {
            val a = (hash01(i, 131) * 2f - 1f) * PI.toFloat()
            val v = fig.width() * (0.5f + 0.9f * hash01(i, 132))
            val x = fig.centerX() + cos(a) * v * life
            val y = fig.centerY() + sin(a) * v * life * 0.8f + fig.height() * 1.2f * life * life
            if (y > fig.bottom + 0.1f * u) continue
            fill.color = withAlpha(if (i % 4 == 0) 0xFF8E1E28.toInt() else red, (255 * (1f - life * 0.6f) * base).toInt())
            c.drawCircle(x, y, (0.05f + 0.07f * hash01(i, 133)) * u * (1f - 0.4f * life), fill)
        }
    }

    /**
     * Sinking into the ground, drawn in code: a dark pool opens under the figure, the figure sinks into
     * it (cut off at the ground line) with a splash of dark drops, and the pool closes. [bt] runs 0 to 1.
     */
    private fun drawCodeBurrow(c: Canvas, image: Int, dst: RectF, bt: Float) {
        val fig = figureIn(image, dst)
        val base = avatarPaint.alpha / 255f
        val dark = 0xFF1E2A2E.toInt()
        val open = smooth01(bt / 0.25f) * (1f - smooth01((bt - 0.8f) / 0.2f))
        val pw = fig.width() * 1.3f * open
        if (pw > 0f) {
            fill.color = withAlpha(dark, (230 * base).toInt())
            c.drawOval(RectF(fig.centerX() - pw / 2f, fig.bottom - 0.14f * u, fig.centerX() + pw / 2f, fig.bottom + 0.14f * u), fill)
            stroke.strokeWidth = 0.04f * u
            stroke.color = withAlpha(0xFF4C6066.toInt(), (200 * base).toInt())
            c.drawOval(RectF(fig.centerX() - pw / 2f, fig.bottom - 0.14f * u, fig.centerX() + pw / 2f, fig.bottom + 0.14f * u), stroke)
        }
        val sink = smooth01((bt - 0.2f) / 0.55f)
        if (sink < 1f) {
            c.save()
            c.clipRect(dst.left - dst.width(), dst.top - dst.height(), dst.right + dst.width(), fig.bottom)
            c.translate(sin(clock * 40f) * 0.03f * u * (1f - sink), fig.height() * 1.05f * sink * sink)
            c.drawBitmap(art.image(image), null, dst, avatarPaint)
            c.restore()
        }
        val splash = (bt - 0.62f) / 0.3f
        if (splash in 0f..1f) {
            for (i in 0 until 14) {
                val a = PI.toFloat() * (0.15f + 0.7f * hash01(i, 140))
                val v = fig.width() * (0.3f + 0.4f * hash01(i, 141))
                val x = fig.centerX() - cos(a) * v * splash
                val y = fig.bottom - sin(a) * v * splash * 1.6f + fig.height() * 0.9f * splash * splash
                fill.color = withAlpha(0xFF3A4C52.toInt(), (230 * (1f - splash) * base).toInt())
                c.drawCircle(x, y, (0.05f + 0.04f * hash01(i, 142)) * u, fill)
            }
        }
    }

    /**
     * Spared, drawn in code: a warm golden light, the figure glowing and bobbing up with joy, little
     * sparkles of happiness rising around it; it stays. [bt] runs 0 to 1.
     */
    private fun drawCodeHappy(c: Canvas, image: Int, dst: RectF, bt: Float) {
        val fig = figureIn(image, dst)
        val base = avatarPaint.alpha / 255f
        val gold = 0xFFFFD36A.toInt()
        val calm = smooth01(bt / 0.4f)
        val r = fig.height() * 0.75f
        fill.shader = RadialGradient(fig.centerX(), fig.centerY(), r, withAlpha(gold, (110 * calm * base).toInt()), withAlpha(gold, 0), Shader.TileMode.CLAMP)
        c.drawCircle(fig.centerX(), fig.centerY(), r, fill)
        fill.shader = null
        val warm = calm * (0.8f + 0.2f * sin(clock * 2.5f))
        val hop = kotlin.math.abs(sin(clock * 6f)) * 0.08f * u * calm * (1f - smooth01((bt - 0.7f) / 0.3f))
        avatarPaint.colorFilter = android.graphics.LightingColorFilter(WHITE, android.graphics.Color.rgb((60 * warm).toInt(), (45 * warm).toInt(), (10 * warm).toInt()))
        c.save()
        c.translate(0f, -hop)
        c.drawBitmap(art.image(image), null, dst, avatarPaint)
        c.restore()
        avatarPaint.colorFilter = null
        for (i in 0 until 14) {
            val ph = (clock * (0.35f + 0.2f * hash01(i, 150)) + hash01(i, 151)) % 1f
            val x = fig.left + fig.width() * (0.05f + 0.9f * hash01(i, 152)) + sin(ph * 7f + i) * 0.12f * u
            val y = fig.bottom - fig.height() * 1.1f * ph
            fill.color = withAlpha(if (i % 2 == 0) gold else 0xFFFF8AD8.toInt(), (220 * (1f - ph) * calm * base).toInt())
            c.drawCircle(x, y, (0.04f + 0.03f * hash01(i, 153)) * u, fill)
        }
    }

    /** The figure's own extent inside [dst] when image [image] is drawn there (its opaque part). */
    private fun figureIn(image: Int, dst: RectF): RectF {
        val bmp = art.image(image)
        val ob = art.opaqueBounds(image)
        return RectF(
            dst.left + dst.width() * ob.left / bmp.width, dst.top + dst.height() * ob.top / bmp.height,
            dst.left + dst.width() * ob.right / bmp.width, dst.top + dst.height() * ob.bottom / bmp.height,
        )
    }

    /** The polymorph's shot: a glowing orb of colour [color] with a trail of sparkles, heading ([dx], [dy]). */
    private fun drawSpellOrb(c: Canvas, x: Float, y: Float, dx: Float, dy: Float, color: Int) {
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val ux = dx / len
        val uy = dy / len
        val r = 0.42f * u
        for (i in 1..6) {
            val back = i * 0.22f * u
            val jitter = (hash01(i, (clock * 20f).toInt()) - 0.5f) * 0.2f * u
            fill.color = withAlpha(mix(color, WHITE, 0.4f), 200 - i * 28)
            c.drawCircle(x - ux * back - uy * jitter, y - uy * back + ux * jitter, r * (0.35f - i * 0.04f), fill)
        }
        fill.shader = RadialGradient(x, y, r * 1.6f, intArrayOf(withAlpha(WHITE, 240), withAlpha(color, 220), withAlpha(color, 0)), floatArrayOf(0f, 0.4f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r * 1.6f, fill)
        fill.shader = null
    }

    /**
     * The polymorph's ending: the opponent fades out as the effect's puff of pink smoke swallows it (the
     * sheep that is left is the effect's). [bt] runs 0 to 1.
     */
    private fun drawVanish(c: Canvas, image: Int, dst: RectF, bt: Float) {
        val left = 1f - smooth01((bt - 0.04f) / 0.12f)
        if (left <= 0f) return
        val base = avatarPaint.alpha
        avatarPaint.alpha = (base * left).toInt()
        c.drawBitmap(art.image(image), null, dst, avatarPaint)
        avatarPaint.alpha = base
    }

    /** [out] set to the rectangle [k] of the way from [a] to [b]. */
    private fun lerpRect(a: RectF, b: RectF, k: Float, out: RectF): RectF {
        out.set(a.left + (b.left - a.left) * k, a.top + (b.top - a.top) * k, a.right + (b.right - a.right) * k, a.bottom + (b.bottom - a.bottom) * k)
        return out
    }

    /** Ease-out with a small overshoot past 1 (the victory card's pop). */
    private fun backOut(x: Float): Float {
        val p = x.coerceIn(0f, 1f) - 1f
        return 1f + p * p * (2.7f * p + 1.7f)
    }

    /** A cheap, repeatable random number in 0..1 for piece [i], property [j]. */
    private fun hash01(i: Int, j: Int): Float {
        var h = i * 374761393 + j * 668265263
        h = (h xor (h ushr 13)) * 1274126177
        return ((h xor (h ushr 16)) and 0xFFFFFF) / 16777216f
    }

    /** Soft rays, gold and the enemy's colour in turn, turning slowly behind the victory card. */
    private fun drawSunburst(c: Canvas, x: Float, y: Float, k: Float, accent: Int) {
        val radius = max(width, height).toFloat()
        val spin = clock * 12f
        for (i in 0 until SUN_RAYS) {
            val a0 = Math.toRadians((spin + i * 360f / SUN_RAYS).toDouble())
            val a1 = a0 + Math.toRadians(360.0 / SUN_RAYS * 0.45)
            path.reset()
            path.moveTo(x, y)
            path.lineTo(x + radius * cos(a0).toFloat(), y + radius * sin(a0).toFloat())
            path.lineTo(x + radius * cos(a1).toFloat(), y + radius * sin(a1).toFloat())
            path.close()
            fill.color = withAlpha(if (i % 2 == 0) GOLD else accent, (34 * k).toInt())
            c.drawPath(path, fill)
        }
    }

    /** Four-pointed stars twinkling in and out in a band around the title. */
    private fun drawTwinkles(c: Canvas, x: Float, y: Float, halfW: Float, halfH: Float, k: Float, accent: Int) {
        for (i in 0 until TWINKLES) {
            val phase = (clock * (0.7f + 0.5f * hash01(i, 7)) + hash01(i, 8)) % 1f
            val glow = sin(phase * PI.toFloat())
            if (glow <= 0.05f) continue
            val sx = x + (hash01(i, 9) * 2f - 1f) * halfW
            val sy = y + (hash01(i, 10) * 2f - 1f) * halfH
            val r = (0.08f + 0.1f * hash01(i, 11)) * u * glow
            fill.color = withAlpha(if (i % 3 == 0) accent else WHITE, (230 * k * glow).toInt())
            path.reset()
            path.moveTo(sx, sy - r * 2f)
            path.quadTo(sx, sy, sx + r * 2f, sy)
            path.quadTo(sx, sy, sx, sy + r * 2f)
            path.quadTo(sx, sy, sx - r * 2f, sy)
            path.quadTo(sx, sy, sx, sy - r * 2f)
            c.drawPath(path, fill)
        }
    }

    /**
     * One burst of confetti [t] seconds old, thrown up from the victory card's top corners: each piece
     * flies out, slows, flutters down under gravity and spins (its flip shows as a narrowing).
     */
    private fun drawConfetti(c: Canvas, card: RectF, t: Float, accent: Int, seed: Int) {
        if (t <= 0f || t > 4.5f) return
        val fade = 1f - smooth01((t - 3.5f) / 1f)
        for (n in 0 until CONFETTI) {
            val i = n + seed * CONFETTI
            val out = if (n % 2 == 0) 1f else -1f
            val x0 = if (out > 0f) card.left + 0.4f * u else card.right - 0.4f * u
            val y0 = card.top + 0.2f * u
            val vx = out * (0.5f + 5.5f * hash01(i, 1)) * u
            val vy = -(6f + 7f * hash01(i, 2)) * u
            val e = (1f - exp(-CONFETTI_DRAG * t)) / CONFETTI_DRAG
            val sway = sin(t * (3f + 3f * hash01(i, 3)) + 6.28f * hash01(i, 4)) * 0.35f * u
            val px = x0 + vx * e + sway
            val py = y0 + vy * e + 2.25f * u * t * t + 2.2f * u * t
            if (py > height + u) continue
            val size = (0.1f + 0.08f * hash01(i, 5)) * u
            val spin = (hash01(i, 6) * 720f - 360f) * t + 360f * hash01(i, 12)
            val flip = abs(cos(t * (4f + 5f * hash01(i, 13)) + 3f * hash01(i, 14)))
            fill.color = withAlpha(CONFETTI_COLORS.getOrElse(i % 6) { accent }, (255 * fade).toInt())
            c.save()
            c.translate(px, py)
            c.rotate(spin)
            c.scale(1f, 0.25f + 0.75f * flip)
            if (n % 5 == 0) c.drawCircle(0f, 0f, size * 0.55f, fill)
            else c.drawRect(-size, -size * 0.5f, size, size * 0.5f, fill)
            c.restore()
        }
    }

    private companion object {
        const val KEY_LEVEL = "level"
        const val KEY_TUTORIAL_DONE = "tutorialDone"
        const val KEY_WALL_TUTORIAL_DONE = "wallTutorialDone"
        const val KEY_REFRESH_TUTORIAL_DONE = "refreshTutorialDone"
        const val KEY_PLAYED = "played"
        const val KEY_LANGUAGE = "language"
        const val KEY_SOUND = "sound"
        const val KEY_CHALLENGES = "duelChallenges"
        const val KEY_NAME = "playerName"
        const val KEY_AVATAR = "avatar"
        const val KEY_NAME_ASKED = "nameAsked"
        const val KEY_NAME_RANDOM = "nameRandom"
        const val KEY_ESSENCE = "essence"
        const val KEY_PURCHASES = "grantedPurchases"
        const val KEY_LAST_CLAIM_DAY = "lastClaimDay"
        const val KEY_STREAK_DAY = "streakDay"
        const val KEY_LAST_DUEL_DAY = "lastDuelDay"
        const val KEY_DAILY_INTRO = "dailyOffered"
        const val KEY_REMIND = "remind"
        const val KEY_OWNED_AVATARS = "ownedAvatars"
        const val KEY_OWNED_PACKS = "ownedPacks"
        const val KEY_OWNED_FATALITIES = "ownedFatalities"
        const val KEY_FATALITY = "fatality"
        const val KEY_SKIPS_USED = "skipsUsed"
        const val KEY_REVIVE_DAY = "reviveDay"
        const val KEY_REVIVES_USED = "revivesUsed"
        const val KEY_DAILY_LOST_DAY = "dailyLostDay"
        const val KEY_RATING_ASKS = "ratingAsks"
        const val KEY_RATING_DAY = "ratingDay"

        /** How long after a win that matters Play's stars card is asked for (the next screen is up by then). */
        const val RATING_DELAY_MS = 900L

        /** Set while the app is in the background with a bot duel on ("ladder", "daily"); still set at a cold start, it counts as lost. */
        const val KEY_DUEL_LEFT = "duelLeft"
        const val DUEL_LEFT_LADDER = "ladder"
        const val DUEL_LEFT_DAILY = "daily:"

        /** How many times a player can skip a fatality for free (no ad) before "Skip (watch ad)". */
        const val FREE_SKIPS = 10
        const val KEY_PACK = "elementPack"

        /** How much of a daily opponent's height the menu's small portrait shows. */
        const val HEAD_SHARE = 0.36f

        /** Essence: the crystal's glow, its lit and its shaded side. */
        val ESSENCE = 0xFF6FE8FF.toInt()
        val ESSENCE_LIGHT = 0xFFA6F5FF.toInt()
        val ESSENCE_DARK = 0xFF5B5BE6.toInt()

        /** The essence packs in the shop. */
        val SHOP_PACKS = intArrayOf(10, 30, 100)

        /** The counter's crystal flares for this long when essence is added. */
        const val ESSENCE_PULSE_TIME = 1.2f

        /** After your collapse has played, the revive popup opens this much later. */
        const val REVIVE_OFFER_DELAY = 0.3f

        /** The revive plays in its popup over this long, then holds the standing pose a moment. */
        const val REVIVE_ANIM_TIME = 3f
        const val REVIVE_HOLD = 0.45f

        /** The level's title card pops in over this long and fades out over this long after the intro. */
        const val BANNER_POP = 0.25f
        const val BANNER_FADE = 0.5f

        /** The light behind the training dummies on the title card. */
        val BANNER_DUMMY_GLOW = 0xFFE0B46A.toInt()

        /** Languages in Options: code and name in that language. */
        val LANGUAGES = listOf("en" to "English", "ru" to "Русский", "es" to "Español")

        /** Longest player name. */
        const val NAME_MAX = 14

        /** The privacy policy (server/src/main/resources/privacy.html, the same page as on the Play listing). */
        const val PRIVACY_URL = "https://scores.preferansmaster.com/privacy"

        /** Volume of the main menu buttons' click (Options buttons use 0.8). */
        const val MENU_CLICK_VOLUME = 0.3f

        /** The glyph ring around a spell being cast, as a multiple of its button's size. */
        const val CAST_RING_SIZE = 1.45f

        /** Height of the band above the field that holds the wall buttons, in layout units. */
        const val WALL_BAND = 1.1f

        /** Size of a wall button, in layout units. */
        const val WALL_BUTTON = 0.78f

        /** Room kept for the × on a tutorial hint, in layout units. */
        const val HINT_CLOSE = 0.45f

        /** The tutorial's pointing hand: its length in layout units, and how long it takes to appear. */
        const val HAND_SIZE = 1.4f
        const val HAND_FADE = 0.3f

        /** A wall on the field, as a share of the field cell (globes are 0.9). */
        const val WALL_TILE = 0.94f

        /** A new wall grows in over this long; each wall above the lowest one starts a little later. */
        const val WALL_RISE_TIME = 0.32f
        const val WALL_RISE_STAGGER = 0.07f

        /**
         * A broken wall's shatter clip plays over this long, growing to (1 + this) times the wall's size
         * as its shards fly out past the cell.
         */
        const val WALL_BREAK_TIME = 0.7f
        const val WALL_BREAK_GROW = 0.6f

        /** A wall button fades to disabled (or back) over this long when its column's top cell fills (or frees up). */
        const val WALL_BUTTON_DISABLED_ALPHA = 110
        const val WALL_BUTTON_FADE = 0.25f

        /**
         * Walls' colour: the blue-violet light of the crystal walls, shared by the wall button, its cast
         * ring, the column glow, a wall's flash as it rises and the ring when it shatters.
         */
        val WALL_COLOR = 0xFF7F8CFF.toInt()

        /** Refresh all's colour: its button ring and your afterglow. */
        val REFRESH_COLOR = 0xFFFFE08A.toInt()

        /** How long the Refresh all button takes to fade in or out (seconds). */
        const val REFRESH_FADE = 0.2f

        /** The Refresh all button's size, in layout units. */
        const val REFRESH_BUTTON = 0.81f

        /** How far (layout units) the Refresh all button sits below the level title's centre line. */
        const val REFRESH_DROP = 0.1f

        /** The gap (layout units) between the Refresh all button and the level title on its right. */
        const val REFRESH_GAP = 0.3f
        const val QUEUE_SHIFT_TIME = 0.35f
        const val DIALOG_TAP_GUARD = 0.4f

        /** The counter of the globes that must go until the field is cleared: its size (layout units), how solid it is at rest while many are left, and how long it lights up after a change (seconds). */
        const val CLEAR_COUNT_SIZE = 0.52f
        const val CLEAR_COUNT_ALPHA = 0.5f
        const val CLEAR_COUNT_POP_TIME = 0.7f

        /** Its colours, each with the number it stands for, and how fast it runs through them (numbers a second). */
        val CLEAR_COUNT_COLORS = listOf(10f to 0xFFB4B0C4.toInt(), 7f to 0xFF4FC36A.toInt(), 4f to 0xFFF2CF4A.toInt(), 1f to 0xFFC8161D.toInt())
        const val CLEAR_COUNT_SHADE_SPEED = 14f

        /** How many pieces of magic fly at the mage whose opponent cleared the field, if no globe was left to fly. */
        const val CLEAR_SPARKS = 12

        /** The duel of the day opens at this level (as shown). */
        const val DAILY_LEVEL = 4

        /** Other players can challenge you from this level (as shown) on, and how long a challenge ignores taps. */
        const val CHALLENGE_LEVEL = 5
        const val CHALLENGE_TAP_GUARD = 0.8f
        const val CANCEL_FADE_IN = 0.15f

        /** Training dummy sprite height relative to the enemy avatar height, and its hit animation speed. */
        const val DUMMY_SPRITE_SCALE = 1.15f
        const val DUMMY_HIT_FPS = 20f

        /** Size of the duel's Menu button and level label (1 = original design). */
        const val MENU_SCALE = 1.2f

        /** Gap between the level label and the Menu button, in field cells. */
        const val MENU_LABEL_GAP = 0.5f
        const val STAR_COUNT = 70
        const val BOLT_TIME = 0.22f

        /** How long air (and lightning) magic takes to zap from a burst globe to its target. */
        const val ZAP_TIME = 0.14f

        /** [storeShots]: how much slower time runs, and for how many game seconds after a shot or a match. */
        const val STORE_SLOW = 0.04f
        const val STORE_SLOW_SHOT = 0.6f
        const val STORE_SLOW_MATCH = 2f

        /** After the end card starts fading in, how long until a tap continues. */
        const val TAP_DELAY = 0.8f

        /** When the end card starts fading in after a win (after a loss it waits for your avatar's collapse). */
        const val END_CARD_DELAY = 0.7f
        // The victory card's celebration (see drawEndOverlay).
        const val POP_TIME = 0.45f
        const val SUN_RAYS = 16
        const val TWINKLES = 14
        const val CONFETTI = 60
        const val CONFETTI_DRAG = 1.6f
        // Gold, white, mint, pink, sky blue; the sixth slot is the beaten enemy's own colour.
        val CONFETTI_COLORS = intArrayOf(GOLD, WHITE, 0xFF39D3B0.toInt(), 0xFFFF7EB6.toInt(), 0xFF8FB8FF.toInt())

        /** How long your avatar's defeat animation plays before it holds the defeated pose. */
        const val DEFEAT_ANIM_TIME = 2f

        /** How long a beaten bot takes to sink into its defeated pose. */
        const val ENEMY_DEFEAT_FADE = 0.6f

        /** A bot sprite's height, as a multiple of [enemyH]. */
        const val ENEMY_AVATAR_SCALE = 1.05f

        /** The other player's avatar frame in an online duel, as a multiple of [enemyH] (the frame has room for magic). */
        const val PVP_OPPONENT_SCALE = 1.2f

        /** A duel found during practice waits this long (ms) with "Opponent found!" before this phone is ready. */
        const val FOUND_NOTE_MS = 2000L

        /** An online duel's result card fades in over this long (seconds). */
        const val PVP_CARD_FADE = 0.5f

        /** The result card shows after this long (seconds) even if this phone's copy of the duel hasn't ended. */
        const val PVP_RESULT_WAIT = 3f

        /** An online duel's clock turns red for its last this many seconds. */
        const val PVP_HURRY_TIME = 30f

        /** The leagues' crests (art/leagues/) and colours, Bronze to Diamond (PVP.md). */
        val LEAGUE_ICONS = intArrayOf(
            R.drawable.league_bronze, R.drawable.league_silver, R.drawable.league_gold,
            R.drawable.league_platinum, R.drawable.league_diamond,
        )
        val LEAGUE_COLORS = intArrayOf(
            0xFFD9925A.toInt(), 0xFFC8D2E2.toInt(), 0xFFFFCF4A.toInt(), 0xFF8EE6DC.toInt(), 0xFF9AD6FF.toInt(),
        )

        /** The Nightmare label's colour, and how many skulls show side by side before it's one and "×n". */
        val NIGHTMARE = 0xFFE5485D.toInt()
        const val MAX_SKULLS = 5

        /** How much taller (in layout units) the opponent may grow on a tall screen (see layoutFor). */
        const val ENEMY_GROW_MAX = 1.0f

        /** The longest a bot's cast animation plays, in seconds (its slow casts start with it standing still). */
        const val BOT_CAST_ANIM_MAX = 4f

        /** Height of the defeated pose on the end card, in layout units. */
        const val END_IMAGE_H = 2.1f

        const val DEFEAT_TILT = 32f

        /** Your avatar's frame height, as a multiple of [playerH] (the frame has room for the cast's magic). */
        const val AVATAR_SCALE = 1.2f

        /** After a cast, your avatar settles from its last pose (the throw) back into its idle pose over this long. */
        const val AVATAR_SETTLE_TIME = 0.4f

        /**
         * The fatality's timeline, in seconds from "Finish him!": the zoom in; the opponent's scared clip
         * (FATALITY_SCARED), during which your cast clip (FATALITY_CAST) ends with the throw and the shot
         * flies (FATALITY_FLY) to land at FATALITY_IMPACT; the effect (about FATALITY_EFFECT) and the ending
         * clip (FATALITY_ENDING); the remains fading. After FATALITY_DONE a tap goes on.
         */
        const val FATALITY_ZOOM = 0.8f
        const val FATALITY_SCARED = 2.0f
        const val FATALITY_CAST = 1.6f
        const val FATALITY_FLY = 0.35f
        const val FATALITY_IMPACT = FATALITY_ZOOM + FATALITY_SCARED
        const val FATALITY_EFFECT = 2.4f
        const val FATALITY_ENDING = 2.8f
        const val FATALITY_FADE = 0.8f

        /** How long the scared clip's last frame takes to fade into the ending clip. */
        const val FATALITY_BLEND = 0.3f
        const val FATALITY_DONE = FATALITY_IMPACT + FATALITY_ENDING + FATALITY_FADE

        /** The key of an opponent's scared clip in [EnemyAvatar.fatalityClips]. */
        const val SCARED_CLIP = "scared"

        /** Height of the victory card's big "Finish him!" button, in layout units. */
        const val FINISH_BUTTON_H = 1.35f

        /** The fatality's fireball, this many times a shot's size in the duel. */
        const val FATALITY_SHOT_SCALE = 2.2f
        /** How dark the shade behind a duel avatar is at its middle (0 to 255). */
        const val AVATAR_SHADE_ALPHA = 170

        /** The share of a cast clip over which the idle loop fades out as the clip begins (about 0.2 s). */
        const val CLIP_IDLE_FADE = 0.06f

        /** Height of a flying projectile image, in field cells. */
        const val SHOT_HEIGHT = 1.35f

        /** Where the comet's head centre is in its image, in image heights in from the right (tools/art/anim-sheets.ps1 HeadInset). */
        const val SHOT_HEAD_INSET = 0.75f

        /** Comets shed element particles at this share of the match-magic trail rate (see shedFromShots). */
        const val SHED_RATE = 0.6f

        /** Lightning arcs a second flickering around each air (and lightning) comet. */
        const val CRACKLE_RATE = 9f

        /** Wind streaks a second peeling off each air comet. */
        const val WIND_RATE = 18f

        /** Comet loops play faster than the globes' loops, so their tails stream and crackle. */
        const val COMET_FPS = 16f

        /** How long a Midjourney hit burst plays on a mage (16 frames). */
        const val HIT_TIME = 0.75f

        /** A new shot fades in over this time (seconds) at the start of its lane. */
        const val SHOT_FADE_IN = 0.05f

        /** Playback speed of the Midjourney loops: 24 frames at 10 fps ≈ a 2.4 s cycle. */
        const val ANIM_FPS = 10f

        /**
         * Size of a field cell in layout units [u]: the field is 25% larger than the 5 units it used
         * to be, while the mages, panels and spell grid keep their size. Globes and comets scale with it.
         */
        const val FIELD_SCALE = Rules.FIELD_CELL_UNITS

        /**
         * Width of each side flight zone in layout units. Shots fly from 0.5 units inside the screen
         * edge to half a field cell before the field: Rules.FLIGHT_CELLS field cells. The whole width,
         * 5 field cells plus both zones, stays 9.75 units as before the field grew (1.75 + 6.25 + 1.75).
         */
        const val FLIGHT_ZONE = 0.5f + FIELD_SCALE * (Rules.FLIGHT_CELLS + 0.5f)
    }
}
