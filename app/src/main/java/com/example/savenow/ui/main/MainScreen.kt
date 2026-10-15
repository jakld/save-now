package com.example.savenow.ui.main

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.savenow.R
import com.example.savenow.domain.RecentFile
import com.example.savenow.domain.SaveMode
import com.example.savenow.ui.components.AppIcons
import com.example.savenow.ui.components.HairlineDivider
import com.example.savenow.ui.components.ListRow
import com.example.savenow.ui.components.PageGutter
import com.example.savenow.ui.components.SectionLabel
import kotlinx.coroutines.delay

private val SectionSpacing = 28.dp

@Composable
fun MainScreen(
    state: MainUiState,
    onPickFolder: () -> Unit,
    onOpenFolder: () -> Unit,
    onModeChange: (SaveMode) -> Unit,
    onRecentClick: (RecentFile) -> Unit,
    onClearRecent: () -> Unit,
) {
    // Keeps the relative times ("2 min. ago") fresh while the screen is open.
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        val insets = WindowInsets.safeDrawing.asPaddingValues()
        LazyColumn(
            contentPadding = PaddingValues(
                top = insets.calculateTopPadding() + 40.dp,
                bottom = insets.calculateBottomPadding() + 32.dp,
            ),
        ) {
            item(key = "header") { Header() }

            item(key = "folder") { FolderSection(state, onPickFolder, onOpenFolder) }
            item(key = "div1") { SectionDivider() }

            item(key = "mode") { ModeSection(state.mode, onModeChange) }
            item(key = "div2") { SectionDivider() }

            item(key = "recentLabel") {
                SectionLabel(
                    stringResource(R.string.recent_title),
                    actionLabel = stringResource(R.string.recent_clear).takeIf { state.recent.isNotEmpty() },
                    onAction = onClearRecent,
                )
            }
            if (state.recent.isEmpty() && !state.loading) {
                item(key = "empty") { EmptyRecent() }
            }
            items(state.recent, key = { it.uri + it.savedAt }) { file ->
                RecentRow(
                    file = file,
                    now = now,
                    showFolder = file.folderLabel.isNotEmpty() && file.folderLabel != state.folder?.label,
                    onClick = { onRecentClick(file) },
                    modifier = Modifier.animateItem(fadeInSpec = null),
                )
            }
        }
    }
}

@Composable
private fun Header() {
    Column(Modifier.padding(horizontal = PageGutter).padding(bottom = 36.dp)) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.main_intro),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = null),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SectionDivider() {
    HairlineDivider(Modifier.padding(vertical = SectionSpacing / 2))
}

@Composable
private fun FolderSection(state: MainUiState, onPickFolder: () -> Unit, onOpenFolder: () -> Unit) {
    val folder = state.folder
    Column {
        SectionLabel(stringResource(R.string.section_save_to))
        ListRow(
            title = folder?.label ?: stringResource(R.string.folder_choose),
            titleStyle = MaterialTheme.typography.titleLarge.copy(
                color = if (folder == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            ),
            titleOverflow = TextOverflow.MiddleEllipsis,
            modifier = Modifier.clickable(onClick = onPickFolder),
            trailing = {
                Icon(
                    AppIcons.ChevronRight,
                    contentDescription = stringResource(R.string.folder_choose),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        when {
            folder == null -> Unit
            !folder.accessible -> Row(
                Modifier.padding(horizontal = PageGutter, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.error, CircleShape))
                Text(
                    stringResource(R.string.folder_lost),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            else -> Row(
                Modifier
                    .padding(horizontal = PageGutter - 8.dp)
                    .clickable(onClick = onOpenFolder)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(R.string.folder_open_in_files),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    AppIcons.ArrowOutward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ModeSection(mode: SaveMode, onModeChange: (SaveMode) -> Unit) {
    Column(Modifier.selectableGroup()) {
        SectionLabel(stringResource(R.string.mode_title))
        ModeRow(
            selected = mode == SaveMode.ALWAYS_DEFAULT,
            title = stringResource(R.string.mode_always),
            description = stringResource(R.string.mode_always_desc),
            onClick = { onModeChange(SaveMode.ALWAYS_DEFAULT) },
        )
        ModeRow(
            selected = mode == SaveMode.ASK_EVERY_TIME,
            title = stringResource(R.string.mode_ask),
            description = stringResource(R.string.mode_ask_desc),
            onClick = { onModeChange(SaveMode.ASK_EVERY_TIME) },
        )
    }
}

@Composable
private fun ModeRow(selected: Boolean, title: String, description: String, onClick: () -> Unit) {
    ListRow(
        title = title,
        subtitle = description,
        modifier = Modifier.selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        trailing = { CheckMark(selected) },
    )
}

@Composable
private fun CheckMark(visible: Boolean) {
    Box(Modifier.size(24.dp)) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn() + scaleIn(initialScale = 0.6f),
            exit = fadeOut() + scaleOut(targetScale = 0.6f),
        ) {
            Icon(AppIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun RecentRow(file: RecentFile, now: Long, showFolder: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val time = if (now - file.savedAt < DateUtils.MINUTE_IN_MILLIS) {
        stringResource(R.string.recent_just_now) // DateUtils would say "0 min. ago"
    } else {
        DateUtils.getRelativeTimeSpanString(
            file.savedAt, now, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE,
        ).toString()
    }
    ListRow(
        title = file.name,
        subtitle = file.folderLabel.takeIf { showFolder },
        titleOverflow = TextOverflow.MiddleEllipsis,
        modifier = modifier.clickable(onClick = onClick),
        trailing = {
            Text(
                time,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        },
    )
}

@Composable
private fun EmptyRecent() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PageGutter, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(R.string.recent_empty), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Text(
            stringResource(R.string.recent_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
