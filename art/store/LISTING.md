# Google Play listing — Arcane Duel (first release, versionCode 1, 0.1.0)

Store art in this folder (made by `tools/art/make-store-art.ps1`):
- `icon-512.png` — app icon, 512×512 PNG
- `feature-graphic.png` — feature graphic, 1024×500 PNG
- `screenshots/1-duel.png` … `8-shop.png` — phone screenshots, 1080×1920 (Play Console takes only 16:9 or 9:16), captioned;
  made by `tools/art/make-store-screens.ps1` from the raw emulator shots in `screenshots/raw/` (1080×2400).
  Upload them in this order under Phone screenshots (Play takes 2–8). Tablet screenshots are optional (only needed to be featured for tablets).
  Since 2026-12-14 the first six show the duel itself (shots, matches, chains, hits on the rival), and the fatality slide is gone.
- `appstore/1-duel.png` … `8-shop.png`: the same eight slides for the App Store, at 1206×2622 (iPhone with Dynamic Island, medium
  screen) and showing the whole screen. To make them: `make-store-screens.ps1 -Width 1206 -Height 2622 -Full -Out art\store\appstore`.
  They are uploaded only to the English (US) iPhone set; Spanish (Spain), Spanish (Mexico) and Russian have none of their own
  and use the English ones. The app is iPhone-only, so there is no iPad set. In App Store Connect since 1.0.4 (2026-12-14).
- `video/appstore-preview.mp4` (886×1920, 30 fps) and `video/googleplay-video.mp4` (1080×1920, 60 fps): the same gameplay video for the
  two stores, made by `tools/art/make-store-video.ps1`. See "Store video" below.

## Store video
Real duels played by the game itself, on fields set up for the video (debug builds only: `StoreVideoActivity.kt`), with the game's own
sounds. There is no music, as the game has none. The end card credits leohpaz for the launch sounds (CC BY 4.0), so keep it.

