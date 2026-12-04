# Test matrix

Device pass 2026-12-03 (SM-S942B / API 37): instrumented suite **18/18** on a
clean `--no-build-cache` rebuild; force-stop and `FLAG_SECURE` A/B passed; the
debug vc7 → vc10 upgrade kept data. Live-network, biometric and backup checks
were blocked by the active VPN, the missing fingerprint touch and the absent
signed 1.7.0 build. Evidence: `verification/2026-12-03/manual/RESULTS.md`.

Columns: **JVM** = `./gradlew testDebugUnitTest`; **device** =
`connectedDebugAndroidTest`; **manual** = `docs/development/USER_ACTIONS.md`;
**CI** = what the GitHub workflows enforce. A named class exists in the repo; a
dash means there is no automated test for that claim yet.

## Backup and restore

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| v3 container round-trip across chunk boundaries | `StreamingAeadTest`, `PrivateBackupContainerTest` | — | — | yes |
| v2 container round-trip | `BackupCryptoTest` | — | — | yes |
| Wrong passphrase fails closed, imports nothing | `PrivateBackupContainerTest`, `BackupCryptoTest` | — | #8 | yes |
| Truncated container detected | `StreamingAeadTest`, `BackupCryptoTest`, `PrivateBackupContainerTest` | — | #8 | yes |
| Tampered/bit-flipped byte detected | `StreamingAeadTest`, `BackupCryptoTest` | — | — | yes |
| Chunk reorder / flag flip / trailing data detected | `StreamingAeadTest` | — | — | yes |
| v2 backup imports where its files still decrypt | `PrivateBackupContainerTest` | — | #7 | yes |
| v2 backup reports unrestorable files on another key | `PrivateBackupContainerTest` | — | #7 | yes |
| Restore re-seals with the destination key | `PrivateBackupContainerTest` | — | #7 | yes |
| A post's row is written only after its files are sealed | `PrivateBackupContainerTest` | — | #8 | yes |
| Restore refuses entries outside the media directory | `PrivateBackupContainerTest` | — | — | yes |
| Absolute entry path rejected | `PrivateBackupContainerTest` | — | — | yes |
| Manifest/entry hash mismatch rejected | `PrivateBackupContainerTest` | — | — | yes |
| Entry-count / size / free-space bounds | code review only | — | — | — |
| Export requires a one-shot post-biometric authorization grant | `PrivateBackupContainerTest` | — | #3 | yes |

## Vault

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| Seal/open round-trip with a test key | `VaultStoreRobolectricTest` | — | #3 | yes |
| Sealed copy survives opening and a cache wipe | `VaultStoreRobolectricTest` | — | #4 | yes |
| Failed seal leaves every plaintext file intact | `VaultStoreRobolectricTest` | — | — | yes |
| Playback cache is under `cacheDir`, not `filesDir` | `VaultStoreRobolectricTest` | — | #4 | yes |
| Wrong key cannot open and writes no plaintext | `VaultStoreRobolectricTest` | — | — | yes |
| `copySealedTo` streams the exact original bytes | `VaultStoreRobolectricTest` | — | — | yes |
| Purge removes sealed and playback copies | `VaultStoreRobolectricTest` | — | — | yes |
| Playback cache wiped on lock and cold start | repository wiring, not unit-tested | force-stop pass 2026-12-03 (empty vault) | #4 | — |
| Biometric invalidation produces a clear error | — | `SecurityInstrumentedTest` | #9 | compile |
| Force-stop leaves no playback plaintext | — | pass 2026-12-03 with an empty vault; populated vault blocked on biometric | #4 | — |

## Imports and file handling

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| Zip-slip / `..` entry rejected | `PrivateBackupContainerTest` | — | — | yes |
| Absolute path entry rejected | `PrivateBackupContainerTest` | — | — | yes |
| Duplicate / unexpected entry rejected | `PrivateBackupContainerTest` (mismatch cases) | — | — | yes |
| Oversized entry rejected before unbounded allocation | bounded copy in code; not unit-tested at the limit | — | — | — |
| Malformed / unknown-app JSON rejected | `BackupCryptoTest`, `SsrParserEdgeCaseTest` | — | — | yes |
| Legacy plaintext metadata backup imports | `BackupCryptoTest` (crypto path) | — | — | yes |
| Archive HTML escaping | — | — | — | — |
| Non-private import bounded to 16 MB | code only | — | — | — |

