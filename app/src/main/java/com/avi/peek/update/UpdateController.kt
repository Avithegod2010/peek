package com.avi.peek.update

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat
import com.avi.peek.BuildConfig
import com.avi.peek.data.local.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

/**
 * Owns the update check and the install hand-off.
 *
 * Automatic checks are throttled to once a day and can be turned off in
 * Settings. Debug builds never self-update: their package id is different and
 * the release APK is not signed for them.
 */
class UpdateController(
    private val context: Context,
    private val settings: SettingsStore,
    private val scope: CoroutineScope,
    private val client: UpdateClient = UpdateClient(context),
    private val installer: UpdateInstaller = UpdateInstaller(context),
) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()
    private val checkLock = Mutex()

    val supported: Boolean get() = !BuildConfig.DEBUG

    suspend fun checkIfDue() {
        if (!supported) return
        val current = settings.settings.first()
        if (!current.autoUpdateCheck) return
        if (System.currentTimeMillis() - current.lastUpdateCheckAt < CHECK_INTERVAL_MILLIS) return
        check(manual = false)
    }

    fun check(manual: Boolean = true) {
        if (!supported) {
            if (manual) _state.value = UpdateState.Error("Updates are disabled in debug builds.")
            return
        }
        if (!checkLock.tryLock()) return
        scope.launch {
            try {
                _state.value = UpdateState.Checking
                val info = client.check(BuildConfig.VERSION_NAME)
                _state.value = when {
                    info != null -> UpdateState.Available(info)
                    manual -> UpdateState.UpToDate
                    else -> UpdateState.Idle
                }
                runCatching { settings.setLastUpdateCheckAt(System.currentTimeMillis()) }
            } catch (e: Exception) {
                // An automatic check must not interrupt startup with a dialog;
                // only an explicit check reports its failure.
                _state.value = if (manual) {
                    UpdateState.Error(
                        e.message?.takeIf { it.isNotBlank() } ?: "Could not check for updates.",
                    )
                } else {
                    UpdateState.Idle
                }
            } finally {
                checkLock.unlock()
            }
        }
    }

    fun downloadAndInstall() {
        val info = when (val state = _state.value) {
            is UpdateState.Available -> state.info
            is UpdateState.NeedsPermission -> state.info
            else -> return
        }
        if (!installer.canInstall()) {
            _state.value = UpdateState.NeedsPermission(info)
            installer.openPermissionSettings()
            return
        }
        scope.launch {
            _state.value = UpdateState.Downloading(0f)
            try {
                val release = client.download(
                    info = info,
                    currentVersionCode = PackageInfoCompat.getLongVersionCode(
                        context.packageManager.getPackageInfo(context.packageName, 0),
                    ),
                ) { fraction ->
                    _state.value = UpdateState.Downloading(fraction)
                }
                if (release == null) {
                    _state.value = UpdateState.UpToDate
                    return@launch
                }
                val started = installer.install(release.apk)
                _state.value = if (started) {
                    UpdateState.Idle
                } else {
                    UpdateState.NeedsPermission(info)
                }
            } catch (e: Exception) {
                _state.value = UpdateState.Error(
                    e.message?.takeIf { it.isNotBlank() } ?: "The update could not be downloaded.",
                )
            }
        }
    }

    fun openInstallPermissionSettings() {
        installer.openPermissionSettings()
    }

    fun onInstallFailed(message: String) {
        _state.value = UpdateState.Error(message)
    }

    fun dismiss() {
        _state.value = UpdateState.Idle
    }

    private companion object {
        const val CHECK_INTERVAL_MILLIS = 24L * 60 * 60 * 1000
    }
}
