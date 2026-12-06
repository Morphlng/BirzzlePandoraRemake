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

*A 30 fps frame strip of a swap → clear → drop:*

![clear](docs/screenshots/clear.jpg)

---

## Why a rewrite?

The original APK cannot run on modern Android, for two independent reasons:

1. It ships **only 32-bit `armeabi-v7a`** native libraries. Devices with 64-bit-only SoCs
   (Snapdragon 8 Gen 3/Elite, Tensor G3+, …) simply cannot execute them.
2. Those libraries contain **text relocations**. Android refuses to load them when
   `targetSdk >= 23`, but also refuses to *install* apps with `targetSdk < 23` on Android 14+.

So the original is stuck between two walls. This project throws the binary away and rebuilds the
game loop in Java:

- **Zero native code** → installs and runs on `arm64-v8a`, `x86_64`, and 32-bit devices alike.
- **No text relocations, no ABI filtering** → works on Android 14 / 15 / 16+ (64-bit only included).
- Still uses the **original atlases and sounds**, so it looks and sounds like the 2013 release.

## Status

Playable, but not finished. Everything below runs today on a phone or tablet.

| Area | State |
|---|---|
| Sprite renderer (GLES2, 640×960 virtual canvas, tint / flip / additive blending) | ✅ |
| cocos2d `.plist` atlas loader, texture cache | ✅ |
| Main menu (layered background, wooden sign, 4 mode buttons, flying birds) | ✅ |
| Pandora: 2:00 timer, moving gauge, level bar, pause, TIME UP → result | ✅ |
| Classic: tree gauge = stack danger, red warning, game over | ✅ |
| Drag-to-swap, 3+ connected clear (L/T/cross), chain combos | ✅ |
| Per-bird spring tweening: swap, drop, rise, bounce-back | ✅ |
| Clear effect: 0.15 s white flash + scale, mist, stars, firebird, score popup | ✅ |
| 4+ match spawns a Power Bird (3×3 blast) | ✅ |
| Timed row rise with density-based pacing, deadlock handling, idle hint | ✅ |
| BGM + SFX from the original assets | ✅ |
| Pandora BIRZZLE letter progress + coin summary | ⏳ |
| Ice Break / Green Planet modes | ⏳ |
| Save data, options, rank, shop | ⏳ |
| Full special-bird set (wood / bomb / lightning / black hole) | ⏳ |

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

Other knobs: `-PbirzzleSource=gitee|github` pins a mirror, `-PbirzzleApkUrl=https://…` points at
any custom mirror (a raw `.apk` or a `.zip` containing one).

The extracted assets live in `app/build/generated/birzzleAssets/` and are never committed. They
remain © ENFEEL INC. — see [NOTICE.md](NOTICE.md).

## Project layout

```
app/src/main/java/com/birzzle/remake/
├─ MainActivity.java     Activity + fullscreen GLSurfaceView
├─ GameView.java         touch bridge
├─ GameRenderer.java     scene switching, letterboxed 640×960 viewport, 60 fps cap
├─ Gfx.java              batched GLES2 sprite renderer (tint, flip, XY scale, additive)
├─ PlistAtlas.java       cocos2d plist parser + atlas texture upload
├─ Textures.java         standalone PNG loader, 1×1 white texture
├─ Assets.java           atlas / texture cache
├─ Region.java           one sprite frame (uv + original size)
├─ Scene.java            enter / update / draw / onTouch
├─ MenuScene.java        main menu
├─ PandoraScene.java     Pandora + Classic game rules and rendering
└─ Audio.java            MediaPlayer BGM + SoundPool SFX

gradle/birzzle-assets.gradle   downloads the official APK, extracts Images/ + Sounds/
docs/screenshots/              images used by this README
```

### How the board works

The board is a `Bird[][]` of objects. Every bird keeps a **logical
cell** (`gx, gy`) and an **independent visual position** (`x, y`). Each frame the visual position is
pulled toward its cell with a spring (K=720, D=26, 1/120 s sub-steps, 880 px/s cap), so falling,
rising, swapping and rejected-swap bounce-back all reuse one animation path and never teleport.

Clearing is a small state machine: `PH_CLEAR` (0.15 s scale-up + additive white flash) → compact
columns → `PH_FALL` (0.20 s, ends early once birds settle) → check for the next chain.

## Design decisions

Non-obvious choices live in [`docs/adr/`](docs/adr/) — canvas and frame loop, the bird model, the
clear pipeline, rise pacing, HUD geometry, asset fetching, effect timings. Read those before
changing a constant that looks arbitrary; it was probably measured.

Comments are welcome while you work. The sources were swept clean once (122 → 0) and
`./gradlew commentReport` shows how much debt has piled up since, so it can be swept again with
the `delete-comment` skill. That is a cadence, not a rule (ADR 0001). Open refactors are listed in
[`docs/tech-debt.md`](docs/tech-debt.md).

## Roadmap

Rough order, roughly by "how much it still feels like the original":

1. **Pandora completeness** — BIRZZLE letter progress bar, coin result screen (today it reuses the
   Classic game-over panel), level progression.
2. **Missing modes** — Ice Break (ice blocks + wave) and Green Planet; the menu buttons are inert.
3. **Special birds** — the original had wood, bomb, lightning and black-hole birds for 4/5+ matches.
   Only the fire bird exists today.
4. **Persistence & meta** — `SharedPreferences` save, options (sound/music), rank, shop, coins.
5. **Visual parity** — clear effect should be a radial star burst rather than mist + stars; result
   screens are still placeholders.
6. **Release engineering** — signed release builds, remove debug logging, real-device testing on
   tablets (the target device is an 8.8" 3:2 tablet, the canvas is designed for that aspect ratio).

## Known differences from the original

- Row rising is **time-based with density scaling**. Measured against the original, the board does
  not rise at all when idle, so this is a deliberate design choice to give Classic a readable
  failure condition. It is tuned, not identical.
- A dead board first gets a new row pushed in; only if that fails twice does it reshuffle (with an
  animation). The original did not appear to reshuffle at all.
- Only 8 bird colors, one special bird, no letter/shop meta.

## Contributing

Issues and PRs are welcome. The most useful things right now are: matching the original's timing
and effects, finishing Pandora's UI, and adding the missing modes. Please keep the project
**pure Java + GLES2** — no native libraries, so the 64-bit compatibility stays intact.

If you need reference material, please capture it from your own copy of the original game rather
than committing assets that are not already here.

## License

Code: [MIT](LICENSE). Original artwork/audio: © 2013 ENFEEL INC., not covered by MIT — see
[NOTICE.md](NOTICE.md). This is a non-commercial preservation project.
