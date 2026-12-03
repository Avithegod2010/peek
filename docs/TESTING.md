# Testing Peek

Peek's automation has three layers: the JVM suite that runs anywhere (including
CI), the instrumented suite that needs a phone, and the manual pass for things
only a real device can prove.

## Runs anywhere (JVM)

```bash
./gradlew :app:testDebugUnitTest
```

Covers:

- backup container: v3 round-trip, portability across two vault keys, wrong
  passphrase, truncation, tampering, chunk framing, legacy v2 import
- import hardening: zip-slip, absolute paths, duplicate/unexpected entries,
  manifest/entry mismatch, size and entry bounds
- vault: sealed copy survives opening, transactional seal keeps the only
  plaintext on failure, playback cache lives under `cacheDir`, wrong key fails
  closed
- network host allowlist and lookalike/cleartext rejection, `Retry-After`
  parsing (seconds and HTTP date), session jar isolation and sign-out
- login WebView policy: trusted hosts, lookalike domains, scheme blocking
- private-content visibility policy and app-lock state
- SSR profile, post, comments and malformed-payload parsing, plus committed
  page fixtures that fail when the upstream shape changes
- version comparison, checksum parsing and update-host allowlisting
- media JSON helpers
- screenshot baselines for the shared composables (see below)

Last full run: **129 tests, 0 failures, 5 skipped** (the CI-only screenshot
goldens) on 2026-12-03.

## Screenshot baselines (JVM golden images)

`ScreenshotBaselineTest` renders the shared composables on the JVM — Roborazzi on
top of the existing Robolectric runner — and compares each render pixel-for-pixel
with the PNGs committed in `app/src/test/screenshots`.

**The committed PNGs are recorded on Linux, and CI is their only authority.**
Roborazzi rasterises through real Skia under `@GraphicsMode(NATIVE)`, and Windows
and Linux turn the same composable into slightly different pixels — font metrics
and rasterisation differ. A golden recorded on a Windows laptop therefore fails on
the Linux runner, and vice versa. So:

- the tests skip themselves unless `CI` is set in the environment. A local
  Windows run reports them as **skipped**, never failed and never passed;
- CI (`ubuntu-latest`) is where they are verified;
- to record or re-record them, run the `screenshot-record.yml` workflow
  (`workflow_dispatch` on GitHub, Actions → *Record screenshot baselines* → Run
  workflow) and download the `screenshot-baselines` artifact. Commit those PNGs.

```bash
# What CI runs - verifies the Linux-recorded goldens
./gradlew :app:testDebugUnitTest
```

Verification is the default: `app/build.gradle.kts` sets `roborazzi.test.verify`
for every unit-test run and only flips to record when
`-Proborazzi.test.record=true` is passed, so a plain test run can never rewrite a
baseline. A mismatch fails the test and writes the diff to
`app/build/outputs/roborazzi/*_compare.png`; commit the updated PNGs alongside
the code change so reviewers can see the visual delta.

Do not record the PNGs on Windows. The `-Proborazzi.test.record=true` flag is
honoured only where the assumption passes, so a local Windows record run leaves
the committed files untouched.

Covered today (light and/or dark): `SimpleTopBar` with a back button and subtitle,
`EmptyState` with an action button, and the `SectionHeader` + `AddPeopleHint`
settings block, which is what carries the theme's surface containers and type
scale.

The window is pinned to 360x640dp at xhdpi on API 34 with dynamic colour off, and
nothing depends on a device, the wall clock or an animation frame.

Honest limitation: these render on the JVM at that one fixed config, using
Robolectric's rendering stack and font set. They catch layout, size, colour and
typography regressions — not how the UI behaves on real hardware (touch targets as
felt by a thumb, insets, haptics, OEM fonts, gesture handling). Keep the
instrumented tests and a device pass for anything that needs a real screen.

## Compiles without a device

```bash
./gradlew compileDebugAndroidTestKotlin
```

This is part of CI. It catches instrumentation-test compile errors even when no
device is attached.

## Requires a phone or emulator

```bash
./gradlew connectedDebugAndroidTest
```

Last green run: **18/18 on SM-S942B / API 37, 2026-12-03** on a clean
`--no-build-cache` rebuild (the two earlier 17/18 runs were stale test bytecode
from the local Gradle build cache, not a product failure). The same device pass
also verified `FLAG_SECURE` A/B and a debug-to-debug 1.4.0 → 1.7.0 upgrade with
data intact. Details: `verification/2026-12-03/manual/RESULTS.md` (git-ignored).

- `SecurityInstrumentedTest` — session cookie encryption, vault seal/open, metadata cipher, private access
- `SecureDaoInstrumentedTest` — media/profile/comment/search ciphertext at rest, search dedupe, lock callback
- `MigrationInstrumentedTest` — Room 1→5 migrations, private-state propagation, comment table and indices
- `RepositoryVisibilityInstrumentedTest` — private feed and media filtering through the real repository
- `LargeProfileStressInstrumentedTest` — 10k-post profile query and index plan
- `ComponentUiTest` — Compose empty state, top-bar back action, image capture, RTL rendering and `FLAG_SECURE`

## What still needs hardware verification

Updated for v1.7.0; numbered steps live in
[development/USER_ACTIONS.md](development/USER_ACTIONS.md).

- portable backup export, restore on a second install, wrong passphrase and a
  corrupted file (steps 7–8)
- force-stop after unlocking the vault: no playback plaintext may survive
  (step 4)
- offline playback of a downloaded image and video (step 5)
- network loss during a queued download and retry (step 6)
- biometric invalidation after re-enrolling a fingerprint (step 9)
- upgrade from the signed 1.6.0 over the top, keeping data (step 10)
- story pager, comment threads, Calm mode, settings search, saved-post notes,
  vault search/sort and the request timeline
- feed prefetch hit rate and player pause/resume across background/foreground

## CI gates

`android.yml` runs the unit tests, a debug build and lint on every push and PR.
`secret-scan.yml` scans the full history and working tree with Gitleaks.
`verification-freshness.yml` fails when dependency verification metadata would
not resolve on a cold cache. `release.yml` verifies and publishes a signed APK
on a `v*` tag. Local `lintDebug` normally aborts on a git-ignored
`local.properties` false positive; CI is the lint authority.
