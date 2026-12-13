package io.github.jakld.savenow.ui.main

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import io.github.jakld.savenow.SaveNowApp
import io.github.jakld.savenow.data.FolderAccess
import io.github.jakld.savenow.data.SettingsRepository
import io.github.jakld.savenow.domain.RecentFile
import io.github.jakld.savenow.domain.SaveMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FolderState(val uri: Uri, val label: String, val accessible: Boolean)

data class MainUiState(
    val loading: Boolean = true,
    val folder: FolderState? = null,
    val mode: SaveMode = SaveMode.ALWAYS_DEFAULT,
    val recent: List<RecentFile> = emptyList(),
)

class MainViewModel(
    private val settings: SettingsRepository,
    private val folderAccess: FolderAccess,
) : ViewModel() {

    private val refresh = MutableStateFlow(0)

    val state: StateFlow<MainUiState> = combine(settings.settings, refresh) { s, _ ->
        MainUiState(
            loading = false,
            folder = s.folderUri?.let { FolderState(it, folderAccess.label(it), folderAccess.canWrite(it)) },
            mode = s.mode,
            recent = s.recent,
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState())

    /** Re-checks folder access, e.g. when returning to the app (the grant may have been revoked). */
    fun refresh() {
        refresh.value++
    }

    fun onFolderPicked(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val previous = settings.current().folderUri
        // Settings writes can fail with a full disk; the UI then simply shows the old state.
        runCatching {
            folderAccess.persist(uri, previous)
            settings.setFolder(uri)
        }
        refresh()
    }

    fun setMode(mode: SaveMode) = viewModelScope.launch { runCatching { settings.setMode(mode) } }

    fun clearRecent() = viewModelScope.launch { runCatching { settings.clearRecent() } }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SaveNowApp
                MainViewModel(app.settings, app.folderAccess)
            }
        }
    }
}
