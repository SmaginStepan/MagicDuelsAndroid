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

   **Bots 20–29** were made on Relax by a driver script (one ending at a time, at most two in flight; Relax
   lists every job as `waiting`, and a job missing from the queue and still 404 on the CDN can render minutes
   later, so wait before resending). Same prompts with the opponent's short description, "frightened" for
   dust/explode and "does not move or get up". Where every take stood up (bot_24 dust), resend at Low with
   `stays kneeling, bent over with his head down, and never stands up or rises at any moment`. Clean the
   video-compression blocks and black streaks in smoky endings with deplate-black, but not a burrow whose dark
   mud pit is the point (deplate erases it).

   **Bots 30–39** (Relax, driver7). Midjourney's job page now has *Extend → Auto / Manual* in place of *Extend
   video → Extend manually*. Manual opens a "Describe how the video continues…" box with Start/End frame,
   Motion Low/High, a Loop box and a black Extend button. The defeat videos are listed as `--duration 5.2s`;
   the `/api/submit-jobs` response is unchanged. Resend wordings:
   - `completely gone, not even his legs or boots remain` for an explode whose takes leave the opponent whole
     or its boots standing. It fixed bots 31, 35 and 36, but not bots 30 and 32: their resends left the boots
     or legs again, so the first jobs were kept.
   - `instantly freezes in place, bent over with his head down, and does not move or rise at all` for an
     opponent who stood up in every take even with "never stands up" (bot_39). Every take still rose, but in
     some the opponent was back down early enough to use.

   Where the opponent stands up, or a zoomed cape flashes past, in the middle of an ending, pull it spliced:
   10 frames before the glitch and 30 after it (bots 31, 32 and 39 explode). Where the ending turns bad near
   the end (rises again, a boulder grows), the pull stops early; the Clip start column gives the end.
3. **Frames.** 40 frames each (`#grab` video screenshots at 544×720): scared from 5.2 to 9.0 s into
   `anim/bot_kk/fatal_scared/`, each ending from its start to the end into `anim/bot_kk/fatal_<ending>/`.
