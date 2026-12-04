# Obtainium — prepared, nothing submitted

## What is ready now (no submission needed)

Obtainium users can add Peek directly by source URL. No approval from Obtainium
or from us is required. Add this to the README and the app's Support page:

```text
Install with Obtainium: obtainium://add/https://github.com/Avithegod2010/peek
```

If the app is published from a single, stable GitHub release asset, the plain
repository URL is enough. If more than one APK is attached to a release, users
should set Obtainium's **APK filter regex** to the exact asset name so silent
updates work.

For a link that works in a browser, use Obtainium's redirect form with a URL-
encoded JSON config, from https://wiki.obtainium.imranr.dev/deep_links.

## Directory listing (`apps.obtainium.imranr.dev`) — NOT yet eligible

Criteria checked 2026-12-03
(https://raw.githubusercontent.com/ImranR98/apps.obtainium.imranr.dev/main/APP_CRITERIA.md):

- ≥35 stars on the source repository — **currently 1 star: fails**
- ≥4 months old — **repository created 2026-11-06: fails**
- Official source only, minimal config options, no stale forks — satisfied

Do not open a directory PR yet. Re-check both numbers before submitting. When
eligible, add `public/data/apps/simple/com.avi.peek.json` with keys `id`, `url`,
`author`, `name`, or file a request at
https://github.com/ImranR98/apps.obtainium.imranr.dev/issues.

## Ready-to-paste JSON for the directory (save until eligible)

```json
{
  "id": "com.avi.peek",
  "url": "https://github.com/Avithegod2010/peek",
  "author": "Avithegod2010",
  "name": "Peek"
}
```

## Release hygiene for Obtainium

- Tag every release (`v1.8.0`) and attach exactly one production APK to it.
- Keep the signing certificate identical across releases, or Android will
  refuse in-place updates.
- Advise users to pin the expected signing certificate in Obtainium (supported
  from v1.6.16). The fingerprint is recorded in `docs/FDROID.md`.
- `SHA256SUMS.txt` is published for manual verification and F-Droid
  reproducibility. **No official source says Obtainium consumes it** — do not
  claim that it does.
