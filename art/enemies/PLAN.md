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
| bot_01 | 3 | **Novice Cogwin**: young apprentice, worn grey-brown robe, one clockwork brass forearm, teal temple implant, short staff with a teal crystal | b1e4c670-70b7-48b7-a57d-0d0aea01b962 (1) | 08df9a3c-ce8f-4fc0-b8e2-4030f8cca462 (3) | 0049724e-0ff6-49c2-9079-596cdf26d08c (1), last frame |
| bot_02 | 4 | **Novice Rustjaw**: lean shaved-head apprentice warlock, rust-red hooded robe, brass jaw plate, amber eye lens, brass clockwork knee brace, crooked staff with an amber crystal | 02481782-93be-4002-b8ad-024d558f1ad0 (0) | **Google Flow**, Veo 3.1 Lite, project fcb5346a-9fc6-44dc-99bd-cb51edbe15bf, clip M2 (`ANqvLOZhsTpp…`): mirrored idle as Start and End, frames 0–4.3 s flipped back (was Midjourney fdcafb37-…, 2) | f4d2433e-ec4e-42e9-b631-1d398b0bfe0c (1), last frame |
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
| bot_29 | 31 | **Verdane**: warlock woman, back-mounted engine with emerald coils, brass armored arms, high gorget, braided grey hair, emerald crystal in a brass ring. Cut `-BlackBg -Halo 30 -Close 3`. **Relax** | 44c462ee-d13d-4056-a92d-e011bd6a5fca (2) | 61f029cf-077d-4b9c-a172-f6eb6032a87c (1) | 83f24762-6bb0-4920-a772-8e755f40be78 (2), last frame |
| bot_30 | 32 | **Ostrum**: old white-bearded warlock, heavy back engine with white-gold vents, brass armor from the waist down, ivory and bronze robe, white-gold crystal. Cut `-BlackBg -Halo 30 -Close 18` (with `-Close 3` its dark back armour went see-through). **Relax** | d9ea0c84-9a77-4f38-a511-bc6749241908 (0) | 892a3b4a-62a4-499d-8e4b-dc3e33136899 (1) | 1fc0a33f-a0b8-4b78-bd77-ebcde33e42ee (1), last frame |
| bot_31 | 33 | **Thalos**: archmage in a brass exosuit with a teal reactor core, an extra small arm on the shoulder, hovering, a crown of floating brass blades, teal crystal. Cut `-BlackBg -Halo 30 -Close 3`. **Relax** | 3070f73c-0145-4ac4-9875-c2ddac9455dd (0) | 83b16d50-1a6e-434d-9bc5-fdc20849731d (2) | 00b987a1-acb7-4587-9359-c2eea659ff0e (0), last frame |
| bot_32 | 34 | **Ravenna**: archmage woman in a dark steel exosuit with a crimson reactor core, two extra thin arms on her back, hovering, a crown of crimson blades, long crimson cape. Cut `-BlackBg -Halo 30 -Close 3`. **Relax** | f2407506-418c-4b9b-9cbf-ed89ca05e6ee (3) | b4da531a-4dd4-467f-9a2e-2823986f4078 (1), 0-4.6 s | 54b24d72-bcb7-48ee-8515-d6883077da63 (0), last frame |
| bot_33 | 35 | **Gundrik**: stout bearded archmage in a heavy bronze exosuit with an amber reactor core, two extra arms with small brass shields, hovering, a crown of brass blades. Cut `-BlackBg -Halo 30 -Close 3`. **Relax** | 7dbe0446-e4b2-4723-ba8b-fc91245d6fcc (3) | 0991e106-72df-4ac7-98bb-16749cd896ea (3) | 2eff24a5-64ec-4806-b7c4-64277d07ae2a (3), last frame |
| bot_34 | 36 | **Skelm**: gaunt archmage in a skeletal brass exosuit with a green reactor core, spider-leg mechanical arms, hovering, a crown of thin blades. Cut `-BlackBg -Halo 30 -Close 3 -FrameBg -Shadow`. **Relax** | 19211088-13db-45f3-8dca-02abef1f480e (3) | 30265c3d-bbd8-485d-b0a0-e2377adc6700 (1), 0-4.6 s | 58cfa81b-907a-4cf8-b7ca-da20f284a20d (0), last frame |
| bot_35 | 37 | **Neve**: regal archmage woman in a white and brass exosuit with an ice blue reactor core, two extra arms, hovering, a crown of ice crystal blades. Cut `-BlackBg -Halo 30 -Close 3 -FrameBg`. **Relax** | 932be2cf-36dd-475e-a0bb-c98794979d82 (1) | afed0640-402b-421c-ae20-a26c11fd31fd (1), 0-4.6 s | 098acfd4-ddc0-45ff-b907-8fa0f03acc10 (2), last frame |
| bot_36 | 38 | **Vortigan**: towering four-armed archmage with a brass body, a large brass gear halo, a cloak of brass chain plates, a violet aura. Cut `-BlackBg -Halo 30 -Close 3`. **Relax** | bf0c4338-7d10-48d0-97b3-78d668902b0d (1) | 7c5937ab-baa9-4447-9b88-f504cb441368 (2) | 1802944a-56c1-49b9-a1c3-d940d9c33a56 (0), last frame |
| bot_37 | 39 | **Mirelle**: four-armed archmage woman, half her face a brass mask, a gear halo, a cloak of steel chain plates, a magenta aura. Cut `-BlackBg -Halo 30 -Close 3`. **Relax** | 0b7057b6-11ba-4879-8a3a-5f97bdd7816d (0) | d45b1584-0afc-41b7-90b4-d0a816fb3ef8 (3) | e040158f-7c02-440c-a577-c4ed721c2b8d (1), last frame |
| bot_38 | 40 | **Azurak**: massive four-armed archmage in dark blue and brass armor, twin gear halos, a cloak of steel chain plates, a cobalt blue aura. Cut `-BlackBg -Halo 30 -Close 3`. **Relax** | 5a80c32d-bc0f-4971-a203-e991e6602700 (1) | d1eacdee-a9f1-42a3-a139-330509ecbb70 (2) | 081991fb-ea23-4e11-b4ef-0e53db2a7546 (2), last frame |
| bot_39 | 41 | **Pyrrhus**: four-armed archmage with a brass furnace chest, a halo of glowing hot gears, a cloak of blackened chain plates, an ember aura. Cut `-BlackBg -Halo 30 -Close 3 -FrameBg`. **Relax** | be630cfd-35e4-4392-b501-c322a18a4aef (2) | a75e58ec-7f3e-42ea-8fc1-fe3ada0f4a03 (1) | 8afc8598-9753-441e-b4ad-c8ade4a9fa85 (3), last frame |
| bot_40 | 42 | **Jadra**: four-armed archmage woman of jade and brass, a gear halo, a cloak of jade chain plates, an emerald aura. Cut `-BlackBg -Halo 30 -Close 3 -FrameBg`. **Relax** | 1cc92246-1cbd-42dc-a803-682f33103b06 (1) | aee4c430-db83-4a88-b31b-8bb4e9ac8e2a (3) | 5fae25fe-6df1-4eb9-8195-761d9eda4dd1 (0), last frame |
| bot_41 | 43 | **Solarion**: colossal almost fully mechanical techno-sorcerer of brass and white steel, wings of brass vanes and white-gold light, white-gold core. Cut `-BlackBg -Halo 30 -Close 3 -FrameBg -FadeSides 40`. **Relax** | 4406d3d5-dfe3-4ff4-9a94-a5c328468a88 (0) | 02abaded-74d7-40c4-a254-bd46e600f257 (1) | 7c180468-4ad4-40ff-a24f-c13469cbaa59 (1), last frame |
| bot_42 | 44 | **Kravena**: colossal mechanical sorcerer queen, dark steel with crimson seams, wings of blade-like metal vanes and crimson light. Cut `-BlackBg -Halo 30 -Close 3 -FadeSides 40`. **Relax** | 0285855a-7421-42a8-bf01-687c4158aa4e (0) | 5ef5a79f-4231-453a-b8f7-567cae54cde3 (0), 0-4 s | 6c70e79e-5212-42c2-b60b-e738143c9db8 (3), last frame |
| bot_43 | 45 | **Cerebrax**: colossal brass and copper techno-sorcerer with a glass dome head holding a teal core, wings of copper vanes and teal light. Cut `-BlackBg -Halo 30 -Close 3 -FadeSides 40`. **Relax** | 2e508ead-7b2a-4cb9-a979-2dfd00a01647 (2) | 5c63440c-3afb-46e3-923b-a3f75f9413a3 (3) | ee04592f-2fcf-460b-bd83-b27a09158780 (3), last frame |
| bot_44 | 46 | **Obsidius**: colossal machine sorcerer of obsidian plates and gold, a gold mask with violet eyes, wings of gold vanes and violet light. Cut `-BlackBg -Halo 30 -Close 3 -FadeSides 40`. **Relax** | 250d4c1f-741a-4e07-90ec-44aec7b8deb7 (2) | 4abace72-875c-4769-935f-dca70899583c (0) | c6f71c93-2d82-456a-888e-0b0b7b6706c4 (3), last frame |
| bot_45 | 47 | **Leontor**: colossal bronze machine sorcerer with a lion-like brass mask, wings of bronze vanes and amber light, an amber sun core. Cut `-BlackBg -Halo 30 -Close 3 -FrameBg -FadeSides 40`. **Relax** | cb6cdfe5-592b-4612-858a-95b7a278c813 (2) | f3e9d29b-d123-4c6e-9612-2f3cc37ac11e (3) | 9a3e9467-442d-4bf7-be3b-92d7f6609383 (2), last frame |
| bot_46 | 48 | **Glacius**: titan-frame machine sorcerer of silver and brass, rings of floating ice blue crystals, cosmic ice blue energy. Cut `-BlackBg -Halo 30 -Close 3 -Haze`. **Relax** | 66d9a99f-607c-45f6-ade4-894f1c890f72 (1) | 05346174-a635-4af4-8439-e52cf7b7749c (2) | 80e0d441-415c-4769-ac68-a39ad1d194e2 (1), last frame |
| bot_47 | 49 | **Nebrisa**: titan-frame machine sorceress of dark chrome, rings of floating magenta crystals, cosmic magenta nebula energy. Cut `-BlackBg -Halo 30 -Close 3 -Haze`. **Relax** | b6bf9fb1-8e80-4c52-b1ad-9a0c738af7e1 (0) | 0bcff396-9093-44e1-b42b-3304ef617faa (0), 0-4.6 s | 6b355183-f7e7-42b8-b3c3-6e1ec5621c6f (1), last frame |
| bot_48 | 50 | **Viridax**: titan machine sorcerer of gold and green enamel, rings of floating emerald crystals, cosmic emerald energy, a crown of light. Cut `-BlackBg -Halo 30 -Close 3 -Haze`. **Relax** | 4db8ab6f-214e-47dd-8f5d-196a5a8fe8b5 (2) | d2edf75b-e075-4fbe-bb67-5c97f1e615d2 (2) | 33ff792b-46ef-4748-8b56-e5bca049571c (0), last frame |
| bot_49 | 51 | **Ignarok**: titan machine sorcerer of black iron and gold with molten seams, rings of floating crimson crystals, cosmic red star energy. Cut `-BlackBg -Halo 30 -Close 3 -Haze`. **Relax** | 5ac4e0aa-dcd5-465f-a4ea-f3900f792398 (0) | cf506d36-8b8e-4640-abac-acaca4f77f62 (3), 0-4 s | e1319a3d-ebd3-4f2c-90fd-d001e80777b2 (0), last frame |
| bot_50 | 52 | **Aeternum**: the final archmage: a near-machine titan of gold and starlit black metal, a human face in a glowing visor, rings of white-gold crystals, wings of light. Cut `-BlackBg -Halo 30 -Close 3 -FadeSides 40`. **Relax** | f9a71366-ad36-49c0-bb20-111713c21714 (1) | 91fec18e-c197-4187-8d4f-45348be3eeb5 (1) | 424e1fed-6b70-493e-acf2-700a41a639d1 (0), last frame |

