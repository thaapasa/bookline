package fi.pomeranssi.bookline

import android.app.Application
import android.content.Context
import fi.pomeranssi.bookline.data.db.BooklineDatabase
import fi.pomeranssi.bookline.data.network.HardcoverApi
import fi.pomeranssi.bookline.data.network.HardcoverAuth
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.data.repository.SettingsRepository
import fi.pomeranssi.bookline.ui.common.SyncCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BooklineApplication : Application() {
    /** Lives as long as the app. */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(applicationContext)
    }

    val bookRepository: BookRepository by lazy {
        BookRepository(BooklineDatabase.create(applicationContext).libraryDao())
    }

    val syncCoordinator: SyncCoordinator by lazy {
        SyncCoordinator(settingsRepository, bookRepository, HardcoverApi(), HardcoverAuth(), applicationScope)
    }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch(Dispatchers.IO) { settingsRepository.deleteOldData() }
    }
}

val Context.booklineApp: BooklineApplication
    get() = applicationContext as BooklineApplication
