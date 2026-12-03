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
