# iOS version

The iOS version of Arcane Duel is a native Swift rewrite in its own repository,
[SmaginStepan/MagicDuelsiOS](https://github.com/SmaginStepan/MagicDuelsiOS), built on the Mac. Its plan and notes
live there.

What it takes from this repository:
- The finished art and sounds: the WebP files in `app/src/main/res/drawable-nodpi`,
  `extraanims/src/main/assets/anim` and `enemyanims/src/main/assets/anim`, and `app/src/main/res/raw`
  (the `*_still.webp` pictures are only for Android, for the time before its extra download arrives).
- The duel rules, rewritten in Swift. Online duels run the same simulation on the server, Android and iPhone, so
  the Swift engine is tested against `testdata/pvp/` (see `PVP.md`). After a change to the duel rules in `game/`,
  run `.\gradlew.bat -p server goldenData`, commit the new data and tell the iOS side the commit.
- New bots, fatalities, shop items, strings and balance numbers have to be added there too.

The servers (`server/`) serve both apps with the same protocol.
