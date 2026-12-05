# iOS port plan

Brief for the session that builds the iOS version of Arcane Duel on the Mac. Written from the Android code as
it stood on 2026-12-05 (`main`, version 0.2.1).

## What the game is made of

| Part | Size | Android-specific? |
|---|---|---|
| `game/` (Battle, Board, Rules, Opponents, Pvp, Economy, SpellGrid, Tutorial, Element) | ~2,100 lines | **No**: plain Kotlin, no Android imports |
| `ui/GameView.kt`: every screen (menu, duel, PvP, shop, leaderboard) drawn on one custom `View` | 5,300 lines | Yes: `android.graphics` Canvas, `MotionEvent`, `Choreographer`, insets, haptics, 4 `AlertDialog`/`EditText` uses |
| `ui/Art.kt`, `Effects.kt`, `Avatars.kt`, `Fatalities.kt`, `PackArt.kt` | ~1,900 lines | Yes: Bitmap loading by resource id/name, Canvas drawing, Play Asset Delivery |
| `Sounds.kt` | 93 lines | `SoundPool` |
| `Billing.kt` | 204 lines | Play Billing |
| `Ads.kt` | 124 lines | AdMob + UMP consent |
| `net/PvpClient.kt`, `net/ScoreClient.kt`, `ui/PvpSession.kt`, `ui/Leaderboard.kt` | ~720 lines | okhttp WebSocket, `HttpURLConnection`, `SharedPreferences`, `Handler` |
| `MainActivity.kt` | 104 lines | Activity, full screen, back gesture |

Drawing is plain 2D: about 309 canvas calls, 15 `Paint`s, 9 `Path`s, 19 linear/radial gradients, 9 colour filters
(including a `ColorMatrix`), sprite sheets drawn frame by frame. No OpenGL, no Compose, no XML layouts.

Assets:
- `app/src/main/res/drawable-nodpi`: 377 WebP files, 70 MB (stills plus 8×5 animation sheets).
- `enemyanims/src/main/assets/anim`: 282 WebP files, 166 MB (bots 11–50 animations, a Play fast-follow pack).
- `app/src/main/res/raw`: 1 MB of sound effects, a mix of `.wav` and `.ogg`.
- Strings: `values`, `values-es`, `values-ru` (157 strings), some looked up by name with `getIdentifier`.

The servers (`server/`, Ktor 3.6, see `PVP.md`) stay as they are; iOS talks the same protocol.

## Recommended approach: Kotlin Multiplatform, one shared game

Share the game logic **and** the drawing code with Kotlin Multiplatform. On iOS, host it in a Compose Multiplatform
`ComposeUIViewController` whose `Canvas` hands over a Skia canvas (`drawIntoCanvas { it.nativeCanvas }` gives an
`org.jetbrains.skia.Canvas`). Skia's API is nearly the same as `android.graphics` (Canvas, Paint, Path, Shader,
ColorFilter including colour matrices, Image), so `GameView`'s drawing moves over with small changes.

Why not a Swift/SpriteKit rewrite: it means rewriting ~10,700 lines, then building every new bot, fatality, shop
item and rule twice. The Android game is still changing every day, so a shared codebase pays off quickly.

### Shape

- New KMP module `shared` (targets: `androidTarget`, `iosArm64`, `iosSimulatorArm64`).
  - `commonMain`: `game/` unchanged; the screen/drawing code from `GameView`, `Art`, `Effects`, `Avatars`,
    `Fatalities`; interfaces for the platform services below.
  - A thin graphics layer (`Gfx`: canvas, paint, path, image, gradients, colour filters) with an Android actual
    wrapping `android.graphics` and an iOS actual wrapping `org.jetbrains.skia`. Keep it as close to the
    `android.graphics` API as possible, so the moved code barely changes.
  - Input as a small common event model (down/move/up with pointer id) instead of `MotionEvent`.
- `app` (Android) keeps its `View`, `Activity`, Play Billing, AdMob and asset pack, and delegates drawing and
  input to `shared`.
