package com.example.savenow.ui.receive

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.savenow.R
import com.example.savenow.domain.SaveErrorKind
import com.example.savenow.domain.SaveProgress
import com.example.savenow.domain.SaveSummary
import kotlinx.coroutines.delay

/** Progress dialog. Appears only after a short delay so small files don't cause a flash. */
@Composable
fun SavingDialog(progress: SaveProgress?, onCancel: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(350)
        visible = true
    }
    if (!visible) return

    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(stringResource(R.string.saving_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (progress == null) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    return@Column
                }
                if (progress.total > 1) {
                    Text(stringResource(R.string.saving_count, progress.index + 1, progress.total))
                }
                Text(
                    progress.currentName,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                )
                val size = progress.bytesTotal?.takeIf { it > 0 }
                if (size != null) {
                    val itemFraction = (progress.bytesCopied.toFloat() / size).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { (progress.index + itemFraction) / progress.total },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "${Formatter.formatShortFileSize(context, progress.bytesCopied)} / " +
                            Formatter.formatShortFileSize(context, size),
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(Formatter.formatShortFileSize(context, progress.bytesCopied), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) } },
    )
}

@Composable
fun FolderLostDialog(folderLabel: String, onReselect: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.folder_lost_title)) },
        text = { Text(stringResource(R.string.folder_lost_message, folderLabel)) },
        confirmButton = { TextButton(onClick = onReselect) { Text(stringResource(R.string.folder_pick)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) } },
    )
}

/** Shown when at least one item failed; lists what went wrong per file. */
@Composable
fun ResultDialog(summary: SaveSummary, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (summary.saved.isEmpty()) stringResource(R.string.result_title_failed)
                else stringResource(R.string.result_title_partial)
            )
        },
        text = {
            Column(
                Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (summary.saved.isNotEmpty()) {
                    Text(successMessage(context, summary.saved.size, summary.folderLabel))
                }
                Text(
                    pluralStringResource(R.plurals.result_failed_count, summary.failed.size, summary.failed.size),
                    style = MaterialTheme.typography.titleSmall,
                )
                summary.failed.forEach { f ->
                    Column {
                        Text(f.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.MiddleEllipsis)
                        Text(
                            stringResource(f.kind.messageRes()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) } },
    )
}

private fun SaveErrorKind.messageRes() = when (this) {
    SaveErrorKind.READ_FAILED -> R.string.error_read
    SaveErrorKind.STORAGE_FULL -> R.string.error_storage_full
    SaveErrorKind.PERMISSION_LOST -> R.string.error_permission
    SaveErrorKind.WRITE_FAILED -> R.string.error_write
}
