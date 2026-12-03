# Fastlane metadata review — Peek 1.8.0 (versionCode 11)

Draft metadata for a **free / F-Droid-style** listing only. Nothing here is approved for publication yet. Google Play is out of scope, and no website or landing page was created.

## Awaiting owner approval

- [ ] **App name/title.** `title.txt` uses the existing name **Peek**. "Peek — Quiet Social Reader" is a **proposed** name/tagline only and has **not** been approved; it is deliberately not used in any metadata file.
- [ ] **Feature-graphic tagline.** `featureGraphic.png` shows "Peek" and the **proposed, unapproved** tagline "More of what matters. Less of what doesn't." Owner must approve or replace this wording before publication.
- [ ] **Feature-graphic design.** The graphic was composed only from the existing launcher icon and text (no downloads, no new artwork), but the layout, colour and font choice still need owner sign-off.
- [ ] **App icon.** No launcher PNG source exists in the repo (only adaptive-icon/vector XML under `app/src/main/res`). `images/icon.png` was rasterised at 512x512 from `app/src/main/res/mipmap-anydpi/ic_launcher.xml` by `fastlane/generate_assets.py`. Confirm it matches the intended store icon; replace with an official PNG if the owner has one.
- [ ] **Screenshots and third-party content.** `images/phoneScreenshots/1.png`–`5.png` are unmodified copies of `docs/screenshots/home.png`, `profile.png`, `search.png`, `post.png` and `library.png`. They depict **third-party public Instagram content** (e.g. NASA, Cristiano Ronaldo, National Geographic) and avatars/logos belonging to their owners. These may need replacement with synthetic or owned content before publication for rights/privacy reasons. No screenshots were generated or altered.
- [ ] **Tablet screenshots.** `images/tabletScreenshots/` contains only a README: tablet captures await the owner. No fabricated files were added.
- [ ] **Release wording.** 1.8.0 is an unpublished launch candidate.
      `changelogs/11.txt` is derived from `RELEASE_1.8.0.md` and kept neutral
      (no "released on …" / availability claims). `changelogs/10.txt` is kept
      for the 1.7.0 candidate. Re-check both against the final release notes.
- [ ] **Factual claims.** The full description was derived from `README.md`, `docs/SECURITY.md` and `RELEASE_1.7.0.md`. No testimonials, ratings, download counts or other fabricated statistics were added; confirm the store copy still matches the shipped build.
- [ ] **Licensing.** The app is MIT (`LICENSE`); the screenshots show third-party Instagram media that is not covered by that licence. Resolve this before publishing the images.

## Localized metadata — machine-authored, native review required

Each locale below was translated from the English text by an AI and **requires review by a native speaker** before publication. Brand name "Peek" was intentionally left unchanged in all locales.

- [ ] `hi-IN` (Hindi) — machine-authored; native review pending.
- [ ] `es-ES` (Spanish) — machine-authored; native review pending.
- [ ] `pt-BR` (Portuguese, Brazil) — machine-authored; native review pending.
- [ ] `ar` (Arabic) — machine-authored; native review pending, including RTL rendering.
- [ ] `ja` (Japanese) — machine-authored; native review pending.

The app's own string resources cover navigation, settings, security centre, vault and private feed in these languages; other screen copy is still English (see README "Roadmap"). The store descriptions must not imply more localization than the app actually has.

## Validation performed

- [x] `en-US/short_description.txt` is under 80 characters (75).
- [x] `changelogs/10.txt` and `changelogs/11.txt` are concise (well under 500 characters) and their filenames match versionCodes 10 and 11.
- [x] All image files exist and are non-zero; `icon.png` is 512x512, `featureGraphic.png` is 1024x500, the five phone screenshots are the original 1080x2340 files.
- [x] No website, landing-page or `docs/site` files were created; no app code, package id, signing config or version numbers were changed.
- [x] No push, tag, merge, publish or repository-settings change was made.
