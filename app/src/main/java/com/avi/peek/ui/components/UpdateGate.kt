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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.avi.peek.di.ServiceLocator
import com.avi.peek.update.UpdateState
import com.avi.peek.util.fileSize

/**
 * One place for the update prompt, so Settings, Support and the startup check
 * all produce the same dialog. Debug builds never reach this state because the
 * controller disables itself.
 */
@Composable
fun UpdateGate() {
    val context = LocalContext.current
    val state by ServiceLocator.updateController.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        ServiceLocator.updateController.checkIfDue()
    }

    LaunchedEffect(state) {
        if (state is UpdateState.UpToDate) {
            Toast.makeText(context, "Peek is up to date.", Toast.LENGTH_SHORT).show()
            ServiceLocator.updateController.dismiss()
        }
    }

    when (val current = state) {
        is UpdateState.Available -> AlertDialog(
            onDismissRequest = { ServiceLocator.updateController.dismiss() },
            title = { Text("Peek ${current.info.versionName} is available") },
            text = {
                Column {
                    Text(
                        "A newer release is on GitHub. " +
                            "It is checksum-verified and signed with the same key before Android installs it.",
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
                    Text("Download & install")
                }
            },
            dismissButton = {
                TextButton(onClick = { ServiceLocator.updateController.dismiss() }) {
                    Text("Later")
                }
            },
        )
        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Downloading update") },
            text = {
                Column {
                    LinearProgressIndicator(
                        progress = { current.fraction },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${(current.fraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {},
        )
        is UpdateState.NeedsPermission -> AlertDialog(
            onDismissRequest = { ServiceLocator.updateController.dismiss() },
            title = { Text("Allow the install") },
            text = {
                Text(
                    "Android needs permission for Peek to install the downloaded update. " +
                        "Open the setting, allow this app, then tap update again.",
                )
            },
            confirmButton = {
                TextButton(onClick = { ServiceLocator.updateController.openInstallPermissionSettings() }) {
                    Text("Open settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { ServiceLocator.updateController.dismiss() }) {
                    Text("Not now")
                }
            },
        )
        is UpdateState.Error -> AlertDialog(
            onDismissRequest = { ServiceLocator.updateController.dismiss() },
            title = { Text("Update failed") },
            text = { Text(current.message) },
            confirmButton = {
                TextButton(onClick = { ServiceLocator.updateController.dismiss() }) {
                    Text("OK")
                }
            },
        )
        else -> Unit
    }
}
