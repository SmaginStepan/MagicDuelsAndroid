# Fatalities

After a duel won over a mage (not the training dummies) the victory card has a big **Finish
him! / Finish her!** (`EnemyAvatar.female`) and under it two small buttons, **Skip** and **Choose**.

- **Finish** plays your fatality at once (the last one you chose or bought, its name under the button) or,
  with none of your own, opens the shop on its Fatalities tab.
- **Choose** opens the shop on its Fatalities tab: a tap on one you own makes it the one Finish plays
  (marked Chosen), a tap on a locked one opens its unlock popup.
- **Skip** goes on to the next duel. Each player's first 10 skips (`GameView.FREE_SKIPS`, counted in the
  saved `skipsUsed`) are free; after that the button reads **Skip (watch ad)** and an AdMob interstitial
  shows first (`Ads.kt`; with no ad ready the game goes on at once). The AdMob IDs come from
  `local.properties` (`ads.appId`, `ads.interstitial`), else Google's test IDs (app/build.gradle.kts).

## How one plays (`GameView.drawFatality`)

The screen darkens and the beaten opponent zooms in a little right of the middle while your avatar steps
in on the left. The opponent plays its **scared** clip (it looks up terrified) while your avatar casts;
the shot flies (the fatality's element, or a spell orb), and as it lands the fatality's **effect** plays in
front of the opponent and the opponent plays its **ending**. The remains fade away (the sheep and the
spared opponent stay); then a tap goes on. Timeline: `FATALITY_*` in GameView.

| Fatality | Price | Shot | Effect (in front) | Ending |
|---|---|---|---|---|
| **Immolation** | normal | fire | flames (`fx_flames`) | dust: turns to stone and shatters |
| **Thunderstrike** | normal | air | lightning, drawn in code | dust |
| **Falling Rocks** | normal | earth | rocks (`fx_rocks`) | explode: bursts apart in a red splatter |
| **Drowning** | normal | water | water (`fx_water`) | burrow: sinks into a dark pool in the ground |
| **Polymorph** | premium | pink orb | — | sheep, drawn in code: a pink puff, a sheep (`sheep.webp`) stays |
| **Friendship** | premium | gold orb | flowers (`fx_flowers`), they stay | happy: beams with joy, drops the weapon, spared |

The opponent's part comes from its own clips (`EnemyAvatar.fatalityClips`: `scared`, `dust`, `explode`,
`burrow`, `happy`); one without them gets the same steps drawn in code (trembling; greying and shattering;
swelling and bursting into red drops; sinking into a dark pool; a warm glow and hopping with joy). The
effects are shared by every opponent.

## The effects (art/fatalities)

Midjourney images on pure black (Fast), each animated as a **Loop** video (`Animate image → Animate
manually`, tick Loop under End Frame; High motion): 40 frames over the 5.04 s loop, in
`anim/fx_<name>/cast1/`, cut with `cut-avatar.ps1 -Art art\fatalities -Prefix '' -Avatar fx_<name> -BlackBg
-FrameBg -NoIdle` (`-Haze` for flames, water and flowers: their glow becomes see-through) and renamed to
`fx_<name>.webp`. Their videos are 544×720 like the opponents', so they are drawn at the opponent's scale
(`Effect.cropTop/cropBottom`, the printed crop), standing on the ground under the figure.

| Effect | Image job (pick) | Loop video (take) | Crop |
|---|---|---|---|
| flames | 219d908c-2094-4ed4-807f-e55d4754e89c (2) | 9b485ef7-3878-4bb0-95df-92026a3d3a5c (A, 0) | full; drawn 1.35× |
| water | 4c6fb7ba-e3e2-46bb-b1c2-cd6103ad8ced (1) | fde72847-c530-4c37-a404-ba5fae733f2e (C, 2) | full |
| rocks | 1daf9d25-a008-4cd8-8e03-d0e63f17150c (3) | 082d47ea-d8a9-45ac-9b4f-b4d7e5e24b94 (C, 2) | y 0–658 |
| flowers | d3d274d6-7d2d-49b5-80e4-8d374331e842 (0) | bde8d1c2-5f2e-444f-b229-bb60a04abc44 (A, 0) | y 159–585 |

