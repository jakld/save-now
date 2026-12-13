package io.github.jakld.savenow.ui.main

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jakld.savenow.R
import io.github.jakld.savenow.SaveNowApp
import io.github.jakld.savenow.domain.RecentFile
import io.github.jakld.savenow.ui.theme.SaveNowTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val folderAccess = (application as SaveNowApp).folderAccess

        setContent {
            SaveNowTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
                    if (uri != null) viewModel.onFolderPicked(uri)
                }
                LifecycleResumeEffect(Unit) {
                    viewModel.refresh()
                    onPauseOrDispose { }
                }

                MainScreen(
                    state = state,
                    onPickFolder = { pickFolder.launch(state.folder?.uri) },
                    onOpenFolder = {
                        val folder = state.folder ?: return@MainScreen
                        if (!folderAccess.open(this, folder.uri)) {
                            Toast.makeText(this, R.string.folder_open_failed, Toast.LENGTH_LONG).show()
                        }
                    },
                    onModeChange = viewModel::setMode,
                    onRecentClick = ::openRecent,
                    onClearRecent = viewModel::clearRecent,
                )
            }
        }
    }

    private fun openRecent(file: RecentFile) {
        val uri = file.uri.toUri()
        val type = runCatching { contentResolver.getType(uri) }.getOrNull()
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, type ?: "*/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            startActivity(Intent.createChooser(intent, file.name))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.recent_open_failed, Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, R.string.recent_open_failed, Toast.LENGTH_SHORT).show()
        }
    }
}
