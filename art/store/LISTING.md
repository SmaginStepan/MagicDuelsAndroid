# Google Play listing — Arcane Duel (first release, versionCode 1, 0.1.0)

Store art in this folder (made by `tools/art/make-store-art.ps1`):
- `icon-512.png` — app icon, 512×512 PNG
- `feature-graphic.png` — feature graphic, 1024×500 PNG
- `screenshots/1-duel.png` … `5-shop.png` — phone screenshots, 1080×1920 (Play Console takes only 16:9 or 9:16), captioned;
  made by `tools/art/make-store-screens.ps1` from the raw emulator shots in `screenshots/raw/` (1080×2400).
  Upload them in this order under Phone screenshots. Tablet screenshots are optional (only needed to be featured for tablets).

## Main store listing

**App name** (30 max): `Arcane Duel: Clash of Elements`

### English (default)
**Short description** (80 max):
Match-3 spell duels: hurl elements, chain explosions, outsmart rival mages.

**Full description:**
Step into the circle and duel rival mages in a fast match-3 battle of spells.

Tap a spell to cast it into one of five lanes. Your shot slides into the shared field, pushes the globes ahead of it and freezes into a crystal of its element. Line up three or more of the same element and they explode, dealing damage to your opponent, and falling globes can set off chain reactions worth double, triple and more.

But your opponent is casting too, and you can see its next five spells. Read its plan, block columns with walls, refresh your spell grid when it turns against you, and time your casts: the top lanes hit hard but take longer to reach the field.

• Clear, tactile match-3 duels of fire, water, earth and air
• A ladder of rival mages, each faster and tougher than the last, with their own animated avatars
• Online PvP duels with a rating and five leagues: Bronze, Silver, Gold, Platinum and Diamond
• A global leaderboard of the highest levels reached
• Collect essence from the daily gift and unlock new avatars and element packs
• Finish your rivals in style with fatalities
• A short tutorial teaches the basics in your first duels
• In English, Spanish and Russian

### Русский (ru-RU)
**Краткое описание:**
Дуэли магов в стиле «три в ряд»: заклинания стихий, цепные взрывы, тактика.

**Полное описание:**
Войдите в магический круг и сразитесь с магами-соперниками в быстрой дуэли заклинаний в стиле «три в ряд».

Нажмите на заклинание, чтобы метнуть его в одну из пяти дорожек. Снаряд влетает в общее поле, толкает шары перед собой и застывает кристаллом своей стихии. Соберите три или больше шаров одной стихии — они взорвутся и ранят противника, а падающие шары могут запустить цепную реакцию с двойным, тройным уроном и больше.

Но противник тоже колдует, и вы видите его следующие пять заклинаний. Разгадайте его план, перекрывайте столбцы стенами, обновляйте сетку заклинаний, когда она играет против вас, и выбирайте момент: верхние дорожки бьют сильнее, но снаряд летит дольше.

• Понятные и азартные дуэли огня, воды, земли и воздуха
• Лестница магов-соперников: каждый быстрее и сильнее предыдущего, у каждого свой анимированный облик
• Онлайн-дуэли с рейтингом и пятью лигами: Бронза, Серебро, Золото, Платина и Алмаз
• Мировая таблица лидеров по достигнутому уровню
• Собирайте эссенцию в ежедневном подарке и открывайте новых персонажей и наборы стихий
• Добивайте соперников эффектными фаталити
• Короткое обучение в первых дуэлях
• На русском, английском и испанском языках

### Español (es-ES, also used for es-419 Latin America)
**Descripción breve:**
Duelos de hechizos de tres en raya: lanza elementos y encadena explosiones.

**Descripción completa:**
Entra en el círculo y enfréntate a magos rivales en una rápida batalla de hechizos de tres en raya.

Toca un hechizo para lanzarlo por uno de los cinco carriles. Tu disparo entra en el campo compartido, empuja las esferas que tiene delante y se congela en un cristal de su elemento. Junta tres o más del mismo elemento y explotarán, dañando a tu rival; las esferas que caen pueden desatar reacciones en cadena que valen el doble, el triple o más.

Pero tu rival también lanza hechizos, y puedes ver sus cinco siguientes. Descifra su plan, bloquea columnas con muros, renueva tu cuadrícula de hechizos cuando se vuelva en tu contra y elige bien el momento: los carriles superiores golpean más fuerte, pero tardan más en llegar.

• Duelos de tres en raya claros y emocionantes de fuego, agua, tierra y aire
• Una escalera de magos rivales, cada uno más rápido y fuerte que el anterior, con sus propios avatares animados
• Duelos PvP en línea con clasificación y cinco ligas: Bronce, Plata, Oro, Platino y Diamante
• Una clasificación mundial por el nivel más alto alcanzado
• Reúne esencia con el regalo diario y desbloquea nuevos avatares y paquetes de elementos
• Remata a tus rivales con estilo con las fatalities
• Un breve tutorial te enseña lo básico en los primeros duelos
• En español, inglés y ruso

