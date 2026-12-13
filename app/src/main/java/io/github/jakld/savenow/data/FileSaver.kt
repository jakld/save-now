package io.github.jakld.savenow.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.OsConstants
import android.webkit.MimeTypeMap
import io.github.jakld.savenow.domain.FileNameResolver
import io.github.jakld.savenow.domain.ItemResult
import io.github.jakld.savenow.domain.SaveErrorKind
import io.github.jakld.savenow.domain.SaveProgress
import io.github.jakld.savenow.domain.SharedItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.SyncFailedException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Streams shared content into SAF documents. All work happens on [Dispatchers.IO]. */
class FileSaver(context: Context) {

    private val resolver: ContentResolver = context.applicationContext.contentResolver

    /** Display name and size of a shared item, as far as the source app tells us. */
    data class SourceInfo(val name: String, val size: Long?, val mimeType: String?)

    suspend fun describe(item: SharedItem): SourceInfo = withContext(Dispatchers.IO) {
        when (item) {
            is SharedItem.Text -> SourceInfo(
                textFileName(item.subject), item.text.toByteArray().size.toLong(), "text/plain"
            )
            is SharedItem.Stream -> describeStream(item)
        }
    }

    /**
     * Copies all [items] into the folder [treeUri], one after another. A failing item never
     * aborts the batch; it is reported as [ItemResult.Failed] and the next item is processed.
     */
    suspend fun saveToTree(
        treeUri: Uri,
        items: List<SharedItem>,
        onProgress: (SaveProgress) -> Unit,
    ): List<ItemResult> = withContext(Dispatchers.IO) {
        val parent = DocumentsContract.buildDocumentUriUsingTree(
            treeUri, DocumentsContract.getTreeDocumentId(treeUri)
        )
        val taken = runCatching { listChildNames(treeUri) }.getOrDefault(emptySet()).toMutableSet()

        items.mapIndexed { index, item ->
            currentCoroutineContext().ensureActive()
            val info = runCatching { describe(item) }
                .getOrElse { SourceInfo(FileNameResolver.FALLBACK_NAME, null, null) }
            val name = FileNameResolver.resolveUnique(info.name, taken)
            onProgress(SaveProgress(index, items.size, name, 0, info.size))

            // Fail early instead of writing a huge file that can never fit.
            val free = availableBytes(treeUri)
            if (free != null && info.size != null && info.size > free) {
                return@mapIndexed ItemResult.Failed(name, SaveErrorKind.STORAGE_FULL, null)
            }

            val target = try {
                // createDocument() swallows provider exceptions and returns null.
                DocumentsContract.createDocument(resolver, parent, createMimeType(name), name)
            } catch (e: SecurityException) {
                return@mapIndexed ItemResult.Failed(name, SaveErrorKind.PERMISSION_LOST, e.message)
            } catch (e: Exception) {
                return@mapIndexed ItemResult.Failed(name, classifyWriteError(e), e.message)
            }
            if (target == null) {
                val full = availableBytes(treeUri)?.let { it < LOW_SPACE_BYTES } == true
                return@mapIndexed ItemResult.Failed(
                    name, if (full) SaveErrorKind.STORAGE_FULL else SaveErrorKind.WRITE_FAILED, null
                )
            }
            // The provider may adjust the name (e.g. if another app created a file meanwhile).
            val actualName = queryDisplayName(target) ?: name
            taken += actualName

            copyInto(target, item, actualName, info.size, deleteOnFailure = true) { copied ->
                onProgress(SaveProgress(index, items.size, actualName, copied, info.size))
            }
        }
    }

    /** Writes a single item into a document the user created via the system "Save as" dialog. */
    suspend fun saveToDocument(
        target: Uri,
        item: SharedItem,
        onProgress: (SaveProgress) -> Unit,
    ): ItemResult = withContext(Dispatchers.IO) {
        val info = runCatching { describe(item) }.getOrNull()
        val name = queryDisplayName(target) ?: info?.name ?: FileNameResolver.FALLBACK_NAME
        onProgress(SaveProgress(0, 1, name, 0, info?.size))
        copyInto(target, item, name, info?.size, deleteOnFailure = true) { copied ->
            onProgress(SaveProgress(0, 1, name, copied, info?.size))
        }
    }

    private suspend fun copyInto(
        target: Uri,
        item: SharedItem,
        name: String,
        expectedSize: Long?,
        deleteOnFailure: Boolean,
        onBytes: (Long) -> Unit,
    ): ItemResult {
        try {
            val input = openInput(item)
            input.use { src ->
                val pfd = resolver.openFileDescriptor(target, "w")
                    ?: throw IOException("Cannot open output file")
                pfd.use {
                    FileOutputStream(pfd.fileDescriptor).use { dst ->
                        val written = stream(src, dst, onBytes)
                        // FUSE-backed storage may only report ENOSPC/EIO at sync time; without
                        // this a full disk can yield a silently truncated file.
                        // Pipes (used by some cloud providers) can't be synced; ignore that case.
                        try {
                            dst.fd.sync()
                        } catch (e: SyncFailedException) {
                            if (classifyWriteError(e) == SaveErrorKind.STORAGE_FULL || e.message?.contains("EIO") == true) throw e
                        }
                        if (expectedSize != null && written < expectedSize) {
                            throw ReadException(IOException("Expected $expectedSize bytes, got $written"))
                        }
                    }
                    pfd.checkError()
                }
            }
            return ItemResult.Saved(name, target)
        } catch (e: Throwable) {
            if (deleteOnFailure) {
                // Don't leave half-written files behind, also when the user cancelled.
                withContext(NonCancellable) { runCatching { DocumentsContract.deleteDocument(resolver, target) } }
            }
            return when (e) {
                is kotlinx.coroutines.CancellationException -> throw e
                is ReadException -> ItemResult.Failed(name, SaveErrorKind.READ_FAILED, e.cause?.message)
                is SecurityException -> ItemResult.Failed(name, SaveErrorKind.PERMISSION_LOST, e.message)
                is Exception -> ItemResult.Failed(name, classifyWriteError(e), e.message)
                else -> throw e
            }
        }
    }

