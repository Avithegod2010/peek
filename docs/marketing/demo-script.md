# Demonstration script and screenshot plan

Nothing here has been recorded. Anish must capture the real-device footage and
approve every frame before it is used in the README, Fastlane, Product Hunt or
social posts.

## Rules for the recording

- Use a **disposable install** and public profiles only. No account sign-in,
  no private vault, no real personal follows.
- Prefer synthetic/owned content. The current `docs/screenshots/*.png` show
  public Instagram content belonging to third parties; they need owner sign-off
  or replacement before publication.
- Hide status-bar personal data, notifications and any account identifiers.
- Record at 1080×2400 or higher, portrait, with system navigation visible.
- No music or stock footage; no captions that claim numbers or endorsements.
- Keep it short. Show the app doing real things, not an animated sales pitch.

## 45-second script

| Time | Action | Voiceover / on-screen caption |
| --- | --- | --- |
| 0–5s | Cold launch, splash, home screen | "Peek is a quiet reader for public Instagram profiles." |
| 5–12s | First-run screen, tap "Just have a look around" | "No account needed. Skip the guide and just look around." |
| 12–20s | Add a public profile by handle; show local follow | "Following is local — nothing is sent to Instagram." |
| 20–28s | Open profile, grid, post, carousel arrows | "Browse posts and reels. Arrows work when edge swipes don't." |
| 28–35s | Save offline, open a cached post, toggle airplane mode, reopen | "Cached posts stay readable offline." |
| 35–41s | Settings → Community & support | "Updates verify the APK before Android installs it." |
| 41–45s | Library screen | "Everything stays on the device." |

If a private-vault segment is ever recorded, use a synthetic install and never
show the biometric prompt, a passphrase, or any real private media.

## Screenshot plan (owner capture)

Required for Fastlane (`fastlane/metadata/android/en-US/images/phoneScreenshots/`):

1. Home — a small circle of public profiles.
2. Profile — header, grid, "new since last visit" if visible.
3. Search — name search with a generic query.
4. Post viewer — a public post with caption and action row.
5. Library — saved posts / downloads overview.

Optional for the extended README gallery:

6. Explore / starter pack.
7. Reels viewer.
8. Settings → Community & support.
9. Security center (no cookie values visible).
10. Tablet two-pane profile (if a tablet/foldable is available).

## Acceptance checks before publishing an image

- [ ] Owner approves the content and confirms it can be redistributed.
- [ ] No third-party private data, session tokens, passphrases or file paths.
- [ ] No fake counts, testimonials or badges.
- [ ] Text is legible at 320 px wide thumbnail size.
- [ ] Dark and light variants reviewed where the surface supports both.

## Current status

No new screenshots or video were captured in this phase. The Fastlane directory
contains **copies of existing** `docs/screenshots/` images, flagged in
`fastlane/METADATA_REVIEW.md` as needing owner approval.
