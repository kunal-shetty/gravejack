# Gravejack

[![Build](https://github.com/kunal-shetty/gravejack/actions/workflows/build.yml/badge.svg)](https://github.com/kunal-shetty/gravejack/actions/workflows/build.yml)

You died. Death likes card games, so there is a deal: play poker hands, pay the souls you owe, and survive five nights to walk free.

Gravejack is a single-player roguelike card game for Android, written in plain Java and XML with no game engine and no runtime libraries.

![The title screen, a round against the Twin, the night market and the collection](docs/screenshots.png)

## How to play

- Pick 1 to 5 cards and play them as a poker hand. Your score is **bones × curse**, paid in souls.
- Each night has three rounds: Dusk, Midnight and the Reaper. The Reaper brings extra rules.
- Between rounds, spend coins at the night market on relics, rites, dusts and pocket items.
- From the second night on, one of five named Reapers may take the chair with a rule of his own. The market warns you before you sit down.
- Winning unlocks the next of six difficulty tiers.

The game includes a tutorial under **Learn to play**.

## Ways to play

- **Daily deal:** everyone gets the same cards, market and Reapers on the same date. Your first try is scored and you can share it as a picture. After that you can practise the same deal.
- **Four decks:** Standard, Pauper’s Deck, Blood Oath and Hollow Deck. Achievements open the last three.
- **Endless:** opens after your first win. There is no last night, and every third night brings a new twist.
- **Collection:** the relics, dusts, items and Reapers you have seen or won with, 20 achievements, and your last 20 runs.

Everything works offline and stays on the phone.

## Seeds

A run is decided by its seed and the player’s actions, including after closing and reopening the app. Cards, market and Reapers draw from separate streams in `Rng`, so an action in one doesn’t shift the others. If you change anything that alters a deal, raise `CONTENT` in `Daily.java`, which starts a new set of daily deals.

## Build

You need JDK 21 and the Android SDK with platform 36. Set `ANDROID_HOME`, or put `sdk.dir` in `local.properties`.

```sh
./gradlew assembleDebug    # app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug     # install on a connected phone
./gradlew testDebugUnitTest
```

The game runs on Android 8.0 (API 26) and newer.

To print win rates for every tier and deck, and how often each relic is taken, played by a simple bot (this takes a while):

```sh
./gradlew testDebugUnitTest --tests "*BalanceTest" -Druns=300
```

## Project layout

| Path | Contents |
|---|---|
| `app/src/main/java/com/gravejack/game/rules` | Game rules in pure Java, with no Android code |
| `app/src/main/java/com/gravejack/game/view` | Custom views: voxel scene, cards, moving text, effects |
| `app/src/main/java/com/gravejack/game` | Screens, saving and sound |
| `app/src/test` | Rule, save, balance and screen tests. The screen tests save pictures to `build/shots` |
| `tools` | Node scripts that generate art, frames and test data |
| `index.html` | The original browser prototype, which the tools read from |

## Generated files

The scripts need Node. `make_art.mjs` also needs Chrome; set `CHROME` if it isn't in the default Windows location.

```sh
node tools/make_art.mjs       # pixel art
node tools/make_frames.mjs    # 9-slice panels and buttons
node tools/make_fixtures.mjs  # reference scores for the scoring test
```

## Credits

Effects come from [pixelfx](https://github.com/patch-gg/pixelfx) (MIT). The font is Jersey 10 (SIL Open Font License 1.1). Full texts are in [licenses.txt](app/src/main/assets/licenses.txt).
