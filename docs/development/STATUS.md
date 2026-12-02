# Development status

Last updated: 2026-12-02

| Item | State |
| --- | --- |
| Version | `1.7.0` in development (`versionName` 1.7.0, `versionCode` 10) |
| Branch | `release/v1.7.0` (one reviewable phase per commit) |
| Base | `main` after PR #19/#20 and the duplicate-workflow cleanup |
| Published release | `v1.6.0` (signed, versionCode 9) |
| Phone verification | none in this phase yet; see `USER_ACTIONS.md` |
| CI | unit tests + debug build + lint + goldens + secret scan |

## State of the tree

- 56 JVM tests at the start of this phase (5 screenshot goldens skip off-CI).
- Instrumented suite last green 18/18 on SM-S942B / API 37 (2026-11-16).
- `main` is protected: required check `Gitleaks`, so changes land through a PR.

## Phase log

| Date | Change | State |
| --- | --- | --- |
| 2026-12-02 | Merged PR #19 (dead code) and #20 (security audit) | completed |
| 2026-12-02 | Removed the superseded `security.yml` (PR #26) | completed |
| 2026-12-02 | Tracker documents created | completed |

## Known environment facts

- One Gradle build at a time (8 GB machine). Use `--rerun`, never
  `--rerun-tasks`.
- `JAVA_HOME=E:/Dev/jdk/jdk-17.0.20+8`.
- Local `lintDebug` aborts on a git-ignored `local.properties` false positive;
  CI is the lint authority.
- New dependencies require regenerated verification metadata via
  `gh workflow run security-metadata.yml --ref <branch>` (cold runner).
- Robolectric runs at SDK 34; device behaviour remains device-only.
- Phone adb serial `adb-RZGL3039AAA-…`; ask before using it.

## Carry-over from v1.6.0

- Five-locale translations are machine-authored, not natively reviewed.
- ~193 hardcoded `Text("…")` calls outside the translated surfaces.
- Instrumented suite green but the destructive/private flows are still
  device-only.
