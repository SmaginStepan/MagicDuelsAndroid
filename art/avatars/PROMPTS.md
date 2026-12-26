# Player avatar prompts (Midjourney)

The three free avatars the player will choose from in Options. More (paid) avatars will follow in
the same style. All are 928×1232 (3:4) on a plain white background, so they can be cut out like the
training dummy (`tools/art/cut-sprite.ps1`).

## Style

The first round used the training dummy's richer flat style (jobs 2baeb432-…, 918a3b64-…,
2c576ac4-…). You wanted the avatars flatter, less detailed, darker and more serious, so every
avatar uses this tail:

```
stern serious expression, dark and moody, full body, three-quarter view facing right, standing, centered, the whole figure fits in the frame with space around it, minimalist flat 2D fantasy game art, bold simple shapes, very little detail, limited dark muted palette with one glowing accent color, flat colors with hard-edged two-tone shading, no outlines, no texture, on a plain pure white background --ar 3:4 --s 150 --no 3d, render, realistic, photo, painterly, sketch, texture, intricate detail, gradient background, backdrop, floor, ground shadow, text, border, frame, multiple characters, cute, smile
```

## The three free avatars

| Avatar | Start of the prompt | Job | Pick | File |
|---|---|---|---|---|
| Bearded mage | `flat 2D fantasy game art of a grim old archmage with a long grey beard and a hooded deep navy robe, tall dark pointed hat, holding a gnarled black staff topped with a cold white glowing crystal,` | be35030a-deca-4420-ba44-b24ef2ad4456 | 3 | `originals/mage.png` |
| Sorceress | `flat 2D fantasy game art of a severe dark sorceress with long black hair, high-collared deep crimson and black robe, holding a slender dark staff topped with a glowing violet crystal,` | 5b588c47-df09-4d52-885d-b31d2efbbdd1 | 3 | `originals/sorceress.png` |
| Conjurer | `flat 2D fantasy game art of a dark-skinned battle conjurer in his forties with short black hair, a long high-collared dark green and black coat-robe with simple gold trim, holding a carved dark staff with a glowing amber crystal,` (+ `--no turban, headwrap, headdress, tribal patterns, ethnic patterns, jewelry`) | 1081eea9-0463-469a-a94b-c8d285cb8700 | 4 | `originals/conjurer.png` |

The conjurer was redone twice. The first versions wore a wrapped headdress and West African patterned
robes (c0375825-…); you wanted him less "oriental", dressed like the other two. A hooded-robe variant
(31c6a777-…) wasn't chosen.

## Cast animations (three per avatar)

Each avatar's image went through **Animate image → Animate manually**, **Low** motion, **without Loop**:
every clip ends on the throw, with the magic flying off to the right toward the field. In the game the
avatar then eases back into its idle pose. There were three prompts per avatar, with `{who}` = the old
wizard / the sorceress / the conjurer and `{col}` = cold white / violet / amber. Each prompt asks for
silence, because the first round's characters moved their lips as if talking:

1. `{who}, mouth closed and silent the whole time, no talking, no lip movement, slowly raises the staff while bright {col} magic gathers and swirls around the crystal, then at the very end swings the staff forward and launches a glowing {col} magic bolt that flies off to the right out of the frame, static camera, no camera movement, same plain white background`
2. `{who}, mouth closed and silent the whole time, no talking, no lip movement, draws the free hand back while a glowing {col} orb of magic grows in the palm, then at the very end hurls the orb forward and it flies off to the right out of the frame like a comet, static camera, no camera movement, same plain white background`
3. `{who}, mouth closed and silent the whole time, no talking, no lip movement, plants the staff and channels {col} magic, glowing runes spinning around the crystal and growing brighter, then at the very end points the staff to the right and fires a blazing {col} magic projectile that streaks out of the frame, static camera, no camera movement, same plain white background`

Each job gave four 5 s videos (544×720). I picked the variation that ends with the staff or hand thrust
toward the field, and skipped ones where the camera zooms, the character turns away or leaves the
frame:

| Avatar | cast1 (raise, bolt) | cast2 (orb throw) | cast3 (channel, projectile) |
|---|---|---|---|
| Mage | (replaced by Google Flow, see the end of this file) fb38e59e-…, 3 | a3085e15-…, 3 | 1d9cbac2-…, 3 |
| Sorceress | (replaced by Google Flow, see the end of this file) 254734d0-…, 4 | ebedaa5a-…, 1 | 8848498a-…, 3 |
| Conjurer | (replaced by Google Flow, see the end of this file) c8a959af-…, 4 | 4bc7f7fe-…, 3 | 15328e03-…, 4 |

The first set of animations (looped, with the magic fading instead of being thrown, and lip movement)
was ddeff857-…, 7b7a6b07-…, 0963cf2a-… (mage), 513884a8-…, f268fb56-…, 1a00a95d-… (sorceress) and
939c5aaa-…, e5cbeeb8-…, c40ba1d2-… (conjurer).

- `anim/<avatar>/cast1..3/frame_00..47.png` (not in git: 100 MB; pull them again from the videos above) —
  48 frames evenly over each clip, first to last frame, taken in the browser
  (video seeked, element screenshotted).
