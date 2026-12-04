# Duplicate-listing check (2026-12-03)

Checked before preparing any submission. Absence under this exact package or
name is not proof that nothing is listed under another name.

| Platform | Check | Result |
| --- | --- | --- |
| F-Droid main | `https://f-droid.org/packages/com.avi.peek/` and the corresponding metadata file in fdroiddata | 404 — not listed. Control check: known Instagram-related apps were present, so the check is meaningful. |
| IzzyOnDroid | `https://apt.izzysoft.de/fdroid/index/apk/com.avi.peek` and its repodata metadata file | 404 in Izzy's own repo. Third-party repos indexed by its site were not exhaustively checked. |
| OpenAPK | site search for `peek` | No Peek by this developer; only an unrelated result. Not conclusive under another name. |
| AlternativeTo | site search for `peek` | Unrelated Peek apps only; none matching this product or developer. Not conclusive under another name. |
| GitHub | repository search for `peek` + Instagram | A different, unrelated open-source `peek` link viewer exists (RtiM0/peek). This is a branding collision, not a duplicate listing of this app. |

Conclusion: no duplicate listing of `com.avi.peek` was found. Re-run these
checks on the day of submission. If a listing appears in the meantime, prefer
updating it over creating a second entry.
