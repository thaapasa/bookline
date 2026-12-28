package fi.pomeranssi.bookline.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.Edition
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import fi.pomeranssi.bookline.ui.common.LibraryEditor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

class BookDetailViewModel(
    bookRepository: BookRepository,
    private val libraryEditor: LibraryEditor,
    private val bookId: Int,
) : ViewModel() {
    val uiState: StateFlow<BookDetailUiState> =
        combine(bookRepository.observeBook(bookId), libraryEditor.savingBookIds) { book, savingBookIds ->
            if (book != null) {
                BookDetailUiState.Success(book = book, isSaving = bookId in savingBookIds)
            } else {
                BookDetailUiState.Gone
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BookDetailUiState.Loading)

    val editionPicker = EditionPicker(viewModelScope, libraryEditor)

    fun setStatus(
        book: Book,
        status: ReadingStatus,
    ) = libraryEditor.setStatus(book, status)

    fun setRating(rating: Double?) = libraryEditor.setRating(bookId, rating)

    fun setEdition(
        book: Book,
        edition: Edition,
    ) = libraryEditor.setEdition(book, edition)

    fun setReadingDates(
        reading: Reading,
        startedAt: LocalDate?,
        finishedAt: LocalDate?,
    ) = libraryEditor.setReadingDates(bookId, reading, startedAt, finishedAt)

    fun addReading(
        startedAt: LocalDate?,
        finishedAt: LocalDate?,
    ) = libraryEditor.addReading(bookId, startedAt, finishedAt)

    fun removeReading(reading: Reading) = libraryEditor.removeReading(bookId, reading.id)

    fun removeBook() = libraryEditor.removeBook(bookId)
}

sealed interface BookDetailUiState {
    data object Loading : BookDetailUiState

    /** A sync or the user has removed the book. */
    data object Gone : BookDetailUiState

    data class Success(
        val book: Book,
        /** Whether a change to the book is on its way to Hardcover. */
        val isSaving: Boolean,
    ) : BookDetailUiState
}
