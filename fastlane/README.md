# Fastlane-style store metadata for Peek

This tree holds release metadata for Peek 1.7.0 / versionCode 10 in Fastlane's Android layout:

```
metadata/android/<locale>/title.txt
metadata/android/<locale>/short_description.txt
metadata/android/<locale>/full_description.txt
metadata/android/<locale>/changelogs/10.txt
metadata/android/<locale>/images/...
```

Locales: `en-US` plus `hi-IN`, `es-ES`, `pt-BR`, `ar` and `ja` (the app's own string-resource locales). `en-US` is the source text; the others are AI translations pending native review — see [METADATA_REVIEW.md](METADATA_REVIEW.md).

## Intended use (free build, no paid store)

- For a **free, F-Droid-style listing** or any FOSS store/indexer that reads Fastlane's Android metadata layout. Point it at `fastlane/metadata/android/<locale>/` as needed.
- F-Droid's authoritative build recipe is still `fdroid/com.avi.peek.yml`; this directory does not replace it.
- The release APK is built and signed by the existing release workflow. This metadata does not build or sign anything.
- **Google Play is out of scope.** Do not use `fastlane supply` or any Play publishing flow for these files; there is no paid store, no in-app purchases and no Play listing here.

## Keep in sync

- `changelogs/<versionCode>.txt` must use the app's versionCode (currently `10`).
- `short_description.txt` must stay under 80 characters; `en-US` is currently 75.
- Update `full_description.txt` from `README.md`, `docs/SECURITY.md` and the release notes when behaviour changes. Do not add claims that are not in the app.

## Images

`images/icon.png` (512x512) and `images/featureGraphic.png` (1024x500) are generated from repository assets only:

```powershell
python fastlane/generate_assets.py
```

Requires Pillow. The icon is a rasterisation of `app/src/main/res/mipmap-anydpi/ic_launcher.xml`; there is no launcher PNG source in the repo. The feature graphic combines that icon with the proposed (unapproved) title/tagline text. The five phone screenshots are copies of `docs/screenshots/{home,profile,search,post,library}.png`; tablet screenshots are pending owner capture.

**Work through METADATA_REVIEW.md before publishing anything.**
