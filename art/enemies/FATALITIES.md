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
| **Thunderstrike** | normal | air | lightning (`fx_lightning`) | dust |
| **Falling Rocks** | normal | earth | rocks (`fx_rocks`) | explode: bursts apart in a red splatter |
| **Drowning** | normal | water | water (`fx_water`) | burrow: sinks into a dark pool in the ground |
| **Polymorph** | premium | pink orb | pink puff that clears to a sheep (`fx_sheep`), it stays | the opponent fades out in the puff |
| **Friendship** | premium | gold orb | flowers growing (`fx_flowers`), they stay | happy: beams with joy, drops the weapon, spared |

The opponent's part comes from its own clips (`EnemyAvatar.fatalityClips`: `scared`, `dust`, `explode`,
`burrow`, `happy`); one without them gets the same steps drawn in code (trembling; greying and shattering;
swelling and bursting into red drops; sinking into a dark pool; a warm glow and hopping with joy). The
scared clip plays in FATALITY_SCARED (2 s) and the ending in FATALITY_ENDING (2.8 s), sped up from the
videos; an ending cut to skip a getting-up starts with the scared clip's last frame fading into it
(FATALITY_BLEND). The effects are shared by every opponent.

## The effects (art/fatalities)

Made in **Google Flow** (Veo 3.1 Lite, 9:16, 2 takes, 20 credits each), the water in Midjourney:
a 3:4 start image (Midjourney, Fast) fitted to 720×960 at y=164 on a 720×1280 black canvas, its near-black
flood-filled to pure black; the same image as Start and End for a loop (flames, lightning, rocks), pure black
→ the flower image for flowers that grow from nothing, the pink puff → the sheep (drawn at a kneeling
opponent's size) for the polymorph. Frames are pulled at 720×1280 and cropped back to the 3:4 part
(y 164–1124), so an effect frame has the same scale as an opponent's 544×720 video: it is drawn over the
opponent's frame (`Effect.scale` times it, from the ground up). Loops play every `playTime` seconds and fade
out; the flowers and the sheep play once and hold their last frame.

They are cut by `tools/art/cut-glow.ps1`, which leaves no dark shadow: glowing effects (flames, lightning,
water, flowers with `-Hi 170`) are "un-screened" from black (alpha = brightness, colour divided by it), solid
ones (`-Solid`: rocks, the sheep) lose only the dark background joined to the frame's edges (dark parts inside
stay opaque) with their soft edge un-blended; `-FadeSides` softens effects that run off the sides.

| Effect | Start image | Flow clip (take) | Frames | Cut |
|---|---|---|---|---|
| flames | MJ 219d908c-2094-4ed4-807f-e55d4754e89c (2) | Flow, take B | 0–7.9 s loop | `-FadeSides 0.05`, drawn 1.3× |
| lightning | MJ 415c01c3-4894-4692-bf5a-5b1c771dc396 (3) | Flow, take A | 0–7.9 s loop | `-FadeSides 0.05` |
| rocks | MJ 1daf9d25-a008-4cd8-8e03-d0e63f17150c (3) | Flow, take B | 0–7.9 s loop | `-Solid -Hi 60 -FadeSides 0.08` |
| flowers | black → MJ d3d274d6-7d2d-49b5-80e4-8d374331e842 (0) | Flow, take B | 0–6.3 s, then held | `-Hi 170 -FadeSides 0.18`, drawn 0.65× |
| sheep | MJ a1bc6b0f-0991-4378-ae5c-35c7fdf186da (0) → sheep | Flow, take C (a redo: the sheep shows in the smoke) | 0–7.9 s, then held | `-Solid -Hi 60 -AltHi 150 -AltFrom 16 -AltTo 24 -FadeSides 0.05` |
| water | MJ 4c6fb7ba-e3e2-46bb-b1c2-cd6103ad8ced (1) | MJ loop fde72847-c530-4c37-a404-ba5fae733f2e (C, 2) | 0–5 s loop | `-FadeSides 0.12` |

