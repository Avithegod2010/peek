# Reddit drafts — read the venue rules first

Reddit rules were cross-checked on 2026-12-03 via several trackers because the
site blocks automated fetching. Verify the live sidebar before posting.

| Subreddit | Allowed? | Constraint |
| --- | --- | --- |
| r/droidappshowcase | **Best fit** | Max one app post per week; direct link from a reputable source; use their suggested template; state the open-source licence. |
| r/FOSSdroid | Good fit | Use `Application Release` flair for a new app you made; **must state the open-source licence** at top or bottom; automoderator checks licence and APK links. Telegram links may be treated as spam — keep them out of the post. |
| r/Android | Weekly thread only | Use Saturday APPreciation, under the developer promotion section. Direct posts are removed. |
| r/privacy | **No marketing** | Factual discussion only; "do not attempt to use this forum to advertise or market products". |
| r/opensource | **Not eligible** | Rules changed 2026-10-24: AI-created/AI-focused projects, new solo projects and young accounts are excluded. Do not post. |
| r/androidapps | **Not allowed** | Self-promotion is banned; redirected to r/droidappshowcase. |
| r/AndroidQuestions | **Not a promo venue** | Questions only, no marketing links. |

## r/droidappshowcase / r/FOSSdroid post

**Title**

```text
Peek – a quiet, account-free Android reader for public Instagram profiles (MIT)
```

**Body**

```text
Peek is an open-source (MIT) Android app I built for looking at a few public
Instagram profiles without opening Instagram or signing in.

- Add profiles locally; adding a profile does not follow anyone on Instagram.
- Guest browsing sends no cookies and needs no account.
- Cached posts, bookmarks and downloads stay readable offline.
- Optional: connect your own Instagram session to read private profiles that
  session already follows. No posting, liking or commenting.
- No analytics, ads, Peek server or Google Play Services.
- Private downloads are encrypted on device and hidden by default.

Source: https://github.com/Avithegod2010/peek
APK: the signed release is attached to the GitHub release page.

Disclosure: the project was built with AI assistance. It is a maintained app
with tests, CI and signed releases, not a one-prompt demo. It is unofficial and
not affiliated with Instagram or Meta. Instagram can change its public pages or
rate-limit guest access; Peek keeps cached content readable and shows a clear
message when that happens.

Happy to answer questions about the privacy model or the failure cases.
```

For r/FOSSdroid the licence line **must** appear at the top or bottom — it is in
the title and in the first paragraph. Remove Telegram links from the post body.

## r/Android Saturday APPreciation (short version)

```text
Peek – an MIT-licensed Android reader for public Instagram profiles. Add
profiles locally, browse without an account, keep posts and downloads readable
offline. Optional own-session sign-in for private profiles you already follow;
no posting or commenting. No analytics or ads. Built with AI assistance;
unofficial, not affiliated with Instagram/Meta.

Source and signed APK: https://github.com/Avithegod2010/peek
```

Post only inside the weekly thread, under the developer promotion section.

## Do not

- Ask for upvotes or cross-post the same text to several subreddits at once.
- Post in r/opensource, r/androidapps, r/AndroidQuestions or r/privacy as promotion.
- Use an alt account to make it look organic.
