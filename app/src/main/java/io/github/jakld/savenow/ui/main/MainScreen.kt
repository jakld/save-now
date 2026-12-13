package io.github.jakld.savenow.ui.main

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jakld.savenow.R
import io.github.jakld.savenow.domain.RecentFile
import io.github.jakld.savenow.domain.SaveMode
import io.github.jakld.savenow.ui.components.AppIcon
import io.github.jakld.savenow.ui.components.AppIcons
import io.github.jakld.savenow.ui.components.Block
import io.github.jakld.savenow.ui.components.Group
import io.github.jakld.savenow.ui.components.SettingsRow
import io.github.jakld.savenow.ui.components.T
import io.github.jakld.savenow.ui.components.W700
import io.github.jakld.savenow.ui.theme.LocalPalette
import io.github.jakld.savenow.ui.theme.Spacing
import io.github.jakld.savenow.ui.theme.TypeScale
import kotlinx.coroutines.delay

@Composable
fun MainScreen(
    state: MainUiState,
    onPickFolder: () -> Unit,
    onOpenFolder: () -> Unit,
    onModeChange: (SaveMode) -> Unit,
    onRecentClick: (RecentFile) -> Unit,
    onClearRecent: () -> Unit,
) {
    val c = LocalPalette.current
    // Keeps the relative times ("5 min. ago") fresh while the screen is open.
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }

    Column(Modifier.fillMaxSize().background(c.bg)) {
        Header(stringResource(R.string.app_name))
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.lg, bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            Block(stringResource(R.string.section_save_to)) { FolderGroup(state, onPickFolder, onOpenFolder) }
            Block(stringResource(R.string.mode_title)) { ModeGroup(state.mode, onModeChange) }
            Block(
                stringResource(R.string.recent_title),
                actionLabel = stringResource(R.string.recent_clear).takeIf { state.recent.isNotEmpty() },
                onAction = onClearRecent,
            ) {
                RecentGroup(state, now, onRecentClick)
            }
            T(
                stringResource(R.string.main_footer),
                size = TypeScale.caption,
                color = c.textFaint,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = Spacing.xs),
            )
        }
    }
}

@Composable
private fun Header(title: String) {
    val c = LocalPalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .background(c.bar)
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = Spacing.lg),
        contentAlignment = Alignment.CenterStart,
    ) {
        T(title, size = TypeScale.subtitle, weight = W700, maxLines = 1)
    }
}

@Composable
private fun FolderGroup(state: MainUiState, onPickFolder: () -> Unit, onOpenFolder: () -> Unit) {
    val c = LocalPalette.current
    val folder = state.folder
    Group {
        SettingsRow(
            icon = AppIcons.Folder,
            label = folder?.label ?: stringResource(R.string.folder_choose),
            labelOverflow = TextOverflow.MiddleEllipsis,
            hint = when {
                folder == null -> stringResource(R.string.folder_none_hint)
                !folder.accessible -> stringResource(R.string.folder_lost)
                else -> stringResource(R.string.folder_change_hint)
            },
            hintColor = if (folder != null && !folder.accessible) c.destructive else null,
            onClick = onPickFolder,
        )
        if (folder != null && folder.accessible) {
            SettingsRow(
                icon = AppIcons.OpenInNew,
                label = stringResource(R.string.folder_open_in_files),
                onClick = onOpenFolder,
            )
        }
    }
}

@Composable
private fun ModeGroup(mode: SaveMode, onModeChange: (SaveMode) -> Unit) {
    Group(Modifier.selectableGroup()) {
        ModeRow(
            selected = mode == SaveMode.ALWAYS_DEFAULT,
            icon = AppIcons.Bolt,
            title = stringResource(R.string.mode_always),
            description = stringResource(R.string.mode_always_desc),
            onClick = { onModeChange(SaveMode.ALWAYS_DEFAULT) },
        )
        ModeRow(
            selected = mode == SaveMode.ASK_EVERY_TIME,
            icon = AppIcons.Help,
            title = stringResource(R.string.mode_ask),
            description = stringResource(R.string.mode_ask_desc),
            onClick = { onModeChange(SaveMode.ASK_EVERY_TIME) },
        )
    }
}

@Composable
private fun ModeRow(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    val c = LocalPalette.current
    SettingsRow(
        icon = icon,
        label = title,
        hint = description,
        role = Role.RadioButton,
        modifier = Modifier.semantics { this.selected = selected },
        onClick = onClick,
        right = {
            AppIcon(
                if (selected) AppIcons.CheckCircle else AppIcons.Circle,
                if (selected) c.text else c.textFaint,
                size = 22.dp,
            )
        },
    )
}

@Composable
private fun RecentGroup(state: MainUiState, now: Long, onRecentClick: (RecentFile) -> Unit) {
    val c = LocalPalette.current
    Group {
        if (state.recent.isEmpty()) {
            if (state.loading) return@Group
            Column(
                Modifier.fillMaxWidth().padding(vertical = Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                T(stringResource(R.string.recent_empty), size = TypeScale.body, weight = W700, align = TextAlign.Center)
                T(
                    stringResource(R.string.recent_empty_hint),
                    size = TypeScale.label,
                    color = c.textMuted,
                    align = TextAlign.Center,
                    lineHeight = 21.sp,
                )
            }
            return@Group
        }
        state.recent.forEach { file ->
            val time = relativeTime(file.savedAt, now)
            val showFolder = file.folderLabel.isNotEmpty() && file.folderLabel != state.folder?.label
            SettingsRow(
                icon = AppIcons.forFile(file.name),
                label = file.name,
                labelOverflow = TextOverflow.MiddleEllipsis,
                hint = if (showFolder) "$time · ${file.folderLabel}" else time,
                onClick = { onRecentClick(file) },
                right = {},
            )
        }
    }
}

@Composable
private fun relativeTime(savedAt: Long, now: Long): String =
    if (now - savedAt < DateUtils.MINUTE_IN_MILLIS) {
        stringResource(R.string.recent_just_now) // DateUtils would say "0 min. ago"
    } else {
        DateUtils.getRelativeTimeSpanString(
            savedAt, now, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE,
        ).toString()
    }