## Account and session

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| Fresh client carries no cookies | `SessionIsolationTest` | — | — | yes |
| Restored cookies load; sign-out clears them | `SessionIsolationTest` | — | #2 | yes |
| Cookies are scoped to Instagram, never the CDN | `SessionIsolationTest` | — | — | yes |
| Blank cookies ignored | `SessionIsolationTest` | — | — | yes |
| Login redirects only to Instagram/Facebook/Messenger | `InstagramLoginPolicyTest` | — | #2 | yes |
| Lookalike hosts rejected | `InstagramLoginPolicyTest` | — | — | yes |
| Non-web schemes dropped | `InstagramLoginPolicyTest` | — | #2 | yes |
| WebView cookie jar cleared after capture | activity code; not unit-tested | — | #2 | — |
| Expired session gives an actionable message | — | — | #2 | — |
| No cookie values in logs/diagnostics | grep + code review | — | — | — |

## Parser and network

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| Committed page fixtures still parse | `SsrFixtureTest` | — | — | yes |
| Unexpected upstream shape is reported, not crashed | `SsrFixtureTest`, `SsrParserEdgeCaseTest` | — | — | yes |
| 429/503 use `Retry-After` (seconds and HTTP date) | `RetryPolicyTest` | — | — | yes |
| Long pauses are not retried inline | `RetryPolicyTest` | — | — | yes |
| Network / not-found / login / rate-limit are distinct | `RetryPolicyTest`, `SsrParserEdgeCaseTest` | — | #1 | yes |
| Host allowlist blocks lookalikes and cleartext | `AllowlistInterceptorTest` | — | — | yes |
| Request budget stops runaway pagination | `RequestBudgetTest` | — | — | yes |
| Offline library still opens with no network | — | — | #5 | — |
| Sync failure does not clear cached content | — | — | #5 | — |

## Data and queue

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| Pending downloads survive a new store instance | `PendingDownloadsTest` | — | #6 | yes |
| Pending codes dedupe, remove and clear | `PendingDownloadsTest` | — | #6 | yes |
| Room migrations 1→6 | `MigrationJvmTest` | `MigrationInstrumentedTest` | #10 | yes |
| Visibility policy for private rows | `VisibilityPolicyTest` | `RepositoryVisibilityInstrumentedTest` | #3 | yes |
| Private media never enters the public gallery | `VisibilityPolicyTest`, repository gate | — | — | yes |
| App lock re-arms when Peek leaves the screen | `AppLockStateTest` | — | #3 | yes |

## Updates and support

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| Version comparison is numeric and malformed tags never look newer | `UpdateLogicTest` | — | — | yes |
| Checksum parser selects the APK's own hash and rejects malformed lines | `UpdateLogicTest` | — | — | yes |
| Update requests are HTTPS and GitHub-hosted only | `UpdateLogicTest` | — | — | yes |
| APK checksum, package name, versionCode and signing certificate are verified before install | code review + `UpdateClient` | — | install on a published release | — |
| Debug builds never self-update | controller guard | — | — | — |
| Automatic check is once a day and can be disabled | settings + controller | — | Settings switch | — |
| Support page opens Telegram/GitHub links and shares | — | — | tap each row | — |

## UI and accessibility

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| 48dp icon targets | `IconTouchTargetJvmTest` | — | — | yes |
| Post action row wraps instead of collapsing | — | checked 2026-12-03 | — | — |
| Carousel arrows and dots navigate a multi-image post | — | — | open a carousel | — |
| Download ring survives the download finishing mid-frame | — | crash log 2026-12-03; fixed | retry a download | — |
| Request timeline keys stay unique within a millisecond | — | crash log 2026-12-03; fixed | open Security center | — |
| First-use guide explains guest mode, local follows, offline, failures and private data | — | — | onboarding on a fresh install | — |
| Settings → Revisit guide replays onboarding without deleting data | `SettingsViewModel.revisitGuide()` only sets `onboarded=false` | — | tap the row and check library counts | — |
| TalkBack labels on the guide, Avatar, support and update surfaces | `AccessibilitySemanticsTest` (compiles) | not run | TalkBack pass | — |
| 72 new localised keys present in all six locales | resource-key check by the implementation pass; no automated CI gate | — | native review | — |
| Shared composables match goldens | `ScreenshotBaselineTest` (CI only) | — | — | yes |
| `FLAG_SECURE` on private screens | — | `ComponentUiTest` + A/B pass 2026-12-03 | #3 | compile |
| Clipboard clears after 60s | — | — | — | — |

## Performance

| Measurement | Where | Fabricated? |
| --- | --- | --- |
| APK size, build time | local + CI artifact | no; recorded only from a produced artifact |
| JVM suite wall time | local Gradle run | no |
| Cold/warm start, first feed paint | Macrobenchmark on hardware | not run in this phase |
| 10k-row profile query plan | `LargeProfileStressInstrumentedTest` | no |
| Encryption throughput | not benchmarked; no claim made | — |
