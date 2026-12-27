package fi.pomeranssi.bookline.ui.shelves

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.data.repository.SettingsRepository
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.ui.common.SyncCoordinator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class ToReadViewModel(
    settingsRepository: SettingsRepository,
    bookRepository: BookRepository,
    private val syncCoordinator: SyncCoordinator,
) : ViewModel() {
    val isRefreshing: StateFlow<Boolean> = syncCoordinator.isRefreshing
    val lastSyncError: StateFlow<SyncError?> = syncCoordinator.lastError

    val uiState: StateFlow<ToReadUiState> =
        combine(bookRepository.observeToReadBooks(), settingsRepository.isConnected) { books, isConnected ->
            if (isConnected) ToReadUiState.Success(books = books) else ToReadUiState.NotConnected
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ToReadUiState.Loading)

    fun checkSync() = syncCoordinator.checkSync()

    fun refresh() = syncCoordinator.requestSync()
}

sealed interface ToReadUiState {
    data object Loading : ToReadUiState

    data object NotConnected : ToReadUiState

    data class Success(
        val books: List<Book>,
    ) : ToReadUiState
}
