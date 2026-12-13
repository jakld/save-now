package io.github.jakld.savenow

import android.app.Application
import io.github.jakld.savenow.data.FileSaver
import io.github.jakld.savenow.data.FolderAccess
import io.github.jakld.savenow.data.SettingsRepository

class SaveNowApp : Application() {
    val settings by lazy { SettingsRepository(this) }
    val folderAccess by lazy { FolderAccess(this) }
    val fileSaver by lazy { FileSaver(this) }
}
