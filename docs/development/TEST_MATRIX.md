# Test matrix

Columns: **JVM** = `./gradlew testDebugUnitTest`; **device** =
`connectedDebugAndroidTest`; **manual** = `USER_ACTIONS.md`; **CI** = what the
GitHub workflows enforce.

## Backup and restore

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| v3 container round-trip (metadata + media) | `PrivateBackupContainerTest` | — | — | yes |
| Wrong passphrase fails closed, imports nothing | `PrivateBackupContainerTest` | — | #8 | yes |
| Truncated container detected | `PrivateBackupContainerTest` | — | #8 | yes |
| Tampered/bit-flipped chunk detected | `PrivateBackupContainerTest` | — | — | yes |
| Chunk reorder/replay detected | `PrivateBackupContainerTest` | — | — | yes |
| v2 backup imports on the same device | `PrivateBackupV2Test` | — | #7 | yes |
| v2 backup reports unrestorable files on another key | `PrivateBackupV2Test` | — | #7 | yes |
| Restore re-seals with the destination key | `VaultStoreRobolectricTest` | — | #7 | yes |
| Restore is atomic (failure leaves staging only) | `PrivateBackupContainerTest` | — | #8 | yes |
| Restore refuses entries outside the destination | `PrivateBackupImportTest` | — | — | yes |
| Entry-count / size / free-space bounds | `PrivateBackupImportTest` | — | — | yes |
| Export requires unlocked private access | `PrivateBackupContainerTest` | — | #3 | yes |

## Vault

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| Seal/open round-trip with a test key | `VaultStoreRobolectricTest` | — | #3 | yes |
| Failed seal never deletes the only plaintext copy | `VaultStoreRobolectricTest` | — | — | yes |
| Playback cache is wiped on lock and on start | `PrivatePlaybackCacheTest` | — | #4 | yes |
| Plaintext is not written under `filesDir/downloads` | `VaultStoreRobolectricTest` | — | #4 | yes |
| Biometric invalidation produces a clear error | — | `SecurityInstrumentedTest` | #9 | compile |
| Force-stop leaves no plaintext playback file | — | — | #4 | — |

## Imports and file handling

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| Zip-slip / `..` entry rejected | `PrivateBackupImportTest` | — | — | yes |
| Absolute path entry rejected | `PrivateBackupImportTest` | — | — | yes |
| Oversized entry rejected before allocation | `PrivateBackupImportTest` | — | — | yes |
| Malformed JSON / unknown app rejected | `BackupCryptoTest` | — | — | yes |
| Legacy plaintext backup imports normally | `BackupCryptoTest` | — | — | yes |
| Archive export escapes HTML | `BackupManagerTest` | — | — | yes |

## Account and session

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| Session cookie never appears in logs/diagnostics | `SessionIsolationTest` | — | — | yes |
| Sign-out clears cookies from the HTTP jar | `SessionIsolationTest` | — | #2 | yes |
| Guest and authenticated jars are separate objects | `SessionIsolationTest` | — | #2 | yes |
| WebView cookie jar is cleared after capture | `InstagramLoginPolicyTest` | — | #2 | yes |
| Login redirects only to instagram/facebook hosts | `InstagramLoginPolicyTest` | — | #2 | yes |
| Expired session gives an actionable message | `AccountManagerTest` | — | #2 | yes |

## Parser and network

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| Saved page fixtures still parse | `SsrFixtureTest` | — | — | yes |
| Unexpected upstream shape is reported, not crashed | `SsrFixtureTest` | — | — | yes |
| 429 uses `Retry-After` when present | `RetryAfterTest` | — | — | yes |
| Network / not-found / login / rate-limit are distinct | `GuestErrorTest` | — | #1 | yes |
| Offline library still opens with no network | — | — | #5 | — |
| Request budget stops runaway pagination | `RequestBudgetTest` | — | — | yes |
| Sync failure does not clear cached content | `RepositoryOfflineTest` | — | #5 | yes |

## Data and queue

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| Pending downloads survive process death | `PendingDownloadsTest` | — | #6 | yes |
| Queue restore skips block reasons | `PendingDownloadsTest` | — | #6 | yes |
| Room migrations 1→6 | `MigrationJvmTest` | `MigrationInstrumentedTest` | #10 | yes |
| Visibility policy for private rows | `VisibilityPolicyTest` | `RepositoryVisibilityInstrumentedTest` | #3 | yes |
| Private media never enters the public gallery | `VisibilityPolicyTest` | — | — | yes |

## UI and accessibility

| Guarantee | JVM | Device | Manual | CI |
| --- | --- | --- | --- | --- |
| 48dp icon targets | `IconTouchTargetJvmTest` | — | — | yes |
| Shared composables match goldens | `ScreenshotBaselineTest` (CI only) | — | — | yes |
| `FLAG_SECURE` on private screens | — | `ComponentUiTest` | #3 | compile |
| Clipboard clears after 60s | — | — | — | — |

## Performance

| Measurement | Where | Fabricated? |
| --- | --- | --- |
| APK size, build time | local + CI artifact | no |
| Cold/warm start, first feed paint | Macrobenchmark on hardware | not yet run |
| 10k-row profile query plan | `LargeProfileStressInstrumentedTest` | no |
| Encryption throughput | `StreamingAeadBenchTest` (JVM, informational) | no |
