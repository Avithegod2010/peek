# Source notes for distribution research

All sources below were fetched/verified on **2026-12-03**. Requirements change;
re-check them immediately before any submission. This file records what was
actually consulted, not a promise about a reviewer's decision.

## F-Droid

- Submission Quick Start: https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/
- Inclusion Policy: https://f-droid.org/docs/Inclusion_Policy/
- Anti-Features: https://f-droid.org/docs/Anti-Features/
- Reproducible Builds: https://f-droid.org/docs/Reproducible_Builds/
- Build Metadata Reference: https://f-droid.org/docs/Build_Metadata_Reference/
- Metadata/graphics guide: https://f-droid.org/docs/All_About_Descriptions_Graphics_and_Screenshots
- Submit an MR: https://gitlab.com/fdroid/fdroiddata/-/merge_requests
- Build metadata template: https://raw.githubusercontent.com/f-droid/fdroiddata/master/templates/build-gradle.yml
- Alternative "Requests for Packaging": https://gitlab.com/fdroid/rfp/issues

Key points confirmed: apps must be FOSS with only FOSS dependencies; no GMS,
Firebase or analytics; upstream metadata belongs in the app repo; the build
recipe lives in `fdroiddata/metadata/<applicationId>.yml`; `commit` should be a
full commit hash, not a tag or branch; `subdir: app` is needed for this project;
**anti-features must be disclosed**, or the app can be rejected. NonFreeNet is
applied to apps depending entirely on a proprietary network service — F-Droid's
own `jp.nonbili.nora` listing cites "Rely on Instagram, Reddit, Threads and X".

Reproducible builds are **not required** for inclusion, but are best practice
and must be decided before first publication because Android does not allow an
in-place update with a different signing key. F-Droid can preserve the
developer's own signing identity when builds are fully reproducible, via
`Binaries` + `AllowedAPKSigningKeys`, or via signatures copied onto verified
rebuilds (`fdroid signatures`).

## IzzyOnDroid

- App Inclusion Policy: https://izzyondroid.org/docs/general/AppInclusionPolicy/
- New app inclusions: https://izzyondroid.org/contributing/NewAppInclusions/
- Reproducible builds: https://izzyondroid.org/about/security/ReproducibleBuilds/
- Reproducible build setup: https://izzyondroid.org/docs/reproducibleBuilds/EstablishApp/
- Submission issue tracker: https://codeberg.org/IzzyOnDroid/repodata/issues
- Anti-feature config: https://codeberg.org/IzzyOnDroid/repodata/raw/branch/main/config/antiFeatures.yml

Key points confirmed: FOSS licence and accessible source, Fastlane metadata
required, release-signed non-debuggable APK attached to a tagged GitHub/GitLab/
Codeberg release, no cleartext traffic, no ATS elements for privacy/security
apps. NonFreeNet/TetheredNet/Tracking are supported labels. Izzy's policy also
**rejects vibe-coded apps and LLM front-ends**, and says "apps for Facebook,
WhatsApp & Co" are not accepted — yet its repository already contains
Instagram-capable tools under NonFreeNet. This is ambiguous for Peek: ask the
maintainers in the inclusion issue rather than assuming acceptance.

## OpenAPK

- Developer page: https://www.openapk.net/developers
- Submit form: https://www.openapk.net/submitapp/
- FAQ: https://www.openapk.net/faq

Key points: FOSS apps, APK must exist in the repository's release section,
VirusTotal and signature checks, submission needs app title, repository URL,
name and email. Check for an existing listing first.

## Obtainium

- Project: https://github.com/ImranR98/Obtainium
- Wiki: https://wiki.obtainium.imranr.dev/
- Directory: https://apps.obtainium.imranr.dev
- Directory criteria: https://raw.githubusercontent.com/ImranR98/apps.obtainium.imranr.dev/main/APP_CRITERIA.md
- Deep links / badging: https://wiki.obtainium.imranr.dev/deep_links

Key points: **no submission needed** — users add the GitHub URL directly.
Directory listing needs >=35 stars, >=4 months of age, official source and a
config in `public/data/apps/simple/<package>.json` (or `complex/`). Deep link
`obtainium://add/https://github.com/Avithegod2010/peek` works without a listing.
Expected-signing-certificate hashes are supported in Obtainium 1.6.16+.
No official source found that Obtainium consumes `SHA256SUMS.txt`; do not claim
it does.

## AlternativeTo

- FAQ: https://alternativeto.net/faq/

Key points: submit via "Suggest new application" with a verified email; English
only; public release; no links in descriptions; square icon >=280 px; a
priority-review fee exists but is optional and does not buy approval; no
guaranteed timeline. Name collisions are common — use a distinguishing title.

## Community promotion rules

- Show HN: https://news.ycombinator.com/showhn.html
- Product Hunt FAQ: https://help.producthunt.com/en/articles/17734646-8-launch-faq-and-myths
- Product Hunt launch guide: https://help.producthunt.com/en/articles/17734306-1-how-product-hunt-works
- Product Hunt promotion rules: https://help.producthunt.com/en/articles/17734384-5-how-to-promote-your-launch-and-what-to-avoid
- GitHub Discussions categories: https://docs.github.com/en/discussions/managing-discussions-for-your-community/managing-categories-for-discussions
- GitHub Discussions API limits: https://github.com/orgs/community/discussions/46930
- XDA forum rules: https://xdaforums.com/t/xda-developers-forum-rules.4200559
- r/FOSSdroid posting guidelines: https://fossdroid.org/reddit/posting-guidelines.html
- F-Droid forum self-promotion thread: https://forum.f-droid.org/t/how-to-handle-self-promotion-which-is-tangentially-related-to-f-droid-free-android/2787

Reddit blocks automated fetching, so subreddit rules were cross-checked via
multiple independent trackers and Reddit mirrors; verify the live sidebar
before posting. r/opensource changed its rules on 2026-10-24 and now excludes
AI-created/AI-focused projects, new solo projects and accounts younger than a
year — Peek should **not** be posted there. XDA forbids self-promotion and
AI-generated posts. Disclose AI assistance honestly everywhere.
