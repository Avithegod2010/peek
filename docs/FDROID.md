# Building Peek for F-Droid

Peek is a single-module Android app with no closed-source dependencies and no
Google Play Services. F-Droid can build it from source with the standard Gradle
recipe.

## Current metadata

`fdroid/com.avi.peek.yml` targets the **v1.8.0 release candidate**:

- versionName **1.8.0**
- versionCode **11**
- a full release commit hash (the tag `v1.8.0` does not exist yet)
- `subdir: app`, Gradle release build
- declared anti-features: **NonFreeNet** and **TetheredNet**

See [distribution/fdroid.md](distribution/fdroid.md) for the assessment, the
ready-to-paste fdroiddata metadata and the merge-request draft. Nothing has been
submitted.

The upstream signed APK for v1.5.0 uses this certificate SHA-256:

```
fe94570c5a53a701cba408edc617c04687304624d9fc0a7a747ceda130d8a6f0
```

F-Droid signs its own builds with the F-Droid key unless the
`AllowedAPKSigningKeys` metadata option is deliberately configured. Users
cannot update between the GitHub-signed APK and an F-Droid-signed APK without
uninstalling one of them.

## Reproducible build

Requirements:

- JDK 17 (`JAVA_HOME` must point at any JDK 17 installation)
- Android SDK 36
- Gradle wrapper 8.14.3 (checked in)
- Network access for Gradle dependency resolution

F-Droid builds without signing environment variables, so the output is
unsigned:

```bash
./gradlew clean :app:assembleRelease --no-daemon
```

The APK is written to:

```
app/build/outputs/apk/release/app-release-unsigned.apk
```

To reproduce the upstream signed build locally, provide the release key
outside the repository and use the verification script:

```powershell
.\scripts\build-release.ps1 -Version 1.8.0
.\scripts\verify-release.ps1 -Apk .\release\peek-1.8.0-release.apk
```

## Checking a build

```bash
BUILD_TOOLS="$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)"
"$BUILD_TOOLS/apksigner" verify --verbose --print-certs app/build/outputs/apk/release/app-release-unsigned.apk
"$BUILD_TOOLS/aapt" dump badging app/build/outputs/apk/release/app-release-unsigned.apk | grep -E 'package:|sdkVersion|targetSdkVersion'
```

An unsigned F-Droid APK should fail `apksigner verify` until F-Droid signs it.
The important checks are the Gradle build succeeding, the package name
`com.avi.peek`, versionCode 11 and the absence of `application-debuggable`.

## Anti-features and reproducibility

Peek's core function depends on Instagram's public web pages, so a reviewer is
expected to apply **NonFreeNet**; name discovery also uses DuckDuckGo. Because
there is no self-hostable replacement for Instagram's content, **TetheredNet**
is declared as well. There is no Tracking anti-feature: no analytics, crash SDK
or default telemetry, and the GitHub update check is cookie-free and switchable
off. These labels are deliberate — F-Droid rejects undisclosed anti-features.

Reproducible builds are **not required** for inclusion, but they matter here:
F-Droid normally signs its own builds, and an F-Droid-signed APK cannot update a
GitHub-signed install in place. F-Droid can preserve the existing production
certificate when the rebuild is byte-identical apart from the signature. That
has not been demonstrated yet for Peek (R8, resource shrinking, build cache,
line endings and `apksigner` from build-tools 35+ are known risk areas). Do not
claim reproducibility or signature continuity until two clean builds have been
compared.

## What is intentionally absent

- No Google Play Services, Firebase, analytics or crash SDKs
- No required login, posting, direct messages or comment posting. Instagram
  sign-in is optional and only adds a session for private accounts the user
  already follows; public browsing never needs it.
- No proprietary fonts or icon packs
- No runtime downloads of executable code
- Public browsing reads server-rendered Instagram pages and caches them locally.
  An authenticated request is made only after the user connects their own
  session; guest requests carry no cookies.
- No Peek server

## In-app updates and F-Droid

The release build requests `REQUEST_INSTALL_PACKAGES` so it can hand a verified
GitHub release APK to Android's installer. The updater compares signing
certificates before asking, so an F-Droid-signed build will **not** install a
GitHub-signed APK: it reports the mismatch instead. F-Droid users should keep
updating through F-Droid, and can turn the automatic check off in Settings.
The check contacts only GitHub's public API and release hosts, with no cookies.

The only network calls are public Instagram pages, Instagram's CDN and the
optional DuckDuckGo HTML name-search fallback. Both are user-triggered.
