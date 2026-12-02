# League icon prompts (Midjourney)

The five PvP league icons (see `PVP.md`): heraldic shield crests in the league's metal with a glowing
arcane crystal, grander each league. Made 2026-12-02 in **Fast** mode (`--fast` in the prompt, so the
account's Relax setting stays as it is), 5 image jobs.

```
a fantasy game league rank emblem, {CREST}, straight-on front view, perfectly symmetrical, centered, the emblem fills most of the frame, on pure black background, mobile game UI icon, bold readable silhouette, polished 3D render --ar 1:1 --s 150 --style raw --seed 2026 --fast --no text, letters, numbers, hands, multiple emblems, perspective, tilted
```

| League | {CREST} | Job | Pick |
|---|---|---|---|
| Bronze | a simple bronze heraldic shield crest with a plain riveted rim, a small glowing warm amber arcane crystal set in its centre | 0bb4d43e-21a5-474a-8c27-69490f0b823b | 1 |
| Silver | a polished silver heraldic shield crest with an engraved ornate rim and small silver laurel leaves along its base, a glowing ice blue arcane crystal set in its centre | 459a6e0d-f441-409e-b36c-82e61e773dc6 | 0 |
| Gold | an ornate gold heraldic shield crest with a golden laurel wreath around it and a small pointed crest on top, a glowing ruby red arcane crystal set in its centre | cc0d5f9b-85f2-480c-9948-321d0da69f77 | 3 |
| Platinum | a gleaming platinum heraldic shield crest with fine filigree, a pair of small platinum feathered wings at its sides and a laurel wreath, a glowing emerald green arcane crystal set in its centre | e7c13c55-ee9d-4108-999b-e9be70a8f6b8 | 3 |
| Diamond | a magnificent radiant heraldic shield crest of white gold and clear crystal, large spread feathered wings at its sides and a jeweled crown on top, a large brilliant glowing diamond set in its centre, radiant icy blue light | 4c3f437f-9d1c-40d1-963a-94b29e044454 | 1 |

- `choices.jpg` — the five jobs as shown for picking (rows Diamond to Bronze).
- `originals/<league>.png` — the picked 1024×1024 images.
- `sprites/<league>.png` — 512×512 cut by `tools/art/cut-leagues.ps1` (black background keyed from the
  edges; per-league flood levels, see the script).
- In the game: `res/drawable-nodpi/league_<league>.webp`.
