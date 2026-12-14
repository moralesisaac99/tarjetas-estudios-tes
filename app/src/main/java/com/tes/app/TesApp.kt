package com.tes.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import com.tes.app.core.data.database.TesDao
import com.tes.app.core.data.database.TesDatabase
import com.tes.app.core.data.export.MarkdownExporter
import com.tes.app.core.data.preferences.TesPreferences
import com.tes.app.core.di.AppContainer
import com.tes.app.core.di.AppContainerProvider
import com.tes.app.core.media.VisualResolver
import com.tes.app.core.media.local_store.LocalMediaStore
import com.tes.app.core.media.open_image_fetcher.WikimediaImageFetcher
import com.tes.app.core.sync.folder_watcher.SafFolderScanner
import com.tes.app.core.sync.folder_watcher.SafSyncWorker
import com.tes.app.core.sync.importer.PackImporter
import com.tes.app.feature.notifications.MicroDefNotificationWorker
import com.tes.app.feature.notifications.NotificationActionReceiver
import com.tes.app.feature.notifications.NotificationScheduler

class DefaultAppContainer(context: Context) : AppContainer {

    private val database: TesDatabase = Room.databaseBuilder(
        context.applicationContext,
        TesDatabase::class.java,
        "tes_database.db"
    ).fallbackToDestructiveMigration().build()

    override val dao: TesDao = database.tesDao()
    override val preferences: TesPreferences = TesPreferences(context)
    override val packImporter: PackImporter = PackImporter(dao)

    private val mediaStore: LocalMediaStore = LocalMediaStore(context)
    private val wikiFetcher: WikimediaImageFetcher = WikimediaImageFetcher(mediaStore)

    override val folderScanner: SafFolderScanner = SafFolderScanner(
        context = context,
        packImporter = packImporter,
        mediaStore = mediaStore
    )

    override val visualResolver: VisualResolver = VisualResolver(
        mediaStore = mediaStore,
        wikiFetcher = wikiFetcher,
        dao = dao
    )

    val markdownExporter: MarkdownExporter = MarkdownExporter(dao)
}

class TesApp : Application(), AppContainerProvider, Configuration.Provider {

    lateinit var appContainer: DefaultAppContainer
        private set

    override val container: AppContainer
        get() = appContainer

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(TesWorkerFactory(appContainer))
            .build()

    override fun onCreate() {
        super.onCreate()
        appContainer = DefaultAppContainer(this)
        NotificationScheduler.ensureChannel(this)

        val settings = appContainer.preferences.state.value
        NotificationScheduler.schedulePeriodic(
            context = this,
            intervalMinutes = settings.notificationIntervalMinutes,
            courseFilter = settings.activeCourseFilter,
            replaceExisting = false
        )
        if (settings.safFolderUri != null) {
            SafSyncWorker.schedulePeriodic(
                context = this,
                intervalHours = settings.syncIntervalHours,
                replaceExisting = false
            )
        }
    }
}

private class TesWorkerFactory(
    private val container: AppContainer
) : WorkerFactory() {

    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters
    ): ListenableWorker? {
        return when (workerClassName) {
            MicroDefNotificationWorker::class.java.name -> MicroDefNotificationWorker(
                appContext = appContext,
                params = workerParameters,
                dao = container.dao,
                detailActivityClass = MainActivity::class.java,
                actionReceiverClass = NotificationActionReceiver::class.java
            )
            else -> null
        }
    }
}
