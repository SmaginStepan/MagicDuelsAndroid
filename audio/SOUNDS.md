# Sound effects

All sounds are **CC0** (public domain, no credit required) except the per-element launch sounds,
which are **CC BY 4.0**: the game credits them at the bottom of Options (string `sound_credit`), and
that credit must stay as long as they are used. They are in `app/src/main/res/raw` and played by
`ui/Sounds.kt` (Android `SoundPool`); Options → Sound effects turns them off.

## Sources (downloaded 2026-11-26)

| Pack | Where | Licence | Used for |
|---|---|---|---|
| Basic Spell Impacts (20 WAV, 48 kHz/24-bit) by lentikula | https://lentikula.itch.io/freecc0-basic-spell-impacts-sfx | CC0 | fire, water and lightning hits; ice for the freeze and walls breaking |
| Impact Sounds (130 OGG) by Kenney | https://kenney.nl/assets/impact-sounds | CC0 | earth hits (impactMining), globes bursting (impactGlass_medium), walls breaking (impactGlass_heavy) |
| Interface Sounds (100 OGG) by Kenney | https://kenney.nl/assets/interface-sounds | CC0 | menu taps, toggles, cancel, lose |
| Music Jingles (85 OGG) by Kenney, downloaded 2026-11-29 | https://kenney.nl/assets/music-jingles | CC0 | victory (steel drums) |
| Magic Spell SFX (7 OGG) by JaggedStone | https://opengameart.org/content/magic-spell-sfx | CC0 | casting, shadow launch, shadow hits |
| 8 Magic Attacks (8 WAV, 44.1 kHz/24-bit) by leohpaz, downloaded 2026-11-29 | https://opengameart.org/content/8-magic-attacks | **CC BY 4.0** (credit in Options) | fire, water, earth, air and lightning launches |

The packs themselves are not in the repository.

## In the game

| Event | File(s) | Source file | Volume |
|---|---|---|---|
| You tap a spell (the bot is silent) | `sfx_cast.ogg` | Kenney click_004 (your pick) | 0.3 |
| A fire / water / earth / air / lightning shot is launched (your pick) | `sfx_launch_fire/water/earth/air/lightning.wav` | 04_Fire_explosion_04_medium, 22_Water_02, 30_Earth_02, 25_Wind_01, 18_Thunder_02 | 0.55 |
| A shadow shot is launched | `sfx_launch.ogg` | magical_5.ogg | 0.55 |
| A shot freezes into its globe | `sfx_freeze_1/2.wav` | Ice Spell Impact 4, 5 | 0.5 |
| Matched globes burst | `sfx_pop_1/2.ogg` | impactGlass_medium_000, 002 | 0.8 |
| A wall breaks (both at once) | `sfx_wall_break_1/2.ogg` + `sfx_wall_shards_1/2.wav` | impactGlass_heavy_000, 002 + Ice Spell Impact 1, 3 | 1 + 0.55 |
| Fire hits a mage | `sfx_hit_fire_1/2.wav` | Fire Spell Impact 3, 4 | 1 |
| Water hits a mage | `sfx_hit_water_1/2.wav` | Water Spell Impact 4, 1 | 1 |
| Earth hits a mage | `sfx_hit_earth_1/2.ogg` | impactMining_000, 003 | 1 |
| Air (and lightning) hits a mage | `sfx_hit_air_1/2.wav` | Lightning Spell Impact 3, 1 | 1 |
| Shadow hits a mage | `sfx_hit_shadow.ogg` | magical_7.ogg | 1 |
| Options tap | `sfx_ui_click.ogg` | click_001 | 0.8 |
| Main menu buttons (quiet) | `sfx_ui_menu.ogg` | click_002 | 0.3 |
| Language / sound switch | `sfx_ui_toggle.ogg` | toggle_001 | 0.8 |
| Cast cancelled | `sfx_ui_back.ogg` | back_001 | 0.8 |
| A Refresh all completes | `sfx_refresh.ogg` | magical_2.ogg (your pick of 5) | 0.9 |
| Victory | `sfx_win.ogg` | Music Jingles jingles_STEEL10 (your pick of 5) | 1 |
| Defeat | `sfx_lose.ogg` | error_006 | 1 |

Variants are picked at random and every sound plays at a slightly random pitch (±6%).

The WAVs were made with `tools/audio/wav-sfx.ps1`: mono, 22050 Hz, 16-bit, leading silence trimmed,
cut to 1.2 s (freeze and wall shards 0.9 s) with a 0.12 s fade-out, peak-normalised. The Kenney OGGs are
used as they are. All sounds together are about 975 KB.
