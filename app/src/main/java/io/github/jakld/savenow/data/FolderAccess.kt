package io.github.jakld.savenow.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile

/** Everything around the persisted SAF tree permission of the target folder. */
class FolderAccess(context: Context) {

    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    /** Persists read/write access so the folder survives reboots and app restarts. */
    fun persist(treeUri: Uri, previous: Uri?) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        resolver.takePersistableUriPermission(treeUri, flags)
        // Don't accumulate grants for folders we no longer use (the OS caps them per app).
        if (previous != null && previous != treeUri) {
            runCatching { resolver.releasePersistableUriPermission(previous, flags) }
        }
    }

    /**
     * True if we can still write into the folder. Checks the persisted grant (when
     * [requirePersisted]) and that the folder still exists, e.g. wasn't deleted or the
     * SD card wasn't removed.
     */
    fun canWrite(treeUri: Uri, requirePersisted: Boolean = true): Boolean = runCatching {
        if (requirePersisted && resolver.persistedUriPermissions.none { it.uri == treeUri && it.isWritePermission }) {
            return false
        }
        val dir = DocumentFile.fromTreeUri(appContext, treeUri) ?: return false
        dir.exists() && dir.isDirectory && dir.canWrite()
    }.getOrDefault(false)

    /** Human readable label like "Download/SaveNow", falling back to the provider's name. */
    fun label(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        if (treeUri.authority == EXTERNAL_STORAGE_AUTHORITY && docId != null) {
            val volume = docId.substringBefore(':')
            val path = docId.substringAfter(':', "").trim('/')
            val volumeLabel = if (volume == "primary") "" else "$volume:"
            if (path.isNotEmpty()) return volumeLabel + path
        }
        return runCatching { DocumentFile.fromTreeUri(appContext, treeUri)?.name }.getOrNull()
            ?: docId?.substringAfterLast('/')
            ?: treeUri.toString()
    }

    /** Folder label for a single document (from "Save as"), if the provider exposes a path. */
    fun parentLabel(documentUri: Uri): String? {
        if (documentUri.authority != EXTERNAL_STORAGE_AUTHORITY) return null
        val docId = runCatching { DocumentsContract.getDocumentId(documentUri) }.getOrNull() ?: return null
        return docId.substringAfter(':', "").substringBeforeLast('/', "").takeIf { it.isNotEmpty() }
    }

    /** Opens the folder in the system file manager. Returns false if nothing can handle it. */
    fun open(context: Context, treeUri: Uri): Boolean {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(
            treeUri, DocumentsContract.getTreeDocumentId(treeUri)
        )
        val candidates = listOf(
            Intent(Intent.ACTION_VIEW).setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR),
            // Some file managers only accept the tree uri or no explicit type.
            Intent(Intent.ACTION_VIEW).setDataAndType(treeUri, DocumentsContract.Document.MIME_TYPE_DIR),
            Intent(Intent.ACTION_VIEW, docUri),
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }
        return false
    }

    private companion object {
        const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
    }
}
