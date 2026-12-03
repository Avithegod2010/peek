# Performance notes

Peek is a single-module Compose app on an 8 GB development machine. This page
separates what has actually been measured from what still needs a device. No
numbers here are estimated or borrowed from another project.

## Query path

- Room schema v6 adds indices for recent views, liked posts, downloaded posts,
  saved posts, private-feed ordering, audio titles, media types and search
  history. `LargeProfileStressInstrumentedTest` writes 10k media rows and
  checks that the profile query uses an index.
- Private feed, bookmarks and downloads still filter through one visibility
  policy, so hiding private content never falls back to a full decrypt of
  unrelated tables.
- Cache freshness is explicit: profiles and media carry `lastFetchedAt` /
  `fetchedAt`, media details are reused for 8 hours, and the settings store
  records the last full sync. A failed refresh keeps the cached row instead of
  emptying the screen.

## Decryption cost

Android Keystore operations are IPC-heavy. `FieldCipher`:

- caches key handles per key version;
- keeps a bounded LRU cache (2,048 values) of decrypted field values keyed by
  ciphertext;
- clears decrypted values when private content locks.

The vault is different: it uses a single AES-GCM message per file and streams
64 KiB buffers, so sealing or opening a 200 MB video does not allocate the file.
Private playback is copied into `cacheDir/private_playback` once per unlock and
deleted on lock; it is not re-decrypted for every seek or frame.

Backup containers use 64 KiB authenticated chunks (see `StreamingAead`). Export
and restore are O(file size) with a constant ~64 KiB working set, plus a SHA-256
pass over each file during export/verification.

## Images and video

- The home feed prefetches the first 12 covers through the same Coil disk-cache
  keys used by `PeekImage`.
- Coil uses a bounded memory cache (20% of the app heap) and the existing
  configurable disk-cache limit. Local files (downloads and private playback)
  bypass the disk cache because they are already on disk; duplicating them was
  wasted space and, for private media, a leak.
- ExoPlayer instances pause on `ON_STOP` and resume only when their page is
  still active. Players are released when the composable leaves composition.

## What has been measured

| Measurement | Value | Where |
| --- | --- | --- |
| Release APK (R8, resources shrunk, unsigned) | 3.47 MB | `app/build/outputs/apk/release/app-release-unsigned.apk`, 2026-12-03 (with support + updater) |
| Debug APK | 23.87 MB | `app/build/outputs/apk/debug/app-debug.apk`, 2026-12-03 (clean rebuild) |
| Full JVM suite | 129 tests, 0 failures, 5 skipped (CI-only goldens) | `:app:testDebugUnitTest`, 2026-12-03 |
| Debug + release build from this tree | 5m 5s (incremental after the fixes); 20m 7s cold | local Gradle run, 8 GB machine |
| Instrumented suite | 18/18, SM-S942B / API 37 | 2026-11-16 |

The release APK is unsigned here because the signing environment is not part of
the repository; the size is from the same R8/resource-shrinking pipeline the
signed workflow uses. Do not quote a number that was not taken from a produced
artifact.

## Macrobenchmark and Baseline Profiles

Evaluated for v1.7.0:

- The project already uses AGP 8.x, JDK 17 and Compose, so a
  `com.android.test` macrobenchmark module and the `androidx.baselineprofile`
  plugin are compatible.
- Both need a **physical device or a rooted emulator** to produce trustworthy
  startup/scroll numbers and to generate a profile. This phase deliberately did
  not use the owner's phone, and a synthetic profile is worse than none.
- Adding the module would also add dependencies that require regenerated
  verification metadata on a cold runner.

Decision: no Macrobenchmark numbers and no Baseline Profile are claimed for
1.7.0. The plan for v1.8.0 is to add the module, measure `StartupTimingMetric`,
`FrameTimingMetric` and a scroll/jank benchmark on SM-S942B, then generate the
profile and commit it. Until then, the app keeps its current startup path:
`ServiceLocator` is lazy, the first Compose frame does not wait on the database,
and the vault seal runs on a background scope.

## Still to measure on hardware

- cold start and first-feed paint (`androidx.benchmark` / Macrobenchmark)
- 10k-row migration and scroll timing on a low-memory device
- field-cipher hit rate during a long feed session
- video memory after swiping through many reels
- vault open/seal time for a 200 MB private download
