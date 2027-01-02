# Arcane Duel: Clash of Elements — current rules (v0.1)

A match-3 duel for Android (Kotlin, portrait). All numbers live in
`app/src/main/java/com/an0obis/magicduel/game/Rules.kt` and the opponent ladder in `Opponents.kt`.

## Screen
- Enemy (top right) with HP bar and, for mages, its visible spell order.
- Shared 5×5 field in the middle, with 5 flight lanes on each side. Field cells are 1.25 layout units
  (`Rules.FIELD_CELL_UNITS`), so the field is 6.25 units wide and each side lane 1.75; the whole width
  is 9.75 units, and the mages, panels and spell grid are sized in layout units.
- You (bottom left) with HP bar, and the 5×3 spell grid (bottom right). Grid row N fires into lane N.
- Every duel (a new level, a retry, a revive) opens with a title card over the field for 1.6 s, while
  nobody can cast yet: the opponent's figure, **Level X** and the opponent's name. It pops in and fades
  as the duel begins.

## Casting
- Tap a spell: your mage casts it (animated). You can't cast again until it finishes. Casting takes
  longer for the top lanes: your base 2.7 s plus the lane's time (lane 1: 6.84 s, lane 2: 5.58 s,
  lane 3: 4.32 s, lane 4: 3.045 s, lane 5: 1.785 s, `Rules.LANE_TIME`) minus the short flight
  (0.09 s): 9.45 s, 8.19 s, 6.93 s, 5.65 s and 4.39 s (`Rules.castTime`). **Your casts are 20% quicker**
  (`Rules.PLAYER_CAST_SCALE`): 7.56 s into lane 1, 6.55 s, 5.54 s, 4.52 s and 3.51 s into lane 5.
  The bots' take 6.5% less than those times (`Rules.BOT_CAST_SCALE`), on the first levels less still (see Opponents), and
  those of the duel of the day 10% longer than that (`Rules.DAILY_CAST_SCALE`).
  Lane 1 takes 5.06 s longer than lane 5 at full time: 50% more than the original 3.37 s, around the same middle lane.
- While a mage casts, its target lane lights up with a **countdown**: the seconds until the shot reaches
  the field, a small quiet number at the bottom of the lane strip (no border or animation). The bot's
  lanes show one too.
- The tapped spell's whole row and column (7 spells) dissolve. The tapped button stays as it is, inside a
  ring of magic glyphs that lights up as the cast progresses (three styles, taking turns; the bot's
  next spell gets one too), and is replaced the moment the cast completes. The other new spells are chosen at once and appear
  as small element symbols that grow during the cast; they become usable buttons when the cast completes.
- While casting, a **Cancel cast** button appears above your mage, one second after the cast started
  (`Rules.CANCEL_DELAY`: no cancelling on a reflex; a tap there before that does nothing). Cancelling fires
  nothing and brings the dissolved spells back unchanged, so you can pick again straight away. The
  button disappears when the cast is fired or cancelled. This goes for every cast: spells, walls and
  Refresh all.
- **Refresh all** (from level 2, with the wall buttons): a stone button in the wall buttons' style (two
  pale silver arrows circling a dark void on a round disc, no title) between your HP bar (shorter from
  level 2 to make room) and the level title. Tapping it starts a cast as long as your quickest spell
  (lane 5, about 3.5 s) that takes your casting slot: all 15 spells dissolve and their replacements
  grow in the grid as with a spell's row and column, and when it completes every spell is replaced (nothing is
  fired). It can be cancelled like any cast; the replacements are chosen the first time, so a refresh
  cast again after a cancel brings exactly the same new spells. After a cancel the button hides for one
  second (`Rules.REFRESH_REST`). It is greyed while you cast something else.
- The shot appears at the left edge of its lane and flies to the field at 6.75 layout units a second
  (`Rules.SHOT_SCREEN_SPEED`, 5.4 field cells a second), the same speed it then slides through its
  row. The flight is 0.625 units (half a field cell), about 0.09 s in every lane; sliding all the way
  across an empty row takes about 0.93 s. From the tap to the shot reaching the field takes exactly as
  long as the cast time plus the lane's time above.

