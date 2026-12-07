# 0007 — Art and audio are fetched at build time, never committed

The current fetch task pins the official APK digest, tracks local APKs as task inputs and verifies
the staging directory before promoting it. Custom mirror caches are keyed by URL.

- **Status:** Accepted
- **Date:** 2026-12-06

## Context

The remake is useless without the original's 32 MB of atlases and 3.4 MB of audio, but shipping
them in a public MIT repository would redistribute ENFEEL's copyrighted work and make every
clone 70 MB.

## Decision

The repository holds code only. `gradle/birzzle-assets.gradle` runs before `preBuild`:

1. Uses `-PbirzzleApk=<file>` or `$BIRZZLE_APK` if the developer already has the APK.
2. Otherwise downloads the official Birzzle 2.21 APK from the first reachable mirror —
   **Gitee** (fast in mainland China) then **GitHub**.
3. Detects a wrapper archive by checking whether the download contains an `.apk` entry, so the
   zipped Gitee asset is unpacked transparently (two levels of unzip, no configuration).
4. Caches the resolved APK in `$GRADLE_USER_HOME/caches/birzzle`, so `clean` never re-downloads.
5. Extracts only `assets/Images/` and `assets/Sounds/` into `build/generated/birzzleAssets`,
   which is git-ignored and merged into the APK by AGP.

`-PbirzzleSource=gitee|github` pins a mirror, `-PbirzzleApkUrl=` points at any custom mirror.
Failure is fatal with an actionable message rather than a silently asset-less build.

## Consequences

- First build needs ~40 MB of network; subsequent builds are offline.
- CI pins `-PbirzzleSource=github` (runners reach GitHub faster than Gitee) and caches the APK.
- The copyright position is that this repository redistributes no assets, only a link to an
  unmodified official APK — see `NOTICE.md`.
- If the release asset is ever replaced, existing caches will not notice; delete
  `$GRADLE_USER_HOME/caches/birzzle` to force a refresh.