- `iosApp` (Xcode project) hosts the shared screen and implements the iOS services.

### Platform services to put behind interfaces

| Service | Android now | iOS |
|---|---|---|
| Frame loop | `Choreographer` | Compose `withFrameNanos` (or `CADisplayLink`) |
| Images | `BitmapFactory` + `R.drawable` ids, `getIdentifier` | Load by **name** from the app bundle; Skia decodes WebP |
| Sounds | `SoundPool` | `AVAudioEngine`/`AVAudioPlayer`; **convert the `.ogg` files** (iOS can't play Ogg) to `.caf`/`.m4a` |
| Storage | `SharedPreferences("magic_duel")` | `NSUserDefaults` (e.g. via multiplatform-settings), same keys |
| Networking | okhttp WebSocket, `HttpURLConnection` | Ktor client (Darwin engine) in `commonMain`, which can replace okhttp on Android too |
| Purchases | Play Billing (essence packs) | StoreKit 2, same product ids and amounts |
| Ads | AdMob interstitial + UMP | Google Mobile Ads iOS SDK + UMP + App Tracking Transparency prompt |
| Strings | `res/values*` | Compose Multiplatform resources (en/es/ru), name lookups kept |
| Text input (player name) | `AlertDialog` + `EditText` | `UIAlertController` with a text field |
| Haptics | `HapticFeedbackConstants` | `UIImpactFeedbackGenerator` |
| Insets, back | `WindowInsets`, system back gesture | Safe area; on-screen back buttons where Android relied on the back gesture |
| Big asset pack | Play Asset Delivery fast-follow | Bundle everything at first (~236 MB, App Store allows 4 GB); On-Demand Resources later if needed |
| Fonts | default `Typeface`s | Check the look; ship a font if the iOS default reads differently |

## Phases (each ends with something that runs)

0. **Setup:** Xcode, JDK 17+, Android SDK on the Mac (so the Android app can still be built and checked there),
   a branch `ios-port`. Apple Developer Program membership and a bundle id are the user's to create.
1. **Shared logic:** `shared` module whose `commonMain` compiles `game/` for iOS. To avoid moving files while other
   sessions edit the Android app, it can at first point at the existing folder with
   `kotlin.srcDir("../app/src/main/java/com/an0obis/magicduel/game")`. Done when a test of a duel turn runs on
   the iOS simulator.
2. **Graphics layer and move:** add `Gfx`, move the drawing code into `shared`, Android uses it. Done when the
   Android app looks and plays exactly as before (compare screenshots). `GameView`, `Art`, `Avatars` and `Effects`
   are edited almost daily by other sessions, so agree a short window with the user, do the move in one go on
   the branch and merge it quickly.
3. **iOS duel screen:** `iosApp` shows the menu and a full duel on the simulator: touch, animations, a bot with
   its sprite sheets.
4. **Everything else offline:** all screens, sounds, saved progress, strings in 3 languages, name input, haptics,
   safe area.
5. **Online:** leaderboard and PvP against the same servers (an iOS player can duel an Android player).
6. **Store:** StoreKit purchases, ads with consent and ATT, privacy manifest (`PrivacyInfo.xcprivacy`), app icon,
   TestFlight build, App Store listing (texts and art can come from `art/store/`).

## Decisions for the user

- Approach: Kotlin Multiplatform as above (recommended), or something else (e.g. what was used for the Bridge
  Master iOS port).
- Restructuring the Android project into `app` + `shared` (phase 2) touches the files other sessions work on.
- Apple Developer account and bundle id; whether iOS has ads; iOS prices for the essence packs.

## Notes

- `main` on GitHub (`SmaginStepan/MagicDuelsAndroid`) is the source of truth. Uncommitted work on the Windows PC
  is not on GitHub until it is committed and pushed.
- Don't touch the art pipeline (`tools/art`, `art/`): the Windows sessions make and cut the art there. iOS only
  reads the finished WebP files.
- Game rules: `GAME_RULES.md`. PvP protocol and servers: `PVP.md`.
