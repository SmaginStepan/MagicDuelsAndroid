# Enemy avatars: 50 levels of cybernetic mages

Every mage opponent gets a Midjourney avatar in the same flat, dark style as the player avatars
(`../avatars/PROMPTS.md`), facing left toward the field, with **mechanical cybernetic parts** that grow
level by level. Each avatar has one idle image, **one cast animation** (ends throwing magic to the left)
and a **defeated image** (the last frame of a collapse animation, so it is exactly the same character),
shown on the victory card. The two training dummies get a defeated image only.

Mage *k* (the k-th mage, game level k + 3) uses avatar `bot_kk`. The first ones must look weak; the
cybernetics, size, armour and magic grow steadily, so level 50 is a near-machine titan.

## Stages

| Bots | Stage | Cybernetics | Magic, look |
|---|---|---|---|
| 1–10 | Apprentices | one small brass part: a gauntlet, an eye lens, a temple implant, one clockwork forearm | plain worn robes, short staffs, small crystals |
| 11–20 | Adepts | mechanical limbs, steam vents, brass shoulder plates, glowing rune circuitry on the skin | longer robes with metal trim, bigger crystals, floating sparks |
| 21–30 | Sorcerers, warlocks | half-machine bodies, armoured chests, back-mounted arcane engines, small hovering drone orbs | dark armoured robes, staffs with rotating rings |
| 31–40 | Archmages | exosuits, a glowing reactor core in the chest, extra mechanical arms, levitation | crowns of floating blades or gears, large auras |
| 41–50 | Grand archmages | colossal techno-sorcerers, almost fully machine, halos of gears, wings of metal and light | cosmic energy, the most dramatic silhouettes |

Within a stage, vary age, gender, skin tone and the glowing accent colour (teal, amber, crimson,
violet, ice blue, acid green), so neighbouring levels don't look alike. Describe looks, not
ethnicities' clothing.

## Prompt pattern

```
flat 2D fantasy game art of {CHARACTER with its CYBERNETIC PARTS}, holding {STAFF}, stern serious expression, dark and moody, full body, three-quarter view facing left, standing, centered, the whole figure fits in the frame with space around it, minimalist flat 2D fantasy game art, bold simple shapes, very little detail, limited dark muted palette with one glowing accent color, flat colors with hard-edged two-tone shading, no outlines, no texture, on a plain pure white background --ar 3:4 --s 150 --no 3d, render, realistic, photo, painterly, sketch, texture, intricate detail, gradient background, backdrop, floor, ground shadow, text, border, frame, multiple characters, cute, smile
```

**From bot_07 on, the image prompt also asks for `full body from head to boots, the boots clearly visible`, `small in the frame with wide empty space around the whole figure` and `a bright cool blue-white rim light outlining the whole figure and its robe`, with `black robe, cropped` added to `--no`; the animation tail is `static camera, locked-off shot, no camera movement, no zoom, the whole figure stays in frame, same plain dark background`.** **From bot_03 on, the background is pure black, not white** (the user's choice: the videos are made
on black). A Midjourney video starts from its image, so the image is on black too: the pattern ends
`…, a soft cool rim light outlining the figure against the background, on a plain pure black
background` and the `--no` list adds `white background`. The rim light keeps the dark robes from
melting into the black, and `cut-avatar.ps1 -BlackBg` keys black instead of white.

Animate (no Loop, Low motion), always with `mouth closed and silent the whole time, no talking, no lip
movement` and `static camera, no camera movement, same plain black background` (white for bot_01 and
bot_02):

- **Cast:** `{who}, …, gathers {colour} magic …, then at the very end thrusts the staff forward to the left and launches a glowing {colour} magic bolt that flies off to the left out of the frame`
- **Defeat:** `{who}, mouth closed, no talking, is struck by magic, staggers, {cybernetics} spark and smoke, drops the staff and collapses to the knees, ending slumped on the knees on the ground, defeated and exhausted`

## Made so far