## Impact
- The shot enters its row (from the left for you, from the right for the enemy) and keeps sliding,
  pushing every globe ahead of it until they are packed against the far edge.
  It freezes into a crystal globe only where it stops. In an empty row it reaches the far edge.
  Example, you fire X into `· · W · E` → `· · X W E`.
- Your shot into a full row → **backfire**: the shot flies back and hits you (10 damage).
- A bot's shot into a full row still pushes: every globe moves one cell toward you, the bot's shot freezes
  at the right edge, and the globe pushed off your edge flies at you (10 damage, `PUSH_OUT_DAMAGE`).
  Bots never backfire.
- Gravity: globes fall into empty cells below. A shot that stops above an empty cell first freezes into its
  globe in place (0.8 s, `Rules.FREEZE_TIME`) and only then falls, so it never drops in comet form; a shot
  that stops on top of something lets the field settle straight away.
- 3+ equal elements in a row or column explode. Every globe of the same element connected to an
  exploding one through shared sides explodes with it (and so on, through the whole connected group).
  A 2×2 square alone does not explode, but it does if it touches an exploding line of its element.
- Damage goes to the opponent of whoever fired the shot that started it:
  5 per exploded globe, times the step of the chain reaction — the first explosion ×1,
  the second (triggered by falling globes) ×2, the third ×3, and so on.
  Example: 4 globes then 3 globes = 4×5×1 + 3×5×2 = 20 + 30 = 50.
