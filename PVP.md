# PvP duels — design (agreed 2026-12-02)

Two players duel online in the same real-time match-3 duel as the ladder, with an Elo-based rating
and five leagues. This file is the agreed design; `GAME_RULES.md` describes what is built.

## Decisions

| Topic | Decision |
|---|---|
| Server | A new Kotlin service (`server/`, Ktor + WebSocket) that reuses the game's own duel code (`app/src/main/java/com/an0obis/magicduel/game`). It matches players, relays their taps and runs every duel itself, so the server decides the winner. |
| Hosting | The ScoreServer VPS (`aac-vps`, 217.154.185.59), Docker, behind its nginx at `https://scores.preferansmaster.com/pvp/` (no `pvp.` DNS record exists). Deployed by Claude over SSH. |
| Identity | Server-issued player id + secret token, kept on the phone. Leaderboard ids are public, so they are not used. Reinstalling loses the rating (Google sign-in can come later). |
| Rating | Hidden Elo + a shown rating that catches up (below). Matchmaking uses the hidden Elo. |
| Leagues | On the shown rating: Bronze 0–999, Silver 1000–1199, Gold 1200–1399, Platinum 1400–1599, Diamond 1600+. |
| Nobody online | Instead of Play: "Too few players are online right now. Invite your friends and have fun playing together!" with an **Invite friends** button (Android share sheet). Changed 2026-12-25: Play is always there, so a player can wait in the queue, and the message suggests practising meanwhile (next row). Bots still never stand in for a player: the AI is always named as AI, and nothing against it counts. |
| Waiting | Added 2026-12-25: while the search goes on, **Practise against AI** starts a duel by the PvP rules on the phone alone (`PracticeDuel.kt`). The phone stays in the queue; a real opponent ends the practice at once ("Opponent found!", then the duel 2 s later). No rating, no reward. |
| Challenges | Added 2026-12-28: players in ladder levels (5 and up) who play at the same time are asked "X is challenging you to a duel", and the duel starts if both say yes; a player searching on the PvP screen counts as a yes. One challenge a level, 15 s to answer, the next free player after a no, and never the same two players twice after a challenge that came to nothing. Can be turned off in Options. |
| Disconnects | A dropped connection (or the app going to the background) pauses the duel for both, up to 20 s; not back in time = a loss. Back in a duel asks, then surrenders (a loss). |
| Time cap | 5 minutes of duel time; then the higher HP wins, equal HP is a draw. |
| Stalemate | Added 2026-12-02: when neither player can cast without it backfiring (the field is full of globes, no walls), the duel ends at once in a draw. |
| Rewards | Rating and league only (no essence). |
| League icons | Midjourney (Fast), heraldic shield crests in the league's metal with a glowing arcane crystal; grander each league (plain at Bronze, wings and a crown at Diamond), on black. |

## Rating

- **Hidden Elo** `E` starts at 1200. After each game `E' = E + K·(S − P)`, with `S` = 1 / 0.5 / 0 for a
  win / draw / loss, `P = 1 / (1 + 10^((E_opp − E)/400))`, and `K = 48` for a player's first 15 games,
  then `K = 24`.
- **Shown rating** `R` starts at 0. Each game it moves by the same amount as `E` (`R += E' − E`), and a
  **win** also adds 30% of the remaining gap: `R += 0.3·max(0, E' − R)`. `R` never goes below 0 and
  never above `E`. An average player reaches their real Elo after about 15–20 games; from then on `R`
  and `E` move together.
- Leagues come from `R`, so everyone starts in Bronze and climbs to where they belong.
- Surrender and a disconnect loss count as losses. A match that never started (someone didn't load in
  time) or that both players abandoned changes nothing.

## Matchmaking

- The PvP screen keeps a WebSocket open. The server counts the players on that screen (idle or
  searching, not those in a duel); with nobody else there the message above stands over **Play**. The
  count is pushed live.
- **Play** joins the queue. Twice a second the server pairs searching players, closest hidden Elo
  first: two players pair when their Elo gap is within `100 + 50 × seconds the longer one waited`, so
  after about 30 s anyone pairs with anyone. With few players online that means at once.
- Searching shows "Searching for an opponent…" with **Practise against AI** and Cancel. The server knows
  nothing of a practice duel: the phone is just searching. If the connection drops meanwhile (or the app
  goes to the background), the phone joins the queue again once it is back.
