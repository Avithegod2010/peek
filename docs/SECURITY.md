# Security model

Peek is a local-only viewer. It has no Peek account, server, analytics or crash
reporting. The network destinations are Instagram, Instagram's CDN,
DuckDuckGo's HTML search endpoint, and GitHub's public release API/asset hosts
for the optional update check (cookie-free and switchable off).

This document separates **implemented**, **automatically tested** and
**device-verified** behaviour. Anything not marked device-verified has only run
on the JVM (Robolectric) or not at all.

## Protected at rest

- **Room metadata** — captions, profile text, media URLs, location, audio,
  comment text, search history and local file paths are encrypted with
  AES-256-GCM keys generated in Android Keystore.
- **Saved searches** — the DataStore value is encrypted with the same field key.
- **Session cookies** — encrypted with a separate Android Keystore key. The
  WebView's own cookie jar is emptied as soon as the cookies are captured, so
  there is no plaintext copy left behind.
- **Private downloads** — sealed with an AES-256-GCM vault key. The key requires
  biometric or device-credential authentication, is unusable while the device
  is locked (Android 9+), and is invalidated when biometrics are re-enrolled.
- **Private playback cache** — opening the vault decrypts into
  `cacheDir/private_playback`, never into durable `filesDir` storage. Locking,
  purging and every cold start delete it. Coil's disk cache is disabled for
  local files, so a decoded private image is not copied into `image_cache`.
- **Private vault backups** — passphrase-encrypted with PBKDF2-HMAC-SHA256 and
  AES-256-GCM. See below.
- **Android backup** — disabled (`android:allowBackup="false"`).

Encryption failures are fail-closed for metadata writes. Plaintext rows from
older builds are read normally and re-encrypted on their next write. The
security center can rotate the field key; ciphertexts carry their key version so
a partial rotation stays readable.

## Private vault backups (v3)

Older Peek releases copied the device-sealed `.vault` bytes into the backup.
Those files could only be opened by the Android Keystore key of the device that
made them, so restoring on a new installation produced unreadable media while
still writing rows that said the restore succeeded.

v3 is portable by design:

- **Container** — `PEEK2`: magic, random 16-byte salt, iteration count, random
  8-byte nonce prefix, then AES-256-GCM chunks. PBKDF2-HMAC-SHA256 (600,000
  iterations by default, recorded in the header) derives a 256-bit key.
- **Chunking** — 64 KiB plaintext chunks, each its own GCM message, using the
  STREAM construction (counter + final flag authenticated as associated data).
  Truncation, reordering and tampering fail loudly; memory stays bounded. This
  is the construction Tink and age use, not a new primitive.
- **Payload** — a zip inside the encrypted stream: `media/<code>/<name>` plus a
  `manifest.json` written last. Media is plaintext only *inside* the container,
  so filenames and sizes do not leak.
- **Authentication** — export requires a biometric pass. Because the system file
  picker backgrounds Peek (and backgrounding re-locks private content), the UI
  grants a one-shot, ten-minute, process-only `BackupAccess` marker after the
  prompt; the operation consumes it once. The manifest records each file's size
  and SHA-256; import verifies both before sealing.
- **Restore** — decrypts to a staging directory, validates every entry, checks
  free space, and re-seals each file with the **destination** device's vault key.
  A post's row is written only after all of its files are sealed. A failure
  leaves the previous state and the source backup untouched.
- **Legacy v2** — still importable on the device that made it. Files this device
  cannot decrypt are reported as unrestorable and are not counted as restored.

The passphrase is the only secret. A weak passphrase is the weak link; Peek does
not store it, cannot recover it, and does not add a second recovery path.

## Imported files are hostile input

- Filenames and post ids must match `^[A-Za-z0-9._-]{1,64}$`; `.` and `..` are
  rejected.
- Entries must be exactly `media/<code>/<name>`; absolute paths, backslashes,
  duplicate entries and unexpected top-level entries are rejected.
- Entry count, per-file size (768 MB), total size (4 GB) and manifest size are
  bounded before allocation.
