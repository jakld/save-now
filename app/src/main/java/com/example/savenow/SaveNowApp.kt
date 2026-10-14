package com.example.savenow

import android.app.Application
import com.example.savenow.data.FileSaver
import com.example.savenow.data.FolderAccess
import com.example.savenow.data.SettingsRepository

class SaveNowApp : Application() {
    val settings by lazy { SettingsRepository(this) }
    val folderAccess by lazy { FolderAccess(this) }
    val fileSaver by lazy { FileSaver(this) }
}
