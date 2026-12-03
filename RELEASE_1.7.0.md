# Peek 1.7.0 — trust and stability

Released: pending. This is a security and reliability release, plus a support
page and built-in updates; there are no new browsing features.

## Portable private backups

Private-vault backups created by 1.7.0 can be restored on another installation
or device. The old format copied media that was encrypted with the source
device's Android Keystore key, so only the device that made the backup could
ever open it.

- New `PEEK2` container: PBKDF2-HMAC-SHA256 (600,000 iterations) and
  AES-256-GCM in authenticated 64 KiB chunks. Truncation, reordering or a
  modified byte fails the restore instead of producing a partial file.
- Media is inside the encrypted container; filenames and sizes do not leak.
- A manifest with per-file size and SHA-256 is verified before anything is
  sealed.
- Restored media is re-sealed with the destination device's vault key, and a
  post's library row is written only after all of its files are sealed.
- Export requires a biometric pass (a one-shot grant survives the system file
  picker, which backgrounds Peek) and aborts rather than shipping a partial
  backup.
- v2 backups still import on the device that made them. Media this device
  cannot decrypt is reported as unrestored, never counted as success.

Limitation: the passphrase is the only secret. There is no recovery path.

## Imports are treated as hostile

Every backup and archive import now has fixed entry names, bounded entry counts
and sizes, canonical-path checks (zip-slip, absolute paths, duplicates) and a
16 MB cap on the non-private JSON import. Restores are staged, checked for free
space, and committed only after validation.

## Vault plaintext

- Opening the vault no longer deletes the sealed file or writes plaintext into
  durable storage. It decrypts into `cacheDir/private_playback`.
- Locking, purging and every cold start wipe that cache; Coil no longer copies
  local private images into its disk cache.
- Sealing is per-post transactional: a Keystore failure leaves every plaintext
  file intact.
- The decoded-image memory cache is cleared when private content locks.
- Offline video playback now works for app-owned files. `file://` playback is
  limited to the download store and the private playback cache.

## Account and session

- The login WebView empties its cookie jar after handing the session to the
  encrypted store, and on cancel.
- Only Instagram/Facebook/Messenger hosts load in the WebView. Other web links
  open in the browser; `intent:`, `javascript:`, `file:` and similar schemes are
  dropped.
- Sign-out clears the HTTP cookie jar; guest requests carry no cookies and
  Instagram cookies are never sent to the CDN.

## Support and updates

- **Community & support** in Settings: the Telegram group, GitHub bug reports
  and feature requests, source code, more projects and sharing.
- **Built-in updates**: Peek checks the GitHub release at most once a day (the
  switch is in Settings), downloads a newer APK only when you agree, verifies
  its SHA-256 and signing certificate, and hands it to Android's installer.
  Debug builds never self-update. The check uses a cookie-free client and can
  be turned off.

## Reliability

- `Retry-After` is read and shown. Short pauses are waited on once; long ones
  fail with a clear message instead of being retried.
- Download failures distinguish rate limit, not found, blocked and network.
- Committed page fixtures catch a changed upstream shape as a parse error rather
  than a silent empty profile.
- Cached content still opens when the network is unavailable.

## Under the hood

- Version `1.7.0`, `versionCode` 10. Package id and signing key unchanged.
- Room schema unchanged; upgrade over 1.6.0 is an in-place update.
- Device pass on 2026-12-03: instrumented **18/18**, force-stop vault seal,
  `FLAG_SECURE` A/B and a vc7 → vc10 data-preserving upgrade all passed. Live
  Instagram, biometric/backup and signed-upgrade checks remain blocked by the
  phone's VPN, the missing fingerprint touch and the absent signed build.
- Fixed from that pass: the post action row now wraps instead of squeezing
  "Add note" to one letter per line; internal `product_type` values render as
  Post/Carousel/Reel/Video; carousel posts have previous/next arrows and page
  dots in addition to the swipe; a download finishing mid-frame no longer
  crashes the post screen; the request timeline no longer uses colliding
  `LazyColumn` keys; download 4xx/5xx responses are classified as
  login/blocked/server/unknown instead of "no connection", and a failed
  download reports on the queue without taking the process down.
- New JVM coverage for the container, cross-key restore, wrong passphrase,
  truncation, tampering, zip-slip, absolute paths, manifest mismatch, vault
  data-loss paths, playback cache, session isolation, login policy,
  `Retry-After` and parser fixtures. See `docs/TESTING.md`.
- Docs rewritten: `docs/SECURITY.md`, `docs/TESTING.md`, `docs/PERFORMANCE.md`,
  `docs/FDROID.md`, `docs/ROADMAP.md` and `docs/development/*`.

## Not claimed

- No Macrobenchmark numbers and no Baseline Profile. Both need a physical device
  and are planned for v1.8.0; see `docs/PERFORMANCE.md`.
- Portable restore, force-stop plaintext wipe, offline playback and the 1.7.0
  upgrade still need a device pass. Steps are in
  `docs/development/USER_ACTIONS.md`.
- The in-app updater only runs on signed release builds, and only when GitHub
  has a newer release whose APK and `SHA256SUMS.txt` match. Debug builds never
  self-update.
- Per-operation `BiometricPrompt` + `CryptoObject` was evaluated and not
  adopted; the reason is in `docs/SECURITY.md`.

## Upgrading

Install over 1.6.0 with the same signing key. Back up the vault before testing a
restore, and keep the backup file: it is the important copy. Do not uninstall
the only copy of your data for a test; use a debug install or a spare device.