- `tools/art/cut-avatar.ps1 -Avatar <name>` removes the white background (fill from the border, plus
  any enclosed near-white pocket of a dozen pixels or more, `-PocketMin`, joined through corners too;
  the sorceress is cut with `-PocketMin 4` for a one-pixel crack of background in her robe's folds; coloured crystal light stays; the outline is
  trimmed by two pixels and its edge darkened, so the
  video's white blur leaves no light rim) with one crop for all frames. Run with `-Height 300 -Cols 8`; it
  writes `res/drawable-nodpi/avatar_<name>.webp` (idle: cast1's first frame) and
  `avatar_<name>_cast1..3.webp` (8×6 sheets of 232×300 frames). The paid avatars' animation sheets go to the
  `extraanims` asset pack instead (`extraanims/src/main/assets/anim/`, 2026-12-26; `tools/art/sheet-dir.ps1`
  picks the folder), and `Avatars.kt` names them with `PackArt.id("avatar_<name>_cast1")`.
- In the game (`Avatars.kt`, `GameView.drawPlayerAvatar`): each cast plays one of the three at random,
  always lasting as long as your quickest cast (lane 5, about 3.5 s) and ending with the throw as the shot
  leaves; in a longer cast the avatar stands still until the clip starts (bots: their quickest cast, at
  most 4 s). Neighbouring frames are blended, and afterwards the last pose
  fades back into the idle one over 0.4 s. Only the playing sheet is kept in memory.
  Crystal positions (`tipX`, `tipY`) were measured from the idle frames.

## Defeat animation (one per avatar)

Animate (no Loop, Low motion): `{who}, mouth closed, no talking, no lip movement, is struck by a powerful
magic blast, staggers backwards, {what happens to the staff / robe}, drops the staff and collapses to the
knees, ending slumped on the knees on the ground, defeated and exhausted, static camera, no camera
movement, same plain white background`.

| Avatar | Video | Pick |
|---|---|---|
| Mage | 5b4c95d7-f991-4ebb-82b1-79e69329ba13 | variation 1 |
| Sorceress | 970f3de9-6e2c-4bf9-bf0e-978bf984517d | variation 4 |
| Conjurer | 91f36c0f-dd68-46f1-aa2a-5910a3505022 | variation 1 |

- `anim/<avatar>/defeat/frame_00..47.png`, taken like the casts; `cut-avatar.ps1 -Avatar <name> -DefeatSheet`
  cuts all clips with one crop and also writes `avatar_<name>_defeat.webp` (8×6 sheet) and
  `avatar_<name>_defeated.webp` (the last frame).
- In the game: when you lose, the collapse plays over 2 s and the avatar stays in the last pose; the
  end card then shows `_defeated` (trimmed to the figure) above "Defeated".

## Sorceress, remade with Google Flow (2026-11-27)

Her three casts and her defeat were remade with Google Flow (the google-flow skill), Veo 3.1 Lite,
9:16, x2 each, silent videos, project `fcb5346a-9fc6-44dc-99bd-cb51edbe15bf`. The still: her idle
frame with the floor line removed, padded to 9:16 (720 wide, top at y = 164). Casts use it as **Start
and End** (she returns to the pose; the frames are cut where the magic leaves the frame); the defeat
uses it as Start only. She faces right, which is where Veo throws anyway, so no mirroring. Each prompt
starts `The severe dark sorceress in the crimson and black robe faces the right edge of the frame.
Silent, mouth closed the whole time, no talking, no lip movement.` and ends `Static camera, locked-off
shot, no camera movement, no zoom. The same plain pure white background, no floor, no shadow. Flat 2D
animation in the style of the image, the same flat colours and hard-edged shading.`

| Clip | Action | Pick | Frames used |
|---|---|---|---|
| cast1 | slowly raises the staff while violet magic swirls round the crystal, swings it forward to the right and launches a small violet bolt out through the right edge, then returns to the pose | A (`ANqvLOZXJUzR…`) | 0–4.9 s |
| cast2 | draws the free hand back while a violet orb grows in the palm, hurls it right like a small comet | A (`ANqvLOYWrlYu…`) | 0–5.0 s |
| cast3 | plants the staff upright, two thin rings of violet runes circle the crystal, points it right and a small dark-violet projectile with a short trail streaks out (prompt also: "deep saturated violet magic, no white glare, no bright flash"); remade at your request, x4, pick E: media `ad3f05cd-5673-4ae2-a17d-a2236bf2ac1d` (`ANqvLOYSroGH…`). The first version (`ANqvLOY1-kW4…`, a big pale rune sphere) was dropped | E | 0–4.8 s |
| defeat | struck by a blast from the right, staggers, drops the staff, collapses to her knees, head bowed | A (`ANqvLObGtwVU…`) | 2.1–6.1 s (after the blast, which is too white to cut out on a white background) |

Cut with `cut-avatar.ps1 -Avatar sorceress -DefeatSheet -PocketMin 4 -FigureMargin 0.12 -NoWhite` (crop to the
figure, magic may run past the edges). `-NoWhite` erases the pale white and light-grey parts of the
magic (a swirl's middle, an orb's rim, the inside of the rune rings, spell cores): on the dark game
background they read as flat white patches, so the magic keeps only its coloured parts and is
see-through elsewhere. Her frame has room above the head, so she is drawn with `scale = 1.16`
(`Avatars.kt`). The Midjourney frames are kept in `anim/sorceress_mj/`.

## Mage, remade with Google Flow (2026-11-27)

The same way as the sorceress (above): Veo 3.1 Lite, 9:16, x2 each, silent, project `fcb5346a-…`;
his idle still (floor line removed, padded to 9:16) as Start and End for the casts, Start only for the
defeat; he faces right. Prompts start `The grim old archmage with a long grey beard, in the hooded deep
navy robe and tall pointed hat, faces the right edge of the frame. Silent, mouth closed …`, use icy
blue magic and add `Deep saturated icy blue magic, no white glare, no bright flash.` 80 credits.

| Clip | Action | Pick | Frames used |
|---|---|---|---|
| cast1 | raises the staff while icy blue magic swirls into a sphere round the crystal, swings it forward and launches a bolt to the right | A (`ANqvLObtDcxI…`) | 0–4.6 s |
| cast2 | a frost orb grows in his outstretched hand and streaks off to the right (remade: the first pick, `ANqvLOYnkHDl…`, sent the orb back across him to the left; prompt adds "the orb flies straight away from him to the right … never comes back toward him or passes across his body") | A of the remake (`ANqvLOahWUXg…`) | 0–4.2 s |
| cast3 | a ring of runes round the crystal, then a projectile streaks right | A (`ANqvLOYqcqD9…`) | 0–4.9 s |
| defeat | struck by a blast, staggers, drops the staff, sinks to his knees, head bowed | A (`ANqvLOawbogE…`) | 2.25–6.4 s (after the blast and its motion blur) |

Cut with `cut-avatar.ps1 -Avatar mage -DefeatSheet -PocketMin 1 -FigureMargin 0.12 -NoWhite -ColorToAlpha -ReviveGlow -FadeSides 60`.
His crop already spans the whole video width, so magic and the cloak that run off the video were cut in a
straight line at the frame's side; `-FadeSides 60` fades every clip out over its outer 60 video pixels
(2026-11-29).
His frost magic is white-blue, so erasing white (`-NoWhite`) left holes and pale halos. `-ColorToAlpha`
un-blends every pale or bright-blue pixel outside the figure (his pose in each clip's first frame) from
the white background with the least opacity that explains it: white goes clear, pale blue becomes a
faint pure-blue glow, strong blue stays strong. (`-FillCores` was tried first and dropped.) Drawn with
`scale = 1.10`. The Midjourney frames are kept in `anim/mage_mj/`.

## Conjurer, remade with Google Flow (2026-11-27)

Like the mage: Veo 3.1 Lite, 9:16, x2 each, silent; his idle still as Start and End for the casts,
Start only for the defeat; he faces right. Prompts start `The dark-skinned battle conjurer with short
black hair, in the long high-collared dark green and black coat-robe, faces the right edge of the
frame. Silent, mouth closed …`, use amber fire magic and add `Deep saturated amber-orange magic, no
white glare, no bright flash.` 80 credits. Two clips threw to the **left** (cast 1 B, cast 2 A), so
they were left out.

| Clip | Action | Pick | Frames used |
|---|---|---|---|
| cast1 | an amber vortex at the raised crystal, swings the staff, fire shoots right | A (`ANqvLOaV8Ff_…`) | 0–4.9 s |
| cast2 | a spinning fire orb in his palm, then a burst of flame streaks right | B (`ANqvLOYkgggr…`) | 0–5.5 s |
| cast3 | a ring of amber runes round the crystal, he tilts the staff to the right and fire blasts out of the tip through the right edge (remade: the first pick, `ANqvLOZKbVIM…`, swept the fireball back across him; of 8 retries only this one never crossed his body; prompt: "a small amber fireball forms at the crystal tip, in front of him … No fire ever appears to his left, behind him or over his body") | `ANqvLOZAjngO…` | 0–3.6 s |
| defeat | thrown back by a blast, drops the staff, sinks to his knees, head bowed | A (`ANqvLOZQw_6Y…`) | 1.5–6.0 s (after the violet blast) |

Cut with `cut-avatar.ps1 -Avatar conjurer -DefeatSheet -PocketMin 1 -FigureMargin 0.12 -NoWhite
-ColorToAlpha -HotCores`. `-HotCores` adapts the colour-to-alpha step to fire: amber and orange glow
is un-blended from white too (also over his dark body), a clearly yellow pale pixel (fire's hot core)
stays solid instead of turning olive, and a half see-through pixel surrounded by fire is filled as a
glowing core. Drawn with `scale = 1.09`. The Midjourney frames are kept in `anim/conjurer_mj/`.

Re-cut later (2026-11-28) because white bounds were still visible on the dark game background. The
problems were:
- cream bands round the cast-1 vortex, with a black hole in its eye;
- a cream fill in the cast-3 rune ring;
- a beige crescent;
- the grey blur of the swinging staff;
- a white glint on the dropped staff in the defeat.

`-HotCores` now also:
- fills cores with the fire's own colour (a quarter of the way to white, not half);
- fills a small see-through patch that is pale in the video and walled in by fire (a vortex's eye)
  with a bright yellow core. The empty middle of a rune ring is too big, and a gap walled in by the
  figure isn't counted;
- ends with a pass where pale warm pixels get fire's saturation (cream turns yellow, beige orange),
  grey is un-blended from white to a see-through dark, and other pale tints fade out. Over his own
  pose only clearly pale pixels change;
- fades fire out over 24 px at the clip's sides and top instead of cutting it off straight.

The idle pose is unchanged apart from a slightly richer flame. Left as they are: the open spiral in
the first vortex frame (cast 1, frame 8) and the orb opening as a broken ring (cast 2, frame 13),
one frame each.

**Checking direction.** Before offering a clip, track where its magic is: the centre of the bright,
saturated pixels outside the pose, frame by frame. During the throw it must only move right (in
20ths of the width, e.g. `6 6 7 9 11 14 16`); a dip toward the figure's left side (`15 13 9 7 4`)
means the magic swings behind or crosses the body, and the clip is out, however good it looks in
a few stills.

## Revive (one per avatar, Google Flow, 2026-11-27)

Played in the revive popup when you revive, before the duel starts over (`avatar_<name>_revive.webp`).
Veo 3.1 Lite, 9:16, x2 each, silent, project `fcb5346a-…`, 60 credits. **Start** = the last frame of
the avatar's defeat clip (`anim/<name>/defeat/frame_47.png`, kneeling), **End** = its idle still, so
the clip begins exactly where the collapse ended and finishes in the idle pose. The prompt: `{Who}
kneels slumped on the ground, defeated, head bowed, and faces the right edge of the frame. Silent,
mouth closed … A soft {colour} shimmer gathers around {him/her} like a healing aura and faint motes of
{colour} light drift upward. Slowly {he/she} lifts {his/her} head, {his/her} staff rises from the
ground into {his/her} hand, glowing softly, and {he/she} rises to {his/her} feet, steady and strong
again, ending standing tall in exactly the pose of the last image, holding the staff. {He/She} stays in
place, {he/she} does not walk. The whole clip is the rising motion, {he/she} reaches the standing pose
only at the very end.` plus the usual static-camera, white-background, flat-style ending and `Deep
saturated {colour} glow, no white glare, no bright flash.`

| Avatar | Pick | Frames used | Notes |
|---|---|---|---|
| mage | M2 (`ANqvLOaK6nRG…`) | 0.4–7.3 s | blue aura; the staff appears on his right and swings over in front of his face to his left, as in the idle pose. M1 (`ANqvLOZIkdhP…`) blurred the staff to a glow mid-swing |
| sorceress | S1 (`ANqvLOYdCVjR…`) | 0.3–7.9 s | violet aura; S2 (`ANqvLOYC4e0H…`) washed the whole background pale cream near the end, so it was out |
| conjurer | C1 (`ANqvLOaN-pk4…`) | 0.3–7.3 s | fire at his feet and embers; the staff stays on his idle side. C2 (`ANqvLOa8fw3o…`) had a heavier orange halo |

The 48 frames are in `anim/<name>/revive/`. `cut-avatar.ps1` cuts `revive/` with the other clips and
the same crop (the revive takes no part in choosing it, so the other sheets come out unchanged).
For the revive only:
- its figure mask (for `-ColorToAlpha`) covers both the kneeling and the standing figure;
- its glow fades out over 24 px at the clip's sides and top instead of being cut off in a straight line
  (a crystal held near the edge);
- with `-HotCores`, the white-hot-core rules are off. They took the orange glow hugging his outline and
  the pale staff as it appears for fire cores, and painted a cream rim.

`-ReviveGlow` (mage and sorceress) also un-blends the revive's aura from the white background
whatever its colour, and inside the figure mask too when it is bright, clearly blue or violet
light. Without it the sorceress's violet aura was a flat pale-violet blob and the mage had pale cyan
rims. Their skin, robes, hair, the mage's grey-blue beard and his white crystal never match that rule.

Cut with:
- `cut-avatar.ps1 -Avatar mage … -ColorToAlpha -ReviveGlow -FadeSides 60`
- `cut-avatar.ps1 -Avatar sorceress … -NoWhite -ReviveGlow`
- the conjurer's usual command.

The sorceress's other sheets were restored from git after the re-cut, since the `-NoWhite` rules have
been tuned for the mage since she was cut. Checked on the dark game background: no white or pale
patches, and each last frame matches the idle pose.

## Idle loops (Midjourney, 2026-11-30)

Each avatar breathes in place: Animate the original image (Loop on, Low motion) with `The character stands in place in a calm idle pose, breathing slowly, mouth closed and silent, no talking, the robe and hair sway very gently, the staff crystal glows and pulses softly, small subtle idle motion only, the pose stays the same, keeps facing the same direction the whole time and never turns around, no walking, no casting, seamless loop, static camera, locked-off shot, no camera movement, no zoom, the whole figure stays in frame, same plain white background`.
The videos are 544×720, the casts 720×1280 (Google Flow), so `tools/art/fit-frames.ps1 -Ref anim/<name>/cast1/frame_00.png
-In anim/<name>_mjidle -Out anim/<name>/idle` finds the match (scale 1.3225, 164 px down for all three) and pads the 32
frames to the casts' size. Then the avatar's usual cut command plus `-IdleOnly` writes `avatar_<name>_idle.webp`
(8×4 sheet, same crop).

| Avatar | Idle video (variation) |
|---|---|
| Mage | 0a20c1fd-61fd-40b5-af57-bd33b23d24a5 (2) |
| Sorceress | a38c7c17-503a-4b6d-b98f-76889b5b8fc9 (3) |
| Conjurer | 307ebf92-510b-49d7-adc4-8f31d3afee78 (2) |

## Mage on black, remade with Google Flow (2026-11-30)

All six of his clips were remade on a **plain black background** (replacing the white-background Flow clips above
and his Midjourney idle loop; their frames are kept in `anim/mage_flow_white/`, not in git).

- **Still:** Nano Banana 2.1 (Flow, Image, 9:16, 0 credits) edited `mage_idle_720x1280.png` to black: `Edit this image:
  keep the old archmage exactly the same, same pose, same size, same position in the frame, same flat 2D style, same
  colours, same staff and crystal. Only change the background: replace the white background with a plain pure black
  background. Do not add any rim light, outline, edge glow, halo or light border around him …`. Pick 2 of 4 (a first
  try asked for a blue-white rim light; you asked to drop the light border). Grabbed at 768×1376, fitted to 720×1280 on
  pure black (near-black noise zeroed): `.playwright-mcp/flow/mage_black_720x1280.png`.
- **Clips:** Veo 3.1 Lite, 9:16, x2 each, silent, project `fcb5346a-…`. Every prompt starts `The grim old archmage with a
  long grey beard, in the hooded deep navy robe and tall pointed hat, faces the right edge of the frame. Silent, mouth
  closed the whole time, no talking, no lip movement.` and ends `… The same plain pure black background, no floor, no
  shadow, no light on the background. Flat 2D animation in the style of the image, the same flat colours and hard-edged
  shading. Deep saturated icy blue magic, no white glare, no bright flash.` 140 credits (7 jobs × 20).

| Clip | Frames | Action | Pick | Frames used |
|---|---|---|---|---|
| idle | Start = End = still | breathes, robe and beard stir, crystal pulses | B (`ANqvLObNdxr4…`) | 32 over the whole 7.9 s loop |
| cast1 | Start = End | magic swirls round the crystal, swings the staff, bolt to the right | A (`ANqvLOZjfHvb…`) | 0–3.6 s (to the bolt leaving) |
| cast2 | Start = End | frost orb in his palm, flung to the right (remade: the first two takes, `ANqvLOYlUDDM…`, `ANqvLObwexsx…`, never threw it; the remake adds "with a strong throwing motion … flies fast in a straight line … exits the frame through the right edge within a second. After the throw his hand is empty") | A of the remake (`ANqvLOZ--fK7…`) | 0–3.9 s |
| cast3 | Start = End | rune ring round the crystal, then a beam to the right | A (`ANqvLOZFwcu_…`) | 0–3.6 s |
| defeat | Start only | struck by a blast from the right, sinks to his knees, head bowed | B (`ANqvLObCUZC6…`) | 3.6–6.0 s (after the blast) |
| revive | Start = defeat's last frame, End = still | icy blue shimmer, the staff rises, he stands up | A (`ANqvLOZan3XO…`) | 0–7.87 s |

Cut with `cut-avatar.ps1 -Avatar mage -DefeatSheet -BlackBg -Halo 80 -Haze -Close 18 -FigureMargin 0.12 -FadeSides 60`.
`-Close 18` keeps his near-black staff solid (with the default it had holes); `-Halo 80` and `-Haze` make the dim blue
glow round the magic see-through (with `-Halo 30` it stood in dark patches 40–50 px round the bolt and the revive aura).
Drawn with `scale = 1.06` (the figure fills 83% of the frame's height, 80% before), crystal at 0.182, 0.217.

## Lich (skeleton mage), premium avatar, 35 essence (2026-11-30)

**Image** (Midjourney, Fast): three directions on a plain black background with the avatars' usual style tail
(`… three-quarter view facing right … on a plain pure black background --ar 3:4 --s 150 --no … white background, gore,
blood`): A a violet hooded lich with a green crystal (`d6c077a1-67d5-46a2-ac23-3b99078a0ae8`), B a crowned skeleton
king with a cyan soul flame (`cb4e8bf4-…`), C a crimson-eyed necromancer (`e63ca3bb-…`). You picked **A3** (index 2):

```
flat 2D fantasy game art of a skeleton mage, a lich with a bare skull and glowing green eye sockets, a tattered hooded deep violet robe, bony hands, holding a gnarled bone staff topped with a glowing green crystal, menacing and dark, full body from the hood to the feet, three-quarter view facing right, standing, centered, the whole figure fits in the frame with space around it, minimalist flat 2D fantasy game art, bold simple shapes, very little detail, limited dark muted palette with one glowing accent color, flat colors with hard-edged two-tone shading, no outlines, no texture, on a plain pure black background --ar 3:4 --s 150 --no 3d, render, realistic, photo, painterly, sketch, texture, intricate detail, gradient background, backdrop, floor, ground shadow, text, border, frame, multiple characters, cute, smile, white background, gore, blood
```

`originals/skeleton.png` (928×1232), scaled to 720 wide at y = 164 on a 720×1280 black canvas, its near-black
background flood-filled to pure black from the edges: `.playwright-mcp/flow/skeleton_black_720x1280.png`.

**Clips** (Google Flow, Veo 3.1 Lite, 9:16, x2 each, silent, project `fcb5346a-…`, 120 credits). Prompts as the Mage's
on black, with `The hooded skeleton lich with a bare skull, glowing green eye sockets and a tattered deep violet robe,
holding a gnarled bone staff topped with a glowing green crystal, faces the right edge of the frame. Silent, its jaw
closed the whole time, no talking, no jaw movement.` and `Deep saturated toxic green magic`.

| Clip | Pick | Frames used |
|---|---|---|
| idle | A (`ANqvLOYcB1uY…`) | 32 over the whole loop |
| cast1 (green sphere, bolt) | A (`ANqvLObd9BNT…`) | 0–4.5 s |
| cast2 (orb thrown from the hand) | B (`ANqvLOZR7uyC…`) | 0–3.5 s |
| cast3 (rune ring, fireball) | A (`ANqvLOYD8OQs…`) | 0–4.0 s |
| defeat (blast tears the robe, sinks to its knees) | A (`ANqvLOa9xMST…`) | 2.6–6.4 s |
| revive (Start = defeat's last frame, End = the still) | A (`ANqvLOZtMDXT…`) | 0–7.87 s |

Cut with `cut-avatar.ps1 -Avatar skeleton -DefeatSheet -BlackBg -Haze -Close 40 -Round -BareMin 60000 -FigureMargin
0.12 -FadeSides 60`. The robe's shadow side and deepest folds are as pure black as the background, so the frames
don't show where the robe ends there. A narrow close let the background leak in, leaving holes in the robe and
between the ribs (the first cut, with `-Halo 30 -Close 18 -BareMin 20000`). `-Close 40 -Round` seals the outline
with a round close; a square one filled gaps with black boxes. `-BareMin 60000` keeps big enclosed black patches
as robe. `-Halo` is left off because the pink rim light counted as a light and bit the hem. `-Haze` stays on;
without it the revive's green smoke turned into solid blobs. Drawn with `scale = 1.20` (the figure fills 69% of its
frame), crystal at 0.731, 0.245.

## Dwarf Mechanic, premium avatar, 35 essence (2026-11-30)

**Image** (Midjourney, Fast, the Lich's style tail with `grim and determined, full body from the head to the boots` and
`chibi` added to `--no`): A a copper-bearded mechanic with an amber wrench-staff (`b27c9dc4-1256-465f-bed2-a2f877ef8984`),
B a white-bearded tinker with a blue lightning hammer (`44c59e2b-…`), C a black-bearded runesmith with a teal gear
crystal (`387fe7ed-…`). You picked **A4** (index 3):

```
flat 2D fantasy game art of a stout dwarf mechanic mage with a thick braided copper-red beard, brass goggles pushed up on his forehead, a dark blue work coat with a leather apron and brass buckles, a brass mechanical gauntlet on one hand, holding a heavy brass wrench-staff topped with a glowing amber crystal set in a gear, grim and determined, full body from the head to the boots, three-quarter view facing right, standing, centered, the whole figure fits in the frame with space around it, minimalist flat 2D fantasy game art, bold simple shapes, very little detail, limited dark muted palette with one glowing accent color, flat colors with hard-edged two-tone shading, no outlines, no texture, on a plain pure black background --ar 3:4 --s 150 --no 3d, render, realistic, photo, painterly, sketch, texture, intricate detail, gradient background, backdrop, floor, ground shadow, text, border, frame, multiple characters, cute, smile, chibi, white background
```

`originals/dwarf.png` (928×1232), fitted like the Lich's: `.playwright-mcp/flow/dwarf_black_720x1280.png`.

**Clips** (Google Flow, Veo 3.1 Lite, 9:16, x2 each, silent, project `fcb5346a-…`, 120 credits; one revive take
timed out and was refunded). Prompts as the Lich's, with `The stout dwarf mechanic mage with a thick braided
copper-red beard, brass goggles on his forehead and a dark blue work coat, holding a heavy brass wrench-staff topped
with a glowing amber crystal, with a big brass mechanical gauntlet on his other hand, faces the right edge of the
frame. Silent, mouth closed …` and `Deep saturated amber-orange magic`.

| Clip | Pick | Frames used |
|---|---|---|
| idle | B (`ANqvLOZ2BSfw…`) | 32 over the whole loop |
| cast1 (gears of light round the crystal, bolt from the staff) | A (`ANqvLObLE5eC…`) | 0–4.9 s |
| cast2 (steaming gauntlet, punch, fireball) | A (`ANqvLOYHwl_q…`) | 0–4.9 s |
| cast3 (ring of runes and gears, beam from the crystal) | A (`ANqvLOZJ1sdK…`) | 0–5.1 s |
| defeat (amber blast, drops the staff, sinks to his knees) | A (`ANqvLOZPLItC…`) | 2.8–5.6 s (after the blast) |
| revive (Start = defeat's last frame, End = the still; amber ring of sparks) | `ANqvLOYWW1OX…` | 0–7.87 s |

Cut with `cut-avatar.ps1 -Avatar dwarf -DefeatSheet -BlackBg -Close 40 -Round -BareMin 60000 -FigureMargin 0.12
-FadeSides 60`, the Lich's solid cut **without `-Haze`**: his copper beard and brass are the same amber as his magic,
so `-Haze` took the whole figure for glow and made it see-through. His boots and lower coat are as black as the
background, so a narrower close (14, 26) bit holes into his legs. The price: the dim amber aura round the revive
stays a solid dark glow instead of fading out. Drawn with `scale = 1.20` (the figure fills 69% of its frame, like
the Lich), crystal at 0.186, 0.232.

## Witch Doctor, premium avatar, 35 essence (2026-12-01)

**Image** (Midjourney, Fast, the Lich's style tail with `mysterious and fierce, full body from the head to the feet`
and `nudity` added to `--no`): five directions: A a skull-masked witch doctor with a turquoise spirit flame
(`4cdd6159-…`), B skull face paint and crimson smoke (`f3d85fed-…`), C a wooden spirit mask and a magenta orb
(`8c5fb3c8-…`), D an old crone with a golden eye staff (`c348f1ee-f2ec-4f12-a688-f909af4513e0`), E a horned skull
and a lime cauldron lantern (`0d6e27c6-…`). You picked **D2** (index 1):

```
flat 2D fantasy game art of an old hunched female witch doctor with long grey braids, a dark brown patched robe with shell and bone necklaces, a small voodoo doll at her belt, holding a gnarled staff topped with a glowing golden yellow eye, mysterious and fierce, full body from the head to the feet, three-quarter view facing right, standing, centered, the whole figure fits in the frame with space around it, minimalist flat 2D fantasy game art, bold simple shapes, very little detail, limited dark muted palette with one glowing accent color, flat colors with hard-edged two-tone shading, no outlines, no texture, on a plain pure black background --ar 3:4 --s 150 --no 3d, render, realistic, photo, painterly, sketch, texture, intricate detail, gradient background, backdrop, floor, ground shadow, text, border, frame, multiple characters, cute, chibi, white background, gore, blood, nudity
```

`originals/witch.png` (928×1232), fitted like the Lich's: `.playwright-mcp/flow/witch_black_720x1280.png`.

**Clips** (Google Flow, Veo 3.1 Lite, 9:16, x2 each, silent, project `fcb5346a-…`, 120 credits; one revive take
failed and was refunded). Her magic is **ghostly teal**, not the gold of her eye: gold on her brown robe would leave
the Dwarf's dark patches. Prompts as the Lich's, with `The old witch doctor woman with long grey braids, a dark brown
patched robe and shell and bone necklaces, holding a gnarled wooden staff topped with a glowing golden eye, faces the
right edge of the frame. Silent, mouth closed …` and `Deep saturated ghostly teal spirit magic`.

| Clip | Pick | Frames used |
|---|---|---|
| idle | B (`ANqvLOZPfw5Q…`) | 32 over the whole loop |
| cast1 (teal wisps round the eye, bolt from the staff) | A (`ANqvLOZLcenO…`) | 0–5.0 s |
| cast2 (a spirit skull thrown from the hand) | B (`ANqvLObPvSs_…`) | 0–4.2 s |
| cast3 (ring of runes round the eye, beam) | A (`ANqvLOYYnlrv…`) | 0–5.3 s |
| defeat (teal blast, drops the staff, sinks to her knees) | A (`ANqvLOY6RwLe…`) | 2.8–5.2 s (after the blast) |
| revive (Start = defeat's last frame, End = the still; teal spirit flames) | `ANqvLOZ7dgii…` | 0–7.87 s |

Cut with `cut-avatar.ps1 -Avatar witch -DefeatSheet -BlackBg -Haze -HazeCool -Close 18 -Round -BareMin 60000
-FigureMargin 0.12 -FadeSides 60`. `-Haze` fades the teal glow cleanly; `-HazeCool` (new) keeps it from taking her
orange-brown skirt for glow too (without it the skirt was see-through). `-Close 18`: a wider close (26, 40) filled the
gap between her hood and the staff with black in some idle frames, so it flickered; 18 leaves a small steady notch in
the hem instead. Drawn with `scale = 1.05` (the figure fills 79% of its frame), eye at 0.724, 0.268.

## Fatality clips for PvP (Google Flow, from 2026-12-02)

So a player beaten online can be finished off like the bots (art/enemies/FATALITIES.md), every avatar gets the
same five clips: `fatal_scared` and the endings `fatal_dust`, `fatal_explode`, `fatal_burrow`, `fatal_happy`
(40 frames each, `Avatar.fatalityClips`). They face right like the avatar's other sheets; the game mirrors the
other player's avatar to face you.

**Budget:** the plan gives 50 daily Flow credits (used first) plus 1,000 monthly ones (refresh on the 27th).
The daily 50 refresh about 24 h after the first generation that used them, not at midnight (Flow help,
"Manage your Google Flow credits"). Veo 3.1 Lite is 10 credits a clip (720p, 8 s; Omni 1.2 Flash is 24 at
720p, 8 at 360p). One take of each clip is 50 credits: **one avatar a day**, each run starting no sooner than
24 h after the previous one began.

**Chain** (like Midjourney's extend): the scared clip starts on the defeat's last frame
(`anim/<name>/defeat/frame_47.png`, on pure black; the Sorceress and the Conjurer, made on white, are moved onto
black by flood-filling the white from the border and un-blending a 3 px band from white); each ending starts on
the scared clip's last frame, so it continues exactly where the scared clip stops. Start only, no End frame.
Settings: Video, Frames, 9:16, Veo 3.1 Lite, x1, silent videos.

Prompts (`{who}` as in the defeat prompts; the scared one says how the figure lies in the start frame):

- scared: `The defeated {who} is down on his hands and knees on the ground, his staff dropped beside him, facing the
  right edge of the frame. Silent, mouth closed the whole time, no talking, no lip movement. He stays down on his
  knees in the same place and does not get up: slowly he lifts his head and looks up to the right, sees something
  terrifying coming at him, his eyes go wide with fear, he trembles and shakes, raises one hand defensively and
  cowers lower in terror. Small movements only, the figure keeps the same size and place.` + the tail
- endings: `The terrified {who} crouches on his knees in the same place, facing the right edge of the frame. Silent,
  mouth closed the whole time, no talking, no lip movement. He stays down on his knees and does not get up; {ending}
  The figure keeps the same size and place.` + the tail, with `{ending}`:
  - dust: `his whole figure quickly turns to grey stone from the knees up, cracks spread over the stone, then the stone figure crumbles and collapses into a heap of grey sand that blows away as dust, until the place where he knelt is empty.`
  - explode: `a spell hits him and he suddenly pops like a balloon into a big cloud of red magic sparks and red smoke, and when the red cloud clears he is gone, the place where he knelt is empty.`
  - burrow: `the ground under him turns into dark mud and he sinks straight down into it, his body and then his head, until he is gone and the ground is flat.`
  - happy: `his face lights up with a huge happy smile with closed lips, his eyes shine with joy, he raises both hands in delight and gratitude, still kneeling in the same place.`
- tail: `Static camera, locked-off shot, no camera movement, no zoom. The same plain pure black background, no floor, no
  shadow. Flat 2D animation in the style of the image, the same flat colours and hard-edged shading.`

**Frames:** the clips are downloaded (720p, original size) and 40 frames pulled locally with Windows' own media
stack (WinRT `MediaComposition.GetThumbnailAsync`, exact frames), from 0 s so each ending's first frame is the
scared clip's last. **Cut** with the avatar's own flags plus `-Only fatal_<clip>` (`-FadeTop` for explode); the
fatality clips take no part in the crop, so its other sheets stay as they are.

| Avatar | Clip | Flow title (project `63ff19d2-e356-40ba-9366-659ca3a38a50`) | Frames | Notes |
|---|---|---|---|---|
| mage | scared | Archmage cowering in terror (`92f368f1`) | 0–7.88 s | lifts his head, raises a hand, cowers looking up |
| mage | dust | Archmage turns to sand (`c22f4e3a`) | 0–6.2 s | kneels up, turns to stone, crumbles to a heap (the wind streaks after it left out); `deplate-black.ps1 -Hi 80 -Tol 60 -Chroma 12` first (with Tol 30 a dark smoke blob stayed round the heap) |
| mage | explode | Archmage vanishes in red smoke (`296b729e`) | 0–7.88 s | red ring, red cloud, empty |
| mage | burrow | Archmage sinking into mud (`6091a6d2`) | 0–7.88 s | sinks into a mud pool; a dark mud band stays on the floor |
| mage | happy | Archmage smiling and raising hands (`aa9042f2`) | 0–7.88 s | kneels up, glowing eyes, hands raised |
| sorceress | scared | Sorceress cowering in terror (`4086589c`) | 0–5.6 s | lifts her head, hand to her mouth, other hand up; from 5.7 s white spiky sparks burst over her face, so cut before them and the endings start on the 5.6 s frame |
| sorceress | dust | Sorceress turns to stone and crumbles (`a29eaa55`) | 0–7.88 s | turns to a (rather muscular) stone statue, crumbles to a sand heap, the heap blows away; see the cut notes below |
| sorceress | explode | Sorceress pops into red smoke (`31bd3043`) | 0–7.88 s | white-hot burst, red cloud rings, empty |
| sorceress | burrow | Sorceress sinking into dark mud (`250b266e`) | 0–7.88 s | a mud floor spreads across the whole frame and she sinks into it; the mud band stays (straight sides, softened by `-FadeSides`) |
| sorceress | happy | Sorceress smiling and raising hands (`a743f5ea`) | 0–7.88 s | looks up, smiles, both hands raised |
| conjurer | scared | Conjurer cowering in fear (`d3a095d1`) | 0–7.88 s | kneels up, lifts his head, a hand up, then cowers on all fours (the start frame for the endings); the scared prompt says he "kneels hunched over on the ground, head bowed, one hand on his knee" (no staff in his defeated frame) |
| conjurer | dust | Conjurer turns to stone dust (`06409c94`) | 0–7.88 s | turns to a (muscular again) stone statue, crumbles, a sand heap in a dust cloud that thins out to nothing |
| conjurer | explode | Conjurer vanishes in red smoke (`e2dfa526`) | 0–7.95 s | a white burst hits him from the right (cut off at the frame's right side), red cloud, empty |
| conjurer | burrow | Conjurer sinking into dark mud (`61031ced`) | 0–7.88 s | a mud floor across the frame, he sinks with splashes; the mud band is faded out after he's gone |
| conjurer | happy | Conjurer kneeling and smiling wi… (`05796952`) | 0–7.95 s | kneels up, a wide grin (teeth showing), both hands raised |
| skeleton | scared | Skeleton cowering in terror (`2398b669`) | 0–7.88 s | rises to his knees, eye sockets flare green, grey shards burst round him, a hand to his skull, cowers back down low (the start frame for the endings) |
| skeleton | dust | Skeleton turns to stone dust (`719ddb2f`) | 0–5.8 s | his robe falls away, the bare skeleton turns to stone, crumbles to a sand heap in a settling dust cloud; from ~6 s wind streaks blow the heap away, so it ends on the heap like the Mage's |
| skeleton | explode | Skeleton hit by spell (`de87ec63`) | 0–7.88 s | a red beam from the right, a red cloud fills the frame, fades to empty (the first take failed and was refunded; the retry used the same prompt) |
| skeleton | burrow | Skeleton sinking into mud (`1cdedfab`) | 0–7.88 s | a black mud pool with white ripples; he rises to his knees in it, then sinks, gone by ~7 s |
| skeleton | happy | Skeleton kneeling and raising hands (`617fca7c`) | 0–7.88 s | kneels up, eye sockets glowing, both bony hands raised, jaw closed |
| dwarf | scared | Dwarf mechanic cowering in terror (`1ddf7604`) | 0–7.88 s | lifts his head, sweat drops, then throws his gauntlet up before his face; at ~4.6 s his staff vanishes in a few sparks (a dark blob in frame 23), so the endings start without it |
| dwarf | dust | Dwarf mechanic turning to sand (`3a9c7bdb`) | 0–6.0 s | turns to stone (the gauntlet last), crumbles to a sand heap in a dust cloud; from 6.26 s wind streaks, so it ends on the heap |
| dwarf | explode | Dwarf mechanic hit by spell (`7d730b29`) | 0–7.88 s | a red ring round him, a white-hot burst, a red cloud, empty |
| dwarf | burrow | Dwarf sinking into mud (`a4b49733`) | 0–7.88 s | an opaque orange-lit mud floor across the lower frame, he sinks; the mud is faded out over frames 31–36 once he's gone |
| dwarf | happy | Dwarf mechanic smiling with joy (`4d8a592a`) | 0–7.88 s | lowers the gauntlet, then both hands up, a wide grin (teeth showing) |
| witch | scared | Witch doctor cowers in terror (`b8df191d`) | 0–7.88 s | kneels up, eyes wide, a hand raised, then cowers back down over her staff (the start frame for the endings) |
| witch | dust | Witch doctor crumbles to sand (`bed18d8c`) | 0–7.88 s | turns to stone, crumbles, a sand heap in a dust cloud that thins out; no wind streaks, so the whole clip is used |
| witch | explode | Witch doctor pops into smoke (`e5868dee`) | 0–7.88 s | red lightning from the left, a white-hot burst, a red cloud, empty; her staff stays lying on the ground |
| witch | burrow | Witch doctor sinks into mud (`2c373829`) | 0–7.88 s | an opaque brown mud floor across the lower frame, she sinks (the staff too); faded out over frames 31–35 |
| witch | happy | Woman kneeling smiling in joy (`3850677b`) | 0–7.88 s | kneels up, a wide grin (teeth showing), both hands raised high |

**The Sorceress's fatality cut** (2026-12-03). Her other sheets were cut on white, so her fatality clips are cut
on their own with her crop, `-Crop 0,0,720,1090` (what her usual flags work out: 198×300 frames). Her dark crimson
robe is nearly as dark as the black background: with the mage's `-Haze -Halo 80` it came out half see-through, so
she is cut like the skeleton, `-BlackBg -Close 30 -Round -BareMin 5000 -FadeSides 60` (happy `-Close 45`, which
also closes a gap at her knee in frames 30–33). That wide close fills the dark inside of a dust or smoke cloud
with solid black, so **dust and explode are two cuts put together** cell by cell in the PNG sheet (run the cutter
with `tools/art/bin/cwebp.exe` renamed so its WebP step stops and the PNG stays, then `to-webp.ps1 -Quality 75
-AlphaQ 85`): her frames from that cut, the cloud frames from `-BlackBg -Halo 80 -Haze -Close 18 -FadeSides 60`
(`-FadeTop` too for explode). Explode switches at frame 13 (the burst covers her), dust at frame 18. Dust's cloud
frames 18–39 are first deplated against a pure black plate (`deplate-black.ps1 -Hi 80 -Tol 60 -Chroma 12 -Plate
<black 720×1280 png>`), and even so the cloud's brighter rim encloses its dim inside, so after the cut frames 22–39
get a fade: a grey pixel (channels spread < 24) darker than 70 keeps alpha × (max/70)², its colour un-blended from
black. The haze then thins out, and the stones and the sand heap stay.

**The Conjurer's fatality cut** (2026-12-04). Like the Sorceress: his usual flags give `-Crop 0,64,720,1035`
(209×300 frames), and his dark green robe needs her body flags, `-BlackBg -Close 30 -Round -BareMin 5000
-FadeSides 60` (happy `-Close 45`); scared and happy are that cut alone. The cloud cut is again `-BlackBg -Halo 80
-Haze -Close 18 -FadeSides 60` (`-FadeTop` for explode). Put together cell by cell in the PNG sheets:
- dust: body cut for frames 0–19, cloud cut from 20; frames 18–39 deplated against a black plate first, and the
  haze fade (grey, spread < 24, darker than 70: alpha × (max/70)², un-blended from black) on frames 22–39;
- explode: in frames 4–12 the body cut leaves a black slab round the sparks and the cloud cut holes in his robe,
  so those frames take the body cut inside his outline in frame 3 (alpha > 128, eroded 1 px; he holds still
  until the burst covers him) and the cloud cut outside it; the cloud cut from frame 13;
- burrow: the cloud cut holes his robe, so it's the body cut alone, and the opaque mud band (about 24,21,12) left
  once he's gone is faded with the same haze fade ramping in over frames 25–32 (full from 32), so only the light
  ripples stay and then the band is gone.

**The Skeleton's fatality clips** (2026-12-05). Start frame `.playwright-mcp/flow/skeleton_defeated_black.png` (his
defeat's last frame, already on black). He has no lips, so the prompts say `Silent, his jaw closed the whole time, no
talking, no jaw movement`; `{who}` is `hooded skeleton lich with a bare skull, glowing green eye sockets and a
tattered deep violet robe`. The scared prompt starts `The defeated {who} is down on his bony hands and knees on the
ground, hunched forward, skull bowed low` and has `the green glow in his eye sockets flares wide with fear` and `raises
one bony hand`; the endings start `The terrified {who} crouches low on his knees`, dust says `his whole figure, bones
and robe, quickly turns to grey stone`, burrow `his body and then his skull`, and happy is `the green glow in his eye
sockets shines bright with joy, he lifts his skull happily, his jaw stays closed, and he raises both bony hands in
delight and gratitude, still kneeling in the same place.` **Cut** with his own flags, no `-Crop` (all his sheets are on
black): `-DefeatSheet -BlackBg -Haze -Close 40 -Round -BareMin 60000 -FigureMargin 0.12 -FadeSides 60 -Only
fatal_<clip>` (`-FadeTop` for explode); scared, explode, burrow and happy are that cut alone. Dust is two cuts like
the Conjurer's: frames 18–39 deplated against a black plate first, his cut for frames 0–19, the cloud cut
(`-DefeatSheet -BlackBg -Halo 80 -Haze -Close 18 -FigureMargin 0.12 -FadeSides 60`) from 20, and the haze fade on
frames 22–39. Left as they are: the grey shards round him in scared frames ~16–22 come out black, and explode's red
cloud is cut off with straight sides at the frame's edges for a few frames.

**The Dwarf's fatality clips** (2026-12-06). Start frame `.playwright-mcp/flow/dwarf_defeated_black.png`; `{who}` is
`stout dwarf mechanic mage with a thick braided copper-red beard, brass goggles on his forehead, a dark blue work coat
and a big brass mechanical gauntlet on one hand`; the scared prompt has him `kneels hunched over on the ground, head
bowed, his heavy brass wrench-staff dropped on the ground in front of him`; happy adds `under his beard` to the closed
lips. **Cut** with his own flags, `-DefeatSheet -BlackBg -Close 40 -Round -BareMin 60000 -FigureMargin 0.12 -FadeSides
60 -Only fatal_<clip>` (no `-Haze`: it takes his copper and brass for glow). They work out the crop `0,0,720,1275`
(169×300 frames). Fixes on the PNG sheets:
- the wide close bridges his black boots to the cell's left edge, leaving a black bar along the floor; it's cleared
  by a flood fill from each cell's left edge through near-black pixels (brightest channel < 24), limited to the
  bottom 28% of the cell and its left 34% (unlimited, it ate his black coat);
- dust and explode are two cuts put together, his for the figure and the cloud cut `-BlackBg -Halo 80 -Haze -Close
  18 -FadeSides 60 -Crop 0,0,720,1275` (`-FadeTop` for explode). The cloud cut needs his crop passed (left to itself
  it picks 170 px frames) and then **without** `-DefeatSheet -FigureMargin`, which crash `cut-avatar.ps1` together
  with `-Crop`. Dust: frames 20–39 deplated first (as the Skeleton's), cloud cut from frame 22, haze fade ramping in
  over 23–26. Explode: cloud cut from frame 17, haze fade over 30–33, which also clears thin dark lines the video's
  dim noise leaves in the empty end frames;
- burrow fades whole cells out over frames 31–36 (empty after), since the mud floor never goes.

**The Witch's fatality clips** (2026-12-07, the last of the six). Start frame
`.playwright-mcp/flow/witch_defeated_black.png`; `{who}` is `old witch doctor woman with long grey braids, a dark
brown patched robe and shell and bone necklaces`, with she/her throughout; the scared prompt has her `kneels hunched
over on the ground, head bowed, her gnarled staff with the glowing golden eye dropped on the ground in front of her`.
**Cut** with her own flags, `-DefeatSheet -BlackBg -Haze -HazeCool -Close 18 -Round -BareMin 60000 -FigureMargin
0.12 -FadeSides 60 -Only fatal_<clip>` (`-FadeTop` for explode), crop `0,0,720,1136` (190×300 frames); scared and
happy are that cut alone. Fixes on the PNG sheets:
- dust: frames 18–39 deplated against a black plate, the cloud cut `-BlackBg -Halo 80 -Haze -Close 18 -FadeSides 60
  -Crop 0,0,720,1136` from frame 18, and the haze fade ramping in over 18–20, early enough to clear the black gaps
  between the crumbling stones too (the stones' dark shading thins a little with it);
- explode: in frames 4–15 her cut inside her outline in frame 3 (alpha > 128, eroded 1 px) and the cloud cut
  (`-FadeTop` too) outside it, so neither the black slab round the lightning nor holes in her robe; the cloud cut
  from frame 16, haze fade over 30–33;
- burrow: whole cells faded out over frames 31–35 (empty after), since the mud floor never goes.

`cut-avatar.ps1 -Only` now cuts only the frames the crop needs from the clips it doesn't write (2026-12-02): a
fatality clip of the Mage takes ~30 s instead of ~4 min, with the same crop and identical pixels.
