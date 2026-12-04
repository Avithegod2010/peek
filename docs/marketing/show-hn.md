# Show HN draft — post after the signed release exists

Rules: https://news.ycombinator.com/showhn.html. Key points: the thing must be
tryable now, no sign-up barrier, title starts with "Show HN", the author must be
around to answer comments, and asking friends to upvote is explicitly not OK.

**Title**

```text
Show HN: Peek – an account-free Android reader for public Instagram profiles
```

**Submission URL**

```text
https://github.com/Avithegod2010/peek
```

The GitHub README has a direct APK download and screenshots, so people can try
the app without an account or a build step. That matters for Show HN.

**Body**

```text
I built Peek because I wanted to look at a handful of public Instagram profiles
without opening the Instagram app or signing in.

It is an Android reader: you add profiles locally, browse a quiet home feed,
search by name, and keep posts, bookmarks and downloads readable offline. Guest
browsing needs no account and sends no cookies. Following stays on the device —
adding a profile does not follow anyone on Instagram. If you want to read a
private account you already follow, you can optionally connect your own
Instagram web session; Peek never posts, likes or comments.

The part I cared most about is what happens when things fail. Instagram can
change its public pages or rate-limit guest access, so Peek keeps a local cache
and shows a clear message instead of a login wall. Cached content still opens
offline. Private downloads are encrypted with a Keystore key, copied to a
short-lived cache only for playback, and never go to the public gallery by
default.

APK, source, screenshots and the security model are on GitHub:
https://github.com/Avithegod2010/peek

Full disclosure: the project was built with AI assistance. It is a maintained
open-source app with tests, CI and signed releases, not a one-prompt demo. It is
unofficial and not affiliated with Instagram or Meta.

I would like feedback on the first-run explanation and on what breaks when
Instagram changes its page shape.
```

**Do not**: ask for upvotes, post a "version 1.8.0 is out" style thread (minor
updates are off-topic for Show HN), or disappear after posting.
