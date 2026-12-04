# Translation status and review flags

Checked 2026-12-03. Six locales are declared in
`app/src/main/res/xml/locales_config.xml` and have resource folders:

| Locale | Folder | Keys | Source | Native review |
| --- | --- | --- | --- | --- |
| English | `values/` | 185 strings + 15 plurals (+12 widget/shortcut strings) | source language | n/a |
| Hindi | `values-hi/` | 212 keys | machine-authored | **required** |
| Spanish | `values-es/` | 212 keys | machine-authored | **required** |
| Portuguese | `values-pt/` | 212 keys | machine-authored | **required** |
| Arabic | `values-ar/` | 212 keys | machine-authored | **required**, including RTL phrasing |
| Japanese | `values-ja/` | 212 keys | machine-authored | **required** |

No locale is missing a key relative to the base set. **72 new keys** were added
in v1.8.0 (first-use guide, Revisit guide, Avatar support, support page and
update dialogs) to all six locale files; verification found no missing or
duplicate keys. They are machine-authored and need native review.

## What is actually translated

Coverage includes navigation, settings, the security centre, the vault, the
private feed, profile and search screens, and the shared empty states. A scan
of `app/src/main/java` found roughly 239 hardcoded `Text("…")` literals across
33 files before this phase. The v1.8.0 work moved onboarding, support and
update-gate copy into resources; the rest remains English and is listed below.

Remaining high-count files (counts before the v1.8.0 pass, indicative):

| File | Literal `Text` calls |
| --- | --- |
| `ui/screens/PostScreen.kt` | ~25 |
| `ui/screens/RateLimitScreen.kt` | ~19 |
| `ui/screens/CollectionScreensExtra.kt` | ~13 |
| `ui/screens/ExploreScreen.kt` | ~13 |
| `ui/screens/SettingsScreen.kt` | ~12 |
| `ui/screens/CircleScreens.kt` | ~11 |
| `ui/screens/PrivateFeedScreen.kt` | ~10 |
| `ui/screens/AccountScreen.kt` | ~10 |
| `ui/screens/SessionAuditScreen.kt` | ~9 |
| `ui/components/DiscoveryCards.kt` | ~8 |
| `ui/screens/VaultManagerScreen.kt` | ~8 |

These are "where practical" exclusions: most are secondary diagnostics,
progress text or single-word labels. They are tracked in
`docs/ROADMAP.md`, not hidden.

## RTL and text scaling

- `android:supportsRtl="true"` is set; there is no `values-ldrtl` folder and no
  mirrored drawables, but Compose uses `start`/`end` padding in the main
  screens. An RTL render test exists in `ComponentUiTest`.
- Typography uses the Material 3 `sp` scale in `PeekTheme.kt`, so Android text
  scaling applies. High contrast and AMOLED overrides exist.
- Arabic translation must be checked by a native speaker for both wording and
  layout under RTL at large text scales.

## Required human checks before launch

1. Native speakers review each locale's new and existing strings in context,
   not just as a word list.
2. Arabic is checked with RTL at 1.3x and 2.0x text scale.
3. Hindi, Portuguese and Japanese are checked for truncated buttons and
   clipped empty-state copy at small widths.
4. Owner signs off on the decision to leave remaining screens in English; do
   not claim "fully translated" anywhere.

Status: **human review outstanding**. Do not mark translations complete.