| Bot | Level | Look | Image job (pick) | Cast video | Defeat video |
|---|---|---|---|---|---|
| bot_01 | 3 | **Novice Cogwin**: young apprentice, worn grey-brown robe, one clockwork brass forearm, teal temple implant, short staff with a teal crystal | b1e4c670-70b7-48b7-a57d-0d0aea01b962 (2) | 08df9a3c-ce8f-4fc0-b8e2-4030f8cca462 (3) | 0049724e-0ff6-49c2-9079-596cdf26d08c (2), last frame |
| bot_02 | 4 | **Novice Rustjaw**: lean shaved-head apprentice warlock, rust-red hooded robe, brass jaw plate, amber eye lens, brass clockwork knee brace, crooked staff with an amber crystal | 02481782-93be-4002-b8ad-024d558f1ad0 (1) | **Google Flow**, Veo 3.1 Lite, project fcb5346a-9fc6-44dc-99bd-cb51edbe15bf, clip M2 (`ANqvLOZhsTpp…`): mirrored idle as Start and End, frames 0–4.3 s flipped back (was Midjourney fdcafb37-…, 2) | f4d2433e-ec4e-42e9-b631-1d398b0bfe0c (2), last frame |
| bot_03 | 5 | **Ozrin**: gaunt grey-bearded hedge mage, patched violet robe, brass ear piece with glowing violet coils, small clockwork shoulder pauldron, gnarled copper-wired staff with a violet crystal. **First on black** | a6078ca9-1301-461a-9a90-9d3af7a98c15 (0) | f16ff197-138f-463d-8b12-115e87f09504 (0) | 2320a8af-37c7-452c-9645-5a394a8dd6c9 (1), last frame |
| bot_04 | 6 | **Tamsa**: stocky red-haired, freckled alchemist apprentice, mossy dark green robe with a leather apron, big brass clockwork left arm with glowing acid green vials, brass goggles, short brass staff with a bubbling acid green flask | 9b322a66-be2f-4c19-adf1-5ab5fdf960d1 (0) | f456c188-190c-4026-a777-23fc15a1a87c (2) | 5eeed165-7dcd-4eac-9ce0-378bb0082e04 (1), last frame |
| bot_05 | 7 | **Brannoc**: broad-shouldered bearded battle mage, charcoal robe with crimson sashes, riveted brass clockwork forearm with a crimson core in the palm, iron staff with a crimson crystal in a brass claw. All in **Relax** mode. Its "black" came out dark grey with a gradient: cut with `-BlackBg -Close 18` | ad1cc48d-5fcb-48c8-a7b4-edb4f73cfeaf (3) | 3d8a9451-10fb-4e4b-8512-db9d9a39720d (1) | dc38e37b-0dc1-4dae-a943-c9d7fa418ebc (1), last frame |
| bot_06 | 8 | **Rimeya**: tall slender young frost mage with a long silver-white braid, dark navy hooded robe with a pale grey sash, brass clockwork left hand with glowing ice blue finger joints, brass collar with ice blue tubes, slim brass staff with an ice blue crystal shard in a brass cage. **Fast** mode. Her cast fills the frame with frost dust: cut with `-BlackBg -Haze` | 4a67c3c5-2891-458a-b5f2-cf6e19a9e85d (3) | dd47ba82-8306-43e1-a737-9ce5a5a6e5df (3), 0–5.15 s | 7ff76209-2e67-4d7e-9e40-ee7cb7b8f6f9 (0), last frame |
| bot_07 | 9 | **Vexa**: stern scarred sorceress with short black hair, plum and dusty rose robe, brass gauntlet with a magenta core, a small brass gear drone by her shoulder, long brass-bound staff with a magenta crystal. **Fast**. The first image (bcf2598e-e944-47a7-97ac-b5d5bb5e6456, 3: charcoal robe, no rim light, legs off the frame) couldn't be cut from black, so she was remade with `a bright cool blue-white rim light outlining the whole figure`, `full body from head to boots`, `small in the frame` and `--no … black robe, cropped`. Cut with `-BlackBg -Halo 30` | d868af73-0378-4264-a1f3-d8e96a5cd31a (1) | 09e10aa7-ec6d-4296-8326-54495d8b359c (3), 0–5.15 s | 0d4d70c7-c635-4caa-934d-715f1c29e2bf (3), last frame |
| bot_08 | 10 | **Voltan**: wiry young storm mage with spiky white-blond hair and brass goggles, slate grey and deep blue coat-robe with a high brass collar, brass clockwork left arm with a copper coil, forked brass staff with an electric yellow crystal. **Fast**, made with the rim-light prompt from the start (its background came out dark brown with a floor; the cut handles both). Cut with `-BlackBg -Halo 30` | 4e02d784-88c4-4147-8356-62adcb1b7543 (2) | 2003b11a-c16b-456b-93ad-b277699f32d0 (0), 0–5.15 s | 1afe8f1d-20c8-4999-898f-2422fe1e4645 (2), last frame |
| bot_09 | 11 | **Druven**: stocky bald blacksmith mage, leather apron over a rust brown robe, both forearms heavy brass clockwork gauntlets with steam vents, brass shoulder plate, hammer-headed staff with a molten orange crystal. **Relax** | d25ef60b-54a2-4f58-ad2c-56b293cef2bc (1) | 5aa9d193-c958-4e06-855e-e172b2bb9b4a (0) | 127a0262-3944-48ce-b53c-dd54d2d09c51 (3), last frame |
| bot_10 | 12 | **Ysolde**: tall elegant sorceress with a silver-streaked bun, sea green robe with brass trim, brass mechanical right arm, aquamarine rune circuitry on her neck, staff with an aquamarine crystal. **Relax** | 2de3e595-929b-497a-8330-96135d454cfe (2) | 0a656f1c-8569-4daf-8951-7358cd58f862 (3) | 6c12716e-b007-4b0b-8046-6f4ebc8fae54 (1), last frame |
| bot_11 | 13 | **Harrow**: gaunt hooded old mage with a brass respirator mask, navy robe with riveted brass shoulder plates, steam vents on the back, brass mechanical leg, cobalt crystal ringed by a brass gear. **Relax** | 88af793c-b920-4810-a537-80dcb9e183e5 (0) | 71b11d7f-1193-45e6-8023-6d932ec96921 (1) | 43ccda3e-4bad-4ff4-89b5-36779919cb19 (0), last frame |
| bot_12 | 14 | **Quill**: young scholar with glowing gold goggle lenses, umber robe with brass buckles, two brass mechanical arms, two brass quill drones, gold crystal. Cut with -FrameBg (its dark grey drifts). **Relax** | b6b5391f-dfd8-404e-a093-46328ebf1833 (3) | bdc2b660-e1cb-4846-a666-fce87e72b5d5 (0) | e7d32eb2-1900-40cc-90e7-9cd02a544f88 (3), last frame |
| bot_13 | 15 | **Morwen**: broad armoured warlock woman with a red braid, brass half-face plate with an emerald eye, brass arm, steam pipes on the back, emerald crystal. **Relax** | df3b76e4-6ee9-469e-a66c-a9e644adfa6b (1) | 046bf3e0-6256-41c4-b81f-2b948a0f5ca9 (0) | fd2680c1-e9ea-4652-add3-9f26b04e8417 (0), last frame |
| bot_14 | 16 | **Kaldrek**: gaunt sorcerer whose left side is a brass clockwork body, steam stack on the shoulder, ember red rune circuitry, ember crystal in two rotating rings. First casts turned away: remade with `facing left the whole time and never turning away`. **Relax** | 24319935-bb08-42dd-b601-7464ffdcfad7 (1) | 2cb4d637-ac57-4764-ae88-3eef1a96deef (0) | 0bf06277-03ca-4e06-9432-7e777b38c40e (1), last frame |
| bot_15 | 17 | **Vaelis**: white-haired warlock woman, armoured slate robe with a brass chest plate, brass hands, cyan circuitry on the face, a hovering brass drone orb, cyan crystal. Cast frames 0-4.6 s (it ends back at idle). **Relax** | 82499cd7-cd3e-412e-a4c0-a989a7f926d7 (3) | e4656218-c377-4a6e-ac58-3145851343f8 (0), 0-4.6 s | 59fed3c4-9187-492c-99fc-7390ee45b7ab (3), last frame |
| bot_16 | 18 | **Gorran**: heavy-set bearded warlock with a brass jaw and brass legs, back-mounted arcane engine with a purple core, purple crystal in spinning gears. Cut also -Close 6. **Relax** | 44627273-b150-4f60-a8f9-6191c4d045a2 (1) | d76f0c3e-557b-4bd9-b0f0-6b1b4e032dc9 (0) | 99ebcfa6-298d-46af-8829-215affb3d7fe (1), last frame |
| bot_17 | 19 | **Ashkar**: slender sorcerer in a featureless brass mask, sand-coloured layered robe, two brass arms, three brass rings floating behind, sunset orange circuitry and crystal. **Relax** | da27fd7a-7dac-4b3d-ae80-2fafb5d49276 (1) | a42ff419-5f0f-4c6c-b1f9-d443c88e3e8c (1) | 42cc3960-72e4-4855-9f29-3ab4076096e7 (1), last frame |
| bot_18 | 20 | **Malachar**: imposing archmage with a brass half-face plate, armoured brass chest with a glowing reactor core, brass arms with steam vents, midnight blue robe, icy blue crystal and sparks. Cut also -Haze. **Relax** | 6a280be0-ff8d-45ab-9e74-71f788e9c6ef (0) | cd15f836-f772-47b5-814d-945342173789 (3) | c3509fc4-26c1-4a99-9b78-8112f3edc7df (3), last frame |
| bot_19 | 21 | **Fornak**: hulking golem-like battle mage, torso a riveted brass furnace with an amber fire grate, two heavy brass arms, bearded face under a brass helm, iron staff with an amber crystal. Cut `-BlackBg -Halo 30 -FrameBg`. **Relax** | 06db1847-ee8f-46f1-b455-ef6008714274 (1) | e17290e4-ca1b-44cb-ad5b-7020d01318bf (1) | b18530f7-88ee-4e30-878b-b17f3d02492c (0), last frame |
| bot_20 | 22 | **Oriel**: tall veiled oracle woman, a halo of glowing pale gold brass lenses, brass hands, ivory and slate robe with brass shoulder plates, slender staff with a pale gold crystal eye. Cut `-BlackBg -Halo 30 -FrameBg`. **Relax** | b6f454ec-1f80-421d-88c7-2d9bde1f9b67 (0) | 54f241f3-28b3-4f5d-b7be-ab917d3f8476 (1), 0-4.6 s (ends back at idle) | 935697e9-2e57-4e3e-ac72-b4cc40622c2a (3), last frame |
| bot_21 | 23 | **Draxus**: armoured knight-mage with a half-machine body, riveted chest, a massive brass engine arm with crimson vents, crimson visor slit, crimson crystal staff. Cut `-BlackBg -Halo 30 -Close 3`. **Relax** | 6e046825-a61b-45a0-b405-da8ce8d25088 (3) | 8ffa964f-9279-494b-bede-fa9d6bf143cf (2), 0-3.9 s (ends back at idle) | 9e20830b-d9b0-43b3-b242-179e8637b0ab (3), last frame |
| bot_22 | 24 | **Tessra**: sorceress in a dress of brass cage hoops over dark teal cloth, brass legs, teal circuitry, two hovering drone orbs, teal crystal staff. Cut `-BlackBg -Halo 30 -FrameBg`. **Relax** | de635758-b38a-4fce-b534-b10348c7a81e (3) | 10c56ecc-7cfe-4b4d-842f-ad040bf4f92b (2) | 816c013c-8af4-4510-bf0e-8829af8b99eb (3), last frame |
| bot_23 | 25 | **Vorm**: hunched old alchemist, half brass machinery, two tanks of acid green liquid on the back piped to a brass arm, breathing mask, crooked staff with a bubbling acid green crystal. Cut `-BlackBg -Halo 30 -FrameBg -Close 6`. **Relax** | 02ce162a-b395-4070-bfaf-f52e50f630ad (1) | d5c19ad3-58fa-4b61-af44-a0ba5ad3a26f (0) | 7f2cde27-744c-4f9e-ac17-b05232e7e995 (0), last frame |
| bot_24 | 26 | **Kestran**: lean duelist, brass legs with steam jets, brass chest plate with ice blue circuitry, brass arm, short cape, blade-staff with an ice blue crystal. Cut `-BlackBg -Halo 30 -Close 3`. **Relax** | d7c0dbd4-1282-4b11-b7c2-cc8b159e299f (0) | 22f708be-0a69-425b-b345-8d115a338dc3 (0) | 31b33f3f-1954-426d-828d-c3d9ec08c0d5 (2), last frame |
| bot_25 | 27 | **Ezariel**: tall gaunt priest with a brass spine and arms, brass mitre helmet with one violet eye, violet vestments, staff with a violet crystal in three brass rings. Cut `-BlackBg -Halo 30 -Close 3`. **Relax** | 72e5d20e-4136-4982-b83e-901dbd6ec313 (2) | c96fe68c-b736-4471-9260-f2f5f44de557 (1) | 5685da26-b4d7-4f37-8502-cd637c8695ad (1), last frame |
| bot_26 | 28 | **Nyxar**: armoured warlock with a back-mounted arcane engine (magenta core), two drone orbs, brass arms, magenta circuitry on the scalp, magenta crystal staff. Cut `-BlackBg -Halo 30 -Close 3`. **Relax** | 161cecca-76d7-410c-80a5-f34c32c0b334 (0) | ae3a2571-5b16-4f04-a822-27d51612e3d6 (3) | 9003a702-1ed5-47db-bbff-0b922a24c2ff (0), last frame |
| bot_27 | 29 | **Brontus**: massive armoured warlock, twin smoke stacks on the back engine, brass face grille, armoured arms with cyan-blue vents, cyan-blue crystal in a brass cage (asked cobalt, came out cyan). Cut `-BlackBg -Halo 30 -FrameBg -Close 6 -Haze (smoke)`. **Relax** | 053f3aa1-afaa-424d-942e-0b5826842f89 (1) | 58aa9e1c-2174-4b52-9959-db3fdd7cc623 (2) | 3ac8522e-df76-4021-8ec2-21e9696a950e (3), last frame |
| bot_28 | 30 | **Cindra**: warlock woman, back engine with ember crystal pistons, brass arms and legs, brass half-face mask, staff with an ember crystal between brass gears. Cut `-BlackBg -Halo 30 -FrameBg -Close 6`. **Relax** | e652b20c-70ee-4fee-a8d9-f38049c6ac76 (2) | e77575e7-5227-4cd8-bd5e-367c32245480 (2) | dac43fbf-f0b9-40f6-989b-f1ebc21496fe (0), last frame |

