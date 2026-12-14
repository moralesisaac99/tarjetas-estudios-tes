package com.tes.app.core.di

import com.tes.app.core.data.database.TesDao
import com.tes.app.core.data.preferences.TesPreferences
import com.tes.app.core.media.VisualResolver
import com.tes.app.core.sync.folder_watcher.SafFolderScanner
import com.tes.app.core.sync.importer.PackImporter

interface AppContainer {
    val dao: TesDao
    val preferences: TesPreferences
    val packImporter: PackImporter
    val folderScanner: SafFolderScanner
    val visualResolver: VisualResolver
}

interface AppContainerProvider {
    val container: AppContainer
}
