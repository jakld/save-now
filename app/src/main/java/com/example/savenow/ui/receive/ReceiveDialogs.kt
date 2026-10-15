package com.example.savenow.ui.receive

import android.text.format.Formatter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.savenow.R
import com.example.savenow.domain.SaveErrorKind
import com.example.savenow.domain.SaveProgress
import com.example.savenow.domain.SaveSummary
import kotlinx.coroutines.delay

/** Flat, rounded dialog surface shared by all share-flow dialogs. */
@Composable
private fun MinimalDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    actions: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
        ) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp)) {
                content()
                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.End,
                ) { actions() }
            }
        }
    }
}

@Composable
private fun DialogTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 12.dp))
}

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
    val size = progress?.bytesTotal?.takeIf { it > 0 }
    val fraction = if (progress != null && size != null) {
        val item = (progress.bytesCopied.toFloat() / size).coerceIn(0f, 1f)
        (progress.index + item) / progress.total
    } else {
        null
    }
    val animated by animateFloatAsState(fraction ?: 0f, label = "progress")

    MinimalDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        actions = { TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) } },
    ) {
        Text(
            if (fraction != null) "${(fraction * 100).toInt()} %" else stringResource(R.string.saving_title),
            style = MaterialTheme.typography.displaySmall,
        )
        Text(
            progress?.currentName.orEmpty(),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.MiddleEllipsis,
            modifier = Modifier.padding(top = 12.dp),
        )
        val details = buildList {
            if (progress != null && progress.total > 1) {
                add(stringResource(R.string.saving_count, progress.index + 1, progress.total))
            }
            if (progress != null) {
                add(
                    if (size != null) {
                        "${Formatter.formatShortFileSize(context, progress.bytesCopied)} / " +
                            Formatter.formatShortFileSize(context, size)
                    } else {
                        Formatter.formatShortFileSize(context, progress.bytesCopied)
                    }
                )
            }
        }
        if (details.isNotEmpty()) {
            Text(
                details.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val barModifier = Modifier.fillMaxWidth().padding(top = 20.dp).height(4.dp)
        val track = MaterialTheme.colorScheme.surfaceVariant
        if (fraction != null) {
            LinearProgressIndicator(
                progress = { animated },
                modifier = barModifier,
                trackColor = track,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        } else {
            LinearProgressIndicator(barModifier, trackColor = track, strokeCap = StrokeCap.Round, gapSize = 0.dp)
        }
    }
}

@Composable
fun FolderLostDialog(folderLabel: String, onReselect: () -> Unit, onCancel: () -> Unit) {
    MinimalDialog(
        onDismissRequest = onCancel,
        actions = {
            TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) }
            TextButton(onClick = onReselect) { Text(stringResource(R.string.folder_choose)) }
        },
    ) {
        DialogTitle(stringResource(R.string.folder_lost_title))
        Text(
            stringResource(R.string.folder_lost_message, folderLabel),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Shown when at least one item failed; lists what went wrong per file. */
@Composable
fun ResultDialog(summary: SaveSummary, onDismiss: () -> Unit) {
    val context = LocalContext.current
    MinimalDialog(
        onDismissRequest = onDismiss,
        actions = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) } },
    ) {
        DialogTitle(
            if (summary.saved.isEmpty()) stringResource(R.string.result_title_failed)
            else stringResource(R.string.result_title_partial)
        )
        Column(
            Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (summary.saved.isNotEmpty()) {
                Text(
                    successMessage(context, summary.saved.size, summary.folderLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                pluralStringResource(R.plurals.result_failed_count, summary.failed.size, summary.failed.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            summary.failed.forEach { f ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .background(MaterialTheme.colorScheme.error, CircleShape)
                    )
                    Column {
                        Text(
                            f.name,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2,
                            overflow = TextOverflow.MiddleEllipsis,
                        )
                        Text(
                            stringResource(f.kind.messageRes()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun SaveErrorKind.messageRes() = when (this) {
    SaveErrorKind.READ_FAILED -> R.string.error_read
    SaveErrorKind.STORAGE_FULL -> R.string.error_storage_full
    SaveErrorKind.PERMISSION_LOST -> R.string.error_permission
    SaveErrorKind.WRITE_FAILED -> R.string.error_write
}