Dummies: one defeated image for both, `dummy_defeated.webp`: the last frame of
b9db9d36-02df-4b59-a7fc-67ab0431de2c (4) (`… is struck by a powerful magic blast, its wooden post snaps
and it topples over …`).

## Roster plan (bots 19-50)

Bots 1-28 are made (Apprentices 1-10, Adepts 11-20, Sorcerers 21-25, Warlocks 26-28). From bot 21 the titles go past Grand Archmage (Spellforger, Runelord … Eternal Engine, two bots each; `Opponents.titles`). From bot 19 every animation prompt adds `facing left the whole time and never turning away`. The rest, in order, each a step more machine than
the last; accent colours rotate so neighbours differ. Names come with each bot.

| Bots | Stage | Planned looks |
|---|---|---|
| 19-20 | Adepts (end) | a twin-armed brass golem-mage with a furnace belly (amber); a veiled oracle with a brass halo of lenses (pale gold) |
| 21-25 | Sorcerers | half-machine bodies: a knight-mage with a riveted chest and one engine arm (crimson); a woman in a brass cage-dress with drone orbs (teal); a hunched alchemist with tanks on the back (acid green); a duelist with blade-staff and steam jets (ice blue); a tall priest with a rotating ring staff (violet) |
| 26-30 | Warlocks | armoured robes and back-mounted arcane engines: twin drone orbs, smoke stacks, crystal pistons; colours magenta, cobalt, ember, emerald, white-gold |
| 31-35 | Archmages | exosuits with a reactor core in the chest, extra mechanical arms, levitating a little; crowns of floating blades |
| 36-40 | Archmages (high) | four arms, gear halos, cloaks of chain plates, large auras |
| 41-45 | Grand archmages | colossal techno-sorcerers, almost fully machine, wings of metal vanes and light |
| 46-50 | Grand archmages (final) | the most dramatic: titan frames, rings of floating crystals, cosmic energy; bot_50 a near-machine titan |

