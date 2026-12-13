package io.github.jakld.savenow.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.jakld.savenow.domain.RecentFile
import io.github.jakld.savenow.domain.SaveMode
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import java.io.IOException
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class Settings(val folderUri: Uri?, val mode: SaveMode, val recent: List<RecentFile>)

class SettingsRepository(context: Context) {

    private val store = context.applicationContext.dataStore

    val settings: Flow<Settings> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }.map { prefs ->
        Settings(
            folderUri = prefs[KEY_FOLDER]?.let(Uri::parse),
            mode = prefs[KEY_MODE]?.let { runCatching { SaveMode.valueOf(it) }.getOrNull() }
                ?: SaveMode.ALWAYS_DEFAULT,
            recent = decodeRecent(prefs[KEY_RECENT]),
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun setFolder(uri: Uri?) {
        store.edit { if (uri == null) it.remove(KEY_FOLDER) else it[KEY_FOLDER] = uri.toString() }
    }

    suspend fun setMode(mode: SaveMode) {
        store.edit { it[KEY_MODE] = mode.name }
    }

    /** Best effort: the history is a convenience and must never fail a save (e.g. disk full). */
    suspend fun addRecent(files: List<RecentFile>) {
        if (files.isEmpty()) return
        runCatching { addRecentOrThrow(files) }
    }

    private suspend fun addRecentOrThrow(files: List<RecentFile>) {
        store.edit { prefs ->
            val merged = (files.sortedByDescending { it.savedAt } + decodeRecent(prefs[KEY_RECENT]))
                .take(MAX_RECENT)
            prefs[KEY_RECENT] = encodeRecent(merged)
        }
    }

    suspend fun clearRecent() {
        store.edit { it.remove(KEY_RECENT) }
    }

    private fun encodeRecent(list: List<RecentFile>): String = JSONArray().apply {
        list.forEach {
            put(
                JSONObject()
                    .put("n", it.name)
                    .put("f", it.folderLabel)
                    .put("t", it.savedAt)
                    .put("u", it.uri)
            )
        }
    }.toString()

    private fun decodeRecent(raw: String?): List<RecentFile> {
        if (raw.isNullOrEmpty()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { i ->
                val o = array.getJSONObject(i)
                RecentFile(o.getString("n"), o.optString("f"), o.getLong("t"), o.optString("u"))
            }
        }.getOrDefault(emptyList())
    }

    private companion object {
        val KEY_FOLDER = stringPreferencesKey("folder_uri")
        val KEY_MODE = stringPreferencesKey("save_mode")
        val KEY_RECENT = stringPreferencesKey("recent_files")
        const val MAX_RECENT = 50
    }
}
