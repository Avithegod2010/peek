package com.avi.peek.data.repo

/**
 * Short-lived authorisation for a vault backup operation.
 *
 * The app cannot rely on [com.avi.peek.util.PrivateAccess] here: launching the
 * system file picker backgrounds Peek, and `PeekProcessObserver` re-locks
 * private content on background by design. The biometric prompt that the user
 * just passed is the real authorisation, so the UI grants this marker after a
 * successful unlock, and the backup consumes it once when it starts.
 *
 * It is process-only, expires after ten minutes, and is never persisted.
 */
object BackupAccess {
    private const val TTL_MILLIS = 10 * 60 * 1000L

    @Volatile
    private var grantedAt = 0L

    fun grant() {
        grantedAt = System.currentTimeMillis()
    }

    /** Consumes the grant: one biometric pass authorises one backup operation. */
    fun consume(): Boolean {
        val granted = isGranted()
        grantedAt = 0L
        return granted
    }

    fun isGranted(): Boolean {
        val at = grantedAt
        return at > 0L && System.currentTimeMillis() - at <= TTL_MILLIS
    }

    fun revoke() {
        grantedAt = 0L
    }
}
