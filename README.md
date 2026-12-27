# Gravejack

[![Build](https://github.com/kunal-shetty/gravejack/actions/workflows/build.yml/badge.svg)](https://github.com/kunal-shetty/gravejack/actions/workflows/build.yml)

You died. Death likes card games, so there is a deal: play poker hands, pay the souls you owe, and survive five nights to walk free.

Gravejack is a single-player roguelike card game for Android, written in plain Java and XML with no game engine and no runtime libraries.

![The title screen, the tutorial, a Reaper round and the night market](docs/screenshots.png)

## How to play

- Pick 1 to 5 cards and play them as a poker hand. Your score is **bones × curse**, paid in souls.
- Each night has three rounds: Dusk, Midnight and the Reaper. The Reaper brings extra rules.
- Between rounds, spend coins at the night market on relics, rites, dusts and pocket items.
- Winning unlocks the next of six difficulty tiers.

The game includes a tutorial under **Learn to play**.

## Build

You need JDK 21 and the Android SDK with platform 36. Set `ANDROID_HOME`, or put `sdk.dir` in `local.properties`.

```sh
./gradlew assembleDebug    # app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug     # install on a connected phone
./gradlew testDebugUnitTest
```

The game runs on Android 8.0 (API 26) and newer.

To print win rates for every difficulty tier, played by a simple bot:

```sh
./gradlew testDebugUnitTest --tests "*BalanceTest" -Druns=100
```

## Project layout

| Path | Contents |
|---|---|
| `app/src/main/java/com/gravejack/game/rules` | Game rules in pure Java, with no Android code |
| `app/src/main/java/com/gravejack/game/view` | Custom views: voxel scene, cards, moving text, effects |
| `app/src/main/java/com/gravejack/game` | Screens, saving and sound |
| `app/src/test` | Rule, save, balance and screen tests |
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
