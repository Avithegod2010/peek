# Contributing to Peek

Thanks for helping improve Peek. Peek is an unofficial, local-only Instagram
viewer for Android; public browsing needs no account, and an Instagram session is
always optional. This guide covers the practical rules for a change that can be
reviewed and merged.

## Setup

- JDK 17 and Android SDK 36 (minimum supported device: Android 8.0 / API 26).
- Android Studio is optional; the Gradle wrapper is enough.
- On Windows, set `JAVA_HOME` first, for example
  `$env:JAVA_HOME = "E:\Dev\jdk\jdk-17.0.20+8"`, then use `.\gradlew.bat`.
  On Linux/macOS use `./gradlew`.
- Do **not** run two Android builds at once on a small machine: concurrent Gradle
  daemons thrash and can be OOM-killed. `gradle.properties` uses `-Xmx1536m` for
  solo builds; do not leave it lower.

## Build and test

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
./gradlew compileDebugAndroidTestKotlin
./gradlew :app:lintDebug
./gradlew connectedDebugAndroidTest   # needs a phone or emulator
```

The debug APK lands in `app/build/outputs/apk/debug/app-debug.apk`. Use
`connectedDebugAndroidTest` only when a device is attached; the compile task
above catches instrumentation errors without one.

Notes that save time:

- CI (`android.yml`) is the lint authority: a local `lintDebug` can abort on a
  git-ignored `local.properties` false positive.
- Screenshot golden tests skip themselves unless `CI` is set; Linux CI is their
  only authority. Never record baselines on Windows. See
  [docs/TESTING.md](docs/TESTING.md).
- Device checks that need a real vault, an Instagram account or a signed build
  are listed in [docs/development/USER_ACTIONS.md](docs/development/USER_ACTIONS.md).
  Report what you actually ran; do not claim a device pass you did not do.

## Dependency changes and verification

Peek commits SHA-256 dependency verification metadata in
`gradle/verification-metadata.xml`. A build fails if a resolved artifact does
not match. When you change a dependency, regenerate the metadata for **all**
configurations (debug, release, test, instrumentation and lint):

```bash
./gradlew \
  --write-verification-metadata sha256 \
  :app:assembleDebug \
  :app:assembleRelease \
  :app:testDebugUnitTest \
  :app:compileDebugAndroidTestKotlin \
  :app:lintDebug \
  --no-daemon
```

**A warm Gradle cache will lie to you.** Gradle verifies POM/`.module` metadata
only on first download, so a local regeneration can look complete while the
committed file is missing entries a cold CI runner needs. Let a cold runner do
the recording, then commit its artifact verbatim:

```bash
gh workflow run security-metadata.yml --ref <your-branch>
gh run download <run-id> -n dependency-metadata -D /tmp/metadata
cp /tmp/metadata/gradle/verification-metadata.xml gradle/verification-metadata.xml
```

Use your **branch** ref, not `main`. Never hand-write checksums or reach for
`--refresh-dependencies` to paper over a mismatch. `verification-freshness.yml`
fails a pull request that touches Gradle files when the committed metadata is
stale. Full policy: [docs/DEPENDENCIES.md](docs/DEPENDENCIES.md).

## Pull requests

- Keep changes focused and explain *why* in the description.
- Add or update tests for behaviour changes; run the commands above and say
  which ones you ran and where they failed.
- Update the relevant docs (README, `docs/`, templates, changelog) when behaviour
  or contributor workflow changes.
- Include before/after screenshots for visible UI changes. Redact public
  Instagram content and any private information first.
- Call out any privacy or security impact; link the relevant threat-model or
  policy section. Avoid claims of protection Peek does not provide.
- Use the [pull request template](.github/PULL_REQUEST_TEMPLATE.md). Use the
  [bug report](.github/ISSUE_TEMPLATE/bug_report.yml) and
  [feature request](.github/ISSUE_TEMPLATE/feature_request.yml) forms for new
  issues, and the [config](.github/ISSUE_TEMPLATE/config.yml) links for
  questions.
- Do not change the package id, signing configuration, version numbers or
  release workflow without the owner's explicit approval. Do not add a website
  or docs/site folder: that is out of scope by owner instruction. Do not change
  GitHub settings, push tags or publish releases.
- DCO sign-off is **not** required. Commits may be merged normally; see the
  checklist in the PR template.

## Never commit secrets

The repository contains no keystores, API keys, session cookies, account
credentials or backup passphrases. Do not paste any of these into a commit,
issue, pull request, log or screenshot. Release signing material lives outside
the repository and is supplied to CI as secrets; see
[docs/RELEASE_SIGNING.md](docs/RELEASE_SIGNING.md). If you accidentally commit a
secret, say so immediately instead of rewriting history silently, and ask the
maintainer to rotate it.

## Security issues

Report vulnerabilities **privately**, not in a public issue: open a private
advisory at <https://github.com/AviTheGod2010/peek/security/advisories/new>.
Include the version, what you did and what happened. Never attach a backup file,
its passphrase, session cookies, signing keys or private media. There is no bug
bounty. See [SECURITY.md](SECURITY.md) and the
[security model](docs/SECURITY.md).

## Licence and community

Contributions are accepted under the project's [MIT licence](LICENSE). Be kind
and constructive: the [code of conduct](CODE_OF_CONDUCT.md) applies to issues,
pull requests, Discussions and the Telegram group
(<https://t.me/avithegod_github>).
