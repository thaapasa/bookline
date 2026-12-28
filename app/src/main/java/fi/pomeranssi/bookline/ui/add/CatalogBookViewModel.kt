package fi.pomeranssi.bookline.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.network.SyncException
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.domain.model.CatalogBook
import fi.pomeranssi.bookline.domain.model.Edition
import fi.pomeranssi.bookline.ui.common.LibraryEditor
import fi.pomeranssi.bookline.ui.detail.EditionPicker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Shows a book of the catalog that the user's library doesn't have yet. */
class CatalogBookViewModel(
    bookRepository: BookRepository,
    private val libraryEditor: LibraryEditor,
    private val hardcoverBookId: Int,
) : ViewModel() {
    private val _uiState = MutableStateFlow<CatalogBookUiState>(CatalogBookUiState.Loading)
    val uiState: StateFlow<CatalogBookUiState> = _uiState.asStateFlow()

    /** The id of the saved book, or null as long as the user's library doesn't have the book. */
    val libraryBookId: StateFlow<Int?> =
        bookRepository
            .observeBooks()
            .map { books -> books.firstOrNull { it.hardcoverBookId == hardcoverBookId }?.id }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The series that have a page in the app. */
    val librarySeriesIds: StateFlow<Set<Int>> =
        bookRepository
            .observeBooks()
            .map { books -> books.flatMap { it.series }.map { it.seriesId }.toSet() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val isAdding: StateFlow<Boolean> =
        libraryEditor.addingBookIds
            .map { hardcoverBookId in it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val editionPicker = EditionPicker(viewModelScope, libraryEditor)

    /** The edition to add, or null if Hardcover chooses it. */
    private val _chosenEdition = MutableStateFlow<Edition?>(null)
    val chosenEdition: StateFlow<Edition?> = _chosenEdition.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.value = CatalogBookUiState.Loading
        viewModelScope.launch {
            _uiState.value =
                try {
                    CatalogBookUiState.Success(libraryEditor.fetchCatalogBook(hardcoverBookId))
                } catch (e: SyncException) {
                    CatalogBookUiState.Failed(e.error)
                }
        }
    }

    fun chooseEdition(edition: Edition) {
        _chosenEdition.value = edition
    }

    fun add() = libraryEditor.addBook(hardcoverBookId, chosenEdition.value)
}

sealed interface CatalogBookUiState {
    data object Loading : CatalogBookUiState

    data class Success(
        val book: CatalogBook,
    ) : CatalogBookUiState

    data class Failed(
        val error: SyncError,
    ) : CatalogBookUiState
}