- Canonical paths must stay inside the staging directory.
- The manifest must list exactly the staged files, with matching sizes and
  SHA-256 values.
- Restore is staged; nothing is written into the vault until validation passes.
- Free space is checked before extraction and before sealing.
- A partial export is deleted rather than left looking like a usable backup.

The non-private JSON/HTML archive import is bounded to 16 MB and still accepts
older plaintext files.

## In-app updates

Automatic checks run at most once a day on release builds and can be disabled.
The update path deliberately has its own HTTP client with no cookie jar, so the
Instagram session can never be attached to a GitHub request.

Before Android is asked to install anything, the downloaded APK must:

- come from `github.com` / GitHub's release-asset hosts over HTTPS (redirects
  are checked by the same allowlist);
- match the SHA-256 published in the release's `SHA256SUMS.txt`;
- have this app's package name, a higher `versionCode`, and the same signing
  certificate as the installed app.

Android's own package installer still shows the confirmation screen. A debug
build never self-updates: its package id is different and the release APK is
not signed for it. `REQUEST_INSTALL_PACKAGES` exists only so the release build
can hand the verified file to the installer.

## Protected in the UI

- Private feed, vault, security center, session audit, account, private post and
  private profile screens set `FLAG_SECURE` to block screenshots and recent-apps
  thumbnails.
- Private content is filtered through one visibility policy and re-locks on a
  configurable timer. The app lock itself re-arms when Peek leaves the screen.
- Locking private content wipes the playback cache and clears the decoded-image
  memory cache; it does not delete the sealed originals.
- Copied links, captions and usernames are marked sensitive and cleared after
  one minute.
- Optional shake-to-hide only hides content; it never deletes data.
- Network requests are restricted by host allowlist at both the application and
  network interceptor layers, including redirects. Cleartext HTTP is disabled.
- `file://` playback is allowed only under the download store and the private
  playback cache, so a stored path cannot make the player read arbitrary files.

## Account and session

- The optional sign-in uses Instagram's own WebView. Peek never reads password
  fields and never injects scripts.
- Only Instagram, Facebook and Messenger hosts load inside that WebView. Other
  `http(s)` links open in the browser; `intent:`, `javascript:`, `file:` and
  other schemes are dropped.
- Cookies are encrypted locally and restored into Peek's own HTTP client on
  later launches. Sign-out clears the HTTP jar, the stored session and the
  WebView jar.
- The guest client carries no cookies until a session is explicitly restored,
  and Instagram cookies are scoped to Instagram hosts (never the CDN).
- Request logs contain operation names and outcome messages, never cookie
  values, passwords or full URLs with tokens.

## Known limits

- Android cannot stop a rooted attacker, a camera pointed at the screen, or an
  OS-level screen recorder that ignores `FLAG_SECURE`. Peek is best-effort.
- The vault uses a 30-minute Keystore authentication window rather than a
  per-operation `BiometricPrompt` `CryptoObject`. Per-operation authentication
  was evaluated for 1.7.0 and not adopted: background sealing on auto-lock and
  on process stop must be able to use the key after the UI has re-locked, and a
  per-use key would turn a background re-seal into a mandatory prompt. The app
  gate, auto-lock and playback-cache wipe still hide content. Resolving this
  needs a design change (for example a separate non-auth sealing key wrapped by
  an auth-bound key), tracked for v1.8.0.
- v2 backups are not portable. Only the device that made one can decrypt its
  files; other installs are told so explicitly.
- Backup passphrase strength is the user's responsibility.
- Field-key rotation covers cached metadata, not files already copied out of the
  app (gallery exports, backups).
- Device verification status: `FLAG_SECURE`, the 60-second clipboard clear and
  biometric unlock were manually verified on SM-S942B / API 37 in November 2026.
  Backup portability, playback-cache wipe, force-stop behaviour, offline
  playback and upgrade-over-1.6.0 are covered by JVM tests but still need a
  device pass; see [development/USER_ACTIONS.md](development/USER_ACTIONS.md).
