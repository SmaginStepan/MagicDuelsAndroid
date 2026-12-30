# The opponents of the duel of the day

Seven mages, one for each weekday (`game/DailyDuel.kt`, `DailyMage`), who aren't on the ladder. Each is built around
the theme of its duels, in the flat, dark style of the ladder's mages (`../enemies/PLAN.md`) but without their
cybernetics. Made on 2026-12-30 with **Google Flow**: pictures with Nano Banana 3 (0 credits), clips with Veo 3.1
Lite (5 credits a clip, 42 clips, 210 credits). Flow project "Arcane Duel: duel of the day",
`flow.google.com/project/c720a379-df70-41a9-848c-2fcc8c26afb7`.

| Day | Opponent | Theme | Picture | Idle | Cast (seconds used) | Defeated (at) |
|---|---|---|---|---|---|---|
| Mon | Bricta, the Wall Builder | raises walls every other move | 3 | A | A (0–3.9) | B (6.2) |
| Tue | Scorch, the Fire Eater | casts mostly fire | 2 | B | A (0–3.1) | A (7.0) |
| Wed | Grumm, the Giant | much health, slow | 1 | A | A (0–2.3, 3.8–4.45) | B (6.5) |
| Thu | Globbo, the Collector | the field starts nearly full | 4 | A | B (0–2.65) | B (6.2) |
| Fri | Fleeta, the Swift | little health, quick casts | 4 | B | A (0–2.9) | A (6.0) |
| Sat | Morrow, Warden of the Ruins | old walls in the field | 3 | B | A (0–2.0, 3.3–4.05) | B (6.5) |
| Sun | Tempesta, Queen of Storms | only water and air; the hardest | 2 | B | B (0–1.8, 3.0–3.65) | B (6.0) |

The picked pictures are in `originals/` (facing right, as Veo throws to the right; the game shows them mirrored).

## Pictures

`/image`, Nano Banana 3, 9:16, x4, with a reference picture (bots 10, 12 and 13 side by side, mirrored):

```
The reference picture shows three characters of one game. Draw a NEW character for the same game in exactly the same drawing style: flat 2D fantasy game art, bold simple shapes, very little detail, limited dark muted palette with one glowing accent colour, flat colours with hard-edged two-tone shading, no outlines, no texture. Do not copy any of the three characters. The new character: {WHO}. Exactly one character. Full body from head to boots, the boots clearly visible, standing, three-quarter view facing RIGHT, the staff on the right side of the picture, stern serious expression, mouth closed. Centred and small in the frame, with wide empty space around the whole figure. A thin bright cool rim light along the edges of the figure. Plain pure black background, no floor, no ground shadow, no text, no frame, no other characters.
```

The background came out purely black (0, 0, 0), so nothing had to be cleaned before animating.

## Clips

`/animate`, Veo 3.1 - Lite, 9:16, 8 s, x2; the picture scaled to 720×1280 as Start (and End for the idle and the cast).

- **Idle:** `{who} faces the right edge of the frame. Silent, mouth closed the whole time, no talking, no lip movement. {She} stands in place and breathes slowly, {what stirs}. Small, subtle idle motion only: the pose, the size and the place stay the same.` + the tail
- **Cast:** `… Slowly {she} raises the staff while {colour} magic gathers around its crystal; then {she} thrusts the staff forward to the right and hurls a small glowing {colour} ball of magic that flies fast to the right and leaves the frame through the right edge. Then {she} calmly returns to {her} starting pose. Deep saturated {colour} magic, no white glare, no bright flash.` + the tail
- **Defeat** (Start only): `… is struck by a powerful magic blast coming from the right, staggers, {what breaks}, drops the staff and sinks to the knees, ending slumped on the knees on the ground, head bowed, defeated and exhausted, still facing right, and stays there without moving until the end. No blood.` + the tail
- **The tail:** `Static camera, locked-off shot, no camera movement, no zoom, the whole figure stays in the frame. The same plain pure black background, no floor, no shadow, no light on the background. Flat 2D animation in the style of the image, the same flat colours and hard-edged shading.`

Where a cast held its pose for a second or more, that part was left out (two ranges in the table): 48 frames in all.

## Cutting

Frames mirrored to face left, in `../enemies/anim/day_<name>/` (`cast1`, `idle`, `defeat`; not in git), then
`tools/art/cut-avatar.ps1 -Art art\enemies -Prefix '' -Avatar day_<name> -BlackBg -FigureMargin 0.12 -FadeSides 60` and:

| Who | Flags |
|---|---|
| Bricta | `-Halo 60 -Close 4` |
| Scorch | `-Halo 80 -Haze -HazeCool -Close 5` |
| Grumm | `-Halo 80 -Haze -Close 5 -BareMin 4000` |
| Globbo, Fleeta, Morrow | `-Halo 80 -Haze -Close 5` |
| Tempesta | `-Halo 80 -Close 3` |

`-Halo 30` left dark patches round the lights, `-Close 18` black boxes between staff and leg. The stills go to the app
(`day_<name>.webp`, `day_<name>_defeated.webp`), the sheets to the `extraanims` pack (`day_<name>_cast1`, `_idle`; 6.8 MB).
They have no fatality clips of their own: "Finish him!" plays with the endings drawn in code.
