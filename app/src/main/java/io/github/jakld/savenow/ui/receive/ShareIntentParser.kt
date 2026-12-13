package io.github.jakld.savenow.ui.receive

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import io.github.jakld.savenow.domain.SharedItem

/** Extracts the shared files (or text) from an ACTION_SEND / ACTION_SEND_MULTIPLE intent. */
object ShareIntentParser {

    fun parse(intent: Intent?): List<SharedItem> {
        if (intent == null) return emptyList()
        val type = intent.type
        val uris: List<Uri> = when (intent.action) {
            Intent.ACTION_SEND ->
                listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE ->
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> return emptyList()
        }.ifEmpty { clipDataUris(intent) }

        if (uris.isNotEmpty()) {
            return uris.distinct().map { SharedItem.Stream(it, type) }
        }

        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
        val texts: List<CharSequence> = when (intent.action) {
            Intent.ACTION_SEND_MULTIPLE -> intent.getCharSequenceArrayListExtra(Intent.EXTRA_TEXT).orEmpty()
            else -> listOfNotNull(intent.getCharSequenceExtra(Intent.EXTRA_TEXT))
        }
        return texts.map { it.toString() }
            .filter { it.isNotBlank() }
            .map { SharedItem.Text(it, subject) }
    }

    /** Some apps only put the uris into ClipData (which also carries the read grant). */
    private fun clipDataUris(intent: Intent): List<Uri> {
        val clip = intent.clipData ?: return emptyList()
        return (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
    }
}
