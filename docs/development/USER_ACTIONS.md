# Things only Anish can do

Updated: 2026-12-02. Nothing here blocks the code work; each item gates a claim,
not a commit. Do not uninstall the only copy of your data for any of these.

## Outstanding right now

The automated gates and the instrumented suite pass; the 2026-12-03 device pass
verified force-stop, `FLAG_SECURE`, the upgrade proxy and the download failure
path. These are the remaining blockers, in order:

1. **Turn off (or allow through) the DuckDuckGo VPN on the phone.** It is active
   on `tun1` and Instagram fails through it: the login page times out and media
   returns 403, while the same URLs work from a PC. This blocks live browsing,
   downloads, sign-in, reels and highlights.
2. **Fingerprint touch for the vault.** The BiometricPrompt appears correctly;
   complete it, wait the 2-minute auto-lock and confirm it asks again.
3. **Sign in on an account you control** (optional) and verify sign-out clears
   the session and re-locks private surfaces.
4. **Create a private download and a vault backup** (needs 2), then run the
   export → second-install restore, wrong-passphrase and corrupted-file tests.
5. **Remove/add one fingerprint** with a populated vault to confirm the
   invalidation message.
6. **Signed 1.6.0 → 1.7.0 upgrade** on a spare install. Only the debug
   vc7 → vc10 proxy could run here.
7. **Self-update** can only be exercised on a signed build: debug builds hide
   the check row and the package id differs. After 1.7.0 is published, install
   it and use Settings → Community & support → Check for updates (or wait for
   the daily check).

Do not uninstall the only copy of your data for any of these; use the debug
install (`com.avi.peek.debug`) or a spare device. The detailed steps are below.

## Planned manual tests (from the v1.7.0 brief)

Each test should run on a **disposable install** where it is destructive.
`debug` and `release` have different application ids (`com.avi.peek.debug` /
`com.avi.peek`), so both can be installed side by side.

### 1. Public browsing without signing in

1. Fresh install, skip the optional sign-in.
2. Open a public profile, a post, a reel and a highlight; pull to refresh.
3. Expected: content appears; no login wall unless Instagram enforces one.
4. Report: screenshots of a profile and a post, and whether any request asked
   for a login.

### 2. Optional sign-in on an account you control

1. Settings → Account → Sign in; complete the WebView flow.
2. Expected: back in Peek, the account shows as connected with a username.
3. Then sign out. Expected: account shows disconnected, private surfaces lock,
   and reopening the app does not restore the session.
4. Report: whether the WebView returned to Peek by itself, and the state after
   sign-out. Never send cookies, passwords or the URL with tokens.

### 3. Vault unlock and automatic lock

1. Download a post from a private profile with the vault enabled.
2. Open the vault, authenticate with biometrics, then wait for the auto-lock
   timer (2 minutes by default).
3. Expected: private content hides again; reopening asks for biometrics.
4. Report: whether the prompt appeared again, and whether any private image
   stayed visible after the timer.

### 4. Force-stop and reopen

1. Unlock the vault so a private video is open.
2. Force-stop Peek from Android settings, then reopen.
3. Expected: the vault is sealed, private media is locked, and no decrypted
   copy remains in app storage.
4. Report: what the vault screen shows, and whether the video still plays
   without unlocking.

### 5. Offline playback

1. Download a public post with an image and a video.
2. Turn on airplane mode, force-stop, reopen.
3. Expected: the downloaded post opens from disk and the video plays.
4. Report: image and video separately, with a screenshot of any error.

### 6. Network loss during a download

1. Start a multi-slide download, then disable Wi-Fi/mobile data mid-way.
2. Expected: the task fails with a network message, no half-written post is
   marked downloaded, and retry works when the network returns.
3. Report: the queue state after the failure and after retry.

### 7. Backup restore on a separate test installation

1. On install A: vault → Export, choose a strong passphrase, save the file.
2. Copy the file to install B (debug or a spare device) and use
   Vault → Import with the same passphrase.
3. Expected: install B shows the posts, media opens after biometric unlock, and
   the backup file is unchanged.
4. Report: counts shown before/after, and whether every restored item opens.
   Keep the backup file: it is the important copy.

### 8. Wrong passphrase and corrupted backup

1. Import the same backup with a wrong passphrase.
2. Expected: a clear error, nothing imported, existing vault untouched.
3. Truncate a copy of the file (e.g. cut 10%) and import it.
4. Expected: a "damaged" error, nothing imported.
5. Report: the exact messages and that the vault still opens afterwards.

### 9. Device credential and biometrics

1. Enroll a new fingerprint (or remove one) with a vault already populated.
2. Expected: Peek explains the key was invalidated and offers to re-seal/purge,
   without silently losing media rows.
3. Report: the message shown and whether the old vault entries still list.

### 10. Upgrade from the signed 1.6.0 without data loss

1. Install the signed 1.6.0, add follows, saves, a download and a private
   download.
2. Install 1.7.0 over it (same signing key).
3. Expected: everything is still there; Room schema unchanged; private media
   still opens.
4. Report: counts before/after and one private item opening.

## How to report

Screenshots, the on-screen message, and the phone model/Android version.
Never send session cookies, passwords, signing keys or the backup passphrase.