Dummies: one defeated image for both, `dummy_defeated.webp`: the last frame of
b9db9d36-02df-4b59-a7fc-67ab0431de2c (4) (`… is struck by a powerful magic blast, its wooden post snaps
and it topples over …`).

## Roster plan (bots 19-50)

All 50 bots are made (Apprentices 1-10, Adepts 11-20, Sorcerers 21-25, Warlocks 26-30, Archmages 31-40, Grand archmages 41-50). Bots 29-50 were made in one Relax run (2026-11-29/30); the default cut became `-BlackBg -Halo 30 -Close 3`. From bot 21 the titles go past Grand Archmage (Spellforger, Runelord … Eternal Engine, two bots each; `Opponents.titles`). From bot 19 every animation prompt adds `facing left the whole time and never turning away`. The rest, in order, each a step more machine than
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

   **Where the files go.** The still pictures (`bot_kk.webp`, `bot_kk_defeated.webp`) always go to the
   app's `res/drawable-nodpi`. From bot_11 on, the animation sheets (cast, idle loop, fatality clips) go
   to the `enemyanims` asset pack instead, `enemyanims/src/main/assets/anim/` (2026-12-04, to keep the
   app's download small), and those of bots 4 to 10 to the smaller `extraanims` pack (2026-12-26): Google Play
   downloads the packs right after install, and until they're there those
   bots stand still and their fatality endings are drawn in code. `tools/art/sheet-dir.ps1` picks the
   folder, so cut-avatar and the sheet fixes (cleardark, despeckle, mergesheet, blendsheet, dupframe)
   find the files either way. In `Avatars.kt` a sheet in the pack is `PackArt.id("bot_kk_cast1")` instead
   of `R.drawable.bot_kk_cast1`. Debug builds carry the pack's files in the APK, so an adb install has
   every animation; to test the download itself, see the packs' `build.gradle.kts` and the `-PpackTest`
   note in `app/build.gradle.kts`.
5. **Add it.** Add it to `EnemyAvatars.all` in `ui/Avatars.kt` with its crystal position (`tipX`,
   `tipY`, measured on the idle frame) and glow colour, and its name as item k of `mage_names` in
   `res/values`, `values-ru` and `values-es` and in `Opponents.names` (there are 50 names, one per bot; past
   mage 50 they repeat, so every new bot gets a new one). Mages past the last one made still use
   the drawn mage and their old names.
6. **Record and check.** Add its row to the table above (name, look, image job, cast and defeat
   videos), build, install and check it on the phone.
7. **Idle loop.** Animate the same image (**Loop** on, Low motion) with the idle prompt below, pick the
   variation that stays calm (no turning round, no arm raised), pull 32 frames evenly over the loop into
   `anim/bot_kk/idle/` and cut with the bot's usual flags plus `-IdleOnly`: it writes only
   `bot_kk_idle.webp` (8×4 sheet, same crop), leaving the other files as they are. Give the avatar
   `idleAnimRes = R.drawable.bot_kk_idle` (`PackArt.id("bot_kk_idle")` from bot_11 on).

## Idle loops (2026-11-30, Fast)

Every bot (and the dummy and the player avatars, see their own notes) breathes in place between casts:
a Midjourney **Loop** video (5 s, Low motion) of its image, 32 frames evenly over the loop in an 8×4
sheet, played over `Avatars.IDLE_LOOP_TIME` with neighbouring frames blended (`GameView.drawIdle`).
Prompt: `The character stands in place in a calm idle pose, breathing slowly, mouth closed and silent, no talking, the robe and hair sway very gently, the staff crystal glows and pulses softly, small subtle idle motion only, the pose stays the same, keeps facing the same direction the whole time and never turns around, no walking, no casting, seamless loop, static camera, locked-off shot, no camera movement, no zoom, the whole figure stays in frame, same plain background`. The idle clip takes no part in the crop, so nothing else moved. In the first
batch (without "never turns around") three of four variations turned round; with it about half stay calm.
bot_01's and bot_02's image picks were listed one-based here before (now fixed to the 0-based index).
bot_02's frames were fitted to its padded Flow cast with `tools/art/fit-frames.ps1` (shifted 124 px down).

| Bot | Idle video (variation) |
|---|---|
| bot_01 | 213ac7a8-4695-4173-b9d2-96529c133180 (3) |
| bot_02 | 4b638544-9803-4329-986d-8824d467bb37 (3) |
| bot_03 | cdce93e4-57df-4b1c-9e8a-33db20188ec0 (1) |
| bot_04 | 395687fb-22cd-4d95-8059-3ce2fbc2a2d9 (1) |
| bot_05 | e6a2a171-df13-4955-931f-0c44dc6d8bc0 (1) |
| bot_06 | ea5c05e2-eeeb-4fb2-be32-29e4d048ed20 (1) |
| bot_07 | 12653c30-8c61-4458-a18e-2402b2ac1162 (2) |
| bot_08 | 66a8c178-44e7-4498-9a17-6f78388e9b04 (2) |
| bot_09 | 056aa0f7-33c9-4087-a0e0-bdaceb374a25 (1) |
| bot_10 | ca45383c-c8f6-4b69-9b39-a2a974f3b8f9 (2) |
| bot_11 | 4abf240e-91f3-4e10-8b65-1cd6b0db58e1 (1) |
| bot_12 | bc91a025-cf93-490b-a876-09a8ac3554f5 (1) |
| bot_13 | 27299a00-b5da-4d57-8ac7-cb728490b9ec (1) |
| bot_14 | b23d7e3a-62bc-4f49-a2dc-4dddd0bdca5d (2) |
| bot_15 | cc02030f-be6b-4dcc-a1f7-9842696d7ce0 (2) |
| bot_16 | 7a26ca88-370e-4ae4-bfdb-3a04f56d53e7 (2) |
| bot_17 | 769f6630-7da0-41f9-909e-da10a14b3b76 (2) |
| bot_18 | e15feb53-ea30-4855-a981-0ad6fe315ada (3) |
| bot_19 | f113d604-4e68-4bf6-81d5-aabf586e201f (3) |
| bot_20 | 8bd2ab42-27b4-42f2-8f73-87ec9b42278f (3) |
| bot_21 | e20fab50-9b40-46cb-93dd-a67dbaa4c626 (3) |
| bot_22 | 9a06e660-532b-4009-a582-853e0ec2b5b3 (2) |
| bot_23 | 494180b8-90dd-4d5b-b7f5-bd253460d087 (1) |
| bot_24 | 9d5a9c18-f057-44ce-b7fc-8732d9f9c960 (3) |
| bot_25 | 16773cef-f430-439a-a889-b9359070bfa8 (2) |
| bot_26 | 2695cd11-a8e3-4df7-a77b-8a6e67fa2168 (2) |
| bot_27 | 3fe0e35e-8349-4b61-b1a3-d2e8464033e1 (3) |
| bot_28 | ae8c41dc-87d0-4148-bc33-8091fd2c56ce (2) |
| bot_29 | 89bd425e-b53b-4a18-9bdb-d6cb496b71a0 (1) |
| bot_30 | b0859a1f-42c7-4b8b-94e1-8164d22d0ee2 (2) |
| bot_31 | 1122c513-fef8-4770-8906-b468f1c30b9c (0) |
| bot_32 | a07720be-6221-4758-b4a3-83db98315682 (0) |
| bot_33 | 36c6ecd8-02f0-45f8-bbc8-b9a6615143e6 (1) |
| bot_34 | 5e516ce8-d4af-456a-990c-3d13adcf9d5f (2) |
| bot_35 | df3eea9a-6c26-49bb-90a2-a9d419981fe0 (3) |
| bot_36 | 91b6b92b-0f55-4c35-95b5-507ec9596ede (2) |
| bot_37 | ff82f1e0-b8d3-4eff-bda6-515d288439fc (1) |
| bot_38 | 9a759073-e19e-46ae-8fa3-daa5829b3159 (3) |
| bot_39 | 2fab55f6-5dbc-42d4-815a-71d684b2813b (2) |
| bot_40 | 8f192e1d-ad5e-45a3-896c-98e8450b5d66 (2) |
| bot_41 | cfb213cd-56d7-41ae-b4d8-ab701d20f9d8 (3) |
| bot_42 | 409ad376-4b76-48a5-a4ad-68af6686d78b (2) |
| bot_43 | ad6ef26b-305d-4b43-a1f6-dab7c938098c (2) |
| bot_44 | 72213a35-b073-4ebc-bc99-7eb7b2639b69 (3) |
| bot_45 | 7706813c-293b-4b6e-88e4-99c6b1d26851 (3) |
| bot_46 | a7998bac-2a03-4cc4-af36-2b588e545474 (2) |
| bot_47 | 62e48fdb-98fd-407a-956d-05d317951bdf (1) |
| bot_48 | 56839f42-2417-4d70-954c-0df36db33d76 (2) |
| bot_49 | 5c2763c6-a16a-4b3b-9a89-22e2f052753b (3) |
| bot_50 | 039ce3f6-dfab-45ce-a7ac-ac0be07e4125 (0) |