The sheep picture is Midjourney job fdb002b1-7de4-4a1f-ad90-0e5c86a141ff, image 3 (`art/fatalities/originals/sheep.png`),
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

   **Later rounds (bots 1, 3, 5–9)** keep clips short and still (no getting up, no zoom): every prompt starts
   `static wide shot, the camera never moves or zooms, the figure keeps the same size and place. The terrified
   {who} stays {pose} and does not get up; …` and ends `, mouth closed and silent, same plain pure black
   background`. Endings: dust `{his} whole figure quickly turns to grey stone from the feet up, cracks spread
   over the stone, then the stone figure crumbles and collapses into a heap of grey sand that blows away as dust,
   until the place where {he} knelt is empty` (High); explode `the spell hits {him} and {he} suddenly pops like a
   balloon into a big cloud of red magic sparks and red smoke, and when the red cloud clears {he} is gone, the
   place where {he} knelt is empty` (High); burrow `the ground under {him} turns into dark mud and {he} sinks
   straight down into it, {his} body and then {his} head, until {he} is gone and the ground is flat` (Low); happy
   `{his} face lights up with a huge happy smile with closed lips, {he} lets go of {his} staff and raises {his}
   hands in joy, still kneeling` (Low). The moderator refuses `{his} whole body bursts apart in a big cartoon
   splatter of red … nothing of {him} is left` (`banned_prompt_detected`, every time with "young apprentice",
   sometimes for others): use the balloon wording. Most takes still rise or wave first: each ending is pulled
   from where its action starts (the Clip start column below), and the game blends the scared clip's last
   frame into it.

   Submitting by script: after clicking the Low/High motion button, Enter in the prompt box does not always
   submit, and a job sent from Relax can show up in `/api/user-queue` minutes later, so a driver that judges by
   the queue resubmits (duplicates) or logs a job as sent when it was refused. Read the POST
   `/api/submit-jobs` response instead: `success[0].job_id`, or `failure[0].type`.
3. **Frames.** 40 frames each (`#grab` video screenshots at 544×720): scared from 5.2 to 9.0 s into
   `anim/bot_kk/fatal_scared/`, each ending from its start to the end into `anim/bot_kk/fatal_<ending>/`.
4. **Cut** each with the opponent's own flags plus `-Only fatal_<clip>`; fatality clips take no part in the
   crop, so nothing else changes (check the printed crop and frame size match its other sheets). Extra flags
   for endings: `-FadeSides 70 -FadeTop` where a cloud bursts past the video's edges (else it ends in a hard
   rectangle), `-FrameBg` where smoke shifts a dark background (else dark boxes are left). On a white
   background (bot_01) run `tools/art/dehaze-white.ps1 -Dir …\fatal_<clip>` on the frames first: Midjourney's
   soft grey haze would otherwise be cut out as an opaque pale disc.
5. Add them to its `EnemyAvatars` entry: `fatalityClips = mapOf("scared" to R.drawable.bot_kk_fatal_scared, …)`.
   An ending without a clip is drawn in code.

## Made so far

