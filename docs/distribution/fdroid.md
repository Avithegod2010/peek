# F-Droid inclusion merge request — prepared, NOT submitted

No merge request has been opened. Anish must approve the anti-feature decision,
the signing-key trade-off and the release tag before anything is sent.

## Eligibility assessment (2026-12-03)

| Requirement | Peek | Verdict |
| --- | --- | --- |
| FOSS licence | MIT (`LICENSE`) | pass |
| Real, current public source | GitHub `AviTheGod2010/peek` | pass |
| Only FOSS dependencies, no GMS/Firebase/analytics | AndroidX, OkHttp, Room, DataStore, WorkManager, Media3, Coil, Kotlinx — all Apache-2.0; no GMS/Firebase | pass |
| Build tools FOSS | JDK 17, Gradle 8.14.3, Android SDK 36 | pass (SDK is proprietary-ish but standard for Android builds; F-Droid accepts) |
| Upstream description/graphics in repo | `fastlane/metadata/android/en-US/` | pass |
| Unique application ID | `com.avi.peek` | pass |
| Actively developed ≥3 months | repo created 2026-11-06 (<3 months at time of writing) | **possible blocker** — wait or explain |
| Anti-features disclosed | NonFreeNet (and likely TetheredNet) | must be explicit |
| No undisclosed binary downloads | In-app updater downloads an APK only after explicit user confirmation | disclose in description |
| Reproducible build | not required, but needed to keep the production signing identity | see below |

**Anti-features to declare** (F-Droid definitions at
https://f-droid.org/docs/Anti-Features):

- `NonFreeNet` — "promotes or depends entirely on a proprietary network
  service". Peek's core function reads public Instagram pages; name discovery
  uses DuckDuckGo. F-Droid's own `jp.nonbili.nora` listing uses the reason
  "Rely on Instagram, Reddit, Threads and X". There is no plausible argument
  for omitting this.
- `TetheredNet` — "depend entirely on a service which is impossible (or not
  easy) to replace". There is no self-hostable source for Instagram content.
  Likely to be applied by a reviewer; declare it to avoid "undisclosed
  anti-features".
- **No `Tracking`**: no analytics, crash SDK or default telemetry. The update
  check is cookie-free and switchable off; name discovery is user-triggered.
- **No `NonFreeAssets` in the app**: no bundled proprietary fonts or artwork.
  Store screenshots are a separate metadata concern.

Owner decision required: accept these labels. Do not ask F-Droid to omit them.

## Signing identity / reproducible build

F-Droid signs its own builds by default. An F-Droid-signed APK cannot update a
GitHub-signed install in place; the user would have to uninstall and lose local
data. F-Droid's documentation
(https://f-droid.org/docs/Reproducible_Builds) allows preserving the developer
signature when builds are fully reproducible, using either:

- `Binaries:` + `AllowedAPKSigningKeys:` with the lowercase SHA-256 certificate
  fingerprint; or
- `fdroid signatures` files copied onto verified rebuilds.

Current fingerprint of the v1.5.0 production certificate (recorded in
`docs/FDROID.md`):

```text
fe94570c5a53a701cba408edc617c04687304624d9fc0a7a747ceda130d8a6f0
```

Reproducibility is **not yet demonstrated**. Known risk areas for this project:
R8 minification, resource shrinking, Gradle build cache, line endings, JDK
build number and `apksigner` from build-tools ≥35 (F-Droid documents a v35+
problem). Before requesting upstream-signature handling, build twice on clean
machines and compare APK bytes excluding the signature block.

If reproducibility is not achieved, the honest options are:
1. let F-Droid sign its build and tell users it is a separate install, or
2. publish a self-hosted F-Droid-format repo signed with our own key.

Do not claim reproducibility until it is demonstrated.

## fdroiddata metadata (ready to paste into `fdroiddata/metadata/com.avi.peek.yml`)

The recipe below uses the full hash of the v1.8.0 code commit
`8de60c7b76c815e01289aefb4fa7e8e86119708a`, which contains the version bump and
all code changes. `fdroid/com.avi.peek.yml` in the app repository is set to the
same value. If Anish tags a later commit, keep this hash unless that commit also
changes build inputs; a docs-only follow-up commit does not change the build.

```yaml
Categories:
  - Internet
License: MIT
AuthorName: Avithegod2010
AuthorWebSite: https://github.com/Avithegod2010
WebSite: https://github.com/Avithegod2010/peek
SourceCode: https://github.com/Avithegod2010/peek
IssueTracker: https://github.com/Avithegod2010/peek/issues
Changelog: https://github.com/Avithegod2010/peek/releases

AntiFeatures:
  NonFreeNet:
    en-US: Reads public profiles from Instagram, a proprietary network service; optional name discovery uses DuckDuckGo.
  TetheredNet:
    en-US: Browsing depends on Instagram's public web pages, which cannot be self-hosted or replaced with a local server.

AutoName: Peek
Description: |-
  A quiet Android reader for public Instagram profiles you choose to follow
  locally. No account is needed for public browsing; following is stored only
  on the device. Cached posts, bookmarks and downloads stay readable offline.
  An optional sign-in with your own Instagram session only adds access to
  private profiles that session already follows. Peek never posts, likes or
  comments. Private downloads are encrypted on device. Peek is unofficial and
  not affiliated with Instagram or Meta; Instagram may change its pages or
  rate-limit guest access at any time.

RepoType: git
Repo: https://github.com/Avithegod2010/peek.git

Builds:
  - versionName: '1.8.0'
    versionCode: 11
    commit: 8de60c7b76c815e01289aefb4fa7e8e86119708a
    subdir: app
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 1.8.0
CurrentVersionCode: 11
```

## Commands to run before submitting

In an `fdroidserver` environment with a clone of fdroiddata:

```bash
fdroid readmeta com.avi.peek
fdroid rewritemeta com.avi.peek
fdroid lint com.avi.peek
fdroid checkupdates com.avi.peek
fdroid build com.avi.peek
```

A clean F-Droid-style build from this repository (no signing environment):

```bash
./gradlew clean :app:assembleRelease --no-daemon
```

Then verify with `apksigner` and `aapt` as described in `docs/FDROID.md`.

## Merge request text

Title: `New App: com.avi.peek`

```text
Adds Peek, an account-free Android reader for public Instagram profiles.

- MIT licensed, no GMS/Firebase/analytics, all dependencies FOSS.
- NonFreeNet and TetheredNet are declared because browsing depends on
  Instagram's public web pages; name discovery uses DuckDuckGo.
- No Tracking anti-feature: no telemetry, and the GitHub update check is
  cookie-free, opt-out and user-triggered for the APK download.
- Build recipe uses a tagged release commit and subdir: app.
- Upstream Fastlane metadata and screenshots are in the app repository.

This is an unofficial client and is not affiliated with Instagram or Meta.
```

Open at https://gitlab.com/fdroid/fdroiddata/-/merge_requests — **only after
Anish approves**. If the maintainers suggest Requests for Packaging instead,
use https://gitlab.com/fdroid/rfp/issues.

## Still open

- [ ] Owner approves anti-features and the signing trade-off.
- [ ] `v1.8.0` tag exists and points at a commit with these build inputs; the
      recipe hash is already set to `8de60c7b76c815e01289aefb4fa7e8e86119708a`.
- [ ] Reproducible-build experiment recorded (pass or fail, honestly).
- [ ] App age ≥3 months or maintainer exception confirmed.
- [ ] Fastlane screenshots approved (third-party public content risk).
