# IzzyOnDroid — ask before applying, nothing submitted

Current policy: https://izzyondroid.org/docs/general/AppInclusionPolicy/
Submission issue tracker: https://codeberg.org/IzzyOnDroid/repodata/issues

## Two policy questions must be asked first

1. The policy says apps "for Facebook, WhatsApp & Co" will not be accepted,
   while IzzyOnDroid already lists Instagram-capable tools carrying NonFreeNet.
   Is a dedicated public-Instagram reader acceptable?
2. The policy rejects **vibe-coded apps** and LLM front-ends. Peek was built
   with AI assistance. The honest position is that it is a maintained, tested
   open-source project with a real release history and CI, not a one-prompt
   wrapper — but only the maintainers can decide. Do not hide AI assistance.

Open an inclusion issue stating both facts plainly and ask whether to proceed.
If the answer is no, stop; do not submit.

## Eligibility notes (for the issue)

| Requirement | Peek |
| --- | --- |
| FOSS licence, source accessible | MIT, GitHub |
| Fastlane metadata | present in `fastlane/metadata/android/en-US/` |
| Release-signed, non-debuggable APK on a tagged GitHub release | planned for `v1.8.0` |
| No cleartext traffic | `android:usesCleartextTraffic="false"`; host allowlist |
| No ATS elements (privacy/security app) | no ads, analytics or trackers |
| Anti-features | declare NonFreeNet; ask about TetheredNet/Tracking |
| Reproducible build | not required for acceptance; attempt it for the signature shield |
| APK size | debug 23.87 MB, release 3.47 MB — under the ~30 MB guidance |

## Ready-to-paste issue body

```text
Inclusion request: com.avi.peek (Peek)

Repository: https://github.com/Avithegod2010/peek
Latest tagged release: v1.8.0 (APK attached to the GitHub release)

What it does: a quiet Android reader for public Instagram profiles that the
user adds locally. Guest browsing needs no account. Cached posts, bookmarks
and downloads work offline. An optional sign-in with the user's own Instagram
session only reads private profiles that session already follows. No posting,
liking or commenting. No analytics, ads, trackers, Firebase, GMS or Peek server.

Two policy questions before I file a full inclusion request:

1. Your policy says apps for Facebook, WhatsApp & Co are not accepted, but the
   repository contains Instagram-capable tools under NonFreeNet. Would this
   public-profile reader be acceptable, with NonFreeNet disclosed?
2. Your policy rejects vibe-coded apps. This project was built with AI
   assistance, but has a maintained source tree, 129 JVM tests, CI gates,
   signed releases and a documented security model rather than being a
   one-prompt wrapper. Is that still disqualifying?

If both are acceptable, I will prepare the full inclusion issue with Fastlane
metadata and the signed APK. Nothing has been submitted elsewhere yet.
```

## If accepted later

- File the full request at the Codeberg tracker, with anti-features in the
  locale-keyed YAML form (`NonFreeNet: en-US: ...`).
- Tag the release; IzzyOnDroid requires APKs on tagged releases for
  reproducible-build verification.
- Do not enable any tracking or ad dependency to gain acceptance.

Status: **not submitted**.
