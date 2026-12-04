# Peek — product identity review and proposal

Status: **proposal only**. Nothing here has been applied to the app, the icon,
the package name or the signing identity. Anish approves the final name and
branding before any of it is used publicly.

## What exists today (reviewed 2026-12-03)

| Element | Current state |
| --- | --- |
| Name | Peek |
| Package | `com.avi.peek` (debug: `com.avi.peek.debug`) — **do not change** |
| Signing | Existing release key, outside the repository — **do not change** |
| Icon | Adaptive launcher icon in `app/src/main/res/mipmap-*`, drawn from existing app assets |
| Colour | Material You dynamic colour on Android 12+; thirteen hand-tuned fallback palettes; AMOLED black; high-contrast option |
| Type | System Material 3 type scale (no proprietary or bundled font) |
| Motion | Spring-based Material motion, haptics, reduced-motion aware in the main surfaces |
| Voice | Plain, quiet, factual. No hype, no counts-as-credibility claims |

The existing identity is already coherent: a single-syllable name, a magnifier
motif, system typography and Material You colour. A public launch does not need
a redesign; it needs a consistent **description** of what Peek is.

## Name-collision check

A web search on 2026-12-03 found several unrelated products using "Peek":

| Product | What it is | Conflict risk |
| --- | --- | --- |
| [RtiM0/peek](https://github.com/RtiM0/peek) | Open-source "Open social media links without distraction" Android link viewer for Instagram (GPL-3.0, package `com.mustafashakir.peek`), launched July 2026 | **High** — same category, same name, also FOSS. Distinguishable by package, icon and feature set, but search results and word-of-mouth will collide. |
| `com.peek.android.prod` — "Peek — Go beyond the game" | Sports/social app by Peek Technologies | Medium — different category, same store search term |
| `io.omgapp.eng` — "Peek: Secret Compliment" | Anonymous school polls | Low |
| [peekviewer.com](https://peekviewer.com/) | Web "Instagram profile viewer" service | Medium — "Peek..." + Instagram is an existing search phrase; avoid any implication of affiliation or of viewing private profiles |
| `com.mustafashakir.peek` APK listings (Appteka) | Another Peek Instagram viewer listing | High — reinforces the search collision |

Conclusion: keeping the name Peek is defensible (it is ours, first in our own
repo, with a distinct package), but launch copy must consistently qualify it —
for example **"Peek, the quiet social reader"** — and must never use the phrase
"private Instagram viewer" as a product category, because that phrase is
associated with services that claim to bypass privacy settings.

## Proposed positioning (unapproved)

- **Product name:** Peek
- **Descriptor:** Quiet Social Reader
- **Tagline:** More of what matters. Less of what doesn't.
- **One-line description:** A small Android reader for public Instagram profiles
  you choose to follow, built around local following, offline caching and
  privacy rather than an algorithm.

Rationale: "Quiet" describes the *behaviour* (no feed algorithm, no mandatory
account, no notifications unless asked), not just a mood. "Social reader"
avoids the overloaded word "client" and the disreputable "viewer" category.
The tagline is short, does not make a measurable claim, and works in a store
short description.

### Contrast with the other Peek

| | RtiM0/peek | This app |
| --- | --- | --- |
| Entry point | Paste/open a shared link | Follow profiles locally, browse a quiet home feed, search by name |
| Storage | Caches resolved links | Room library with saves, bookmarks, collections, downloads and private vault |
| Account | Guest only | Guest by default; optional own session for private accounts you follow |
| Privacy | Distraction-free viewer | Field-level encryption, private vault, portable encrypted backups, session audit |
| Package | `com.mustafashakir.peek` | `com.avi.peek` |

Use these differences in copy, never attacks or comparisons in marketing.

## Visual identity direction (unapproved)

No app-code changes are proposed in this phase. If Anish approves, these are
the constraints to apply later:

1. **Keep the adaptive icon silhouette.** Recognisability on a phone screen
   comes from one simple shape. Do not add gradients, glow or multiple motifs.
2. **Keep system typography.** Material 3 type scale in `sp`; it already
   supports text scaling and locales. No bundled font means no licensing risk
   and no F-Droid asset concern.
3. **Colour stays Material You.** Dynamic colour on 12+, the existing fallback
   palettes on older devices, AMOLED black as a first-class theme. Semantic
   colours, not decorative ones.
4. **Motion stays restrained.** One deliberate entrance and a small number of
   meaningful transitions; honour reduced motion.
5. **One icon family** (already Material Icons Extended). Do not mix families.
6. **Wordmark:** plain "Peek" in the system typeface at bold weight. If a
   descriptor is needed, "Quiet Social Reader" sits below it, never fused into
   the logo.

## Decision gate

- [ ] Anish approves or rejects "Quiet Social Reader" and the tagline.
- [ ] Anish approves the icon and launch graphics (`fastlane/METADATA_REVIEW.md`).
- [ ] Anish confirms that the name collision is acceptable, or chooses a new
      public descriptor. Package and signing stay unchanged either way.