- **Clearing the field**: if explosions leave **5 globes or fewer** (`Rules.FEW_GLOBES`; walls don't count), whoever fired the shot that
  started them hits the other side for **30 more** (`Rules.CLEAR_DAMAGE`): "Field cleared!", the last globes burst and fly at the
  mage (or, if none is left, magic of all elements), and walls that are left shatter. The bot's shots can do it to you too. 0.9 s later
  a whole new field falls in, as at the start of a duel (1 to 3 globes in each column, at least 8 in all, `Rules.REFILL_GLOBES`) and
  again without a line ready to explode; in the duel of the day the new fields are fixed too. If the hit ends the duel, nothing falls
  in. Only explosions do it, and no level starts with fewer than 8 globes. **Two numbers above the field**, the same on both sides of the wall
  buttons, count how many globes must still go (`Battle.globesToClear`): gray and half see-through at 10 and more, then green (7), yellow
  (4) and at last a solid dark red (1), lighting up when they change. This goes for level 2 and up and the duel of the day
  (`Battle.clearHits`), not for the tutorial of level 1, nor for online and practice duels: there the field stays
  as it is, since the server, Android and iPhone would all need the rule at once (`Pvp.PROTOCOL`).
- Impacts are resolved one at a time; a shot that arrives while the field is moving waits at the edge.

## Walls
- Three **wall buttons** sit above the field, over the middle columns 2–4 (`Rules.WALL_COLUMNS`); the edge
  columns 1 and 5 can't be walled, by you or the bot. Tapping one casts walls: a long cast
  (1.25× the caster's slowest spell, `Rules.WALL_CAST_FACTOR`: about 9.45 s for you, longer than any spell)
  that takes your one casting slot like a spell and can be cancelled the same way. The spell grid isn't
  touched. While it's cast, the button sits in a glyph ring and the column glows, with a **countdown**
  at its top like the lanes': the seconds until the walls rise (yours and the bot's).
- A wall button is **disabled (grey and faded) while the cell right below it** (the column's top cell) holds a wall or a
  globe, or while the bot is casting walls into that same column (its glyph ring shows around the
  button), and lights up again when it can be used. Walls are locked on level 1 (the tutorial dummy):
  they unlock on level 2, which teaches them.
- When the cast completes (as soon as the field is still), a wall of arcane crystal bricks rises in **every empty cell of
  that column**. Walls fall like globes when the cells below them empty, and globes rest on them.
- A shot that reaches a wall itself **breaks it and takes its cell**, going no further:
  `· · ▓ G G` + X → `· · X G G`. If there are globes in front of the wall, the wall holds like the field
  edge and the globes are packed against it: `· G ▓ · ·` + X → `X G ▓ · ·`.
- If the stretch in front of the wall is already full, the shot **pushes anyway and breaks the first wall**,
  yours and the bot's alike: the globes in front of it move one cell, the front one into the wall's cell,
  and the shot takes the entry cell. Example from the left: `F W ▓ · ·` + X → `X F W · ·`; from the right:
  `E A ▓ W F` + X → `E A W F X`. Only a full row **without** a wall still bounces your shot back at you (10
  damage), or, for a bot's shot, pushes a globe out at you.
- An explosion **breaks the walls right next to it**: left, right, above and below (not diagonally).
  Whatever stood on a broken wall then falls.
- A broken wall shatters on screen: its crystal bricks crumble into shards that fly out past the cell
  (a 0.7 s clip), with a blue ring and its own sound: a heavy glass crash and an icy shatter.
- Walls don't count for lines of 3: a wall between two globes breaks the line.
- Bots conjure walls too: about one in five of a mage's planned moves is a wall in a random middle column
  (`Rules.BOT_WALL_CHANCE`), shown in its queue as a wall button marked with the column (↓3). The same
  rule holds for bots: if that column's top cell is taken when its turn comes, it picks a free column
  instead (or casts a shot if every column is blocked). If the column fills up while the bot is still
  casting its wall (with your walls, say), it drops that cast at once and goes straight on to its next
  move.

## Menu and tutorial
- **The very first time**, the game opens straight into the tutorial duel (level 1): no menu, name question or
  daily gift before it. **Menu** is one tap away, as in any duel.
- After that the game opens on a start menu: your **essence** in the top right corner (a tap opens the shop), the
  four element globes under the title in your element pack's look (a tap opens "Choose element pack";
  closing it goes back to the menu),
  **Continue** (shows your level and next opponent), **Duel of the day** (from level 4 on: today's opponent and the
  essence for winning, or your result and when the next one comes) and **PvP duel** (your league crest, league and
  rating once you have played; see PvP duels) as big rows, and a
  row of three: **Leaderboard**, **Shop** and **Options** (language, sound, duel challenges, the daily reminder (from level 4 on), your name, your avatar,
  your element pack and **Restart game**, which asks first and then goes back to level 1 with the
  tutorial; it keeps your essence, streak and unlocked avatars and packs). In a duel, the **Menu**
  button or Android Back returns to the menu (the duel pauses); Back on the menu closes the app.
- A new player is asked for a name once, after their first win, before the second duel begins (Options can
  change it). Until then you have a random mage name.

## Essence, revives and the shop (`Economy.kt`)
- **Essence** (the glowing crystal) is collected from the daily gift and the shop, and unlocks paid
  avatars and element packs; revives are free. A new player starts with **3**.
- **Daily gift**: the first time the app opens on a new day (the phone's date), a popup shows the
  7-day streak and today's gift: **1 essence** plus a **streak bonus** of 0, 1, 1, 2, 2, 3, 5 on days
  1 to 7 in a row (1, 2, 2, 3, 3, 4, 6 in all, 21 a week). **Collect** adds it and the menu's counter
  counts up. After day 7 the streak starts again at day 1; a missed day resets it to day 1. Turning the
  phone's date back gives nothing. A new player's very first gift waits until they know the game
  (`Economy.firstGiftWaits`): its popup comes after their second win, or in the menu after the first.
- **Going down**: at 0 HP you don't lose straight away. The duel pauses (your cast is called off and
  shots on their way vanish), your avatar plays its collapse, then the **revive popup** shows it fallen
  with one button, **Revive** (free). It plays the avatar rising back up in a glow of its crystal's
  colour (a clip of its own per avatar), then the **duel starts over** at the same level: a fresh
  board, both at full HP, the bot's plan and the intro again. There is no giving up: Back steps out to
  the menu, and the popup is waiting when you return to the duel. Revives work against the dummies too
  and don't change the leaderboard.
- **Shop**: essence packs of 10, 30 and 100 (free test purchases in debug builds; "soon" in release
  builds until Google Play billing is in), the **avatars** and the **element packs**.
- **Prices** come in two tiers (`Economy.PRICE_NORMAL`, `PRICE_PREMIUM`): **normal 10** essence and
  **premium 35**.
  Normal: the Sorceress, the Conjurer, Dark Spikes and Clockwork. Premium: Living Grove, Plush Toys and
  Game Stream.
- **Avatars**: only the Archmage is free. The Sorceress and the Conjurer cost **10** essence each;
  unlocked once, they are yours for good. In the shop and in "Choose your avatar" a locked one shows
  its price (dimmed in the picker); a tap opens the unlock popup (the figure, its price, your essence,
  Cancel and Unlock, or Shop instead when you are short). Unlocking puts the avatar on. An avatar you
  own is put on with a tap (the shop marks it Owned, or Chosen when it is yours now). A paid avatar
  chosen before avatars had prices goes back to the Archmage. "Choose your avatar" opens from Options
  or with a tap on your mage in a duel (the duel pauses); under the avatars its "Element pack" row (the
  pack in use) opens "Choose element pack", and closing that comes back to the avatars.
- **Element packs** change how **your** magic looks (art/packs/PROMPTS.md): your flying shots, the
  globes they freeze into (also when pushed out of a row) and your walls. The bot's shots, globes and
  walls and the globes a duel starts with keep the classic look; the rules stay the same.
  - **Classic** is free.
  - **Dark Spikes** (spiked obsidian globes, spiked iron balls flying with each element's trail, spiked
    obsidian walls) costs **10** essence (normal).
  - **Living Grove** (glass globes wrapped in living roots and vines, thorn spears of living wood
    flying in each element's trail, walls of woven roots and moss) costs **35** essence (premium).
  - **Plush Toys** (round plush creatures with button eyes and felt tufts of their element, plush toy
    rockets flying with each element's trail, walls of quilted patchwork cushions) costs **35** essence
    (premium).
  - **Game Stream** (glossy arcade buttons with a glowing element icon, burning like-hearts flying with
    each element's trail, walls of backlit keyboard keys) costs **35** essence (premium).
  - **Clockwork** (white armored reactor cores with a glowing element lens, spinning silver cogs flying
    in each element's trail, walls of silver and gold gears) costs **10** essence (normal).

  The shop shows the paid packs, each with its four globes: three in a row, or four smaller ones a row
  (in as many rows as they need) once there are more than three. "Choose element pack" shows
  every pack, the classic look too (Options shows the pack in use; a tap opens the picker, two packs a
  row with a last "more packs soon" card). Unlocking works as for avatars (the popup shows its globes, a wall and a shot; from the
  picker, closing it goes back there) and puts the pack to use at once, in the current duel too. A pack
  you own is used with a tap (in the picker that also goes back to Options). With a pack's globes your
  landed shot shows a frost ring instead of the classic freeze clip. Your walls break in the pack's own
  way (its own clip: obsidian shards, root chips and leaves, cotton stuffing, flying keycaps, gears and
  springs); the bot's walls keep the crystal shatter. Unlocked packs and the one in use are saved, also
  through Restart game.

## Leaderboard
- An online board of every player's **highest level** and name, on the ScoreServer service
  (`net/ScoreClient.kt`; server settings in `local.properties`, not in git). If two players reached the
  same level, **whoever reached it first ranks higher**. A rename doesn't change your place.
- You are a random player id kept on the phone. Your best level (kept even after Restart game) is sent
  at start-up, when you reach a new level and after a rename; if the phone was offline it's sent later.
- The Leaderboard screen shows the top 10 (rank, name, level) with **your row highlighted**. If you're
  further down, your row follows after a "⋯" gap, between your neighbours. While loading it says so;
  if the server can't be reached there's a Retry button.
- Level 1 (target dummy) is the tutorial: short hints that follow what you do — tap a spell, watch it fly
  and push, line up 3+ (as your first line explodes), how damage and chains work, and a note if a shot
  backfires. Beating the dummy ends the tutorial for good (until Restart game).
- The tutorial starts from a **prepared field and spell grid**: whichever of the 15 spells you cast first
  completes a line of three of its own element and does 15 damage, so the dummy (40 HP) is still
  standing for more; following the hand beats it in 3 or 4 casts. The new spells after the first cast are
  random, as in any duel.
- All through the tutorial a **hand taps the best spell to cast** (a gold frame marks it) whenever you can
  cast and the field is still. The best is the most damage at once, chains included and never past the
  dummy's last HP; if nothing would explode, the spell that sets up the most damage for the next cast. Of
  equals it is the lowest lane, which casts quickest, and never a spell that would backfire. You are free to
  cast any other. The hand is back on level 2 (below); from level 3 on it only shows Refresh all, if that is still untaught.
- Every hint has a **×** in its corner: tapping it closes that hint for the rest of the duel (the lesson
  goes on, and the next hint shows as usual).
- Level 2 (oak dummy) unlocks walls and teaches them and **Refresh all**, from a **prepared field and spell
  grid** too (`WallTutorial.battle`), with the hand and a hint for each step:
  1. No spell explodes anything yet. The hand taps the best **wall button** (column 2); while the walls are
     cast a hint says that a wall holds the shot that reaches it.
  2. With the walls up, the hand is on the spell they make strong: the wall holds the fire shot right beside
     two fires, and the waters above drop into a chain, 70 of the dummy's 130 HP in all. Meanwhile a hint
     explains how walls break. Walls in columns 3 or 4 set up a smaller explosion (25) instead.
  3. Only two globes are left, so the **field is cleared** for 30 more. A hint explains that and the numbers above the field, which glow
     meanwhile, and a prepared new field falls in (`WallTutorial.REFILL`).
  4. The new spells after that cast fit nothing there, so the hand goes to **Refresh all**, which brings what the
     field needs: in every row the element that does the most damage there, and in one of the three cells the
     second best. (If a spell still explodes something, the hand shows that one first.)
  5. The hand stays on the best spell until the dummy is beaten (what the refresh brings sets off a chain that does it), and the new spells keep fitting the field.
     Following it wins in 4 moves: walls, spell, refresh, spell. You are free to do anything else; then it
     shows the best move from there (10 to 12 moves at most).

  The lesson comes until level 2 is won (and again after Restart game). A player who won level 2 without a
  refresh, or before Refresh all existed, gets just the Refresh all hint and the hand on its button in their
  next duel, once, with ordinary random spells.

## Opponents (endless ladder, `Opponents.kt`)
- Level 1 Target dummy (40 HP) and level 2 Oak dummy (130 HP) never fire back.
- From level 3 on, mages that level up. Each shows its plan: the next 5 shots (element + lane), generated
  randomly in advance. The first one is cast next; when it has been cast it leaves the queue and a newly
  planned random shot joins at the end. Bots follow the same impact rules, except that their shots push
  full rows instead of backfiring (see Impact).
- The first mage casts for 12 s (its base, 20% under the 15 s it was) and waits 28 s between shots.
  Like yours, a bot's cast also takes its lane's time on top (minus the short flight). Every cast of a bot's, walls
  included, then takes **6.5% less** (`Rules.BOT_CAST_SCALE`; yours take 20% less); its waits are not shortened.
- **The first levels' mages are 15% quicker still**, casts and waits alike (`Opponents.early`): all of it on levels 3 to 6, then
  12, 9, 6 and 3% on levels 7 to 10, and nothing from level 11 on. So the first mage's casts take 13 s on average and it waits 24 s.
- Before that, each next mage casts and waits shorter, by the most at the bottom of the ladder (`Opponents.speed`):
  20% after the first mage, 18.5% after the second, then smaller and smaller steps, about 10% by mage 11
  and towards 5% far up. Base cast times: 12, 9.6, 7.8, 6.5, 5.5, 4.6, 4.0 s … 2.4 s at level 13, 1.6 s
  at level 17, 1.0 s at level 23, and the floor of 0.8 s cast / 0.6 s wait around levels 28 / 43. Each
  also has 8 more HP (45 HP at first, half the 90 it was; at most 250, from level 29).
- Titles rise every two levels: Novice, Apprentice, Initiate, Adept, Conjurer, Magus, Sorcerer, Warlock,
  Archmage, Grand Archmage.
- Mages have Midjourney avatars with cybernetic parts that grow level by level (`art/enemies/PLAN.md`;
  the first two are made so far, later mages use the drawn mage). A bot's avatar plays its cast animation
  over each cast and throws the magic itself.
- Win to go up a level; going down means a revive and the same level again (see Essence). Your level
  is saved on the phone.
- The victory card shows the beaten opponent's **defeated pose**: a beaten bot sinks into it on the
  field, and the dummies share one.

Start: 4 elements (fire, water, earth, air). Lightning and shadow are already drawn and ready to unlock later.

## Duel of the day (`DailyDuel.kt`, `Dailies.kt`, `Reminder.kt`)
- One special duel a day, **the same for every player**: the opponent, the starting field, which spells come to each
  place of the spell grid one after another, the opponent's moves, and the fields that fall in when the field is cleared (three,
  then again from the first) are all fixed beforehand. Whatever you cast,
  nothing in them changes; a cancelled cast or refresh brings the same spells again. If the column of a planned wall
  is full, the opponent takes the first free one (or, if none is, a shot that goes with the column).
- Everybody's day starts at their own midnight (the phone's date). The rules are the ladder's, with walls and Refresh
  all from the start; the opponent's cast and wait times are in `DailyMage`, and every cast takes 10% longer than
  a ladder mage's with the same times would (`Rules.DAILY_CAST_SCALE`).
- **Seven opponents**, one for each weekday, who aren't on the ladder (art/daily/PLAN.md):

| Day | Opponent | Theme |
|---|---|---|
| Monday | Bricta, the Wall Builder | about every other move is a wall |
| Tuesday | Scorch, the Fire Eater | seven shots in ten are fire |
| Wednesday | Grumm, the Giant | the most HP (180 and up), slow casts |
| Thursday | Globbo, the Collector | the field starts with 16 to 18 globes |
| Friday | Fleeta, the Swift | the least HP (140 at most), very quick casts |
| Saturday | Morrow, Warden of the Ruins | 4 to 6 old walls in the field |
| Sunday | Tempesta, Queen of Storms | only water and air; the hardest of the week |

- It **opens at level 4** (`DAILY_LEVEL`), with the win over the level 3 opponent, and stays open, also after Restart game (your
  best level counts). Its card then shows once on its own, before the level 4 duel begins; players from before it existed
  who had come that far get it once in the menu. Before that nothing speaks of it: no row in the menu, no reminder in Options.
- The **card** shows the opponent, the starting field, the essence for winning, the master's result and your best, and
  has **Fight!**, today's **Leaderboard** and **Remind me**. You can try as often as you like; going down leads to the
  free revive, which starts the duel over.
- In the **menu** a started try waits, until the end of its day: its row shows "in progress" with the casts so far, and the card then
  has **Continue** and **Start over** in place of Fight!. Meanwhile the ladder's **Continue** is called **Single play**; it asks first
  ("Leave the duel of the day?"), since going back to the ladder ends the try. Restart game ends it too; an online or practice duel doesn't.
  A try that waits is lost when the phone closes the game.
- **Reward:** the first win of the day brings **3 essence** (`Economy.DUEL_REWARD`). With the daily gifts, wins on the first
  two days are enough for a first avatar (10).
- **Result:** the **fewest casts** win, of equals the quicker duel. Spells, walls and refreshes count once they are
  completed; the count stands next to the Menu button. The **leaderboard** is a board of its own for each date on the
  ScoreServer (`daily-2026-12-31`); a result is sent as (100 − casts) × 1000 + (999 − seconds). Debug builds use boards of their own
  (`test-daily-…`). A place on the board brings no essence.
- **Reminder** (off until you ask for it, on the card or in Options): one notification on the day after your last visit,
  about the time you played, between 10:00 and 20:30, then none until you have been back. It is planned on the phone.
- The **duels** are in `assets/daily/duels.txt`: 52 weeks from Monday, December 28, 2026, then again from the start. They
  are made by `server/src/test/…/DailyMaker.kt` (`.\gradlew.bat -p server dailyDuels`, about 6 minutes), which plays each with
  the game's own rules: of many fields it keeps those where one spell sets off the biggest chain; a simulated beginner (no
  walls, no refresh) gives the HP, so that they win nearly two times in three (Sunday: every other time); and a search finds the
  **master's result**, 3 to 7 casts that also win for a quicker or slower player (1 to 3 seconds of thought before each). Of
  several duels for a day it takes the one with the best show: long chains, big hits, and casts that clear the field. The casts that win each duel are in `testdata/daily/wins.txt`. After a change to the
  duel rules make them again: DailyDuelTest replays every one. After a change of the opponents' speed only, `-Pkeep` leaves the
  duels and their HP as they are and only searches for the master's casts again (those that have none any more are replaced).

## PvP duels (`Pvp.kt`, `PvpSession.kt`, `net/PvpClient.kt`, `server/`; design in PVP.md)
- **PvP duel** in the menu opens the PvP screen: your league crest, league, rating, wins / losses /
  draws and a bar to the next league. At the bottom: **Play** with "Opponents online: n"; while you
  search, "Searching for an opponent…" with the time, **Practise against AI** and **Cancel**; with nobody
  else on the PvP screen, "Too few players are online right now. Tap Play and practise against AI while you
  wait, or invite your friends!" over **Play** and **Invite friends** (the phone's share sheet with the
  game's store link). Back returns to the menu.
- **Practice** (`PracticeDuel.kt`): a duel by the PvP rules below against the "AI mage" (a random avatar),
  while the search goes on (its time shows under the AI's HP bar). The AI plays from a spell grid of its own,
  waits 2–5 s between casts, casts the more damaging of 2 random spells and never into a full row; now and
  then it raises walls. A careful player beats it about three times in four, as they do the level 11 bot.
  When an opponent is found it ends at once: "Opponent found!", and 2 s later the real duel begins. Its result
  card offers **Practise again** or **Leave** (the PvP screen, still searching). Rating and essence don't
  change. It waits while the app is in the background.
- **Rating**: a hidden Elo (starts at 1200, K 48 for the first 15 games, then 24) finds opponents; the
  **shown rating** starts at 0, moves with the Elo and a win also adds 30% of the gap to it, so a new
  player climbs to their real level in about 15–20 games. **Leagues** on the shown rating: Bronze
  0–999, Silver 1000–1199, Gold 1200–1399, Platinum 1400–1599, Diamond 1600+.
- **Matchmaking**: twice a second the server pairs searching players with the closest Elo, within
  100 + 50 per second waited.
- **The duel** is the ladder's duel with the player's rules on both sides: 100 HP, quick casts, shots
  into a full row backfire, walls and Refresh all from the start, four elements; no revive (0 HP
  loses), no tutorial, no fatality. You are bottom left; the other player's own avatar stands top right,
  mirrored to face you, with their name, HP, what they are casting, their league crest and rating.
  The intro shows "PvP duel", their name, league and rating. **5 minutes** of duel: then the higher HP
  wins, equal HP is a draw; the clock stands next to the button, red for the last 30 s.
- **Stalemate**: when neither player can cast anything that lands, the duel ends at once in a draw
  ("The field is full: every spell would backfire"). That is when every cell holds a globe: every
  row is full with no wall to break, so any shot bounces back, and walls can't rise (they only fill
  empty cells). It is checked once the field is still and every shot has landed or bounced back.
- The duel runs on the server and on both phones in fixed ticks (60 a second) from the same taps, so
  both see the same duel; a tap counts once the server has it (the tapped spell glows meanwhile).
- **Give up** (the Menu button's place, or Back) asks first; it is a loss. A dropped connection or
  the app going to the background pauses the duel for both ("Opponent reconnecting… 20"); not back in
  20 s is a loss. A match where someone didn't load is called off with no rating change.
- **Result card**: Victory / Defeated / Draw / "Duel called off", why it ended, your league crest and
  the rating counting from before to after, and "Promoted: …" or "Down to …" when your league changed.
  A tap goes back to the PvP screen. Rewards are rating and league only.
- The server's address is `pvp.url` in local.properties; without it PvP duel says online duels are coming soon.

### Duel challenges (`Challenges.kt` on the server, `stepChallenge` in GameView)
- From **level 5** on (`CHALLENGE_LEVEL`), while a level's fight is on, the game is connected to the duel
  server, and two players who are playing at the same time both get a message over the paused level:
  "**X is challenging you to a duel!**" with **Yes** and **No**. If both say yes, the duel starts at once
  ("Opponent found!", 2 s), an ordinary rated PvP duel.
- **No answer in 15 seconds** counts as no; the No button counts down.
- After a **yes** your level goes on ("Waiting for X…") until the other player agrees. The duel then takes the
  level's place, and after the result card the level goes on exactly where it was.
- If the other player says no, the next free player gets the message **at once**: whoever said yes already isn't
  asked again and only sees the new name; whoever hadn't answered gets the message with the new name.
- A player **searching on the PvP screen** has said yes already: only the ladder player is asked. Two
  searching players still play each other first. Ladder players who can be asked count in "Opponents online".
- **One challenge a level**: after a no, or when nobody else is free, the next one comes in the next level at
  the earliest. Leaving for the menu or the app going to the background counts as a no.
- Two players whose challenge didn't become a duel are **never offered to each other again**
  (`kept_apart` in the server's database). They can still meet when both press Play.
- **Duel challenges** in Options turns them off (on by default); the game then doesn't connect during levels.

## Store rating (`RatingPrompt.kt`)
- Right after a win that matters the game asks the store for its stars card (Google Play In-App Review;
  on iPhone, Apple's rating request): on reaching levels 3, 5 and 8, and when the duel of the day is won
  for the first time that day (back on its card).
- At most 3 asks in all, at least 7 days apart (saved). The store itself decides whether the card shows,
  so an ask may show nothing (and never does in builds not installed from the store).
- It comes 0.9 s after the win's screen changes: during the next duel's 1.6 s intro, before anyone can act, or on
  the card of the duel of the day. The game pauses while it is up. Not during store screenshots.

## Analytics (`Analytics.kt`)
- Firebase Analytics, to see how far new players get. The game reports only these events:

| Event | When |
|---|---|
| `first_duel_started` | a new player's first duel begins (once): with the first launch since 0.2.6, on their first tap on Start game before |
| `first_spell_cast` | a new player's first spell, in the tutorial duel (once) |
| `first_explosion` | their first line to explode there (once) |
| `first_duel_left` | left the tutorial duel before winning it, for the menu or out of the app (once), with `casts`, the spells cast so far |
| `tutorial_complete` | the first win, over the target dummy (once) |
| `level_2_reached` | going on from that victory card (once) |
| `level_3_reached`, `level_5_reached` | the same, for the wins that lead there (once each) |
| `pvp_attempted` | Play on the PvP screen, each time, with `others_online` |
| `pvp_practice_started` | a practice duel begins, each time |
| `daily_duel_started` | a try at the duel of the day begins, each time |
| `daily_duel_won` | the duel of the day is won, the first time that day, with `casts` |
| `reminder_on` | the daily reminder is turned on, each time |
| `reminder_opened` | the game is opened with a tap on the reminder, each time |
| `next_day_return` | the game is opened on the day after the first day (once, by the phone's date) |
| `name_chosen` | the random name was replaced by a chosen one (once) |
| `rating_asked` | Google Play's stars card was asked for (see Store rating), with `level` as on screen |

- What a player passed before a version reported it isn't reported later.
- In 0.2.5 the user property `name_prompt` told the two halves of the name test apart (asked at the
  `first_launch` or `after_first_win`); from 0.2.6 on everyone is asked after the first win.
- Nothing is sent until the player may be measured (`Ads.kt`): where the law asks for consent, only after a
  yes to storage and to improving services in the consent form; a no in "Privacy choices" stops it again.
- The settings come from `app/google-services.json` (not in git, see `app/build.gradle.kts`); without the
  file nothing is sent. Debug builds send nothing, but write each event to the log (tag `Analytics`).

## Not built yet
Player levelling up / unlocking elements, buying essence (Google Play billing), Google sign-in for the
PvP rating (reinstalling the app starts a new PvP player), the other player's element pack in PvP
(both sides wear yours).
