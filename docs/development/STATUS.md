# Development status

Last updated: 2026-12-03 (v1.8.0 launch preparation)

| Item | State |
| --- | --- |
| Version | `1.8.0`, `versionCode` 11 (unpublished launch candidate) |
| v1.8.0 tracker | `docs/development/v1.8.0.md`; website supplied by the owner and linked from the README |
| Branch | `release/v1.8.0` pushed; draft PR #28 with all checks green |
| Base | v1.7.0 code on `b01dc13`, whose CI was green (build, Gitleaks, freshness) |
| Published release | `v1.8.0` (signed, versionCode 11), published 2026-12-03 via tag `v1.8.0` |
| JVM suite | **129 tests, 0 failures, 5 skipped** (CI-only goldens), after the v1.8.0 code changes |
| Build | signed release `assembleRelease` successful; APK verified non-debuggable with the existing production certificate |
| Instrumented compile | green (`compileDebugAndroidTestKotlin`), including the new `AccessibilitySemanticsTest` |
| Instrumented suite | **18/18 on SM-S942B / API 37, 2026-12-03** for v1.7.0; the new accessibility test compiles but was not run on a device |
| Device verification | partial: force-stop, FLAG_SECURE, upgrade proxy and failure paths pass; live Instagram, biometric and backup paths blocked by the owner's VPN/fingerprint/session |
| CI | green for v1.8.0 on PR #28: build 8m15s, freshness 13m40s, Gitleaks pass; signed release workflow green on `v1.8.0` |

## Artifacts (local, git-ignored)

- `release/peek-1.8.0-release.apk` — signed, R8-minified, non-debuggable,
  `com.avi.peek`, versionCode 11. SHA-256
  `348dc28b61baaaca14ece119ad34bf2cb491f0afdbbe23cd58e6821dddb83060`.
  Verified with `scripts/verify-release.ps1`: one v2 signer, certificate
  SHA-256 `fe94570c5a53a701cba408edc617c04687304624d9fc0a7a747ceda130d8a6f0`,
  the same key as the v1.5.0/v1.6.0 releases. `release/SHA256SUMS.txt` matches.
- `app/build/outputs/apk/debug/app-debug.apk` — debug-signed,
  `com.avi.peek.debug`, versionCode 10, installable for the manual pass. It
  predates the v1.8.0 onboarding work.
- `.github/workflows/release.yml` will produce and publish the signed release
  when a matching `v1.8.0` tag is pushed. Nothing was tagged or published here.

The first CI run failed on a transient dependency-verification mismatch: the
cold runner resolved a Kotlin plugin-marker POM from the Gradle Plugin Portal
(a different byte-identical-content POM than Maven Central) and the recorded
hash did not match. The metadata workflow regenerated the same hashes from
Maven Central, the job was rerun, and all checks passed. No metadata change was
needed.

### Post-verification additions (owner request)

After the device pass the owner asked for three things, implemented on the same
branch:

- **Download crash**: the device crash buffer showed two real bugs, both
  fixed: the download ring at `PostScreen.kt` read `downloadProgress!!` inside
  the `CircularProgressIndicator` progress lambda, which runs after the next
  frame and NPE'd when the download finished in between; and the request
  timeline used `timestamp-label-outcome` as a `LazyColumn` key, which
  collided when two events landed in the same millisecond. The ring now uses a
  null-safe fallback, and the three timeline lists include the row index in
  their keys. (The earlier 17/18 instrumented runs were a separate stale
  build-cache issue, D1.)
- **Carousel navigation**: previous/next arrows and page dots were added to the
  post pager, so navigation no longer depends on edge swipes that Android's
  back gesture can steal.
- **Community & support** page and **built-in updates** (see below).

## Device verification (2026-12-03)

Full evidence (screenshots, UI dumps, logs): `verification/2026-12-03/manual/`
(git-ignored). Phone: SM-S942B / Android 17, wireless adb.

| Check | Result |
| --- | --- |
| Build + unit tests + instrumented compile | pass |
| Instrumented suite | **18/18** on a clean `--no-build-cache` rebuild |
| Public browsing (cached) | pass: profile, grid, post, highlights render with no login wall |
| Live Instagram fetches | **blocked by environment**: active DuckDuckGo VPN; login page `ERR_TIMED_OUT`, media 403; same URLs work from the PC |
| Sign-in shell | pass: correct WebView and Instagram login URL; end-to-end blocked (no credentials, no network) |
| Vault unlock / auto-lock | blocked: BiometricPrompt appears; needs the owner's finger |
| Force-stop and reopen | pass: vault sealed, `cache/private_playback` empty |
| Offline playback | blocked: no download possible while media returns 403 |
| Download failure path | pass: no half-written post, queue shows the failure + Retry (message mapping improved after this run) |
| Upgrade / data survival | pass as a **debug vc7 → vc10 proxy**: follow, cached post, theme and refresh setting survived |
| `FLAG_SECURE` A/B | pass: private screens capture solid black, public screens capture normally |
| Backup restore / wrong passphrase / biometric invalidation | blocked: need biometric unlock and a private item |

The environment blocker is the phone's active `VPN:com.duckduckgo.mobile.android`
(`tun1`, created 2026-12-02). It was left untouched. The owner must disable it
or allow Instagram through before the live-network checks can pass.

### Defects found during verification

- **Fixed:** post action row collapsed "Add note" to one letter per line; raw
  `product_type` leaked as "Carousel_container"; 4xx/5xx download errors were
  reported as connectivity failures and the queue showed the raw message.
- **Not a product bug:** two 17/18 instrumented runs were stale test bytecode
  from the local Gradle build cache; a `--no-build-cache` rebuild is 18/18.
- **Not v1.7.0:** the 1.4.0 debug build showed an indefinite refresh spinner;
  v1.7.0 was usable in the same conditions.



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
| 2026-12-03 | Device pass: 18/18 instrumented, force-stop, FLAG_SECURE, upgrade proxy | verified |
| 2026-12-03 | Post action row, product-type label, download error mapping fixed | implemented, auto-verified; layout checked on device |
| 2026-12-03 | Community & support page; in-app GitHub updater; carousel arrows/dots; download worker hardening | implemented, auto-verified; device check pending |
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

- **Live Instagram networking on the phone**: the active DuckDuckGo VPN makes
  Instagram time out (login page) or return 403 (media), while the same URLs
  work from a PC. This blocks live browsing, downloads, sign-in, reels,
  highlights and offline playback of a fresh download.
- **Vault unlock and portable restore on hardware**: the BiometricPrompt appears
  correctly but needs the owner's finger. Force-stop was verified with an empty
  vault; a populated vault's playback-cache wipe still needs that touch.
- **Signed 1.6.0 → 1.7.0 upgrade**: only the debug vc7 → vc10 proxy ran.
- **CI lint and the Linux-recorded screenshot goldens**: green on the pre-fix
  commit; the three post-verification fixes need a fresh CI run.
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
