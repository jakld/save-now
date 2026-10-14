package com.example.savenow.ui.main

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.savenow.R
import com.example.savenow.domain.RecentFile
import com.example.savenow.domain.SaveMode

@Composable
fun MainScreen(
    state: MainUiState,
    onPickFolder: () -> Unit,
    onOpenFolder: () -> Unit,
    onModeChange: (SaveMode) -> Unit,
    onRecentClick: (RecentFile) -> Unit,
    onClearRecent: () -> Unit,
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val insets = WindowInsets.safeDrawing.asPaddingValues()
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = insets.calculateTopPadding() + 24.dp,
                bottom = insets.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.main_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item { FolderCard(state, onPickFolder, onOpenFolder) }
            item { ModeCard(state.mode, onModeChange) }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.recent_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.recent.isNotEmpty()) {
                        TextButton(onClick = onClearRecent) { Text(stringResource(R.string.recent_clear)) }
                    }
                }
            }
            if (state.recent.isEmpty() && !state.loading) {
                item {
                    Text(
                        stringResource(R.string.recent_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.recent, key = { it.uri + it.savedAt }) { file ->
                RecentRow(file, onClick = { onRecentClick(file) })
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun FolderCard(state: MainUiState, onPickFolder: () -> Unit, onOpenFolder: () -> Unit) {
    val folder = state.folder
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.folder_title), style = MaterialTheme.typography.titleMedium)
            Text(
                folder?.label ?: stringResource(R.string.folder_none),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (folder != null) FontWeight.Medium else FontWeight.Normal,
            )
            if (folder != null && !folder.accessible) {
                Text(
                    stringResource(R.string.folder_lost),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPickFolder) { Text(stringResource(R.string.folder_pick)) }
                OutlinedButton(onClick = onOpenFolder, enabled = folder?.accessible == true) {
                    Text(stringResource(R.string.folder_open))
                }
            }
        }
    }
}

@Composable
private fun ModeCard(mode: SaveMode, onModeChange: (SaveMode) -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors()) {
        Column(Modifier.padding(vertical = 8.dp).selectableGroup()) {
            Text(
                stringResource(R.string.mode_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            ModeOption(
                selected = mode == SaveMode.ALWAYS_DEFAULT,
                title = stringResource(R.string.mode_always),
                description = stringResource(R.string.mode_always_desc),
                onClick = { onModeChange(SaveMode.ALWAYS_DEFAULT) },
            )
            ModeOption(
                selected = mode == SaveMode.ASK_EVERY_TIME,
                title = stringResource(R.string.mode_ask),
                description = stringResource(R.string.mode_ask_desc),
                onClick = { onModeChange(SaveMode.ASK_EVERY_TIME) },
            )
        }
    }
}

@Composable
private fun ModeOption(selected: Boolean, title: String, description: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(8.dp))
        Column(Modifier.padding(start = 4.dp, end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RecentRow(file: RecentFile, onClick: () -> Unit) {
    val context = LocalContext.current
    val time = DateUtils.formatDateTime(
        context, file.savedAt,
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH,
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Text(file.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
        Text(
            if (file.folderLabel.isNotEmpty()) "$time · ${file.folderLabel}" else time,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
