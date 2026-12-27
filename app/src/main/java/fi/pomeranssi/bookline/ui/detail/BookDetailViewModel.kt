package fi.pomeranssi.bookline.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.domain.model.Book
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class BookDetailViewModel(
    bookRepository: BookRepository,
    bookId: Int,
) : ViewModel() {
    val uiState: StateFlow<BookDetailUiState> =
        bookRepository
            .observeBook(bookId)
            .map { book -> if (book != null) BookDetailUiState.Success(book) else BookDetailUiState.Gone }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BookDetailUiState.Loading)
}

sealed interface BookDetailUiState {
    data object Loading : BookDetailUiState

    /** A sync has removed the book. */
    data object Gone : BookDetailUiState

    data class Success(
        val book: Book,
    ) : BookDetailUiState
}