| Opponent | Clip | Job | Take | Clip start | Cut extras |
|---|---|---|---|---|---|
| bot_01 Cogwin | scared | 04413f4b-790a-4a38-9b0a-2b122e87b68e | C (2) | 5.2 s | |
| bot_01 Cogwin | dust | 33092ca0-0d8a-4fa6-b6c2-37a6e64f6cc5 | D (3) | 9.8 s | dehaze-white |
| bot_01 Cogwin | explode | 0f396cb3-6a6e-4bd9-a33a-05d6be2839dc | D (3) | 9.2 s | dehaze-white |
| bot_01 Cogwin | burrow | 21adbd67-ff09-4181-839c-c2b62500f106 | B (1) | 10.3 s | dehaze-white |
| bot_01 Cogwin | happy | 32386cab-e80c-43c4-ad49-0e6e93192e34 | A (0) | 9.3 s | |
| bot_02 Rustjaw | scared | 05ab6bf3-… | D (3) | 5.2–8.1 s | `-Shadow -Crop 0,20,544,776` (frames fitted to 544×844); endings drawn in code |
| bot_03 Ozrin | scared | 5f13f706-… | B (1) | 5.2 s | |
| bot_03 Ozrin | dust | f650666e-… | B (1) | 10.5 s | |
| bot_03 Ozrin | explode | 6244ba02-… | A (0) | 10.3 s | |
| bot_03 Ozrin | burrow | db4a64e9-b12b-48d5-9b5a-4720a6f24933 | C (2) | 10.0 s | |
| bot_03 Ozrin | happy | 32577e37-d7d8-4740-ac4f-965952e76fd9 | A (0) | 9.3 s | |
| bot_04 Tamsa | scared (from defeat 5eeed165-…, 1) | 0adb7e24-37b2-4b35-bd6a-e7853bcc1814 | A (0) | 5.2 s | |
| bot_04 Tamsa | dust | b307b915-2a06-4078-9091-53d420676126 | C (2) | 10.4 s | |
| bot_04 Tamsa | explode | 2d1ba87c-d2ae-4a32-bb9d-fabf80898a7d | A (0) | 9.7 s | |
| bot_04 Tamsa | burrow | f10d9438-efbe-42a5-8476-8ea1938b308e | A (0) | 10.4 s | |
| bot_04 Tamsa | happy | 7a4f571c-4d60-4e1d-bb5d-7f8aace21a2c | B (1) | 9.0 s | |
| bot_05 Brannoc | scared | 5fad382f-ea4c-4438-99f5-0875d323b095 | C (2) | 5.2 s | |
| bot_05 Brannoc | dust | 03177ca3-a561-4ba3-9fd1-648c75d93e00 | D (3) | 10.85 s | `-FrameBg` |
| bot_05 Brannoc | explode | 91585355-ec37-4c25-a578-d8cbf626b34a | A (0) | 9.6 s | `-FrameBg -FadeSides 70 -FadeTop` |
| bot_05 Brannoc | burrow | ccf57570-9712-4306-b0a1-9ae97be4f21e | D (3) | 10.3 s | |
| bot_05 Brannoc | happy | (b24b6287-…, 0960081a-…: he stands up in every take) | | | drawn in code |
| bot_06 Rimeya | scared | abd59dfe-9d5e-47ba-a86a-2c27249c118a | A (0) | 5.2 s | |
| bot_06 Rimeya | dust | 3a849ebd-4a6a-4269-a258-1f34d754e2ae | D (3) | 9.8 s | |
| bot_06 Rimeya | explode | 0cadbc55-eadd-4940-a458-96705c73d0ca | B (1) | 9.6 s | `-FadeSides 70 -FadeTop` |
| bot_06 Rimeya | burrow | a18605c8-1b1c-41fb-a08e-dae2b7ee1fae | C (2) | 10.2 s | |
| bot_06 Rimeya | happy | f73c45da-6af4-4c3b-8669-9f1303c085f4 | D (3) | 9.5 s | |
| bot_07 Vexa | scared | 4a72ff48-cb4c-4229-95eb-37aa7be5b680 | B (1) | 5.2 s | |
| bot_07 Vexa | dust | 2a6a0359-e354-4c22-9094-22aff1aa1ca8 | C (2) | 10.9 s | |
| bot_07 Vexa | explode | 94f5248e-976f-4533-8254-5a606d321a24 | B (1) | 9.6 s | `-FadeSides 70 -FadeTop` |
| bot_07 Vexa | burrow | 6a20e743-f96e-4f10-85df-6a37e23e8541 | C (2) | 10.85 s | |
| bot_07 Vexa | happy | ea9b2d79-b2ab-4123-b47b-f5eb4273aa45 | D (3) | 9.4 s | |
| bot_08 Voltan | scared | 3982f22d-6b0c-412f-bda4-7b9c7eaf5499 | B (1) | 5.2 s | |
| bot_08 Voltan | dust | aab517dc-83fc-41f1-8de5-90a75845f76d | D (3) | 11.0 s | |
| bot_08 Voltan | explode | 9c6069ba-2159-4ee4-82e4-d5e2a0337500 | C (2) | 9.3 s | `-FadeSides 70 -FadeTop` |
| bot_08 Voltan | burrow | dcb91c96-2ef8-4bb4-b7db-01b6f380d009 | A (0) | 10.3 s | |
| bot_08 Voltan | happy | 53a17fb5-f936-4682-bf14-5d10294db183 | B (1) | 9.5 s | |
| bot_09 Druven | scared | caae9102-bdf4-4691-8a3d-de5f5f9caffd | C (2) | 5.2 s | |
| bot_09 Druven | dust | d26ec10f-9be6-4feb-b924-d0086e398776 | B (1) | 11.25 s | `-FrameBg` |
| bot_09 Druven | explode | 4f14e493-8fe5-4cea-83c7-5390322ae98d | B (1) | 9.6 s | `-FrameBg -FadeSides 70 -FadeTop` |
| bot_09 Druven | burrow | ce28d6e4-78bd-43f8-9955-ffdd21452037 | A (0) | 10.3 s | |
| bot_09 Druven | happy | 95c16224-5f8a-4f47-89f5-6553fa8edd69 | D (3) | 9.6–12.35 s | |

Each opponent is cut with its own flags (art/enemies/PLAN.md: bot_05 `-BlackBg -Close 18`, bot_06 `-BlackBg -Haze`,
bots 7–9 `-BlackBg -Halo 30`, bot_03/04 `-BlackBg -FrameBg`, bot_01 none) plus the extras.

An earlier round (one clip per fatality extending the defeat directly; jobs a60cd2ab, 7e4f51dc, 08f022b9,
24ef265f, ed115bf9, and the failed polymorph 9641a559) was replaced by this design.
