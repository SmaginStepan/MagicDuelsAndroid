# Fatalities

After a won duel (from the second one on: the first is the tutorial) the victory card has a big **Finish
him! / Finish her! / Finish it!** (`EnemyAvatar.female`; the dummies are "it") and under it two small
buttons, **Continue** and **Choose fatality**. Finish plays your fatality at once (the last one you picked or
bought, its name under the button) or, with none of your own, opens the shop. Choose fatality opens
"Choose a fatality": an owned one plays and becomes the default, a locked one opens its unlock popup.
The fatality then plays (`GameView.drawFatality`): the screen darkens, the
beaten opponent zooms in a little right of the middle, your avatar steps in on the left and plays its
cast clip, a big fireball flies, and the opponent burns away; its remains fade out, then a tap goes on.

Fatalities are shop items (`ui/Fatalities.kt`), each at the normal or the premium price; none is free.

| Fatality | Price | Preview |
|---|---|---|
| **Immolation** (fire): the opponent bursts into flat orange flames and burns down to smoke and ash | normal (10) | `fatality_fire.webp`: frame 9 of bot_04's burn |

## Making an opponent's burn clip (fire)

Each opponent can have its own clip; one without it gets a burn drawn in code (a fire line climbing the
defeated pose, flat orange flames, grey smoke), so every opponent can be finished.

1. **Extend its defeat video in Midjourney.** Open the defeat job (art/enemies/PLAN.md, the picked index),
   *Extend video → Extend manually*, motion **High**, and replace the prompt with:
   `the defeated {who} slumped on {his/her} knees suddenly bursts into roaring orange flames, the fire spreads
   from the ground up over the whole body, {clothes and cybernetics}, the figure chars black, crumbles and
   burns away completely into glowing embers and grey ash that drift upward and fade, until nothing is left
   but a few dying embers on the empty background, mouth closed and silent, static camera, no camera
   movement, same plain pure black background`.
   One job gives 4 takes of 9 s (the first 5.2 s are the old defeat), about 8 min of Fast time.
2. **Pick a take** from a contact sheet of the part after 4.8 s: the figure must not survive the fire.
3. **Pull the frames** from 5.2 s to the end (48, `#grab` video screenshots at the video's own size) into
   `anim/bot_kk/burn_raw/`, then build `anim/bot_kk/burn/frame_00..39.png`: **40 frames** (8 × 5),
   dropping the still start and anything off-story (a take where the figure stands up again: cut it and
   cross-fade over the gap), padding with the last frame.
4. **Cut it** with the opponent's own flags plus `-FrameBg -Only burn` (the fire tints the background):
   `tools/art/cut-avatar.ps1 -Art art\enemies -Prefix '' -Avatar bot_kk -BlackBg … -FrameBg -Only burn`.
   The burn takes no part in the crop, so nothing else changes; check that the printed crop and frame size
   match the opponent's other sheets.
5. Add `burnRes = R.drawable.bot_kk_burn` to its `EnemyAvatars` entry.

## Made so far

| Opponent | Extend job | Take | Frames used |
|---|---|---|---|
| bot_04 Tamsa | a60cd2ab-9bae-4bdd-ad49-e26ee28ee15e (from defeat 5eeed165-…, 1) | **B** (index 1) | raw 4–18, a 3-frame cross-fade, raw 27–47, last frame doubled (she stood up again at 19–26) |
