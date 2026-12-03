# Peek roadmap

Peek is a local-only, private Instagram viewer for Android 8+. The roadmap is
deliberately small: a trustworthy offline library first, then more browsing
surface. Dates are targets, not promises.

## Shipped

| Version | Theme | Highlights |
| --- | --- | --- |
| 1.2 – 1.4 | Reading and saving | guest profiles, posts, reels, stories, highlights, downloads, packs |
| 1.5 | Private vault | Keystore-bound vault, biometric unlock, auto-lock, panic mode |
| 1.6 | Trust foundations | field-level encryption, host allowlist, FLAG_SECURE, JVM test suite, lint/CI gates |

## v1.7.0 — trust and stability (current)

Security and reliability release, no new browsing features.

1. Portable, authenticated private-vault backups (passphrase container).
2. Every import treated as hostile input: paths, bounds, atomic restore.
3. Vault plaintext reduced to a wiped playback cache.
4. Session and WebView security review, guest/authenticated isolation.
5. Parser and network reliability: fixtures, error taxonomy, Retry-After,
   offline fallback, sanitised diagnostics.
6. Measured performance where a device is available; no invented numbers.
7. Regression tests for backup, restore, imports, vault visibility and queues.
8. Documentation that separates implemented, tested, device-verified and
   unsupported.

Exit gates are listed in [development/v1.7.0.md](development/v1.7.0.md).

## v1.8.0 — candidates (not approved)

- Finish localisation: Post, Collections, Rate limit, Private feed, Circles,
  Explore, Vault manager, Security center (the remaining hardcoded `Text("…")`).
- Per-operation `BiometricPrompt` + `CryptoObject` if background sealing can be
  kept working.
- Media3 custom `DataSource` so private video plays without any plaintext file.
- Macrobenchmark results and a Baseline Profile generated on real hardware.
- Optional archive export/import (JSON, zip) with the same hardened rules as the
  private vault backup.

## Explicit non-goals

- Ads, analytics, a Peek account, a hosted backend, paid APIs.
- Proxy rotation, challenge bypassing, or other anti-detection behaviour.
- Claims of protection against rooted devices or OS compromise.

## Public launch (v1.8.0) — prepared, awaiting owner approvals

Launch work is preparation only. Nothing has been tagged, merged, published,
submitted or announced. The full status table lives in
[docs/development/v1.8.0.md](development/v1.8.0.md); the owner-only checklist is
in [docs/development/USER_ACTIONS.md](development/USER_ACTIONS.md).

Workstreams:

1. Verify the v1.7.0 gates and carry over the owner-only device proofs.
2. Product identity and naming review — the current name is Peek; longer names
   and taglines are unapproved proposals, with no package or signing change.
3. First-use experience and onboarding.
4. Accessibility, localisation, RTL and themes.
5. GitHub repository docs and templates — `CONTRIBUTING.md`, `PRIVACY.md`,
   `CHANGELOG.md`, `CODE_OF_CONDUCT.md`, `.github/ISSUE_TEMPLATE/`,
   `.github/PULL_REQUEST_TEMPLATE.md` and `.github/DISCUSSIONS_SETUP.md`.
6. Store metadata and graphics, with screenshots needing owner sign-off.
7. F-Droid metadata and a prepared (unsubmitted) merge-request package.
8. External distribution and promotional drafts, none posted.
9. Owner action checklist and official-source notes.

Blocked on the owner, not on code:

- Approve the final name, branding, icon and launch graphics; screenshots of
  third-party public Instagram content may need replacement.
- Test onboarding, TalkBack, text scaling, contrast, dark/AMOLED, reduced
  motion, RTL and tablet layout on a phone, and approve real-device screenshots.
- Enable GitHub Discussions and create the four categories in the GitHub UI.
  APIs cannot create discussion categories; no repository settings were changed
  by the agent. Steps are in `.github/DISCUSSIONS_SETUP.md`.
- Supply the website. A dedicated site is out of scope by owner instruction; no
  site files were created or previewed.
- Inspect the signed APK and checksums, finish the remaining device proofs, then
  decide on the `v1.7.0` tag, the GitHub release and the in-app update target.
- Approve OpenAPK and F-Droid submissions, including the NonFreeNet decision
  and signing-key trade-off.
- Approve promotional posts, disclose AI assistance honestly and do not post
  where community rules forbid self-promotion.

Package id `com.avi.peek`, the production signing identity and version numbers
stay unchanged unless the owner explicitly approves a change.
