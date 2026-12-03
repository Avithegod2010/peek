package com.avi.peek.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.IntentCompat
import com.avi.peek.di.ServiceLocator
import java.io.File

/**
 * Hands a verified APK to Android's package installer. The system still shows
 * its own confirmation screen; nothing is installed silently.
 */
class UpdateInstaller(private val context: Context) {

    fun canInstall(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun openPermissionSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun install(apk: File): Boolean {
        if (!canInstall() || !apk.isFile) return false
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(
            PackageInstaller.SessionParams.MODE_FULL_INSTALL,
        ).apply {
            setAppPackageName(context.packageName)
            setSize(apk.length())
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            session.openWrite("peek-update.apk", 0, apk.length()).use { output ->
                apk.inputStream().use { input -> input.copyTo(output) }
                session.fsync(output)
            }
            val callback = Intent(context, UpdateInstallReceiver::class.java)
                .putExtra(UpdateInstallReceiver.EXTRA_SESSION_ID, sessionId)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE
                } else {
                    0
                }
            val pending = PendingIntent.getBroadcast(context, sessionId, callback, flags)
            session.commit(pending.intentSender)
        }
        return true
    }
}

/**
 * Receives the package installer's status. A successful install restarts the
 * app; a failure leaves the current version running and reports the reason.
 */
class UpdateInstallReceiver : BroadcastReceiver() {
    @android.annotation.SuppressLint("UnsafeIntentLaunch")
    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = IntentCompat.getParcelableExtra(
                    intent,
                    Intent.EXTRA_INTENT,
                    Intent::class.java,
                ) ?: return
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(confirm) }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            else -> {
                val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                    .orEmpty()
                runCatching {
                    ServiceLocator.updateController.onInstallFailed(
                        if (message.isBlank()) "The update could not be installed." else message,
                    )
                }
                if (status == PackageInstaller.STATUS_FAILURE_ABORTED) {
                    runCatching { SessionCleanup.cancel(context, intent) }
                }
            }
        }
    }

    companion object {
        const val EXTRA_SESSION_ID = "peek_update_session"
    }
}

private object SessionCleanup {
    fun cancel(context: Context, intent: Intent) {
        val id = intent.getIntExtra(UpdateInstallReceiver.EXTRA_SESSION_ID, -1)
        if (id >= 0) context.packageManager.packageInstaller.abandonSession(id)
    }
}
