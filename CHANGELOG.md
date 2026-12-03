# Changelog

All notable changes to Peek are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versions follow
Semantic Versioning.

Status note: `v1.8.0` is published (signed APK and checksums on GitHub).
`v1.7.0` remains an **unreleased candidate**: it has no tag or published
release, and its summary below comes from prepared release notes. Full notes:
[1.8.0](docs/releases/v1.8.0.md), [1.7.0](docs/releases/v1.7.0.md),
[1.6.0](docs/releases/v1.6.0.md) and
[RELEASE_1.5.0.md](RELEASE_1.5.0.md).

## [1.8.0] — 2026-12-03

Public-launch release. Version `1.8.0`, versionCode `11`. GitHub release
published with a signed APK and `SHA256SUMS.txt`. Store listings, external
submissions and announcements remain unapproved and were not sent.

### Added

- A first-use guide explaining local following, offline reading, Instagram
  failures, guest versus optional sign-in and private-data handling, with a
  non-destructive **Revisit guide** entry in Settings.
- TalkBack labels on the guide, shared Avatar and support/update surfaces, and
  a compiled Compose semantics test.
- 72 new localised string keys across Hindi, Spanish, Portuguese, Arabic and
  Japanese; onboarding, support and update copy moved into string resources.
- Contributor guide, privacy policy, changelog, code of conduct, GitHub issue
  forms, issue-template config, pull request template and prepare-only
  Discussions setup notes.
- Fastlane metadata for six locales, F-Droid metadata with declared
  NonFreeNet/TetheredNet anti-features, and ready-to-paste Obtainium, OpenAPK,
  AlternativeTo and IzzyOnDroid packages.
- Redesigned README, branding review, translation and distribution notes.

### Changed

- Version metadata bumped to `1.8.0` / `versionCode` 11 across Gradle, F-Droid
  and store metadata. Package id and production signing identity unchanged.
- Release script passes the Kotlin compiler flag as a single argument so it
  works under PowerShell.
- Translations remain machine-authored and require native review; screen copy
  outside the translated surfaces is still English.

### Not claimed

- No website was created (owner supplies it); no listing, announcement, tag or
  release was published. Reproducibility of the upstream build is unproven.

## [1.7.0] - Unreleased candidate

Security and reliability release. No new browsing features. Version `1.7.0`,
`versionCode` 10; Room schema unchanged, so it is an in-place upgrade over 1.6.0.

### Added

- Portable private-vault backups in a `PEEK2` container: PBKDF2-HMAC-SHA256 and
  authenticated AES-256-GCM chunks, with a manifest of sizes and SHA-256 hashes.
  Restored media is re-sealed with the destination device's key; v2 backups
  still import on the device that made them.
- Community & support screen (Telegram group, GitHub issues and feature
  requests, source links) and built-in updates: at most one daily GitHub check,
  opt-out in Settings, SHA-256 and signing-certificate verification, and a
  cookie-free client. Debug builds never self-update.
- JVM coverage for the backup container, cross-key restore, wrong passphrase,
  truncation, tampering, zip-slip, path bounds, manifest mismatch, vault
  data-loss paths, playback cache, session isolation, login WebView policy,
  `Retry-After` and parser fixtures.

### Changed

- Opening the vault now decrypts only into `cacheDir/private_playback`; locking,
  purging and cold start wipe it, and Coil no longer caches private images to
  disk. Sealing is per-post transactional and the decoded-image memory cache is
  cleared on lock.
- Every backup/archive import is treated as hostile: fixed entry names, bounded
  counts and sizes, canonical-path checks, staging, free-space checks and
  validation before a row is written.
- The login WebView empties its cookie jar after capturing the session and on
  cancel; sign-out clears the HTTP jar too. Only Instagram/Facebook/Messenger
  hosts load in the WebView and unsafe URL schemes are dropped.
- `Retry-After` is read and shown; download failures distinguish rate limit,
  not found, blocked, network and server errors. Committed page fixtures turn a
  changed upstream shape into a visible parse error.

### Fixed

- Post action row wraps instead of squeezing "Add note"; `product_type` values
  render as Post/Carousel/Reel/Video; carousel previous/next controls and page
  dots; a download finishing mid-frame no longer crashes the post screen;
  request timeline keys no longer collide; a failed download reports on the
  queue instead of taking the process down.

### Not claimed

- No Macrobenchmark numbers or Baseline Profile. Per-operation
  `BiometricPrompt` + `CryptoObject` was evaluated and not adopted; the reason
  is in [docs/SECURITY.md](docs/SECURITY.md). Portable restore, force-stop
  plaintext wipe, offline playback, biometric flows and a signed 1.6.0 → 1.7.0
  upgrade still need the owner's device pass.

## [1.6.0] - 2026-11-18

### Added

- Post notes (private, encrypted, searchable offline), Calm mode, vault search
  and sort, a request timeline in the security surfaces, settings search,
  launcher shortcuts for the security center and private feed, and metadata key
  rotation with versioned ciphertexts (`enc:vN:`).
- Android Lint as a CI gate, Gradle dependency verification with committed
  SHA-256 metadata, and signed releases from a `v*` tag with verified signature,
  non-debuggable APK and published `SHA256SUMS.txt`.
- Docs: `SECURITY.md`, `TESTING.md`, `DEPENDENCIES.md`, `RELEASE_SIGNING.md`,
  `FDROID.md` and the `AGENTS.md` brief.

### Changed

- Feed performance: cached decrypted metadata and Keystore handles (cleared on
  lock), query indices with a 5→6 Room migration, prefetched next-page covers,
  capped Coil memory cache, players paused in the background and a 10k-post
  query-plan stress test.
- Instrumented suite repaired for Android 17 (Espresso pinned, `Unit` test
  declarations, migration fixture), with 18/18 passing twice back-to-back.

### Security

- `FLAG_SECURE` extended to private profile screens (verified on device),
  sensitive clipboard text cleared after 60 seconds, Android cloud/adb backup
  disabled, and release builds R8-minified and non-debuggable.

### Known limitations

- Guest access cannot show Instagram comment text; private media availability
  depends on what Instagram exposes to the user's own session; copy outside the
  localised surfaces remains English.

## [1.5.0] - 2026-11-15

### Added

- Session health and session audit: expired-session detection, reconnect
  action, cookie **names only**, saved/verified/success timestamps and recent
  request outcomes. Manual session fallback with a locally encrypted
  `sessionid` / cookie header when in-app web login is blocked.
- Private-safe downloads: private media off by default, AES-GCM vault backed by
  an Android Keystore key, biometric unlock, background sealing, no private
  media copied to the public gallery, and sign-out deleting private downloads
  and cached posts.
- Private feed with a separate local timeline; panic mode switch and Quick
  Settings tile that hide private content across Peek's own lists.
- Story-style highlight viewer and read-only comments with a signed-in
  session (no posting or replying).
- Request budget: hourly cap, exponential backoff, quiet hours for background
  sync and resume/reset controls on the rate-limit dashboard.
- Custom accent hue, text scale and high-contrast mode; backup/archive exports
  exclude private content by default; private-profile diagnostics for the
  exact lock reason.

### Known limitations

- Private availability depends on Instagram accepting the web session; backup
  passphrase strength is the user's responsibility; exported files and
  screenshots taken before panic mode are outside Peek's control.

[1.8.0]: docs/releases/v1.8.0.md
[1.7.0]: docs/releases/v1.7.0.md
[1.6.0]: docs/releases/v1.6.0.md
[1.5.0]: RELEASE_1.5.0.md