- **App Store:** App Store Connect → the version → iPhone 6.3" → drop `appstore-preview.mp4` before the screenshots. The version must be editable
  (a live version's media is locked), and the cover (poster frame) can't be changed once approved.
  On 2026-12-23 it went into the draft of iOS 1.0.5, English (US), and was replaced the same day by a video of the same scenes captured from
  the iOS app (made by the iOS session), because Apple asks for footage of the app on the device. This one, rendered from the Android build,
  is only in the media library now.
- **Google Play:** upload `googleplay-video.mp4` to YouTube, then paste its link into Main store listing → Video.
  On YouTube since 2026-12-23, unlisted: https://www.youtube.com/watch?v=jdm_c8Q0Jlc (Play wants this form, not the /shorts/ link).
  In the English (US) listing and live on the store page since the same day.
  The video must be public or unlisted, embeddable, without ads (monetization off) and not age-restricted.

**YouTube title:** `Arcane Duel: Clash of Elements – Gameplay`

**YouTube description:**
Arcane Duel: Clash of Elements is a match-3 duel of spells. Hurl fire, water, earth and air into the shared field, set off chain explosions, block your rival's shots with magic walls and climb a ladder of ever tougher mages.

Some avatars and element packs shown are unlocked with essence, from the daily gift or in-app purchases.

Spell launch sounds: "8 Magic Attacks" by leohpaz, https://opengameart.org/content/8-magic-attacks, CC BY 4.0 (https://creativecommons.org/licenses/by/4.0/), pitch and volume adjusted.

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
  (no chat, no other shared content). Shares location: No. Digital purchases: **Yes** from 0.2.0 (essence packs
  through Google Play); it was No for 0.1.x, so the questionnaire has to be redone when 0.2.0 ships.
- **Target audience:** 13–15, 16–17 and 18+ (not under 13, so the Families policy doesn't apply).
  "Appeals to children": No.
- **News app:** No. **COVID-19 tracing:** No. **Government app:** No. **Financial features:** None.
- **Health:** None.
- **Advertising ID:** Yes, used for advertising (AdMob; the SDK adds the AD_ID permission).
- **Data safety:**
  - Data collected: **App activity → App interactions / In-app actions** (levels, scores, PvP results: app
    functionality); **App info and performance → Crash logs / Diagnostics** (by the AdMob SDK);
    **Device or other IDs** (the advertising ID, by AdMob: advertising, fraud prevention; and the random
    player id the game creates: app functionality); **Personal info → Name** and **User IDs**: the player-chosen
    display name (app functionality, shown publicly on the leaderboard) and the game's own player ids. **Location → Approximate location**: by AdMob
    from the IP address (advertising).
  - From 0.2.5 on (Firebase Analytics, Analytics.kt) also **Financial info → Purchase history**: collected, not
    shared, not ephemeral, required, purpose Analytics only. Google's SDK records in-app purchases by itself.
    App interactions, Device or other IDs and Approximate location already had the purpose **Analytics** (AdMob).
    All of it stays "required": Play allows "optional" only if every player everywhere can refuse, and outside
    the EEA, the UK and Switzerland there is no consent form. Sent for review on Dec 25 together with 0.2.5.
  - 0.2.7 (duel challenges) needs no change: the display name, the player id and who declined whom are Name, User IDs
    and App interactions for app functionality, all declared already (checked against the live form on Dec 28).
  - 0.2.8 (duel of the day) needs no change either: a day's result goes to the leaderboard server like the highest level
    does, the new statistics are App interactions, and the reminder is planned on the phone and sends nothing.
  - Shared with third parties: the advertising ID, approximate location, app interactions and diagnostics go
    to Google AdMob (advertising). Nothing is sold.
  - Encrypted in transit: Yes (HTTPS/WSS). Can users request deletion: Yes, by email (the privacy policy says how).
  - Required or optional: collection by the game is required for the leaderboard and PvP; ads are optional
    to watch.

## Essence packs (Monetize with Play → One-time products)
The shop's three essence packs are one-time products, bought again and again (the game consumes each purchase;
Billing.kt). Play Console lets you add them only after a build with billing (0.2.0, versionCode 3 on) has been
uploaded. The product IDs must match Billing.kt exactly:

| Product ID | Price | Name (en / ru / es) | Description (en / ru / es) |
|---|---|---|---|
| `essence_10` | 0.99 | 10 essence / 10 эссенции / 10 de esencia | A handful of essence for the shop: avatars, elements and fatalities. / Горсть эссенции для магазина: аватары, стихии и фаталити. / Un puñado de esencia para la tienda: avatares, elementos y fatalities. |
| `essence_30` | 2.49 | 30 essence / 30 эссенции / 30 de esencia | A pouch of essence for the shop: avatars, elements and fatalities. / Мешочек эссенции для магазина: аватары, стихии и фаталити. / Una bolsa de esencia para la tienda: avatares, elementos y fatalities. |
| `essence_100` | 6.99 | 100 essence / 100 эссенции / 100 de esencia | A chest of essence for the shop: avatars, elements and fatalities. / Сундук эссенции для магазина: аватары, стихии и фаталити. / Un cofre de esencia para la tienda: avatares, elementos y fatalities. |

Prices are in the account's default currency; Play converts them for other countries. A purchase is checked on
the phone against the app's licensing key (Play Console → Monetization setup, copied into Billing.kt) and its
essence is granted once per purchase token. Debug builds keep the packs free to test with; release builds sell
them. To test real purchases, add your Google account under **Settings → License testing** (test cards, no
charge) and install the game from a test track.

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
- **AdMob:** the AdMob app "Arcane Duel: Clash of Elements" and its interstitial unit "Victory skip interstitial"
  exist; their IDs are `ads.appId` / `ads.interstitial` in `local.properties` (without them builds use Google's
  test IDs and show "Test Ad"). Release builds use the real ad unit, debug builds always the test one.
  The AdMob app was added as "not listed on a store" (closed-test apps aren't found by its store search): once
  the game is public on Play, open it in AdMob → App settings → **Add store** and link Google Play, or ad
  serving stays limited.
- **app-ads.txt:** `https://preferansmaster.com/app-ads.txt` already lists this publisher ID. AdMob reads it from
  the **Website** in the Play listing's contact details (Store settings). That is set to
  `https://preferansmaster.com` (published 2026-12-03).
- **Ads consent (EEA, UK, Switzerland):** the game asks through Google's UMP SDK (Ads.kt) before any ad loads,
  and Options has "Privacy choices" to change the answer. The form is the AdMob message "Arcane Duel EEA/UK
  consent" (Privacy & messaging → European regulations; English, Russian, Spanish; Consent, Do not consent and
  Manage options). To see the form in a debug build anywhere, put `ads.consentTestEea=true` in `local.properties`.
- **Privacy policy:** live at `https://scores.preferansmaster.com/privacy` (and `/pvp/privacy`); the game opens
  it from Options → Privacy policy.
- **Version:** versionCode 1 / 0.1.0 was the first closed-test upload (Dec 2), versionCode 2 / 0.1.1 the second
  (Dec 3); versionCode 3 / 0.2.0 adds the essence packs (app/build.gradle.kts); versionCode 4 / 0.2.1 (Dec 4)
  has every rival's fatality clips and moves the animations of rivals 11–50 into the `enemyanims` asset pack
  (art/enemies/PLAN.md); versionCode 5 / 0.2.2 (Dec 9) fixes PrimeTestLab's report: every language ships to
  every phone (no language splits), the name box counts letters, and the Leaderboard asks for a name while none
  is set; versionCode 6 / 0.2.3 (Dec 10) frees its images while in the background (Google Play's memory
  limits from February 2027) and has new shop cards for five fatalities; versionCode 7 / 0.2.4 (Dec 12) fixes
  PrimeTestLab's second report: a player without a name gets a random mage name instead of "You", and long
  avatar and pack names shrink to fit their cards; versionCode 8 / 0.2.5 (Dec 25) adds practice duels against
  AI while waiting for a PvP opponent, Firebase Analytics (update the Data safety form and put the new privacy
  policy online with it), the test of asking for a name after the first win, and the tutorial's pointing hand
  and prepared first field; versionCode 9 / 0.2.6 (Dec 26) opens the game straight into the tutorial duel, asks everyone
  for a name after the first win, reports more tutorial steps (the new privacy policy went online first) and
  moves the paid avatars', rivals 4–10's and element packs' animations into a second asset pack, `extraanims`,
  so the app's own download falls from 82.5 to 34.8 MB; versionCode 10 / 0.2.7 (Dec 28) teaches walls and Refresh all
  in a guided level 2, and adds duel challenges from level 5 on (the duel server and the new privacy policy went
  online first); versionCode 11 / 0.2.8 (Dec 30) adds the duel of the day with its reminder (new permissions: notifications,
  asked for only when the player wants the reminder, and starting after a reboot; the new privacy policy has to go online
  first), the hit for clearing the field, and quicker opponents; versionCode 12 / 0.2.9 (Jan 1) makes a full field lose
  against bots, gives 3 free revives a day (then 1 essence each), and counts leaving a running bot duel as a loss; versionCode 13 / 0.2.10 (Jan 2) asks for a store rating after
  levels 3, 5 and 8 and the first daily win of the day (the new privacy policy went online first).
  Every upload needs a higher versionCode.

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

- Release notes for 0.1.1 (versionCode 2):

```
<en-US>
New fatalities for the later rivals. Players in the EEA, the UK and Switzerland now choose whether ads may use their data before any ad is shown, and Options has links to the privacy policy and to your privacy choices.
</en-US>
<ru-RU>
Новые фаталити для поздних соперников. Игроки из ЕЭЗ, Великобритании и Швейцарии теперь до показа рекламы выбирают, может ли она использовать их данные, а в Настройках появились ссылки на политику приватности и настройки приватности.
</ru-RU>
<es-ES>
Nuevas fatalities para los últimos rivales. Los jugadores del EEE, el Reino Unido y Suiza ahora eligen si los anuncios pueden usar sus datos antes de ver ninguno, y Opciones tiene enlaces a la política de privacidad y a las opciones de privacidad.
</es-ES>
<es-419>
Nuevas fatalities para los últimos rivales. Los jugadores del EEE, el Reino Unido y Suiza ahora eligen si los anuncios pueden usar sus datos antes de ver ninguno, y Opciones tiene enlaces a la política de privacidad y a las opciones de privacidad.
</es-419>
```

- Release notes for 0.2.0 (versionCode 3):

```
<en-US>
Essence packs are in the shop: buy 10, 30 or 100 essence through Google Play to unlock avatars, elements and fatalities sooner.
</en-US>
<ru-RU>
В магазине появились наборы эссенции: купите 10, 30 или 100 эссенции через Google Play, чтобы быстрее открывать аватары, стихии и фаталити.
</ru-RU>
<es-ES>
Ya hay paquetes de esencia en la tienda: compra 10, 30 o 100 de esencia en Google Play para desbloquear antes avatares, elementos y fatalities.
</es-ES>
<es-419>
Ya hay paquetes de esencia en la tienda: compra 10, 30 o 100 de esencia en Google Play para desbloquear antes avatares, elementos y fatalities.
</es-419>
```

- Release notes for 0.2.1 (versionCode 4):

```
<en-US>
Every rival mage now has its own animated fatalities. The app is much smaller to download: the animations of later rivals arrive in the background right after you install it.
</en-US>
<ru-RU>
Теперь у каждого мага-соперника свои анимированные фаталити. Приложение стало намного меньше: анимации поздних соперников загружаются в фоне сразу после установки.
</ru-RU>
<es-ES>
Ahora cada mago rival tiene sus propias fatalities animadas. La descarga es mucho más pequeña: las animaciones de los rivales más avanzados llegan en segundo plano justo después de instalar el juego.
</es-ES>
<es-419>
Ahora cada mago rival tiene sus propias fatalities animadas. La descarga es mucho más pequeña: las animaciones de los rivales más avanzados llegan en segundo plano justo después de instalar el juego.
</es-419>
```

- Release notes for 0.2.2 (versionCode 5):

```
<en-US>
Choosing a language in Options now works: the whole game switches to it. The name box shows how many of its 14 letters you have used, and the Leaderboard asks for your name before it opens, so you appear there under your own name.
</en-US>
<ru-RU>
Выбор языка в настройках теперь работает: вся игра переключается на выбранный язык. В поле имени виден счётчик букв (до 14), а рейтинг перед открытием спрашивает ваше имя, чтобы вы были в нём под своим именем.
</ru-RU>
<es-ES>
Elegir el idioma en Opciones ya funciona: todo el juego cambia al idioma elegido. La casilla del nombre muestra cuántas de sus 14 letras usas, y la Clasificación te pide tu nombre antes de abrirse, para que aparezcas con tu propio nombre.
</es-ES>
<es-419>
Elegir el idioma en Opciones ya funciona: todo el juego cambia al idioma elegido. La casilla del nombre muestra cuántas de sus 14 letras usas, y la Clasificación te pide tu nombre antes de abrirse, para que aparezcas con tu propio nombre.
</es-419>
```

- Release notes for 0.2.3 (versionCode 6):

```
<en-US>
New pictures in the shop for the Immolation, Thunderstrike, Falling Rocks, Drowning and Friendship fatalities. The game now frees its memory while it is in the background, so your phone runs smoother when you switch to other apps.
</en-US>
<ru-RU>
Новые картинки в магазине для фаталити «Сожжение», «Удар грома», «Камнепад», «Утопление» и «Дружба». Игра теперь освобождает память, пока она в фоне, и телефон работает плавнее, когда вы переключаетесь на другие приложения.
</ru-RU>
<es-ES>
Nuevas imágenes en la tienda para las fatalities Inmolación, Golpe de trueno, Lluvia de rocas, Ahogamiento y Amistad. El juego ahora libera memoria mientras está en segundo plano, para que tu teléfono vaya más fluido al cambiar a otras apps.
</es-ES>
<es-419>
Nuevas imágenes en la tienda para las fatalities Inmolación, Golpe de trueno, Lluvia de rocas, Ahogamiento y Amistad. El juego ahora libera memoria mientras está en segundo plano, para que tu teléfono vaya más fluido al cambiar a otras apps.
</es-419>
```

- Release notes for 0.2.4 (versionCode 7):

```
<en-US>
Every mage now has a name: if you haven't chosen one, the game gives you a random mage name, so the leaderboard no longer shows players called "You". You can change it any time in Options. Long avatar names, such as Dwarf Mechanic, now fit on their shop cards.
</en-US>
<ru-RU>
Теперь у каждого мага есть имя: если вы его не выбрали, игра даст вам случайное имя мага, и в рейтинге больше не будет игроков по имени «Вы». Сменить имя можно в любой момент в настройках. Длинные имена аватаров, например «Гном-механик», теперь помещаются на карточках в магазине.
</ru-RU>
<es-ES>
Ahora cada mago tiene nombre: si no has elegido uno, el juego te da un nombre de mago al azar, así que en la clasificación ya no aparecen jugadores llamados «Tú». Puedes cambiarlo cuando quieras en Opciones. Los nombres largos de avatares, como Mecánico enano, ahora caben en sus tarjetas de la tienda.
</es-ES>
<es-419>
Ahora cada mago tiene nombre: si no has elegido uno, el juego te da un nombre de mago al azar, así que en la clasificación ya no aparecen jugadores llamados «Tú». Puedes cambiarlo cuando quieras en Opciones. Los nombres largos de avatares, como Mecánico enano, ahora caben en sus tarjetas de la tienda.
</es-419>
```

- Release notes for 0.2.5 (versionCode 8):

```
<en-US>
No more idle waiting in PvP: tap "Practise against AI" and duel an AI mage while the game looks for an opponent. As soon as one is found, the real duel begins. Practice duels never change your rating.
New players: in the first duel a hand now shows the best spell to cast.
</en-US>
<ru-RU>
Больше не нужно скучать в ожидании PvP: нажмите «Тренировка с ИИ» и сражайтесь с магом-ИИ, пока игра ищет соперника. Как только он найдётся, начнётся настоящая дуэль. Тренировки не меняют ваш рейтинг.
Новичкам: в первой дуэли рука теперь показывает лучшее заклинание.
</ru-RU>
<es-ES>
Ya no tienes que esperar sin hacer nada en los duelos PvP: toca «Practicar contra la IA» y lucha contra un mago controlado por la IA mientras el juego busca un rival. En cuanto lo encuentra, empieza el duelo de verdad. Las prácticas no cambian tu puntuación.
Para quienes empiezan: en el primer duelo una mano señala el mejor hechizo.
</es-ES>
<es-419>
Ya no tienes que esperar sin hacer nada en los duelos PvP: toca «Practicar contra la IA» y lucha contra un mago controlado por la IA mientras el juego busca un rival. En cuanto lo encuentra, empieza el duelo de verdad. Las prácticas no cambian tu puntuación.
Para quienes empiezan: en el primer duelo una mano señala el mejor hechizo.
</es-419>
```

- Release notes for 0.2.6 (versionCode 9):

```
<en-US>
The first download is now much smaller, so the game installs faster. Animations of later rivals and shop items arrive on their own right after installing.
New players: the game now opens straight into your first duel.
</en-US>
<ru-RU>
Первая загрузка стала намного меньше, поэтому игра устанавливается быстрее. Анимации следующих соперников и предметов из магазина загружаются сами сразу после установки.
Новичкам: игра теперь сразу открывается на первой дуэли.
</ru-RU>
<es-ES>
La primera descarga es mucho más pequeña, así que el juego se instala más rápido. Las animaciones de los rivales posteriores y de los objetos de la tienda llegan solas justo después de instalarlo.
Para quienes empiezan: el juego se abre directamente en tu primer duelo.
</es-ES>
<es-419>
La primera descarga es mucho más pequeña, así que el juego se instala más rápido. Las animaciones de los rivales posteriores y de los objetos de la tienda llegan solas justo después de instalarlo.
Para quienes empiezan: el juego se abre directamente en tu primer duelo.
</es-419>
```

- Release notes for 0.2.7 (versionCode 10):

```
<en-US>
Duel challenges: from level 5 on, another player may challenge you while you play. Say yes, and the online duel begins; your level waits until you are back. You can turn challenges off in Options.
New players: level 2 now shows you step by step how to use walls and Refresh all.
</en-US>
<ru-RU>
Вызовы на дуэль: начиная с 5 уровня другой игрок может вызвать вас прямо во время игры. Согласитесь, и начнётся онлайн-дуэль, а ваш уровень подождёт. Вызовы можно отключить в настройках.
Новичкам: 2 уровень теперь шаг за шагом показывает, как пользоваться стенами и кнопкой «Обновить всё».
</ru-RU>
<es-ES>
Retos a duelo: a partir del nivel 5, otro jugador puede retarte mientras juegas. Si aceptas, empieza el duelo en línea y tu nivel te espera hasta que vuelvas. Puedes desactivar los retos en Opciones.
Para quienes empiezan: el nivel 2 ahora te enseña paso a paso a usar los muros y Renovar todo.
</es-ES>
<es-419>
Retos a duelo: a partir del nivel 5, otro jugador puede retarte mientras juegas. Si aceptas, empieza el duelo en línea y tu nivel te espera hasta que vuelvas. Puedes desactivar los retos en Opciones.
Para quienes empiezan: el nivel 2 ahora te enseña paso a paso a usar los muros y Renovar todo.
</es-419>
```

- Release notes for 0.2.8 (versionCode 11):

```
<en-US>
Duel of the day: from level 4 on, a special opponent waits for you every day, the same for all players. Win to get 3 essence, and try to do it with the fewest spells. If you like, the game reminds you the next day.
New rule in single play: leave 5 globes or fewer on the field, and they hit your opponent for 30 while a new field falls in. Careful, your opponent can do it too.
Opponents also cast a little quicker.
</en-US>
<ru-RU>
Дуэль дня: с 4 уровня каждый день вас ждёт особый соперник, одинаковый для всех игроков. За победу — 3 эссенции, а лучший тот, кому хватило меньше заклинаний. По желанию игра напомнит о дуэли на следующий день.
Новое правило одиночной игры: оставьте на поле 5 сфер или меньше, и они ударят соперника на 30, а на поле упадут новые. Осторожно: соперник тоже так может.
Соперники колдуют чуть быстрее.
</ru-RU>
<es-ES>
Duelo del día: desde el nivel 4, cada día te espera un rival especial, igual para todos los jugadores. Gana y llévate 3 de esencia, e inténtalo con los menos hechizos posibles. Si quieres, el juego te avisa al día siguiente.
Nueva regla para un jugador: deja 5 esferas o menos en el campo y golpearán a tu rival por 30 mientras cae un campo nuevo. Ojo: tu rival también puede hacerlo.
Además, los rivales lanzan hechizos algo más rápido.
</es-ES>
<es-419>
Duelo del día: desde el nivel 4, cada día te espera un rival especial, igual para todos los jugadores. Gana y llévate 3 de esencia, e inténtalo con los menos hechizos posibles. Si quieres, el juego te avisa al día siguiente.
Nueva regla para un jugador: deja 5 esferas o menos en el campo y golpearán a tu rival por 30 mientras cae un campo nuevo. Ojo: tu rival también puede hacerlo.
Además, los rivales lanzan hechizos algo más rápido.
</es-419>
```

- Release notes for 0.2.9 (versionCode 12):

```
<en-US>
New rules in single play and the duel of the day:
- If the field fills up completely, you lose the duel. Keep some room free!
- The first 3 revives each day are free; after that a revive costs 1 essence.
- Leaving a duel that is on for another mode counts as a loss (the game asks first). Accepting a challenge doesn't: your level still waits for you.
</en-US>
<ru-RU>
Новые правила одиночной игры и дуэли дня:
- Если поле заполнится целиком, вы проиграете дуэль. Оставляйте место!
- Первые 3 воскрешения в день бесплатны, дальше каждое стоит 1 эссенцию.
- Уход из идущей дуэли в другой режим засчитывается как поражение (игра сначала спросит). Принять вызов можно: ваш уровень подождёт.
</ru-RU>
<es-ES>
Nuevas reglas para un jugador y el duelo del día:
- Si el campo se llena por completo, pierdes el duelo. ¡Deja sitio libre!
- Las 3 primeras resurrecciones de cada día son gratis; después cada una cuesta 1 de esencia.
- Salir de un duelo en curso a otro modo cuenta como derrota (el juego pregunta antes). Aceptar un reto no: tu nivel te espera.
</es-ES>
<es-419>
Nuevas reglas para un jugador y el duelo del día:
- Si el campo se llena por completo, pierdes el duelo. ¡Deja espacio libre!
- Las 3 primeras resurrecciones de cada día son gratis; después cada una cuesta 1 de esencia.
- Salir de un duelo en curso a otro modo cuenta como derrota (el juego pregunta antes). Aceptar un reto no: tu nivel te espera.
</es-419>
```

- Release notes for 0.2.10 (versionCode 13):

```
<en-US>
Enjoying the duels? After some of your wins the game now offers a quick way to rate it on Google Play. Thank you for every star and review!
</en-US>
<ru-RU>
Нравятся дуэли? После некоторых побед игра теперь предложит быстро оценить её в Google Play. Спасибо за каждую звезду и отзыв!
</ru-RU>
<es-ES>
¿Te gustan los duelos? Tras algunas victorias, el juego ahora te ofrece valorarlo rápidamente en Google Play. ¡Gracias por cada estrella y reseña!
</es-ES>
<es-419>
¿Te gustan los duelos? Después de algunas victorias, el juego ahora te ofrece calificarlo rápidamente en Google Play. ¡Gracias por cada estrella y reseña!
</es-419>
```