- A phone that was practising, or in a ladder level, answers `ready` 2 s after `match`, so its player sees
  what is coming.
- **Challenges** (`Challenges.kt`): a phone in a ladder level connects with `"ladder":true` and says `avail`
  once per level. Twice a second the server pairs players who may be asked with each other, or with someone
  searching (someone who has said yes first, then the closest Elo), and sends both a `challenge`. When one
  says no, doesn't answer in 15 s or leaves, the other gets the next free player at once, or `challenge_off`.
  The pair is written to `kept_apart` and never offered again. A ladder connection counts in `lobby` only
  while it may be asked.

## How a networked duel runs

The duel is real-time, so it runs as a **deterministic simulation in fixed ticks** (60 a second) on the
server and on both phones, fed by the same ordered list of taps:

1. Match found: the server sends each player their seat (0 or 1), the seeds (one for the starting
   field, one per player for their spell grid) and the opponent's name, avatar, element pack and rating.
   Both phones load the art and answer `ready` (15 s at most, otherwise the match is called off).
2. The server runs `Battle` tick by tick. A tap (cast, cancel, wall, Refresh all, surrender) goes to the
   server, which checks it against its own state, applies it at its current tick and sends it, stamped
   with that tick, to both players. A tap the server refuses is answered with `reject`.
3. The server also sends a heartbeat (`tick n`: "every tap before tick n has been sent") 20 times a
   second. A phone runs its own copy of `Battle` up to that tick, applying each tap at its stamped tick,
   so it stays ~50–150 ms behind the server and always shows exactly the server's duel. Casts take
   3.5–9.5 s, so this delay doesn't matter; the tapped spell lights up at once while the tap travels.
4. The server's `Battle` decides the end (0 HP, the time cap, a stalemate, a surrender or a disconnect loss, which
   the server injects as a surrender tap). It updates both ratings and sends each player the result.
5. Every second a phone sends a checksum of its state; the server logs any mismatch (a desync bug).

**Both players see themselves bottom-left.** The server's duel is in seat 0's frame (seat 0 = `Side.PLAYER`,
shooting from the left). Seat 1's phone runs a mirrored copy: its field is the server's mirrored left to
right, it is `Side.PLAYER`, and wall columns are mirrored (`c → 4 − c`) on the way in and out; lanes and the
spell grid need no change. The field rules are mirror-symmetric, and within a tick both sides are
processed in seat order (not `PLAYER` first), so both copies stay exact mirror images. A unit test
plays random taps through both and compares them every tick.

**PvP rules** are the player's rules for both: 100 HP, casts 20% quicker, shots into a full row
backfire, walls and Refresh all from the start, four elements, no revive (0 HP loses), no tutorial and
no fatality.

**Pause and reconnect.** When a player's socket closes, the server stops the ticks and tells the other
player ("Opponent reconnecting… 20"). A player who comes back within 20 s gets the duel's taps so far,
rebuilds the duel by replaying them (a few milliseconds) and the ticks go on. Otherwise the server
injects their surrender. The app closes its socket when it goes to the background, so that counts as a
disconnect too.

## Protocol

JSON text frames over `wss://scores.preferansmaster.com/pvp/v1/ws`; `POST /pvp/v1/register` (`{name}` →
`{player_id, token}`) issues an identity; `GET /pvp/health` for monitoring.

Client → server:

```
{"t":"hello","id","token","name","avatar","pack","v":2}   first message (v: Pvp.PROTOCOL, raised with any rule change)
                                                            (with "ladder":true from a ladder level)
{"t":"play"} / {"t":"cancel"}                               join / leave the queue
{"t":"avail","on":true|false}                               in a ladder level: I may be challenged (once) / no longer
{"t":"answer","id","yes":true|false}                        my answer to a challenge
{"t":"ready"}                                               art loaded after "match"
{"t":"in","k":"cast","r":row,"c":col}                       a spell of my grid
{"t":"in","k":"cancel"} / {"k":"refresh"} / {"k":"surrender"}
{"t":"in","k":"wall","c":column}                            in my own (mirrored) frame
{"t":"sum","n":tick,"h":hash}                               checksum, once a second
```

Server → client:

