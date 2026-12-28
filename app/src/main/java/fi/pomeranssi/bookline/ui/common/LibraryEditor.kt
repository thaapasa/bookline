package fi.pomeranssi.bookline.ui.common

import android.os.SystemClock
import fi.pomeranssi.bookline.data.network.HardcoverApi
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.network.SyncException
import fi.pomeranssi.bookline.data.network.UserBookDto
import fi.pomeranssi.bookline.data.network.id
import fi.pomeranssi.bookline.data.network.toBook
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate

/**
 * Changes the user's library, first in Hardcover and then in the saved books. All ViewModels share
 * one instance.
 *
 * The saved book comes from the answer of Hardcover, because Hardcover changes readings and statuses
 * on its own. The work runs in [scope], which lives as long as the app, so it goes on when the user
 * leaves the screen that started it.
 */
class LibraryEditor(
    private val bookRepository: BookRepository,
    private val hardcoverApi: HardcoverApi,
    private val syncCoordinator: SyncCoordinator,
    private val scope: CoroutineScope,
) {
    /** The books with a change that isn't finished, by [Book.id]. */
    private val _savingBookIds = MutableStateFlow(emptySet<Int>())
    val savingBookIds: StateFlow<Set<Int>> = _savingBookIds.asStateFlow()

    /** Why the last change failed, until the user dismisses it or makes a new change. */
    private val _lastError = MutableStateFlow<SyncError?>(null)
    val lastError: StateFlow<SyncError?> = _lastError.asStateFlow()

    /**
     * When each book was last saved from an answer, in the time of [SystemClock.elapsedRealtime]. Used
     * only inside a change, so one at a time.
     */
    private val savedAtMs = mutableMapOf<Int, Long>()

    fun dismissError() {
        _lastError.value = null
    }

    fun setStatus(
        book: Book,
        status: ReadingStatus,
    ) {
        if (status == book.status) return
        changeBook(book.id) {
            val changes = buildJsonObject { put("status_id", status.id) }
            saveAnswer(request { hardcoverApi.updateUserBook(it, book.id, changes) })
        }
    }

    /** Null clears the rating. */
    fun setRating(
        bookId: Int,
        rating: Double?,
    ) = changeBook(bookId) {
        // Without the status, Hardcover can mark the book as read. An old status could undo a change
        // that the user made elsewhere.
        val statusId = currentStatusId(bookId)
        val changes =
            buildJsonObject {
                put("rating", rating)
                put("status_id", statusId)
            }
        saveAnswer(request { hardcoverApi.updateUserBook(it, bookId, changes) })
    }

    /** Null clears a date. */
    fun setReadingDates(
        bookId: Int,
        reading: Reading,
        startedAt: LocalDate?,
        finishedAt: LocalDate?,
    ) {
        val changes =
            buildJsonObject {
                if (startedAt != reading.startedAt) put("started_at", startedAt?.toString())
                if (finishedAt != reading.finishedAt) put("finished_at", finishedAt?.toString())
            }
        if (changes.isEmpty()) return
        changeBook(bookId) {
            saveAnswer(request { hardcoverApi.updateReading(it, reading.id, changes) })
        }
    }

    fun addReading(
        bookId: Int,
        startedAt: LocalDate?,
        finishedAt: LocalDate?,
    ) = changeBook(bookId) {
        val dates =
            buildJsonObject {
                put("started_at", startedAt?.toString())
                put("finished_at", finishedAt?.toString())
            }
        saveAnswer(request { hardcoverApi.addReading(it, bookId, dates) })
    }

    fun removeReading(
        bookId: Int,
        readingId: Int,
    ) = changeBook(bookId) {
        request { hardcoverApi.deleteReading(it, readingId) }
        // The answer has no book. Hardcover changes nothing else in the book.
        savedBook(bookId)?.let { book ->
            save { bookRepository.saveBook(book.copy(readings = book.readings.filter { it.id != readingId })) }
        }
    }

    fun removeBook(bookId: Int) =
        changeBook(bookId) {
            request { hardcoverApi.deleteUserBook(it, bookId) }
            save { bookRepository.deleteBook(bookId) }
        }

    private fun changeBook(
        bookId: Int,
        block: suspend SyncCoordinator.Change.() -> Unit,
    ) {
        _lastError.value = null
        _savingBookIds.update { it + bookId }
        scope.launch {
            try {
                syncCoordinator.change(block)?.let { _lastError.value = it }
            } finally {
                _savingBookIds.update { it - bookId }
            }
        }
    }

    /**
     * The status that the book has in Hardcover. Right after a change of the same book, the saved
     * status is newer than what a read may return.
     */
    private suspend fun SyncCoordinator.Change.currentStatusId(bookId: Int): Int {
        val savedMs = savedAtMs[bookId]
        if (savedMs != null && SystemClock.elapsedRealtime() - savedMs < SyncCoordinator.READ_LAG_MS) {
            savedBook(bookId)?.let { return it.status.id }
        }
        return request { hardcoverApi.fetchUserBook(it, bookId) }?.statusId
            ?: throw SyncException(SyncError.Other("The book isn't in the library"))
    }

    /** Saves the row of the library in the answer. The answer doesn't have the lists of the book. */
    private suspend fun SyncCoordinator.Change.saveAnswer(row: UserBookDto) {
        val book = row.toBook(lists = savedBook(row.id)?.lists.orEmpty())
        save { bookRepository.saveBook(book) }
        savedAtMs[book.id] = SystemClock.elapsedRealtime()
    }

    private suspend fun savedBook(id: Int): Book? = bookRepository.observeBook(id).first()
}
