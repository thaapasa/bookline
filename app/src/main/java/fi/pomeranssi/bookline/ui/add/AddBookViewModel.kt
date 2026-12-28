package fi.pomeranssi.bookline.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.network.SyncException
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.domain.model.CatalogBook
import fi.pomeranssi.bookline.ui.common.LibraryEditor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Searches the catalog of Hardcover, and adds books to the user's library. */
class AddBookViewModel(
    bookRepository: BookRepository,
    private val libraryEditor: LibraryEditor,
) : ViewModel() {
    val searchQuery = MutableStateFlow("")

    private val _uiState = MutableStateFlow<AddBookUiState>(AddBookUiState.Start)
    val uiState: StateFlow<AddBookUiState> = _uiState.asStateFlow()

    /** The ids of the saved books, by their ids in the catalog. */
    val libraryBookIds: StateFlow<Map<Int, Int>> =
        bookRepository
            .observeBooks()
            .map { books -> books.associate { it.hardcoverBookId to it.id } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** The books that the app is adding, by their ids in the catalog. */
    val addingBookIds: StateFlow<Set<Int>> = libraryEditor.addingBookIds

    private var searchJob: Job? = null

    fun search() {
        val text = searchQuery.value.trim()
        if (text.isEmpty()) return
        searchJob?.cancel()
        _uiState.value = AddBookUiState.Searching
        searchJob =
            viewModelScope.launch {
                _uiState.value =
                    try {
                        AddBookUiState.Results(libraryEditor.search(text))
                    } catch (e: SyncException) {
                        AddBookUiState.Failed(e.error)
                    }
            }
    }

    fun add(book: CatalogBook) = libraryEditor.addBook(book.hardcoverBookId)
}

sealed interface AddBookUiState {
    /** The user hasn't searched yet. */
    data object Start : AddBookUiState

    data object Searching : AddBookUiState

    data class Results(
        val books: List<CatalogBook>,
    ) : AddBookUiState

    data class Failed(
        val error: SyncError,
    ) : AddBookUiState
}
