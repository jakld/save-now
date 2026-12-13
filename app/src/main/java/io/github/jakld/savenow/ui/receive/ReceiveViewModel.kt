package io.github.jakld.savenow.ui.receive

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.jakld.savenow.SaveNowApp
import io.github.jakld.savenow.data.FileSaver
import io.github.jakld.savenow.data.FolderAccess
import io.github.jakld.savenow.data.SettingsRepository
import io.github.jakld.savenow.domain.ItemResult
import io.github.jakld.savenow.domain.RecentFile
import io.github.jakld.savenow.domain.SaveMode
import io.github.jakld.savenow.domain.SaveProgress
import io.github.jakld.savenow.domain.SaveSummary
import io.github.jakld.savenow.domain.SharedItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ReceiveState {
    data object Idle : ReceiveState

    /** Folder picker must be shown. [launched] guards against relaunching on recomposition. */
    data class PickFolder(val reason: Reason, val initial: Uri?, val launched: Boolean = false) : ReceiveState {
        enum class Reason { NO_FOLDER, PERMISSION_LOST, ASK }
    }

    /** "Permission lost" hint, shown before reopening the picker. */
    data class FolderLost(val label: String, val uri: Uri) : ReceiveState

    /** "Save as" dialog for a single item in ask mode. */
    data class CreateDocument(
        val suggestedName: String,
        val mimeType: String,
        val initialFolder: Uri?,
        val launched: Boolean = false,
    ) :
        ReceiveState

    data class Saving(val progress: SaveProgress?) : ReceiveState
    data class Done(val summary: SaveSummary) : ReceiveState
    data object Cancelled : ReceiveState
    data object NothingToSave : ReceiveState
}

class ReceiveViewModel(
    private val settings: SettingsRepository,
    private val folderAccess: FolderAccess,
    private val saver: FileSaver,
) : ViewModel() {

    private val _state = MutableStateFlow<ReceiveState>(ReceiveState.Idle)
    val state: StateFlow<ReceiveState> = _state.asStateFlow()

    private var items: List<SharedItem> = emptyList()
    private var saveJob: Job? = null

    fun start(shared: List<SharedItem>) {
        if (_state.value != ReceiveState.Idle) return // already running (e.g. after rotation)
        items = shared
        if (items.isEmpty()) {
            _state.value = ReceiveState.NothingToSave
            return
        }
        viewModelScope.launch {
            val s = settings.current()
            val folder = s.folderUri
            val accessible = folder != null && withContext(Dispatchers.IO) { folderAccess.canWrite(folder) }
            when {
                s.mode == SaveMode.ASK_EVERY_TIME && items.size == 1 -> {
                    val info = saver.describe(items.single())
                    _state.value = ReceiveState.CreateDocument(info.name, saver.createMimeType(info.name), folder)
                }
                s.mode == SaveMode.ASK_EVERY_TIME ->
                    _state.value = ReceiveState.PickFolder(ReceiveState.PickFolder.Reason.ASK, folder)
                folder == null ->
                    _state.value = ReceiveState.PickFolder(ReceiveState.PickFolder.Reason.NO_FOLDER, null)
                !accessible ->
                    _state.value = ReceiveState.FolderLost(folderAccess.label(folder), folder)
                else -> saveToTree(folder)
            }
        }
    }

    fun onPickerLaunched() {
        _state.update {
            when (it) {
                is ReceiveState.PickFolder -> it.copy(launched = true)
                is ReceiveState.CreateDocument -> it.copy(launched = true)
                else -> it
            }
        }
    }

    fun onReselectFolder() {
        val lost = _state.value as? ReceiveState.FolderLost ?: return
        _state.value = ReceiveState.PickFolder(ReceiveState.PickFolder.Reason.PERMISSION_LOST, lost.uri)
    }

    fun onFolderPicked(uri: Uri?) {
        val pick = _state.value as? ReceiveState.PickFolder
        if (uri == null) {
            _state.value = ReceiveState.Cancelled
            return
        }
        viewModelScope.launch {
            // In "ask" mode the choice is one-off; otherwise it becomes the new default folder.
            if (pick?.reason != ReceiveState.PickFolder.Reason.ASK) {
                withContext(Dispatchers.IO) {
                    // If storing the default fails (e.g. disk full) we still save this time.
                    runCatching {
                        folderAccess.persist(uri, settings.current().folderUri)
                        settings.setFolder(uri)
                    }
                }
            }
            saveToTree(uri)
        }
    }

    fun onDocumentCreated(uri: Uri?) {
        if (uri == null) {
            _state.value = ReceiveState.Cancelled
            return
        }
        _state.value = ReceiveState.Saving(null)
        saveJob = viewModelScope.launch {
            val result = saver.saveToDocument(uri, items.single(), ::onProgress)
            finish(SaveSummary(folderAccess.parentLabel(uri).orEmpty(), listOf(result)))
        }
    }

    fun cancel() {
        saveJob?.cancel()
        _state.value = ReceiveState.Cancelled
    }

    private fun onProgress(p: SaveProgress) {
        // Don't overwrite Cancelled with a late progress update from the IO thread.
        _state.update { if (it is ReceiveState.Saving) ReceiveState.Saving(p) else it }
    }

    private fun saveToTree(tree: Uri) {
        _state.value = ReceiveState.Saving(null)
        saveJob = viewModelScope.launch {
            val label = withContext(Dispatchers.IO) { folderAccess.label(tree) }
            val results = saver.saveToTree(tree, items, ::onProgress)
            finish(SaveSummary(label, results))
        }
    }

    private suspend fun finish(summary: SaveSummary) {
        val now = System.currentTimeMillis()
        settings.addRecent(summary.results.filterIsInstance<ItemResult.Saved>().map {
            RecentFile(it.name, summary.folderLabel, now, it.uri.toString())
        })
        _state.value = ReceiveState.Done(summary)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SaveNowApp
                ReceiveViewModel(app.settings, app.folderAccess, app.fileSaver)
            }
        }
    }
}