## Store settings
- **App or game:** Game. **Category:** Puzzle (alternative: Strategy).
- **Tags** (Play's fixed list, up to 5): Match 3, Match-3 hybrid, Puzzle, Casual, Strategy.
- **Contact email:** your developer email (shown publicly on the listing); the privacy policy gives smagines@gmail.com.
- **Privacy policy URL:** `https://scores.preferansmaster.com/privacy` once nginx has the route (see below);
  until then `https://scores.preferansmaster.com/pvp/privacy`, which already works and can stay. The page is
  `server/src/main/resources/privacy.html`, served by the PvP duel server (PVP.md); redeploy it after editing.

## App content (Policy → App content)
- **Privacy policy:** the URL above.
- **Ads:** Yes, the app contains ads (an optional AdMob interstitial after "Skip (watch ad)" on the victory card).
- **App access:** All functionality is available without special access (no login).
- **Content rating (IARC questionnaire):** Category: Game. Violence: fantasy violence between non-realistic
  magical characters, no blood or gore (the fatalities turn the loser to dust, a puff of smoke or sink them into the ground).
  No sexual content, no profanity, no drugs, no gambling (no real-money betting; essence can't be bought yet).
  Users interact: online PvP duels, and player-chosen names are shown on the leaderboard and to PvP opponents
  (no chat, no other shared content). Shares location: No. Digital purchases: No (in this version).
- **Target audience:** 13–15, 16–17 and 18+ (not under 13, so the Families policy doesn't apply).
  "Appeals to children": No.
- **News app:** No. **COVID-19 tracing:** No. **Government app:** No. **Financial features:** None.
- **Health:** None.
- **Advertising ID:** Yes, used for advertising (AdMob; the SDK adds the AD_ID permission).
- **Data safety:**
  - Data collected: **App activity → App interactions / In-app actions** (levels, scores, PvP results: app
    functionality); **App info and performance → Crash logs / Diagnostics** (by the AdMob SDK);
    **Device or other IDs** (the advertising ID, by AdMob: advertising, fraud prevention; and the random
    player id the game creates: app functionality); **Personal info → Other info**: the player-chosen display
    name (app functionality, shown publicly on the leaderboard). **Location → Approximate location**: by AdMob
    from the IP address (advertising).
  - Shared with third parties: the advertising ID, approximate location, app interactions and diagnostics go
    to Google AdMob (advertising). Nothing is sold.
  - Encrypted in transit: Yes (HTTPS/WSS). Can users request deletion: Yes, by email (the privacy policy says how).
  - Required or optional: collection by the game is required for the leaderboard and PvP; ads are optional
    to watch.

## Upload key (once)
Play only accepts a signed bundle. Make the upload key once, keep the .jks file and both passwords somewhere safe
(outside the project and backed up), then point the build at it:

```powershell
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore "$env:USERPROFILE\keys\arcane-duel-upload.jks" -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

(create the `keys` folder first; keytool asks for the password and a name). Then make `keystore.properties` in the
project root (it is in `.gitignore`):

```
storeFile=C:/Users/<you>/keys/arcane-duel-upload.jks
storePassword=<the keystore password>
keyAlias=upload
keyPassword=<the key password, the same one if you pressed Enter>
```

and build `gradlew bundleRelease`: `app/build/outputs/bundle/release/app-release.aab` is then signed.
If the upload key is ever lost, Play support can reset it (Play App Signing keeps the real app signing key).

## Before the first upload
- **AdMob:** without `ads.appId` / `ads.interstitial` in `local.properties` the build uses Google's test IDs and
  shows "Test Ad". Real IDs come from the AdMob console (app + interstitial ad unit, linked to this Play app).
- **Ads consent (EEA, UK, Switzerland):** the game asks through Google's UMP SDK (Ads.kt) before any ad loads,
  and Options has "Privacy choices" to change the answer. The form itself comes from the AdMob console:
  **Privacy & messaging → European regulations → create and publish a message** for this app, or real players
  see no form (and get no ads there). To see the form in a debug build anywhere, put `ads.consentTestEea=true`
  in `local.properties`.
- **Privacy policy:** live at `https://scores.preferansmaster.com/privacy` (and `/pvp/privacy`); the game opens
  it from Options → Privacy policy.
- **Version:** versionCode 1 / 0.1.0 is the first closed-test upload; the next upload is versionCode 2 / 0.1.1
  (app/build.gradle.kts). Every later upload needs a higher versionCode.

## Release
- Create the release on **Testing → Internal testing** first (instant, up to 100 testers by email), then a
  **closed test**. New personal developer accounts must run a closed test with at least 12 testers for 14 days
  before Google allows a production release.
- Upload `app-release.aab`. Let Google manage the app signing key (Play App Signing, the default); the key
  in `keystore.properties` is only the upload key — keep it and its passwords safe.
- Release notes: paste this whole block into the release's "Release notes" box (500 characters per language;
  Play accepts only the languages the store listing has, so drop a block if Play objects to its language):

```
<en-US>
First release! Duel rival mages in fast match-3 spell battles, climb the ladder of opponents, fight other players online in five PvP leagues and finish your rivals with fatalities.
</en-US>
<ru-RU>
Первый выпуск! Сражайтесь с магами-соперниками в быстрых дуэлях заклинаний «три в ряд», поднимайтесь по лестнице противников, бейтесь с другими игроками онлайн в пяти лигах и добивайте соперников фаталити.
</ru-RU>
<es-ES>
¡Primera versión! Enfréntate a magos rivales en rápidos duelos de hechizos de tres en raya, sube por la escalera de rivales, lucha en línea contra otros jugadores en cinco ligas y remata a tus rivales con fatalities.
</es-ES>
<es-419>
¡Primera versión! Enfréntate a magos rivales en rápidos duelos de hechizos de tres en raya, sube por la escalera de rivales, lucha en línea contra otros jugadores en cinco ligas y remata a tus rivales con fatalities.
</es-419>
```