```
{"t":"me","rating","league","games","wins","losses","draws"}
{"t":"lobby","others":n}                                     players on the PvP screen besides me
{"t":"searching"}
{"t":"challenge","id","name","left":15,"yes":false}          a player to duel; yes: I said yes before and now wait for this one
{"t":"challenge_off"}                                       no duel this level: take the message away
{"t":"match","id","seat","boardSeed","seeds":[s0,s1],"opp":{"name","avatar","pack","rating","league"},"limit":300}
{"t":"start"}
{"t":"in","n":tick,"s":seat,"k",...}                         a tap, in seat 0's frame
{"t":"tick","n":n}
{"t":"reject","k"}
{"t":"pause","s":seat,"left":20} / {"t":"resume"}
{"t":"log","n":tick,"inputs":[...]}                          on reconnect
{"t":"end","outcome":"win|loss|draw","reason":"hp|time|stalemate|surrender|disconnect","before","after","league"}
```

## Server

`server/` is its own Gradle build (`.\gradlew.bat -p server installDist`) that compiles the app's `game`
package from its place in `app/`, so the rules exist once. Ktor (CIO) with WebSockets, SQLite
(`/data/pvp.db`): `players` (id, token hash, name, Elo, shown rating, games, wins, losses, draws,
timestamps), `matches` (players, seeds, result, reason, rating changes, the tap log) and `kept_apart` (pairs
whose challenge came to nothing). Docker on
`127.0.0.1:8092`, nginx `location /pvp/` with the WebSocket upgrade headers. A server restart ends
running duels without rating changes.

`server/` also has a test client (`TestBot`) that joins the queue and plays random taps, for testing
against one phone. With `yes` or `no` as its fourth argument it plays a ladder player instead, who gives that
answer to every challenge.

**Golden data for iOS.** The iOS app (`ios/`) is a Swift rewrite, so its duel engine is tested against
`testdata/pvp/`: `kotlin.random.Random` outputs and five whole duels with the state hash after every tick,
made by these rules (`server/src/test/.../GoldenData.kt`). After a change to the duel rules, run
`.\gradlew.bat -p server goldenData` and tell the iOS port; until then `GoldenDataTest` fails.

**Deploying** (aac-vps, as the user `stepan`, who is in the `docker` group):

```
.\gradlew.bat -p server test installDist
# upload server/Dockerfile, docker-compose.yml, nginx-pvp.conf and build/install/pvp-server to ~/MagicDuelPvp
ssh aac-vps "chmod +x ~/MagicDuelPvp/build/install/pvp-server/bin/pvp-server ~/MagicDuelPvp/build/install/pvp-server/bin/pvp-server-bot"
ssh aac-vps "cd ~/MagicDuelPvp && docker compose up -d --build && curl -s http://127.0.0.1:8092/health"
```

The `chmod` matters: scp from Windows drops the execute bit, and the container then restarts in a loop
(exit 126). The server also serves the game's privacy policy (`src/main/resources/privacy.html`) at `/privacy`,
which nginx exposes as `https://scores.preferansmaster.com/privacy` (and `/pvp/privacy`).

The database stays in `~/MagicDuelPvp/data/pvp.db`. The nginx route is added once, with sudo (it needs
the password, so the user runs it): upload `install-nginx.sh` too, then
`ssh -t aac-vps "sudo sh ~/MagicDuelPvp/install-nginx.sh"`. It copies `nginx-pvp.conf` to
`/etc/nginx/snippets/magicduel-pvp.conf`, includes it in the `scores.preferansmaster.com` server block
(backing the site up to `/root/` first), and reloads nginx only if `nginx -t` passes;
`https://scores.preferansmaster.com/pvp/health` then answers.

## App

- `net/PvpClient.kt`: the OkHttp WebSocket, identity, reconnects; messages reach the game on the UI thread.
- `Battle` gets a PvP mode (two human casters, two spell grids, seat order, mirrored start, time cap,
  draw, surrender, no revive). The ladder duel is unchanged.
- `GameView`: a PvP screen (league icon, league name, rating, games; Play, or the message and Invite
  friends; Searching… and Cancel), the duel driven by the server's ticks (opponent's avatar mirrored
  top right with their name, league and rating; a 5-minute clock; pause overlay), and a result card
  with the rating change.
- Server address in `local.properties` (`pvp.url`), like the score server's.
