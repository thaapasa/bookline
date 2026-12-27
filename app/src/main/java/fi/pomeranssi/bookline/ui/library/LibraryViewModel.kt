package fi.pomeranssi.bookline.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.data.repository.SettingsRepository
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.BookList
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import fi.pomeranssi.bookline.ui.common.SyncCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class LibraryViewModel(
    settingsRepository: SettingsRepository,
    bookRepository: BookRepository,
    private val syncCoordinator: SyncCoordinator,
) : ViewModel() {
    val isRefreshing: StateFlow<Boolean> = syncCoordinator.isRefreshing
    val lastSyncError: StateFlow<SyncError?> = syncCoordinator.lastError

    val searchQuery = MutableStateFlow("")
    val selectedStatus = MutableStateFlow<ReadingStatus?>(null)
    private val chosenListFilter = MutableStateFlow<ListFilter?>(null)

    val uiState: StateFlow<LibraryUiState> =
        combine(bookRepository.observeBooks(), settingsRepository.isConnected) { books, isConnected ->
            if (isConnected) {
                LibraryUiState.Success(
                    books = books,
                    lists = books.flatMap { it.lists }.distinct().sortedBy { it.name.lowercase() },
                )
            } else {
                LibraryUiState.NotConnected
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState.Loading)

    /** Null also when a sync has removed the list that the user chose. */
    val listFilter: StateFlow<ListFilter?> =
        combine(uiState, chosenListFilter) { state, filter ->
            val lists = (state as? LibraryUiState.Success)?.lists.orEmpty()
            filter.takeIf { it !is ListFilter.OnList || lists.any { list -> list.id == it.listId } }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val filteredBooks: StateFlow<List<Book>> =
        combine(uiState, searchQuery, selectedStatus, listFilter) { state, query, status, filter ->
            (state as? LibraryUiState.Success)
                ?.books
                .orEmpty()
                .filter { book ->
                    (status == null || book.status == status) &&
                        (filter == null || filter.matches(book)) &&
                        (
                            query.isBlank() ||
                                book.title.contains(query, ignoreCase = true) ||
                                book.authors.any { it.contains(query, ignoreCase = true) }
                        )
                }.sortedBy { it.title.lowercase() }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectList(filter: ListFilter?) {
        chosenListFilter.value = filter
    }

    fun checkSync() = syncCoordinator.checkSync()

    fun refresh() = syncCoordinator.requestSync()
}

sealed interface ListFilter {
    fun matches(book: Book): Boolean

    /** The books that are on none of the user's lists. */
    data object OnNoList : ListFilter {
        override fun matches(book: Book) = book.lists.isEmpty()
    }

    data class OnList(
        val listId: Int,
    ) : ListFilter {
        override fun matches(book: Book) = book.lists.any { it.id == listId }
    }
}

sealed interface LibraryUiState {
    data object Loading : LibraryUiState

    data object NotConnected : LibraryUiState

    data class Success(
        val books: List<Book>,
        /** The user's lists that have a book in the library. */
        val lists: List<BookList>,
    ) : LibraryUiState
}
