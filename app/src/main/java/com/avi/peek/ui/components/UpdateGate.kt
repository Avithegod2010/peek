package com.avi.peek.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.avi.peek.R
import com.avi.peek.di.ServiceLocator
import com.avi.peek.update.UpdateState
import com.avi.peek.util.fileSize

/**
 * One place for the update prompt, so Settings, Support and the startup check
 * all produce the same dialog. Debug builds never reach this state because the
 * controller disables itself. There are no icon-only controls: every button is
 * labelled by its text, which TalkBack announces as its name.
 */
@Composable
fun UpdateGate() {
    val context = LocalContext.current
    val state by ServiceLocator.updateController.state.collectAsStateWithLifecycle()
    val upToDateMessage = stringResource(R.string.update_toast_current)

    LaunchedEffect(Unit) {
        ServiceLocator.updateController.checkIfDue()
    }

    LaunchedEffect(state) {
        if (state is UpdateState.UpToDate) {
            Toast.makeText(context, upToDateMessage, Toast.LENGTH_SHORT).show()
            ServiceLocator.updateController.dismiss()
        }
    }

    when (val current = state) {
        is UpdateState.Available -> AlertDialog(
            onDismissRequest = { ServiceLocator.updateController.dismiss() },
            title = { Text(stringResource(R.string.update_available_title, current.info.versionName)) },
            text = {
                Column {
                    Text(
                        stringResource(R.string.update_available_body),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${current.info.sizeBytes.fileSize()} · ${current.info.tag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { ServiceLocator.updateController.downloadAndInstall() }) {
                    Text(stringResource(R.string.update_download_install))
                }
            },
            dismissButton = {
                TextButton(onClick = { ServiceLocator.updateController.dismiss() }) {
                    Text(stringResource(R.string.update_later))
                }
            },
        )
        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.update_downloading_title)) },
            text = {
                Column {
                    LinearProgressIndicator(
                        progress = { current.fraction },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.update_percent, (current.fraction * 100).toInt()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {},
        )
        is UpdateState.NeedsPermission -> AlertDialog(
            onDismissRequest = { ServiceLocator.updateController.dismiss() },
            title = { Text(stringResource(R.string.update_permission_title)) },
            text = {
                Text(stringResource(R.string.update_permission_body))
            },
            confirmButton = {
                TextButton(onClick = { ServiceLocator.updateController.openInstallPermissionSettings() }) {
                    Text(stringResource(R.string.update_open_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { ServiceLocator.updateController.dismiss() }) {
                    Text(stringResource(R.string.update_not_now))
                }
            },
        )
        is UpdateState.Error -> AlertDialog(
            onDismissRequest = { ServiceLocator.updateController.dismiss() },
            title = { Text(stringResource(R.string.update_failed_title)) },
            text = { Text(current.message) },
            confirmButton = {
                TextButton(onClick = { ServiceLocator.updateController.dismiss() }) {
                    Text(stringResource(R.string.update_ok))
                }
            },
        )
        else -> Unit
    }
}
