<div align="center">

# Peek

**A quiet Android reader for public Instagram profiles — no account needed.**

[⬇️ Download the latest stable APK (v1.8.0)](https://github.com/Avithegod2010/peek/releases/download/v1.8.0/peek-1.8.0-release.apk) · [📸 See the app](#screenshots) · [🔒 Privacy](#privacy) · [Install with Obtainium](obtainium://add/https://github.com/Avithegod2010/peek)

<p align="center"><strong><a href="https://peek.arnavnayak2010.workers.dev/">Website</a></strong> · preview: <a href="https://peek-petal-preview.arnavnayak2010.workers.dev">peek-petal-preview</a></p>

</div>

<p align="center">
  <a href="docs/screenshots/home.png"><img src="docs/screenshots/home.png" width="32%" alt="Peek home feed with a small circle of followed profiles" /></a>
  <a href="docs/screenshots/profile.png"><img src="docs/screenshots/profile.png" width="32%" alt="A public Instagram profile opened in Peek" /></a>
  <a href="docs/screenshots/post.png"><img src="docs/screenshots/post.png" width="32%" alt="Post viewer with caption and action row" /></a>
</p>

> [!NOTE]
> Peek is an **unofficial** reader and is not affiliated with Instagram or Meta.
> Public browsing needs no account. An optional Instagram sign-in only adds
> access to private accounts your own session already follows.

## What it does

Peek is for the small set of public accounts you actually want to keep up with.
You add profiles locally, read them in a quiet feed, and keep what matters
available offline.

- **Account-free by default.** Browse public profiles without signing in, and
  without Peek sending cookies to Instagram.
- **Following is local.** Adding a profile in Peek does not follow anyone on
  Instagram and sends nothing to Instagram.
- **Works offline.** Cached posts, bookmarks, collections and downloads open
  without a network connection.
- **Private by design.** No Peek account, no server, no analytics, no ads, no
  Google Play Services. Sensitive metadata is encrypted on device; private
  downloads go into an encrypted vault.
- **Material You.** Dynamic colour on Android 12+, hand-tuned fallback palettes
  on older devices, AMOLED black, scalable text and reduced-motion support.

## Privacy and offline reading

Everything you add — follows, saves, likes, notes, downloads and search
history — lives on the device. Android cloud/adb backup is disabled because
those files are yours alone.

Network use is deliberately narrow:

| Destination | When | Cookies |
| --- | --- | --- |
| `instagram.com` and its CDN | When you open a public profile, post or media | None in guest mode |
| DuckDuckGo public HTML endpoint | Only when you search by name | None |
| GitHub release API and asset hosts | Optional update check (once a day, switchable off) | Separate cookie-free client |

If you connect your own Instagram session, its cookies are encrypted with the
Android Keystore and sent only to Instagram. You can sign out at any time.

Private downloads are sealed with a Keystore AES-GCM key, decrypted only into a
short-lived playback cache, never copied to the public gallery by default, and
hidden behind biometric/device authentication. Portable backups use a
passphrase-encrypted container and re-seal on the destination device.

See [Privacy](PRIVACY.md) and the [security model](docs/SECURITY.md) for the
full picture and its limits.

## Install and update

1. Download the signed APK from [GitHub releases](https://github.com/Avithegod2010/peek/releases).
   Releases from v1.5.0 onward are signed and non-debuggable; older APKs were
   debug builds and are not recommended for production use.
2. Android will ask once to allow installing unknown apps. After installing,
   you can turn that permission off again unless you use in-app updates.
3. In-app updates: release builds check GitHub once a day, download only after
   you agree, and verify the APK's SHA-256, package name, version code and
   signing certificate before handing it to Android's installer. Debug builds
   never self-update.
4. **Obtainium**: add `https://github.com/Avithegod2010/peek` as a GitHub source,
   or tap [this deep link](obtainium://add/https://github.com/Avithegod2010/peek).
   No Obtainium directory listing is required to use it.
5. **F-Droid**: build metadata is in [`fdroid/com.avi.peek.yml`](fdroid/com.avi.peek.yml)
   with notes in [docs/FDROID.md](docs/FDROID.md). An F-Droid-signed build is a
   separate install from the GitHub-signed one; updates cannot cross between
   them without uninstalling.

Minimum Android version: **8.0 (API 26)**.

## Known limitations

- Peek reads what Instagram's public pages expose. Instagram can change those
  pages or rate-limit guests at any time; Peek reports the failure and keeps
  cached content readable. No private profile is readable in guest mode.
- No posting, liking, commenting or direct messages.
- An optional sign-in may be challenged or blocked by Instagram; Peek cannot
  promise that any particular private account will be readable.
- Bulk downloads can use several GB and may trigger rate limits. Keep them
  private: photos and videos belong to their creators.
- Six languages (English, Hindi, Spanish, Portuguese, Arabic, Japanese) cover
  navigation, settings, the security centre, the vault and the private feed.
  Screen copy outside those surfaces is still English, and the translations
  need native review.
- The in-app updater is disabled in debug builds and cannot install an APK
  signed by a different key (for example an F-Droid build).
- See [docs/development/USER_ACTIONS.md](docs/development/USER_ACTIONS.md) for
  checks that still need a real device and an owner's participation.

<a name="screenshots"></a>

## Screenshots

<p align="center">
  <a href="docs/screenshots/home.png"><img src="docs/screenshots/home.png" width="30%" alt="Home feed" /></a>
  <a href="docs/screenshots/explore.png"><img src="docs/screenshots/explore.png" width="30%" alt="Explore popular creators" /></a>
  <a href="docs/screenshots/search.png"><img src="docs/screenshots/search.png" width="30%" alt="Search by name or handle" /></a>
</p>

<p align="center">
  <a href="docs/screenshots/profile.png"><img src="docs/screenshots/profile.png" width="30%" alt="Public profile" /></a>
  <a href="docs/screenshots/reels.png"><img src="docs/screenshots/reels.png" width="30%" alt="Reels viewer" /></a>
  <a href="docs/screenshots/post.png"><img src="docs/screenshots/post.png" width="30%" alt="Post viewer" /></a>
</p>

<p align="center">
  <a href="docs/screenshots/library.png"><img src="docs/screenshots/library.png" width="30%" alt="Library" /></a>
  <a href="docs/screenshots/settings.png"><img src="docs/screenshots/settings.png" width="30%" alt="Settings" /></a>
  <a href="docs/screenshots/onboarding.png"><img src="docs/screenshots/onboarding.png" width="30%" alt="First-use guide" /></a>
</p>

<details>
<summary>Extended gallery (packs, highlights, storage, account)</summary>

| Themed pack | Explore packs | Read-only highlight |
| --- | --- | --- |
| <img src="docs/screenshots/pack.png" width="300" alt="Themed pack" /> | <img src="docs/screenshots/explore.png" width="300" alt="Explore packs" /> | <img src="docs/screenshots/highlight.png" width="300" alt="Highlight viewer" /> |

| Profile storage | Optional Instagram account | Library |
| --- | --- | --- |
| <img src="docs/screenshots/storage.png" width="300" alt="Profile storage" /> | <img src="docs/screenshots/account.png" width="300" alt="Optional account" /> | <img src="docs/screenshots/library.png" width="300" alt="Library" /> |

</details>

<details>
<summary>Project illustration</summary>

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="readme-hero.png" />
  <img src="readme-hero.gif" width="820" alt="An illustrated magnifying glass over a profile and its photo grid" />
</picture>

</details>

## Documentation

| Topic | Document |
| --- | --- |
| Testing and what needs a phone | [docs/TESTING.md](docs/TESTING.md), [test matrix](docs/development/TEST_MATRIX.md) |
| Security model | [docs/SECURITY.md](docs/SECURITY.md), [SECURITY.md](SECURITY.md) |
| Privacy | [PRIVACY.md](PRIVACY.md) |
| Dependencies and verification | [docs/DEPENDENCIES.md](docs/DEPENDENCIES.md) |
| Release signing | [docs/RELEASE_SIGNING.md](docs/RELEASE_SIGNING.md) |
| F-Droid | [docs/FDROID.md](docs/FDROID.md), [fdroid/com.avi.peek.yml](fdroid/com.avi.peek.yml) |
| Performance measurements | [docs/PERFORMANCE.md](docs/PERFORMANCE.md) |
| Roadmap and ideas | [docs/ROADMAP.md](docs/ROADMAP.md), [IDEAS.md](IDEAS.md) |
| Development status | [docs/development/STATUS.md](docs/development/STATUS.md) |
| Owner-only checks | [docs/development/USER_ACTIONS.md](docs/development/USER_ACTIONS.md) |
| Changelog | [CHANGELOG.md](CHANGELOG.md) |

## Contribute and support

- Source and issues: <https://github.com/Avithegod2010/peek>
- Contributing guide: [CONTRIBUTING.md](CONTRIBUTING.md)
- Community: [Telegram group](https://t.me/avithegod_github)
- Security reports: follow [SECURITY.md](SECURITY.md); do not open a public
  issue for a vulnerability.
- Please do not send session cookies, passwords, backup passphrases or signing
  keys in issues or chat.

## Build from source

Requirements: JDK 17 and Android SDK 36 (or Android Studio).

```bash
git clone https://github.com/Avithegod2010/peek.git
cd peek
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. It has
a different package id (`com.avi.peek.debug`) and never self-updates.

Release builds use a keystore kept outside the repository; see
[docs/RELEASE_SIGNING.md](docs/RELEASE_SIGNING.md). Never publish a debug APK as
a production download.

## How guest reading works

Instagram's public web pages embed a small JSON payload in
`<script type="application/json" data-sjs>` tags. Peek requests the public
profile page with ordinary browser hints, extracts that payload and stores a
normalised copy locally. "Show more posts" uses the same anonymous query the
logged-out web profile uses. Post pages supply captions, counts and media URLs.

Guest mode sends no cookies. Peek does not post, like or comment. Instagram can
change the page shape or rate-limit guests, so Peek shows a clear error and
leaves already-cached content usable.

## Licence

MIT. See [LICENSE](LICENSE). Media downloaded from Instagram belongs to its
creators; keep it private and do not redistribute it.
