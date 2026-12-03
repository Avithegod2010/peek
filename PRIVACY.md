# Privacy policy

Peek is an unofficial, independent Android app. It is **not affiliated with,
endorsed by, or connected to Instagram or Meta**. This policy describes what the
app does in plain language; the technical threat model is in
[docs/SECURITY.md](docs/SECURITY.md).

## The short version

Peek has no Peek account, no server, no analytics, no crash reporting, no ads and
no tracking. What you follow, save, like, download and search stays on your
device. You can use public browsing without signing in at all.

## What leaves your device

Only three kinds of network destination are used, and the app enforces an
allowlist (including redirects) with cleartext HTTP disabled:

- **Instagram** (`instagram.com`) and its CDN, to read public profiles, posts,
  reels, highlights and media. Instagram can rate-limit or change what it shows.
- **DuckDuckGo's public HTML search endpoint**, when you search by name instead
  of a username. Your search phrase is sent there so Peek can find a public
  profile; the profile itself is then read directly from Instagram.
- **GitHub's public release API and release-asset hosts**, for the built-in
  update check (at most once a day) and, if you agree to an update, the APK
  download. This check uses a cookie-free client so your Instagram session is
  never attached to it, and it can be turned off in
  Settings → Community & support.

There is no Peek server and no other destination. If you choose to sign in, the
session is used only with Instagram.

## What stays on your device

- Local follows, likes, bookmarks, collections, private circles, download
  queue, search history, saved searches, aliases and private post notes.
- Cached profiles and media, saved downloads and exported archives/backups.
- Android cloud and adb backup are disabled (`android:allowBackup="false"`), so
  this data is not copied into Android's backup system.

Sensitive Room metadata — captions, profile text, media URLs, location, audio,
local file paths, comment text, search history and saved searches — is encrypted
at rest with AES-256-GCM keys held in the Android Keystore. Encryption failures
fail closed: Peek will not silently write plaintext instead.

## Optional Instagram sign-in

Signing in is entirely optional and only used to read private accounts your own
session already follows. Instagram's own web login opens inside Peek; Peek never
reads password fields and never injects scripts. Passwords are never stored.
When login finishes, Peek encrypts the session cookies locally with an Android
Keystore key and empties the WebView's cookie jar. Those cookies are sent only to
Instagram, never to the CDN, DuckDuckGo or GitHub.

You can sign out at any time, which clears the saved session and the WebView
session. The security center shows cookie **names**, timestamps and recent
request outcomes — never cookie values, passwords or token-bearing URLs.

## Private content and backups

Private downloads are off by default. When enabled, private media is sealed in
an AES-256-GCM vault whose key requires biometric or device authentication. A
decrypted copy exists only in the app's playback cache
(`cacheDir/private_playback`) while the vault is open, and is wiped when it
locks, on purge and on every cold start. Private screens block screenshots and
recent-apps thumbnails (`FLAG_SECURE`), and copied sensitive text clears after
one minute. Private media is never copied to the public gallery by Peek.

Backups and archives exclude private content by default; including it is an
explicit opt-in. Portable private backups use the `PEEK2` passphrase container
(PBKDF2-HMAC-SHA256 and AES-256-GCM), so filenames and sizes do not leak. The
passphrase is the only secret: Peek does not store it and cannot recover it, so
choose a strong one and keep the backup file safe. Files you export to a gallery
or a location you choose are outside the app's control after export.

## Removing your data

- **Security center:** sign out to clear the Instagram session, and use the
  wipe-private-data action to clear the vault and private cached posts.
- **Profile storage / downloads:** clear a profile's cache, delete downloads or
  trim to the newest posts; the download queue can remove pending items.
- **Vault manager:** seal or delete sealed profiles individually.
- **Uninstalling Peek** removes app-local data; Android backup is disabled, so
  there is no cloud copy to restore.
- **Exported files are separate:** delete any backups, archives, JSON sidecars
  and gallery copies you made from device storage yourself
  (`Pictures/Peek/<username>` and `Movies/Peek/<username>`).

Deleting your Instagram account or changing your password is outside Peek; do
that with Instagram directly if you want to invalidate a session everywhere.

## Questions and reports

For privacy questions, use a GitHub issue or the community Telegram group
(<https://t.me/avithegod_github>) — but never post cookies, passwords, backup
passphrases or private media. For a security vulnerability, use the private
advisory form at
<https://github.com/AviTheGod2010/peek/security/advisories/new>.
