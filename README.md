# Birzzle Pandora — Remake

English | [简体中文](README.zh-CN.md)

[![Android CI](https://github.com/Morphlng/BirzzlePandoraRemake/actions/workflows/android.yml/badge.svg)](https://github.com/Morphlng/BirzzlePandoraRemake/actions/workflows/android.yml)

A from-scratch, **pure Java + OpenGL ES 2.0** reimplementation of *Birzzle Pandora* (ENFEEL, 2013),
built so the game can be played again on current Android devices.

No native libraries, no NDK, no reverse-engineered engine code — just a small sprite renderer and
the game rules, driving the original artwork and audio.

| Main menu | Pandora | Classic (danger) |
|---|---|---|
| ![menu](docs/screenshots/menu.jpg) | ![pandora](docs/screenshots/pandora.jpg) | ![classic](docs/screenshots/classic.jpg) |

---

## Why a rewrite?

The local 2.21 source APK packages 32-bit `armeabi` libraries. The legacy `project` debug APK
packages `armeabi-v7a` libraries. Both depend on a runtime that supports 32-bit ARM code.

The current app packages Java bytecode and uses Android's GLES2 implementation. Its APK has no
bundled native libraries. The Android 11 x86 emulator covers the tested interactions so far.
Acceptance on a physical 64-bit-only phone and the target tablet is pending.

## Status

| Area | State |
|---|---|
| GLES2 renderer, 640×960 canvas, atlas and audio loading | Implemented |
| Classic stack danger and Pandora's 2:00 active-play clock | Implemented |
| Pick any unblocked bird and throw it onto another stack, connected clears, manual combos and level progression | Implemented |
| Pandora six-slot collection, levels and coin results | Implemented |
| Frost Waves ice objectives and Canopy growth objectives | Implemented |
| Bomb, Firebird, Lightning, Blackhole (original item sprites, matched to activate) and Canopy brambles | Implemented |
| Local rankings, persisted sound/vibration settings and original-style options | Implemented |
| Release signing and validation | Signing configurable, device acceptance pending |

## Build

Requirements:

- **JDK 17+** (JDK 21 recommended — that is what CI uses)
- **Android SDK Platform 37** and **Build-Tools 37** (Android Studio will offer to install them)
- No NDK, no CMake, nothing platform specific

```bash
git clone https://github.com/Morphlng/BirzzlePandoraRemake.git
cd BirzzlePandoraRemake
./gradlew assembleDebug          # Windows: gradlew.bat assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or just open the folder in Android Studio and press Run. Gradle downloads itself through the
wrapper, and the SDK location is picked up from `ANDROID_HOME` / `ANDROID_SDK_ROOT` or from the
`local.properties` that Android Studio generates (never committed).

### Verification and signing

`./gradlew checkBoardRules lintDebug assembleDebug` runs the board regressions, Android lint and the
debug build. Run `./gradlew check test lintDebug lintRelease assembleDebug assembleRelease` for
both variants. The JUnit tests also run the menu, Classic scene and board checks in Android Studio.
To sign a release, supply `BIRZZLE_KEYSTORE`, `BIRZZLE_STORE_PASSWORD`,
`BIRZZLE_KEY_ALIAS` and `BIRZZLE_KEY_PASSWORD`, then run `./gradlew assembleRelease`.
Without these variables the release APK is unsigned. CI uploads APKs only when the
`BIRZZLE_DISTRIBUTABLE_ASSETS` repository variable is `true`. Set it once the assets may be distributed.

### Game assets

The original artwork and audio are **not** stored in this repository — only code is. The first
build downloads the official Birzzle 2.21 APK, extracts `Images/` and `Sounds/` from it, and merges
them into the APK. The download (~40 MB) is cached in `$GRADLE_USER_HOME/caches/birzzle`, so it
happens once.

Two mirrors are published, tried in this order:

| # | Host | File |
|---|---|---|
| 1 | Gitee (fast from mainland China) | [Birzzle_2.21_APKPure.zip](https://gitee.com/Morphlng/BirzzlePandoraRemake/releases/download/Birzzle_Official_2.21/Birzzle_2.21_APKPure.zip) |
| 2 | GitHub | [Birzzle_2.21_APKPure.apk](https://github.com/Morphlng/BirzzlePandoraRemake/releases/download/Birzzle_Official_2.21/Birzzle_2.21_APKPure.apk) |

Gitee only accepts archives, so that file is a zip *containing* the APK. You don't have to care:
the script looks for an `.apk` inside the download and unpacks it automatically before extracting
the assets (two levels of unzip, handled for you).

Already have the APK, or want to skip the network entirely?

```bash
./gradlew assembleDebug -PbirzzleApk=/path/to/Birzzle_2.21_APKPure.apk
# or
BIRZZLE_APK=/path/to/Birzzle_2.21_APKPure.apk ./gradlew assembleDebug
```

The project mirrors are checked against the APK SHA-256. Other knobs: `-PbirzzleSource=gitee|github` pins a mirror, `-PbirzzleApkUrl=https://…` points at
any custom mirror (a raw `.apk` or a `.zip` containing one).

The extracted assets live in `app/build/generated/birzzleAssets/` and are never committed. They
remain © ENFEEL INC. — see [NOTICE.md](NOTICE.md).

## Project layout

```
app/src/main/java/com/birzzle/remake/
├─ MainActivity.java     Activity + fullscreen GLSurfaceView
├─ GameView.java         touch bridge
├─ GameRenderer.java     scene and GL lifecycle, letterboxed 640×960 viewport
├─ Gfx.java              GLES2 sprite renderer (tint, flip, XY scale, additive)
├─ PlistAtlas.java       cocos2d plist parser + atlas texture upload
├─ Textures.java         standalone PNG loader, 1×1 white texture
├─ Assets.java           atlas / texture cache
├─ Region.java           one sprite frame (uv + original size)
├─ Scene.java            enter / update / draw / onTouch
├─ MenuScene.java        main menu and tilted button targets
├─ PauseMenu.java        Classic pause and saved-game controls
├─ ClassicMotion.java    group counts, level banners and gauge animation
├─ BoardRules.java       testable board rules, hints and power effects
├─ PandoraScene.java     shared match scene and animations
├─ ProfileScene.java     settings, rankings and original-style options
└─ Audio.java            MediaPlayer BGM + SoundPool SFX

gradle/birzzle-assets.gradle   downloads the official APK, extracts Images/ + Sounds/
docs/screenshots/              images used by this README
```

### How the board works

The board is a `Bird[][]` of objects. Every bird keeps a **logical
cell** (`gx, gy`) and an **independent visual position** (`x, y`). Each frame the visual position is
pulled toward its cell with a spring (K=720, D=26, 1/120 s sub-steps, 880 px/s cap), so falling,
rising, throwing and returning an invalid throw share the same motion model.

Clearing is a small state machine: `PH_CLEAR` (0.15 s scale-up + additive white flash) → compact
columns → `PH_FALL` (advances once settled, from 0.20 s to 0.36 s) → check for the next chain.

## Design decisions

Non-obvious choices live in [`docs/adr/`](docs/adr/) — canvas and frame loop, the bird model, the
clear pipeline, rise pacing, HUD geometry, asset fetching, effect timings. Read those before
changing a constant that looks arbitrary; it was probably measured.

Comments are welcome while you work. The sources were swept clean once (122 → 0) and
`./gradlew commentReport` shows how much debt has piled up since, so it can be swept again with
the `delete-comment` skill. That is a cadence, not a rule (ADR 0001). Open refactors are listed in
[`docs/tech-debt.md`](docs/tech-debt.md).

## Roadmap

1. **Classic** lets you lift birds with an empty space directly above, below, left or right.
   Before your first ranking, drag the glowing bird along the dotted path to the star.
   The gold frame previews the landing in another column. If a bird is blocked, try one
   with marked corners. Add to a shaking group before it pops to make a power bird.
   Pause for help or save and quit. A new game starts immediately. Choose **Continue**
   on the Saved Game screen to play a saved board.
2. **Pandora** advances a level after every six-slot collection. Each collected tile awards one
   coin, and each completed set awards five more. The result saves before replaying.
3. **Modes and special tiles** include Frost Waves (clear three waves of ice in 90 seconds) and
   Canopy (clear at least 45 tokens across at least five colors in 90 seconds). Groups of 4, 5, 6,
   and 7+ tokens earn Ember, Sweep, Prism, and Vortex. Match next to Canopy brambles or blast them.
4. **Profile and presentation** include per-mode local rankings, persisted sound and vibration
   toggles, an options screen built from the original art, a dedicated Pandora result screen and radial clear particles.
   Login, SNS, purchases and the theme shop are intentionally absent.
5. **Release work** includes acceptance on a 64-bit phone and the target 8.8-inch 3:2 tablet,
   verification with the release key and confirmation of asset permissions for external distribution.

## Known differences from the original

- Classic starts with four colors on three rows. Levels 1–3 count birds in clears. Later levels
  still count groups. See [ADR 0012](docs/adr/0012-classic-recordings.md) for replay evidence.
  Sparse boards refill from below and timed preview rows start at level two. On a settled
  board, bright birds show the next drop. Dim birds skip that drop. Full columns retain
  their preview birds. Restart Game in Pause starts a fresh run with one press. Choosing
  New Game from the saved-game screen still asks for confirmation.
  Five or fewer free cells start a four-second rescue period. See [ADR 0011](docs/adr/0011-classic-play.md)
  for the current tuning and its limitations.
- The new challenges, collection progression, power effects and profile screens use original designs.

## Contributing

Issues and PRs are welcome, especially device test results and gameplay regressions. Please keep
the project **pure Java + GLES2** to retain 64-bit compatibility.

If you need reference material, please capture it from your own copy of the original game rather
than committing assets that are not already here.

## License

Code: [MIT](LICENSE). Original artwork/audio: © 2013 ENFEEL INC., not covered by MIT — see
[NOTICE.md](NOTICE.md). This is a non-commercial preservation project.
