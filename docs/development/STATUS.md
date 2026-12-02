# Development status

Last updated: 2026-12-03

| Item | State |
| --- | --- |
| Version | `1.7.0`, `versionCode` 10 |
| Branch | `release/v1.7.0` (local; pushed as a draft PR for CI) |
| Base | `main` after PR #19/#20 and the duplicate-workflow cleanup |
| Published release | `v1.6.0` (signed, versionCode 9) |
| JVM suite | **119 tests, 0 failures, 5 skipped** (CI-only goldens), 1m55s |
| Build | `assembleDebug` + `assembleRelease` successful; debug 23.79 MB, unsigned release 3.46 MB, both versionCode 10 / 1.7.0 |
| Instrumented compile | green (`compileDebugAndroidTestKotlin`, local and CI) |
| Device verification | none in this phase yet; see `USER_ACTIONS.md` |
| CI | Android checks, Gitleaks and cold-cache freshness pass on `e3290c1` |

## Artifacts (local, git-ignored)

- `app/build/outputs/apk/debug/app-debug.apk` — debug-signed, `com.avi.peek.debug`, versionCode 10, installable for the manual pass.
- `app/build/outputs/apk/release/app-release-unsigned.apk` — R8/release pipeline, unsigned because the signing environment is not in the repo; this is a size/release-path check, not a distributable.
- The signed release is produced by `.github/workflows/release.yml` on a `v*` tag.

The first CI run failed on a transient dependency-verification mismatch: the
cold runner resolved a Kotlin plugin-marker POM from the Gradle Plugin Portal
(a different byte-identical-content POM than Maven Central) and the recorded
hash did not match. The metadata workflow regenerated the same hashes from
Maven Central, the job was rerun, and all checks passed. No metadata change was
needed.

## Phase log

| Date | Change | State |
| --- | --- | --- |
| 2026-12-02 | Merged PR #19 (dead code) and #20 (security audit) | completed |
| 2026-12-02 | Removed the superseded `security.yml` (PR #26) | completed |
| 2026-12-02 | Tracker documents created | completed |
| 2026-12-02 | v3 portable backup container + streaming AEAD + tests | implemented, auto-verified |
| 2026-12-02 | Vault playback cache, transactional seal, local-file policy | implemented, auto-verified |
| 2026-12-02 | Login WebView cookie/scheme hardening, Retry-After, parser fixtures | implemented, auto-verified |
| 2026-12-03 | Independent security + code review; backup authorization, legacy-restore data loss, staging sweep and rollback fixes | implemented, auto-verified |
| 2026-12-03 | Docs, root policy, release notes, version metadata | completed |

## What is verified automatically

- v3 container round-trip, cross-key restore, wrong passphrase, truncation,
  tampering, chunk framing, v2 restore on the same and a foreign key
- import path rules (zip-slip, absolute paths, duplicates, manifest mismatch)
- vault keeps its sealed copy, failed seal keeps plaintext, staging is swept
- session isolation, sign-out, login host/scheme policy, `Retry-After`
- parser fixtures, request budget, host allowlist, pending downloads
- Room 1→6 migration, visibility policy, app-lock state, 48dp targets
- metadata encryption round-trip and key rotation (JVM + instrumented compile)

## What is not verified yet

- Everything in `USER_ACTIONS.md`: portable restore on a second installation,
  force-stop plaintext wipe, offline playback, network loss mid-download,
  biometric invalidation, upgrade over signed 1.6.0.
- CI lint and the Linux-recorded screenshot goldens (the local Windows run
  cannot validate them; the first PR run will).
- Native review of the five machine-authored translations (carry-over).

## Known environment facts

- One Gradle build at a time (8 GB machine). Use `--rerun`, never
  `--rerun-tasks`.
- `JAVA_HOME=E:/Dev/jdk/jdk-17.0.20+8`.
- Local `lintDebug` aborts on a git-ignored `local.properties` false positive;
  CI is the lint authority.
- New dependencies require regenerated verification metadata via
  `gh workflow run security-metadata.yml --ref <branch>` (cold runner).
- Robolectric runs at SDK 34; device behaviour remains device-only.
- Phone adb serial `adb-RZGL3039AAA-…`; ask before using it.

## Carry-over to v1.8.0

- Five-locale translations are machine-authored, not natively reviewed.
- ~193 hardcoded `Text("…")` calls outside the translated surfaces.
- Per-operation `BiometricPrompt` + `CryptoObject` needs a sealing-key design.
- Macrobenchmark + Baseline Profile on hardware.
- Media3 custom `DataSource` so private video needs no plaintext file at all.