## Making a bot

The standard sequence for the next opponent (mage k, `bot_kk`), with the user choosing at each step:

1. **Image.** Imagine two prompts from the prompt pattern (8 images), a step more impressive than the
   last bot, with a different accent colour. Show them in one labelled sheet (A1–B4) and let the user
   pick; leave out any that is cropped or doesn't face left.
2. **Name.** Offer three or four names that fit the picked look (its cybernetics, colour, character),
   each with its Russian form, and let the user pick. The title before it (Novice, Apprentice …) comes
   from the level.
3. **Animations.** Animate the cast and the defeat (no Loop, Low motion). Show the cast variations as
   frame strips and the defeats with their last frame, and let the user pick one of each: the cast
   should end on the throw, the defeat's last frame becomes the defeated image.
   The cast can also come from **Google Flow** (the google-flow skill; bot_02): the idle still
   mirrored as Start and End, a small fireball thrown to the right, frames pulled up to the throw and
   flipped back, then fitted to the Midjourney video's geometry (and its frames padded the same way)
   so every clip lines up; give the avatar a `scale` if its frame got taller.
4. **Cut.** Pull the frames (`anim/bot_kk/cast1/frame_00..47.png`; for the defeat only the last frame,
   `anim/bot_kk/defeat/frame_00.png`; not in git), then
   `tools/art/cut-avatar.ps1 -Art art\enemies -Prefix '' -Avatar bot_kk` writes `bot_kk.webp` (idle),
   `bot_kk_cast1.webp` (8×6 sheet) and `bot_kk_defeated.webp`, all with one crop. On black (from bot_03)
   add `-BlackBg`: it keys black with tight edges and protects the figure's dark robe and shadows (a mask
   of its visible parts without the bright magic, closed over small gaps, with what they enclose; gaps
   of bare background inside it, big ones or ones ringed by magic, open again), and skips the white-rim
   outline trim, which would turn small sparks into dark dots. The background is measured per row from
   the frame's edges on each clip's first frame (Midjourney's "black" can be a dark grey gradient). A robe
   nearly as grey as that background needs a wider closing, `-Close 18` (bot_05). A cast full of frost dust
   or glowing haze needs `-Haze` (bot_06): dim cyan haze and speck clusters stay out of the figure mask, and
   everything outside the figure is un-blended from black, so the haze is see-through instead of black patches.
   A bright crystal or bolt whose soft glow is as dull as the robe in colour needs `-Halo 30` (bot_07): dim
   pixels within 30 px of a bright coloured light are glow, un-blended the same way. A charcoal robe with no
   rim light can't be cut from black at all: remake the image with a strong rim light instead (bot_07). If Midjourney drew a
   ground shadow anyway (bot_02), add `-Shadow`: it clears the pale, nearly colourless band under the
   feet. Check the result on a dark background for leftover white specks (`-PocketMin`).
5. **Add it.** Add it to `EnemyAvatars.all` in `ui/Avatars.kt` with its crystal position (`tipX`,
   `tipY`, measured on the idle frame) and glow colour, and its name as item k of `mage_names` in
   `res/values`, `values-ru` and `values-es` and in `Opponents.names` (there are 28 names so far and
   they repeat from mage 29, so every new bot gets a new one). Mages past the last one made still use
   the drawn mage and their old names.
6. **Record and check.** Add its row to the table above (name, look, image job, cast and defeat
   videos), build, install and check it on the phone.
