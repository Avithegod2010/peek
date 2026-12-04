# Peek 1.8.0 — public launch candidate

Status: **GitHub release published 2026-12-03** (tag `v1.8.0`, signed APK and
`SHA256SUMS.txt` attached). No store listing, external submission or
announcement has been created. Version name `1.8.0`, versionCode `11`.

This is the first release prepared for a public launch. It keeps the v1.7.0
security and stability work and adds first-use guidance, accessibility and
localisation polish, plus the metadata needed by open-source distribution
channels. The website is supplied separately by the owner and is not part of
this repository.

## Highlights

- **First-use guide**: the welcome screen now explains what Peek is, that
  following is local, what offline browsing means, why Instagram access can
  occasionally fail, the difference between guest and optional signed-in modes,
  and how downloads and private data are handled. Account-free browsing is the
  obvious default. The guide can be revisited from Settings without deleting
  anything.
- **Accessibility**: clearer TalkBack labels on the first-run screen and shared
  components, preserved 48dp touch targets, reduced-motion behaviour, scalable
  text, dark/AMOLED themes and RTL support.
- **Localisation**: six locales (English, Hindi, Spanish, Portuguese, Arabic,
  Japanese); onboarding, support and update copy moved into string resources.
  Translations remain machine-authored and need native review.
- **Repository**: redesigned README, privacy policy, contributing guide,
  changelog, code of conduct, issue/PR templates and Discussions setup notes.
- **Distribution**: complete Fastlane metadata, F-Droid recipe with honest
  anti-features, and ready-to-paste packages for Obtainium, OpenAPK,
  AlternativeTo and IzzyOnDroid. None were submitted.
- **Release**: signed, non-debuggable APK and `SHA256SUMS.txt`, produced locally
  with the existing production key and verified before publication.

## Carried over from 1.7.0

Portable encrypted private backups (PEEK2), hardened import validation, vault
playback cache with wipe-on-lock, WebView/session hardening, Retry-After
handling, a Community & support page, and verified in-app updates from GitHub.
The v1.7.0 security gates remain satisfied; see
[docs/development/v1.7.0.md](docs/development/v1.7.0.md).

## Known limitations

- Peek depends on Instagram's public pages. Instagram can change them or
  rate-limit guests; cached content stays readable and failures are reported.
- No posting, liking or commenting. Private profiles require the user's own
  optional session and are not guaranteed to be readable.
- Screen copy outside the translated surfaces is still English, and all five
  translations need native review.
- An F-Droid-signed build and the GitHub-signed build cannot update each other
  in place. Reproducibility of the upstream build has not been demonstrated.
- The in-app updater is disabled in debug builds.
- Several communities restrict AI-created projects or self-promotion; do not
  post where ineligible, and disclose AI assistance honestly.

## Verification

See [docs/development/v1.8.0.md](docs/development/v1.8.0.md) and
[docs/development/USER_ACTIONS.md](docs/development/USER_ACTIONS.md) for the
final gate table and the actions that still require the owner.

## A note on identity

Peek is unofficial and is not affiliated with Instagram or Meta. The package
id `com.avi.peek` and the production signing identity are unchanged. "Quiet
Social Reader" and the tagline are proposals awaiting owner approval, not
shipping branding.
