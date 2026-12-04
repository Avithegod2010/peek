# GitHub Discussions — prepare-only setup notes

**Status: no repository settings were changed by the agent.** This file is a
checklist for the owner to run in the GitHub UI. Nothing here has been enabled,
created, published or announced.

Why this is manual: GitHub's APIs can read discussion categories but **cannot
create them**. Enabling Discussions and creating categories must be done by a
person with maintainer access in the repository settings. Even with a token,
there is no API call that performs this setup.

## 1. Enable Discussions (owner, in GitHub UI)

1. Open `https://github.com/AviTheGod2010/peek/settings`.
2. Under **General → Features**, tick **Discussions**.
3. Save the change. Navigation then shows a **Discussions** tab.

## 2. Create four categories (owner, in GitHub UI)

Open the **Discussions** tab → **Categories** → **New category**. Use these
names and suggested settings:

| Category | Category format | Description |
| --- | --- | --- |
| `Announcements` | Announcements | Release news and important project updates. Maintainers only. |
| `Q&A` | Q & A | Questions about installing, building or using Peek. Mark the accepted answer. |
| `Ideas` | Ideas | Feature suggestions and votes; not a support channel. |
| `General` | General | Everything else about the project, within the code of conduct. |

`Ideas` is the category for the feature-request form's Discussion link; the
issue form remains the place for structured requests.

## 3. Suggested category options

- **Announcements:** only maintainers can start new discussions.
- **Q&A:** enable "Mark answers as accepted"; allow everyone to post.
- **Ideas:** allow everyone; enable upvotes if desired.
- **General:** allow everyone; keep the code of conduct linked in the welcome
  post.

## 4. Verify after setup

- The Discussions tab is visible and all four categories appear.
- `.github/ISSUE_TEMPLATE/config.yml` links to Discussions, the security policy
  and the Telegram group (<https://t.me/avithegod_github>). Blank issues are
  disabled, so those links are the path for questions.
- A short welcome post points to `README.md`, `docs/SECURITY.md`,
  `PRIVACY.md`, `CONTRIBUTING.md` and `CODE_OF_CONDUCT.md`.
- Nobody posts cookies, passwords, session tokens, backup passphrases, signing
  keys or private media. Security vulnerabilities go to the private advisory
  form, never to Discussions.

## Still out of scope

No website or site folder was created; the owner supplies the website. No tag,
merge, GitHub release, store/directory submission, announcement or other
repository setting is part of this preparation.
