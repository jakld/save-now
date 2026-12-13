package io.github.jakld.savenow.ui.receive

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jakld.savenow.R
import io.github.jakld.savenow.ui.theme.SaveNowTheme

/**
 * Invisible share target. Shows only the pickers/dialogs it needs and finishes itself
 * once everything is saved.
 */
class ReceiveActivity : ComponentActivity() {

    private val viewModel: ReceiveViewModel by viewModels { ReceiveViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.start(ShareIntentParser.parse(intent))

        setContent {
            SaveNowTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
                    viewModel.onFolderPicked(it)
                }
                val createDocument = rememberLauncherForActivityResult(CreateDocumentContract()) {
                    viewModel.onDocumentCreated(it)
                }

                when (val s = state) {
                    ReceiveState.Idle -> Unit

                    is ReceiveState.PickFolder -> LaunchedEffect(s) {
                        if (s.launched) return@LaunchedEffect
                        viewModel.onPickerLaunched()
                        if (s.reason == ReceiveState.PickFolder.Reason.NO_FOLDER) {
                            toast(getString(R.string.receive_choose_folder_first))
                        }
                        pickFolder.launch(s.initial)
                    }

                    is ReceiveState.CreateDocument -> LaunchedEffect(s) {
                        if (s.launched) return@LaunchedEffect
                        viewModel.onPickerLaunched()
                        createDocument.launch(s)
                    }

                    is ReceiveState.FolderLost -> FolderLostDialog(
                        folderLabel = s.label,
                        onReselect = viewModel::onReselectFolder,
                        onCancel = viewModel::cancel,
                    )

                    is ReceiveState.Saving -> SavingDialog(s.progress, onCancel = viewModel::cancel)

                    is ReceiveState.Done -> {
                        val summary = s.summary
                        if (summary.failed.isEmpty()) {
                            LaunchedEffect(s) {
                                toast(successMessage(this@ReceiveActivity, summary.saved.size, summary.folderLabel))
                                finish()
                            }
                        } else {
                            ResultDialog(summary, onDismiss = ::finish)
                        }
                    }

                    ReceiveState.Cancelled -> LaunchedEffect(Unit) {
                        toast(getString(R.string.receive_cancelled))
                        finish()
                    }

                    ReceiveState.NothingToSave -> LaunchedEffect(Unit) {
                        toast(getString(R.string.receive_nothing))
                        finish()
                    }
                }
            }
        }
    }

    private fun toast(message: String) {
        // Application context: the toast must outlive this activity, which finishes right away.
        Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
    }

    /** ACTION_CREATE_DOCUMENT with a MIME type and start folder decided at launch time. */
    private class CreateDocumentContract : ActivityResultContract<ReceiveState.CreateDocument, Uri?>() {
        override fun createIntent(context: Context, input: ReceiveState.CreateDocument) =
            Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(input.mimeType)
                .putExtra(Intent.EXTRA_TITLE, input.suggestedName)
                .apply {
                    input.initialFolder?.let { tree ->
                        val doc = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
                        putExtra(DocumentsContract.EXTRA_INITIAL_URI, doc)
                    }
                }

        override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
            intent?.data?.takeIf { resultCode == Activity.RESULT_OK }
    }
}

internal fun successMessage(context: Context, count: Int, folderLabel: String): String =
    if (folderLabel.isNotEmpty()) {
        context.resources.getQuantityString(R.plurals.receive_saved_in, count, count, folderLabel)
    } else {
        context.resources.getQuantityString(R.plurals.receive_saved, count, count)
    }
