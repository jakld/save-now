package io.github.jakld.savenow.ui.receive

import android.text.format.Formatter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import io.github.jakld.savenow.R
import io.github.jakld.savenow.domain.SaveErrorKind
import io.github.jakld.savenow.domain.SaveProgress
import io.github.jakld.savenow.domain.SaveSummary
import io.github.jakld.savenow.ui.components.AppIcon
import io.github.jakld.savenow.ui.components.AppIcons
import io.github.jakld.savenow.ui.components.T
import io.github.jakld.savenow.ui.components.W600
import io.github.jakld.savenow.ui.components.W700
import io.github.jakld.savenow.ui.theme.LocalPalette
import io.github.jakld.savenow.ui.theme.Spacing
import io.github.jakld.savenow.ui.theme.TypeScale
import kotlinx.coroutines.delay

private enum class ButtonStyle { Default, Cancel }

/** Dialog chrome shared by all share-flow dialogs. */
@Composable
private fun AppDialog(
    title: String,
    buttons: List<Pair<String, ButtonStyle>>,
    onButton: (Int) -> Unit,
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    val c = LocalPalette.current
    AlertDialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
        containerColor = c.surface,
        titleContentColor = c.text,
        textContentColor = c.textMuted,
        title = { T(title, size = TypeScale.subtitle, weight = W700) },
        text = content,
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                buttons.forEachIndexed { index, (label, style) ->
                    TextButton(onClick = { onButton(index) }) {
                        T(
                            label,
                            size = TypeScale.label,
                            weight = W700,
                            color = if (style == ButtonStyle.Cancel) c.textMuted else c.text,
                        )
                    }
                }
            }
        },
    )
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

    val c = LocalPalette.current
    val context = LocalContext.current
    val size = progress?.bytesTotal?.takeIf { it > 0 }
    val fraction = if (progress != null && size != null) {
        val item = (progress.bytesCopied.toFloat() / size).coerceIn(0f, 1f)
        (progress.index + item) / progress.total
    } else {
        null
    }
    val animated by animateFloatAsState(fraction ?: 0f, label = "progress")

    AppDialog(
        title = stringResource(R.string.saving_title),
        buttons = listOf(stringResource(android.R.string.cancel) to ButtonStyle.Cancel),
        onButton = { onCancel() },
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            T(
                progress?.currentName.orEmpty(),
                size = TypeScale.body,
                weight = W600,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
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
                T(details.joinToString(" · "), size = TypeScale.caption, color = c.textMuted)
            }
            Row(
                Modifier.fillMaxWidth().padding(top = Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                val bar = Modifier.weight(1f).height(6.dp)
                if (fraction != null) {
                    LinearProgressIndicator(
                        progress = { animated },
                        modifier = bar,
                        color = c.strong,
                        trackColor = c.surfaceAlt,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                    T("${(fraction * 100).toInt()} %", size = TypeScale.label, weight = W700)
                } else {
                    LinearProgressIndicator(bar, color = c.strong, trackColor = c.surfaceAlt, strokeCap = StrokeCap.Round, gapSize = 0.dp)
                }
            }
        }
    }
}

@Composable
fun FolderLostDialog(folderLabel: String, onReselect: () -> Unit, onCancel: () -> Unit) {
    AppDialog(
        title = stringResource(R.string.folder_lost_title),
        buttons = listOf(
            stringResource(android.R.string.cancel) to ButtonStyle.Cancel,
            stringResource(R.string.folder_choose) to ButtonStyle.Default,
        ),
        onButton = { if (it == 0) onCancel() else onReselect() },
        onDismissRequest = onCancel,
    ) {
        T(
            stringResource(R.string.folder_lost_message, folderLabel),
            size = TypeScale.label,
            color = LocalPalette.current.textMuted,
            lineHeight = 20.sp,
        )
    }
}

/** Shown when at least one item failed; lists what went wrong per file. */
@Composable
fun ResultDialog(summary: SaveSummary, onDismiss: () -> Unit) {
    val c = LocalPalette.current
    val context = LocalContext.current
    AppDialog(
        title = if (summary.saved.isEmpty()) stringResource(R.string.result_title_failed)
        else stringResource(R.string.result_title_partial),
        buttons = listOf(stringResource(android.R.string.ok) to ButtonStyle.Default),
        onButton = { onDismiss() },
        onDismissRequest = onDismiss,
    ) {
        Column(
            Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            val intro = buildList {
                if (summary.saved.isNotEmpty()) add(successMessage(context, summary.saved.size, summary.folderLabel))
                add(pluralStringResource(R.plurals.result_failed_count, summary.failed.size, summary.failed.size))
            }
            T(intro.joinToString("\n"), size = TypeScale.label, color = c.textMuted, lineHeight = 20.sp)
            summary.failed.forEach { f ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    AppIcon(AppIcons.forFile(f.name), c.textMuted, Modifier.padding(top = 2.dp))
                    Column {
                        T(f.name, size = TypeScale.body, weight = W600, maxLines = 2, overflow = TextOverflow.MiddleEllipsis)
                        T(stringResource(f.kind.messageRes()), size = TypeScale.caption, color = c.destructive)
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