    private fun openInput(item: SharedItem): InputStream = try {
        when (item) {
            is SharedItem.Text -> item.text.byteInputStream()
            is SharedItem.Stream -> resolver.openInputStream(item.uri)
                ?: throw FileNotFoundException("No input stream for ${item.uri}")
        }
    } catch (e: Exception) {
        // SecurityException included: a source we may not read is a read error, not a folder problem.
        throw ReadException(e)
    }

    /** Copies [src] to [dst] and returns the number of bytes written. */
    private suspend fun stream(src: InputStream, dst: OutputStream, onBytes: (Long) -> Unit): Long {
        val buffer = ByteArray(BUFFER_SIZE)
        val ctx = currentCoroutineContext()
        var total = 0L
        var lastReport = 0L
        while (true) {
            ctx.ensureActive()
            val read = try {
                src.read(buffer)
            } catch (e: IOException) {
                throw ReadException(e)
            }
            if (read < 0) break
            dst.write(buffer, 0, read)
            total += read
            val now = SystemClock.elapsedRealtime()
            if (now - lastReport >= PROGRESS_INTERVAL_MS) {
                lastReport = now
                onBytes(total)
            }
        }
        dst.flush()
        onBytes(total)
        return total
    }

    private fun describeStream(item: SharedItem.Stream): SourceInfo {
        var name: String? = null
        var size: Long? = null
        runCatching {
            resolver.query(item.uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !c.isNull(nameIdx)) name = c.getString(nameIdx)
                        if (sizeIdx >= 0 && !c.isNull(sizeIdx)) size = c.getLong(sizeIdx).takeIf { it >= 0 }
                    }
                }
        }
        val mime = runCatching { resolver.getType(item.uri) }.getOrNull()
            ?: item.mimeType?.takeUnless { it.contains('*') }
        val rawName = name ?: item.uri.lastPathSegment?.substringAfterLast('/')
        return SourceInfo(withExtension(FileNameResolver.sanitize(rawName), mime), size, mime)
    }

    /** Adds an extension derived from the MIME type if the name has none (e.g. "IMG_1234"). */
    private fun withExtension(name: String, mime: String?): String {
        if (FileNameResolver.splitExtension(name).second.isNotEmpty() || mime == null) return name
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: return name
        return "$name.$ext"
    }

    /**
     * MIME type for createDocument. It must match the file extension, otherwise providers like
     * ExternalStorageProvider append another extension ("song.opus" -> "song.opus.ogg").
     */
    fun createMimeType(name: String): String {
        val ext = FileNameResolver.splitExtension(name).second.removePrefix(".").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    private fun textFileName(subject: String?): String {
        val base = subject?.takeIf { it.isNotBlank() }?.let { FileNameResolver.sanitize(it.take(80)) }
            ?: ("Text_" + SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.ROOT).format(Date()))
        return "$base.txt"
    }

    private fun listChildNames(treeUri: Uri): Set<String> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri, DocumentsContract.getTreeDocumentId(treeUri)
        )
        val names = HashSet<String>()
        resolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?.use { c -> while (c.moveToNext()) c.getString(0)?.let(names::add) }
        return names
    }

    /** Free space of the storage root the folder lives on, if the provider reports it. */
    private fun availableBytes(treeUri: Uri): Long? = runCatching {
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val projection = arrayOf(
            DocumentsContract.Root.COLUMN_DOCUMENT_ID,
            DocumentsContract.Root.COLUMN_AVAILABLE_BYTES,
        )
        resolver.query(DocumentsContract.buildRootsUri(treeUri.authority), projection, null, null, null)?.use { c ->
            var best: Pair<Int, Long>? = null // (matched prefix length, available bytes)
            while (c.moveToNext()) {
                val rootDocId = c.getString(0) ?: continue
                if (c.isNull(1) || !treeDocId.startsWith(rootDocId)) continue
                if (best == null || rootDocId.length > best.first) best = rootDocId.length to c.getLong(1)
            }
            best?.second
        }
    }.getOrNull()

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
        }
    }.getOrNull()

    private fun classifyWriteError(e: Throwable): SaveErrorKind {
        val noSpace = generateSequence(e) { it.cause }.any { t ->
            (t is ErrnoException && t.errno == OsConstants.ENOSPC) ||
                t.message?.let { it.contains("ENOSPC") || it.contains("No space left", ignoreCase = true) } == true
        }
        return if (noSpace) SaveErrorKind.STORAGE_FULL else SaveErrorKind.WRITE_FAILED
    }

    private class ReadException(cause: Throwable) : IOException(cause)

    private companion object {
        const val BUFFER_SIZE = 256 * 1024
        const val PROGRESS_INTERVAL_MS = 100L
        const val LOW_SPACE_BYTES = 1024L * 1024
    }
}
