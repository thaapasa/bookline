package fi.pomeranssi.bookline.ui.shelves

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.data.repository.SettingsRepository
import fi.pomeranssi.bookline.domain.model.ToReadBookItem
import fi.pomeranssi.bookline.ui.common.SyncCoordinator
import fi.pomeranssi.bookline.ui.common.SyncResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class ToReadViewModel(
    private val settingsRepository: SettingsRepository,
    private val bookRepository: BookRepository,
    private val syncCoordinator: SyncCoordinator,
) : ViewModel() {
    val books: Flow<List<ToReadBookItem>> = bookRepository.observeToReadBooks()

    val isFeedConfigured: Boolean get() = settingsRepository.isFeedConfigured

    val isRefreshing: StateFlow<Boolean> = syncCoordinator.isRefreshing
    val lastSyncResult: StateFlow<SyncResult> = syncCoordinator.lastSyncResult

    fun clearSyncError() = syncCoordinator.clearError()

    fun refresh() {
        syncCoordinator.requestSync(viewModelScope)
    }
}
