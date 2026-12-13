package io.github.jakld.savenow.domain

import android.net.Uri

enum class SaveMode { ALWAYS_DEFAULT, ASK_EVERY_TIME }

/** Something another app shared with us. */
sealed interface SharedItem {
    data class Stream(val uri: Uri, val mimeType: String?) : SharedItem
    data class Text(val text: String, val subject: String?) : SharedItem
}

enum class SaveErrorKind { READ_FAILED, STORAGE_FULL, PERMISSION_LOST, WRITE_FAILED }

sealed interface ItemResult {
    val name: String

    data class Saved(override val name: String, val uri: Uri) : ItemResult
    data class Failed(override val name: String, val kind: SaveErrorKind, val detail: String?) : ItemResult
}

data class SaveProgress(
    val index: Int,          // 0-based index of the item being copied
    val total: Int,
    val currentName: String,
    val bytesCopied: Long,
    val bytesTotal: Long?,   // null when the source doesn't report a size
)

data class SaveSummary(val folderLabel: String, val results: List<ItemResult>) {
    val saved get() = results.filterIsInstance<ItemResult.Saved>()
    val failed get() = results.filterIsInstance<ItemResult.Failed>()
}

data class RecentFile(val name: String, val folderLabel: String, val savedAt: Long, val uri: String)
