package fi.pomeranssi.bookline.ui.shelves

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.data.repository.SettingsRepository
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.ToReadOrder
import fi.pomeranssi.bookline.ui.common.LibraryEditor
import fi.pomeranssi.bookline.ui.common.SyncCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class ToReadViewModel(
    settingsRepository: SettingsRepository,
    bookRepository: BookRepository,
    private val syncCoordinator: SyncCoordinator,
    private val libraryEditor: LibraryEditor,
) : ViewModel() {
    val isRefreshing: StateFlow<Boolean> = syncCoordinator.isRefreshing
    val lastSyncError: StateFlow<SyncError?> = syncCoordinator.lastError

    private val isReordering = MutableStateFlow(false)

    val uiState: StateFlow<ToReadUiState> =
        combine(
            bookRepository.observeToReadBooks(),
            settingsRepository.isConnected,
            libraryEditor.pendingOrder,
            isReordering,
        ) { books, isConnected, pendingOrder, isReordering ->
            if (isConnected) {
                val savedOrder = ToReadOrder.of(books)
                ToReadUiState.Success(
                    books = if (pendingOrder != null) books.inOrder(pendingOrder.updatedTo(savedOrder)) else books,
                    savedOrder = savedOrder,
                    isSavingOrder = pendingOrder != null,
                    isReordering = isReordering && books.size > 1,
                )
            } else {
                ToReadUiState.NotConnected
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ToReadUiState.Loading)

    fun checkSync() = syncCoordinator.checkSync()

    fun refresh() = syncCoordinator.requestSync()

    fun setReordering(isOn: Boolean) {
        isReordering.value = isOn
    }

    /** Moves [book] to [toIndex] on the list. */
    fun move(
        book: Book,
        toIndex: Int,
    ) {
        val state = uiState.value as? ToReadUiState.Success ?: return
        libraryEditor.moveToReadBook(state.savedOrder, book.hardcoverBookId, toIndex)
    }

    private fun List<Book>.inOrder(order: ToReadOrder): List<Book> {
        val booksById = associateBy { it.hardcoverBookId }
        return order.bookIds.map(booksById::getValue)
    }
}

sealed interface ToReadUiState {
    data object Loading : ToReadUiState

    data object NotConnected : ToReadUiState

    data class Success(
        /** In the order that the user has made, also while the app is saving it. */
        val books: List<Book>,
        /** The order of the saved books. */
        val savedOrder: ToReadOrder,
        val isSavingOrder: Boolean,
        /** Whether the user can drag the books. */
        val isReordering: Boolean,
    ) : ToReadUiState
}