4. **Cut** each with the opponent's own flags plus `-Only fatal_<clip>`; fatality clips take no part in the
   crop, so nothing else changes (check the printed crop and frame size match its other sheets). Extra flags
   for endings: `-FadeSides 70 -FadeTop` where a cloud bursts past the video's edges (else it ends in a hard
   rectangle), `-FrameBg` where smoke shifts a dark background (else dark boxes are left). On a white
   background (bot_01) run `tools/art/dehaze-white.ps1 -Dir …\fatal_<clip>` on the frames first: Midjourney's
   soft grey haze would otherwise be cut out as an opaque pale disc.
   On a dark background, an ending whose figure goes (dust, explode, burrow) can reveal a faint glow the figure
   hid, cut out as an opaque dark blob: run `tools/art/deplate-black.ps1 -Dir …\fatal_<clip> -Hi 80 -Tol 30 -Chroma 12` on the
   frames first (the last frame is the plate; the colour limit keeps the heap or mud the figure leaves). For dark boxes round a raised torch in a happy clip, add
   `-Plate frame_00.png -Outside` (only where the figure has a light outline, bot_17: it ate into the dark robes of bots 12, 14 and 16). Cut the clips one opponent at a time or in fresh processes: before the fix
   in cut-avatar, a `-Crop` stayed set for the next run in the same PowerShell session.

   **Bots 30–39** added these cleanups (a flag here replaces the opponent's own for that clip):
   - `tools/art/desmoke.ps1 -Dir …\fatal_<clip> -Hi 70 -Chroma 12` on the frames removes drifting smoke that
     would otherwise be cut as dark blotches: each frame is its own plate for deplate-black -Outside.
     - Use `-Chroma 256` on a tinted background.
     - It also eats a dark body as dim as the smoke, so on an explode run it only on the frames after the cloud
       covers the opponent ("desmoke from frame 14": copy those frames out, run it, copy them back).
   - `tools/art/despeckle.ps1 -Sheet bot_kk_fatal_<clip>` on the cut sheet makes loose dark specks transparent:
     patches under `-MinArea` (800 px) whose mean brightness is under `-DarkMax` (100). It also took bot_32's
     dim leftover legs and bot_39's ember specks with dark rings.
   - A smaller `-Close` (6 or 8), without `-Round`, where `-Close 18` filled the gaps between flying chunks or
     shards with slabs.
   - `-FrameBg` for a black wedge or bar at an edge (bot_31 and bot_37 burrow).
   - `-FadeSides 70` where mud or dust runs to the video's sides.
   - Leave deplate-black off on a glowing floor (bot_38): it made black blocks.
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
| bot_10 Ysolde | scared | 89c8a772-403d-427a-b078-1bad3b768e98 | A (0) | 5.2 s | |
| bot_10 Ysolde | dust | a72d9f6f-c296-4fa0-9eae-10275977e528 | A (0) | 9.6 s | deplate-black |
| bot_10 Ysolde | explode | 0155ea3e-7565-4a76-9d47-1654097e154f | C (2) | 9.6 s | deplate-black, `-FrameBg -FadeSides 70 -FadeTop -Crop 0,4,544,703` |
| bot_10 Ysolde | burrow | 592d901c-6158-469b-bdd3-745d2e4eef99 | A (0) | 10.3 s | deplate-black |
| bot_10 Ysolde | happy | d5ac9e67-4a07-4e89-8a76-1f9aaad9c6a9 | D (3) | 9.3 s |  |
| bot_11 Harrow | scared | 84bc997c-3bef-4aa7-829f-8a9aeb5f4627 | D (3) | 5.2 s | |
| bot_11 Harrow | dust | ade2c467-26b9-49a7-9a5a-1ee19708acde | A (0) | 10.9 s | deplate-black |
| bot_11 Harrow | explode | 39dd81c9-ba58-4c49-8d43-a9fbbb507fe2 | C (2) | 10.2 s | `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,720` |
| bot_11 Harrow | burrow | 5a830b0a-69ea-4b69-be70-6a65640e0ab5 | C (2) | 10.3 s | deplate-black |
| bot_11 Harrow | happy | 1d456d21-9fd2-4f70-a4c1-8b170a41919f | B (1) | 9.2 s |  |
| bot_12 Quill | scared | 1c2d0b4d-52e1-4de6-a8f7-c73438bcd8a9 | C (2) | 5.2 s | |
| bot_12 Quill | dust | 10e9f79b-4734-4f16-801e-873ea2ff7c78 | D (3) | 11.3 s | deplate-black (B, with lightning, left dark boxes) |
| bot_12 Quill | explode | ecf0d6a6-5041-4966-a77b-661a3cb2d96b | A (0) | 9.4 s | `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,699` |
| bot_12 Quill | burrow | f729716e-a683-4943-b76e-27225f32e198 | B (1) | 10.6–12.3 s | deplate-black |
| bot_12 Quill | happy | 868ccd9b-8ca4-4fee-90f2-a75d216ccb18 | D (3) | 9.8 s | (dark boxes round the torches: -Outside ate into the dark robe, so left as cut) |
| bot_13 Morwen | scared | 2877e3b4-e00a-42b4-9977-e12c9b209c82 | B (1) | 5.2 s | |
| bot_13 Morwen | dust | 76616a6c-fe07-4e2f-b2b4-1c09a7a4fb9c | C (2) | 10.2 s |  |
| bot_13 Morwen | explode | e6a8609a-fe49-4e21-b9e7-3b20cbc68b18 | D (3) | 9.6 s | `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,720` |
| bot_13 Morwen | burrow | 0e761d3c-83f0-48d1-bbc0-bf8fb5a48b84 | D (3) | 11.0 s |  |
| bot_13 Morwen | happy | e925058f-3188-4cee-8c97-0b8b93540760 | A (0) | 9.2 s |  |
| bot_14 Kaldrek | scared | 6780a614-00c9-4643-b01a-3025d4a64e74 | C (2) | 5.2 s | |
| bot_14 Kaldrek | dust | 045fe47d-cda1-42cd-94a3-bbdebe16f529 | A (0) | 10.2 s |  |
| bot_14 Kaldrek | explode | 27063421-2340-4bd5-ae74-dda9b5536680 | A (0) | 10.1 s | `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,720` |
| bot_14 Kaldrek | burrow | 6ce8533b-71dc-4962-9013-3335638f5b17 | C (2) | 10.5 s |  |
| bot_14 Kaldrek | happy | 515c54b8-f1f4-40ab-b645-240d9b974693 | A (0) | 9.4 s | (dark boxes round the torches: -Outside ate into the dark robe, so left as cut) |
| bot_15 Vaelis | scared | a45010c0-6ce0-4f60-817a-c3499dced296 | B (1) | 5.2 s | |
| bot_15 Vaelis | dust | 5e8b4a00-8818-4d48-a357-2eaee186b9ad | C (2) | 9.8 s |  |
| bot_15 Vaelis | explode | cdb25343-d372-4b56-bb6e-3ca0e1cfa487 | C (2) | 9.3 s | deplate-black, `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,703` |
| bot_15 Vaelis | burrow | f650022a-83ae-4d9f-a5ab-fc3b5f02d1fe | A (0) | 10.2 s |  |
| bot_15 Vaelis | happy | f5a46336-2b58-48a8-9c0b-3401d7bec0d1 | C (2) | 9.7 s |  |
| bot_16 Gorran | scared | 151e5d49-2769-4f84-9b5b-0cac2148d915 | A (0) | 5.2 s | |
| bot_16 Gorran | dust | 2b6c1a2c-8524-40a6-8fce-3381550ce067 | A (0) | 10.7 s |  |
| bot_16 Gorran | explode | 77342591-b538-4d6d-8598-d6ebcc671cbf | D (3) | 9.8 s | `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,688` |
| bot_16 Gorran | burrow | 623b7b5f-94e8-46fe-ba73-fb16c76fd61e | C (2) | 10.3 s | deplate-black |
| bot_16 Gorran | happy | 585cf9cc-5b4d-413e-8d8c-854c486d59d2 | A (0) | 9.3 s | (dark boxes round the torches: -Outside ate into the dark robe, so left as cut) |
| bot_17 Ashkar | scared | 55e51869-c2bb-4cb7-9d11-527026b3bac9 | A (0) | 5.2 s | |
| bot_17 Ashkar | dust | 393b67aa-ea29-4ad2-9295-1e29186e1120 | D (3) | 10.8 s |  |
| bot_17 Ashkar | explode | 36854746-db29-4d5b-8891-e673ac0628f3 | C (2) | 10.3 s | `-FrameBg -FadeSides 70 -FadeTop -Crop 0,2,544,718` |
| bot_17 Ashkar | burrow | 00139f52-c959-4dc3-8d87-c2e3541b1178 | D (3) | 10.3 s |  |
| bot_17 Ashkar | happy | 0819e163-99a9-4df5-8412-2eaa3c89e05d | A (0) | 9.4–11.1 s | deplate-black `-Plate frame_00.png -Outside` |
| bot_18 Malachar | scared | de5a15ac-b4ad-4d12-b438-27cf1b63c8ed | C (2) | 5.2 s | |
| bot_18 Malachar | dust | 4023735f-1a8c-43a2-809f-56f53c1c5853 | A (0) | 9.3 s | deplate-black |
| bot_18 Malachar | explode | a4bdaf98-871f-4970-b754-4f93ca991111 | A (0) | 9.7 s | deplate-black, `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,702` |
| bot_18 Malachar | burrow | aac97131-d326-48a2-960d-cb1408f05554 | B (1) | 10.7 s | deplate-black |
| bot_18 Malachar | happy | 06d77060-e510-4775-b88e-1905c8aa5edc | C (2) | 9.8–12.5 s |  |
| bot_19 Fornak | scared | db943042-005a-447f-810c-bdad447854ef | A (0) | 5.2 s | |
| bot_19 Fornak | dust | 5f894d30-b79b-45f6-8287-44775851c96e | C (2) | 11.1 s |  |
| bot_19 Fornak | explode | 6b3ad0a8-5b16-49b9-b64a-f8391f2bf0dd | C (2) | 10.1 s | deplate-black, `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,679` |
| bot_19 Fornak | burrow | 5b78f920-1af0-4c81-81c2-f960fecc631d | B (1) | 10.7 s | deplate-black |
| bot_19 Fornak | happy | ce3bd211-8447-48b7-bf12-e489c4009aef | A (0) | 9.3–12.0 s |  |
| bot_20 Oriel | scared | 6602e11f-74f8-4fab-a473-40c9aa3c30e4 | B (1) | 5.2 s | |
| bot_20 Oriel | dust | a43f07cc-86fa-41be-9736-a14dab3fe711 | D (3) | 9.6 s |  |
| bot_20 Oriel | explode | e588ba5b-648d-4042-8d81-4a2a6e1307c0 | B (1) | 9.3 s | `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,709` |
| bot_20 Oriel | burrow | 2d4b595e-9a4f-4921-b680-7d79f7e5274a | D (3) | 10.2 s |  |
| bot_20 Oriel | happy | 4ede0f9e-82bd-4ffe-8aff-8a331513bbb1 | C (2) | 9.3 s |  |
| bot_21 Draxus | scared | 5d4b03e0-5168-4e5f-9388-7282c9f838c8 | B (1) | 5.2 s | |
| bot_21 Draxus | dust | 33a4672b-54f7-4e2f-886e-36d6c725f54f | D (3) | 10.0 s |  |
| bot_21 Draxus | explode | 60ca1545-6f95-48b6-a741-7980fba3b3b2 | A (0) | 9.6 s | `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,720` |
| bot_21 Draxus | burrow | 92d49874-6c7a-483f-b0fc-9a0968df57be | B (1) | 10.0 s |  |
| bot_21 Draxus | happy | de72b603-90c7-4722-a1c6-364da6090db9 | B (1) | 9.5–12.0 s |  |
| bot_22 Tessra | scared | e6107967-3713-4914-ac06-8732ad3241be | C (2) | 5.2 s | |
| bot_22 Tessra | dust | bb8fd57f-8b05-4e5d-898b-30f4ce2ab6d6 | B (1) | 9.6 s | deplate-black |
| bot_22 Tessra | explode | 9e61b5b1-47bd-44b2-acc4-ccefca3b12e2 | A (0) | 9.6 s | deplate-black, `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,708` |
| bot_22 Tessra | burrow | b7caba2e-55f6-4ec5-bc18-5b927a0d2e4c | A (0) | 10.0 s | (not deplated: it erased the pit) |
| bot_22 Tessra | happy | 08a653d8-dc4c-45bd-8136-596e32b3350b | C (2) | 9.5 s | deplate-black |
| bot_23 Vorm | scared | a63d83e0-ceb4-4819-99c8-711896ffbaa3 | B (1) | 5.2 s | |
| bot_23 Vorm | dust | 52c28451-a5b0-44be-b967-5cede2d15d23 | D (3) | 9.6 s |  |
| bot_23 Vorm | explode | 4d14a1ef-81c0-458b-b905-75455d8de064 | B (1) | 9.3 s | `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,692` |
| bot_23 Vorm | burrow | 48eb7132-7433-4e17-92b9-0096acedc644 | B (1) | 10.2 s |  |
| bot_23 Vorm | happy | f0a9d8c1-30db-46f8-b293-615562a26464 | C (2) | 9.5 s |  |
| bot_24 Kestran | scared | 3c858890-f1cc-422d-a017-bb488542f714 | C (2) | 5.2 s | |
| bot_24 Kestran | dust | 48e126a3-3531-4578-97b7-0548cf3f24ec | B (1) | 10.8 s | deplate-black, `-FrameBg -Crop 0,0,544,720` (resent at Low, "never stands up"; the first job 73c6ac8e stood up in every take) |
| bot_24 Kestran | explode | cf27463e-8b02-4642-adcd-2df6c64cc82d | B (1) | 9.6 s | `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,720` (A striped in the dark cloud) |
| bot_24 Kestran | burrow | 123b0ac2-e581-4f03-afe9-db7b4f4f8860 | B (1) | 10.5 s | `-FrameBg -Crop 0,0,544,720` (every take rises; B is back in the scared pose by 10.5 s) |
| bot_24 Kestran | happy | 1b52999f-6e76-4d83-b6c1-b7ad2e69bb50 | B (1) | 9.2–12.2 s | deplate-black (every take stands up; rising in joy reads fine) |
| bot_25 Ezariel | scared | 80f6113d-1cfc-4914-b587-a8b5e195adae | D (3) | 5.2 s | |
| bot_25 Ezariel | dust | 5ae67500-9183-4fdf-8f37-46de529335ee | B (1) | 9.6 s |  |
| bot_25 Ezariel | explode | f6b581f0-b80a-44ce-8767-54b606c94da3 | D (3) | 9.6 s | `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,693` |
| bot_25 Ezariel | burrow | e894769f-d460-4b97-beb9-087174aae5fd | A (0) | 9.6 s |  |
| bot_25 Ezariel | happy | 19296ab1-6efc-4557-807f-dd74f3c91e03 | C (2) | 9.3 s |  |
| bot_26 Nyxar | scared | db559460-d572-478f-b3bb-207052213a55 | B (1) | 5.2 s | |
| bot_26 Nyxar | dust | df64591d-250f-45cd-9754-72e8869d759a | C (2) | 9.6 s | deplate-black |
| bot_26 Nyxar | explode | 3f545ba9-a452-4ba7-891e-647d47bdf2f7 | C (2) | 9.6 s | `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,712` |
| bot_26 Nyxar | burrow | d60f4c10-cb77-4919-a837-9b32278cda11 | A (0) | 10.0 s | `-FadeSides 70 -Crop 0,0,544,712` (the mud ran to the video's edges) |
| bot_26 Nyxar | happy | b75b6ec7-807d-4c2f-bcc9-0aca755efac2 | D (3) | 9.8–12.1 s | (the only take that stays kneeling) |
| bot_27 Brontus | scared | ff8bd659-43b3-4ad3-8462-ac5269ad0095 | A (0) | 5.2 s | |
| bot_27 Brontus | dust | d443b931-dc61-41ef-bdf4-2f8063e58236 | D (3) | 11.5 s | (every take stands up first and kneels again by 11.3 s) |
| bot_27 Brontus | explode | f28318b4-fcb4-4893-b80c-40da1ea13bac | C (2) | 9.7 s | deplate-black, `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,697` |
| bot_27 Brontus | burrow | e346061d-ae76-479e-92d3-d206c1e7d6d2 | B (1) | 10.3 s | deplate-black, `-FadeSides 70 -Crop 0,0,544,697` (brown mud kept) |
| bot_27 Brontus | happy | 9b390a77-dcb6-48b6-b74e-d6eab8134e7b | A (0) | 9.4–12.2 s | (every take stands up; arms flung high) |
| bot_28 Cindra | scared | d8aea5a8-9bd8-4d4f-84b2-b2687063cfec | B (1) | 5.2 s | |
| bot_28 Cindra | dust | ae5b5d6e-d008-4775-8020-4666ca42709c | D (3) | 10.6 s | deplate-black |
| bot_28 Cindra | explode | 8fbe1e5c-cdd5-4a78-98a8-52dc6f93913f | B (1) | 9.7 s | deplate-black, `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,699` (resent with `she is completely gone, not even her legs or boots remain`: the first job 412863a8 left her whole in three takes and her brass legs standing in the fourth) |
| bot_28 Cindra | burrow | e85e486b-f138-456f-80d0-9c118083e7e6 | B (1) | 10.3 s | deplate-black |
| bot_28 Cindra | happy | f8d7539f-2a66-4082-a689-1a5d325d328a | A (0) | 9.6–12.6 s | (straightens up on her knees, arms up) |
| bot_29 Verdane | scared | d801ed79-5d1d-4612-a14d-e4ce66cba376 | B (1) | 5.2 s | |
| bot_29 Verdane | dust | 1ab0ab20-df02-4ccd-af9c-1f15be95ef50 | C (2) | 11.2 s | (every take stands up first and crouches again by 11.1 s; C shatters) |
| bot_29 Verdane | explode | 185ac5d6-1687-435b-8bc3-0aa428465686 | B (1) | 9.8 s | deplate-black, `-FrameBg -FadeSides 70 -FadeTop -Crop 0,0,544,687` |
| bot_29 Verdane | burrow | 50853817-bcb7-4943-8ccf-cf6275bed18f | C (2) | 11.0 s | `-FadeSides 70 -Crop 0,0,544,687` (stands up first; C crouches again, then sinks) |
| bot_29 Verdane | happy | 1a7fe813-5f73-444c-b272-62cab47936f8 | C (2) | 9.4–12.0 s | (straightens up on her knees, arms open) |
| bot_30 Ostrum | scared | d4b18cc2-220b-48bc-a196-5df78e1331f6 | B (1) | 5.2 s | |
| bot_30 Ostrum | dust | 23c018c5-f3e5-43e2-921c-a20b07bddcbf | D (3) | 9.9 s | `-Close 6` (`-Close 18` filled the gaps between the flying chunks) |
| bot_30 Ostrum | explode | dd10b841-4bfb-4d43-ad3b-396423bf20b5 | B (1) | 9.7 s | desmoke, `-Close 6 -FrameBg -FadeSides 70 -FadeTop`, despeckle (his brass boots stay standing in every take, and in the resend 65066388; B is the only take that stays down) |
| bot_30 Ostrum | burrow | fd58daf3-4b5f-45b1-a898-6163cb8035f6 | C (2) | 10.2 s | (sinks into a grey mound) |
| bot_30 Ostrum | happy | 7c5f1321-0140-4071-8da3-77b28eb3b6b5 | D (3) | 9.1 s | |
| bot_31 Thalos | scared | 0c64c375-7eb9-40f3-bbf0-f9bf31e6ed01 | A (0) | 5.2 s | |
| bot_31 Thalos | dust | d05ba28b-0358-41c4-9c4c-b49d7dbb1ee3 | D (3) | 11.2 s | |
| bot_31 Thalos | explode | e512aa8f-81a8-4498-ba33-622d37db91cc | C (2) | 9.6–10.7 s + 11.35 s–end | desmoke from frame 15, `-FrameBg -FadeSides 70 -FadeTop`, despeckle (resent with "completely gone": no take of 649b4dfb popped; spliced past a zoomed cape at 10.8–11.3 s) |
| bot_31 Thalos | burrow | 5c073891-ef2a-4c25-8240-20388d5f5440 | D (3) | 10.6 s | deplate-black, `-FrameBg` (a black wedge at the top edge otherwise) |
| bot_31 Thalos | happy | e51bc567-a258-45e7-aefd-1801dd92771f | B (1) | 9.0 s | |
| bot_32 Ravenna | scared | 2afb1243-b3e1-455f-b9f3-317dff60dcbd | C (2) | 5.2 s | `-Close 18 -Round` (with `-Close 3` her dark steel suit cut see-through, as in her shipped sheets) |
| bot_32 Ravenna | dust | 2b1805f5-e292-4c69-be74-11517005fff1 | C (2) | 10.4 s | `-Close 6`, no `-Round` (resent at Low with "never stands up": she stood up in every take of c60576cd) |
| bot_32 Ravenna | explode | c1c358b0-da3a-4aa3-81ce-c11145d645a3 | D (3) | 9.8–10.5 s + 10.9 s–end | desmoke from frame 14, `-Close 3 -FrameBg -FadeSides 70 -FadeTop`, no `-Round`, despeckle (spliced past her standing up at 10.55–10.85 s; despeckle took her dim leftover legs; the resend b9231d8d left her legs in every take) |
| bot_32 Ravenna | burrow | b95796a1-6bcd-4904-a5a1-a77b4bae0b6a | D (3) | 10.6–12.2 s | (sinks into a dark red pool) |
| bot_32 Ravenna | happy | 83d8631e-c460-4823-98ec-667a4f84c0c6 | D (3) | 9.0 s | (stands up, holds both arms up) |
| bot_33 Gundrik | scared | 526a2754-d364-4d59-84a5-735845296c0f | A (0) | 5.2 s | desmoke |
| bot_33 Gundrik | dust | 9ae9518f-73de-47de-a187-cf0a7f06d032 | C (2) | 11.0 s | desmoke |
| bot_33 Gundrik | explode | ff2ad1a0-17de-49c0-9bbf-c57393db47da | D (3) | 9.9 s | desmoke, `-FadeSides 70 -FadeTop` (his staff stays on the floor) |
| bot_33 Gundrik | burrow | 483dafa6-8cd4-426f-b69e-34b00de337a3 | D (3) | 10.6 s | desmoke, `-FadeSides 70` (the mud strip runs to the edges) |
| bot_33 Gundrik | happy | aba70eb9-6609-4659-bfa9-034107d5244a | D (3) | 9.3 s | desmoke |
| bot_34 Skelm | scared | f685e14b-7e55-4808-9591-ea506d727260 | B (1) | 5.2 s | |
| bot_34 Skelm | dust | 515dc233-c2a2-4d48-8967-ab59be5653c6 | C (2) | 11.2–12.5 s | (every take rises first) |
| bot_34 Skelm | explode | a5249171-0948-4d3e-ad10-9c02b861e305 | D (3) | 9.9–12.3 s | `-FadeSides 70 -FadeTop` (two small sticks stay on the floor in every take) |
| bot_34 Skelm | burrow | a3d0dcf0-9eec-4f8d-94fc-6460ac920424 | D (3) | 10.9–12.6 s | `-FadeSides 70`, despeckle |
| bot_34 Skelm | happy | 8b3cc174-6d47-40cc-82a6-ceec6611e6f3 | D (3) | 9.4 s | |
| bot_35 Neve | scared | 507dbb5d-d951-413f-9e8a-3d4fecece722 | A (0) | 5.2 s | desmoke |
| bot_35 Neve | dust | b4ae0b72-70e1-424e-8695-7a3e643f4235 | A (0) | 10.2 s | desmoke (the only take that stays down) |
| bot_35 Neve | explode | 5e8024c2-8f45-4bf2-8044-125cba21af4a | C (2) | 9.8 s | desmoke, `-FadeSides 70 -FadeTop` (resent with "completely gone": in 17d2f370 she stayed whole or vanished between two frames) |
| bot_35 Neve | burrow | f0b808cc-c2f8-4b97-a7bb-c71bb3f9fba8 | C (2) | 11.0–12.4 s | desmoke |
| bot_35 Neve | happy | 2eff7be4-f30e-4267-8e86-35e168974e6c | B (1) | 9.4 s | desmoke |
| bot_36 Vortigan | scared | 84ac84f4-9207-4fd6-8097-73be4798f9a6 | C (2) | 5.2 s | desmoke, despeckle (some smoke still clings to his left side) |
| bot_36 Vortigan | dust | 57c4ee4f-dbed-4f4a-9cab-969007c9ad33 | D (3) | 11.2 s | desmoke, despeckle |
| bot_36 Vortigan | explode | d78446ce-bc63-4df8-9c98-cdadc1473616 | B (1) | 10.2 s | desmoke, `-FadeSides 70 -FadeTop`, despeckle (resent with "not even his legs or boots remain": 2563ff1b left his boots standing; here they topple into the heap) |
| bot_36 Vortigan | burrow | 85945496-34eb-4456-a140-557e6d5a31f2 | D (3) | 11.0 s | desmoke, despeckle |
| bot_36 Vortigan | happy | e7eac5ef-336d-49d6-bac8-4d749ce89870 | B (1) | 9.3 s | desmoke, despeckle |
| bot_37 Mirelle | scared | c28e3d83-4158-460b-a328-f6927a659fbf | C (2) | 5.2 s | (her dark robe is see-through, as in her idle sheet) |
| bot_37 Mirelle | dust | 454945c8-b79f-4b2e-be29-bc985c6ec4be | A (0) | 10.7 s | |
| bot_37 Mirelle | explode | d2b31337-f318-42f3-80ce-720edb8d2b08 | D (3) | 10.1 s | desmoke, `-FrameBg -FadeSides 70 -FadeTop`, despeckle |
| bot_37 Mirelle | burrow | f6c5e999-1efb-491a-9365-d5fd3bd7c8e5 | D (3) | 10.4 s | `-FrameBg` (a black bar at the left otherwise) |
| bot_37 Mirelle | happy | 2c9511cd-2c28-4b99-85da-bd8337249e5f | C (2) | 9.2 s | |
| bot_38 Azurak | scared | bc2bbc73-5a7a-468e-952e-1b0b9e81f7a0 | C (2) | 5.2 s | |
| bot_38 Azurak | dust | aa38d92c-0174-4b89-8b7d-0205b4c4a625 | D (3) | 10.6 s | `-FrameBg` (his blue floor glow stays as a soft dome behind the heap: deplate made black blocks, desmoke ate his armour) |
| bot_38 Azurak | explode | 7506c3f4-c8ad-42b2-bd16-7b91a5855055 | B (1) | 9.7 s | `-FrameBg -FadeSides 70 -FadeTop` (the glow dome stays) |
| bot_38 Azurak | burrow | 16e8d2ce-096b-4cad-8b1d-f89e981703ff | C (2) | 10.8 s | `-FrameBg -FadeSides 70` |
| bot_38 Azurak | happy | e13c1b3a-81ef-432f-a5c4-d7686cf6c774 | B (1) | 9.3 s | `-Close 8` (`-Close 3` cut his dark armour see-through, `-Close 18` left slabs between the arm and the halos) |
| bot_39 Pyrrhus | scared | 2d159743-51ba-4ce9-a6b5-6ae3f35ba33f | D (3) | 7.4–9.0 s | despeckle (resent at Low with "never stands up": he stood up in every take of 019681af; here he stands up too and is back down by 7.6 s; the furnace smoke plume stays) |
| bot_39 Pyrrhus | dust | 1b20ea9c-3d3e-48ad-92b6-3e6f1e422a21 | C (2) | 10.8 s | desmoke from frame 28, despeckle, `-FadeSides 70` (resent with "instantly freezes in place": in dece6e40 he turned into a boulder that never crumbled) |
| bot_39 Pyrrhus | explode | 41cc893c-372c-4a5a-97f9-30d1fc8c4a65 | B (1) | 9.8–10.4 s + 10.85 s–end | desmoke from frame 14, `-FadeSides 70 -FadeTop` (spliced past him standing up behind the cloud) |
| bot_39 Pyrrhus | burrow | 83aaa8f3-8053-4cfc-880f-59efab6f0724 | C (2) | 10.6–11.3 s | despeckle (weak: he sinks behind a black ground until only his glowing head shows; every take stands up and zooms first, the resend 8417fd8d too) |
| bot_39 Pyrrhus | happy | b6cca73e-9e90-4dd6-9272-1127ffa079b9 | B (1) | 9.3 s | (stands up with his arms spread; the resend 88b90d11 stood up too) |

Each opponent is cut with its own flags (art/enemies/PLAN.md: bot_05 `-BlackBg -Close 18`, bot_06 `-BlackBg -Haze`,
bots 7–29 `-BlackBg -Halo 30` (and per bot `-FrameBg`, `-Close 6`, `-Haze` as in the PLAN.md table), bot_03/04 `-BlackBg -FrameBg`, bot_01 none) plus the extras.

Bots 30–39 use `-BlackBg -Halo 30` plus these flags:

| Flags | Bots |
|---|---|
| `-Close 18` | 30 |
| `-Close 3` | 31, 37, 38 |
| `-Close 18 -Round` | 32 (changed for the clips) |
| `-Close 3 -FrameBg` | 33 and 36 (both changed for the clips), 35, 39 |
| `-Close 3 -FrameBg -Shadow` | 34 |

Every clip of theirs is cut with `-Crop 0,0,544,H`, H as printed by its scared cut:

| Bot | 30 | 31 | 32 | 33 | 34 | 35 | 36 | 37 | 38 | 39 |
|---|---|---|---|---|---|---|---|---|---|---|
| H | 672 | 700 | 708 | 694 | 720 | 720 | 698 | 710 | 716 | 681 |

desmoke limits (`-Hi`/`-Chroma`): 70/12 by default (bot_33); 70/256 for bots 31, 35 and 39; 45/256 for bot_36
(higher ate his shadowed bronze); 110/24 for bot_32. despeckle limits (`-MinArea`/`-DarkMax`): 800/100 by
default; 4000/90 for bot_30; 2500/90 for bot_36.

An earlier round (one clip per fatality extending the defeat directly; jobs a60cd2ab, 7e4f51dc, 08f022b9,
24ef265f, ed115bf9, and the failed polymorph 9641a559) was replaced by this design.