The sheep is Midjourney job fdb002b1-7de4-4a1f-ad90-0e5c86a141ff, image 3 (`art/fatalities/originals/sheep.png`),
cut with `-BlackBg -FrameBg -Height 400`.

## Making an opponent's clips (Midjourney, Fast)

1. **Scared.** Open its defeat job (art/enemies/PLAN.md, the picked index), *Extend video → Extend
   manually*, motion High: `the defeated {who} slumped on {his/her} knees looks up and sees something
   terrifying coming at {him/her}, {his/her} eyes go wide with extreme fear, {he/she} trembles and shakes,
   raises {his/her} hands defensively and cowers in terror, still on {his/her} knees in the same place,
   facing left, mouth closed and silent, static camera, no camera movement, same plain pure black
   background`. Pick a take (9 s; the scared part is 5.2–9.0 s).
2. **Endings.** Extend the picked scared take four times (Fast takes three video jobs at once; a fourth is
   dropped without a word, so check `/api/user-queue`), each with `…, mouth closed and silent, static camera,
   no camera movement, same plain pure black background` at the end:
   - dust: `the terrified {who} on {his/her} knees turns grey and stiff like stone, cracks spread over {his/her} whole body, then {he/she} crumbles and collapses into a heap of grey dust and ash that blows away, until nothing is left on the empty background`
   - explode: `the terrified {who} on {his/her} knees suddenly bursts apart in a big cartoonish splatter of red, pieces of {clothes} fly out in all directions and fall, a red mist hangs in the air and fades, until nothing is left on the empty background`
   - burrow: `the terrified {who} on {his/her} knees sinks straight down into the ground as if into quicksand, the dark ground swallows {him/her} up to {his/her} head and then completely, {he/she} disappears below the ground line, leaving only a small ripple of dark earth on the empty background`
   - happy: `the {who} on {his/her} knees suddenly beams with extreme happiness and joy, drops {his/her} staff to the ground, throws {his/her} arms up in delight, smiling widely with closed lips, {his/her} eyes shining, joyful and grateful, staying on {his/her} knees in the same place`
   Pick a take of each (12.9 s; the ending is 9.0 s to the end: the opponent of every take first jumps up
   with arms raised, then the ending happens).
3. **Frames.** 40 frames each (`#grab` video screenshots at 544×720): scared from 5.2 to 9.0 s into
   `anim/bot_kk/fatal_scared/`, each ending from 9.0 s to the end into `anim/bot_kk/fatal_<ending>/`.
4. **Cut** each with the opponent's own flags plus `-FrameBg -Only fatal_<clip>`; fatality clips take no
   part in the crop, so nothing else changes (check the printed crop and frame size match its other sheets).
5. Add them to its `EnemyAvatars` entry: `fatalityClips = mapOf("scared" to R.drawable.bot_kk_fatal_scared, …)`.

## Made so far

| Opponent | Clip | Job | Take |
|---|---|---|---|
| bot_04 Tamsa | scared (from defeat 5eeed165-…, 1) | 0adb7e24-37b2-4b35-bd6a-e7853bcc1814 | A (0) |
| bot_04 Tamsa | dust | b307b915-2a06-4078-9091-53d420676126 | C (2) |
| bot_04 Tamsa | explode | 2d1ba87c-d2ae-4a32-bb9d-fabf80898a7d | A (0) |
| bot_04 Tamsa | burrow | f10d9438-efbe-42a5-8476-8ea1938b308e | A (0) |
| bot_04 Tamsa | happy | 7a4f571c-4d60-4e1d-bb5d-7f8aace21a2c | B (1) |

An earlier round (one clip per fatality extending the defeat directly; jobs a60cd2ab, 7e4f51dc, 08f022b9,
24ef265f, ed115bf9, and the failed polymorph 9641a559) was replaced by this design.
