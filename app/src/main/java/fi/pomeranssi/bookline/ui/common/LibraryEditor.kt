package fi.pomeranssi.bookline.ui.common

import android.os.SystemClock
import fi.pomeranssi.bookline.data.network.HardcoverApi
import fi.pomeranssi.bookline.data.network.IGNORED_STATUS_ID
import fi.pomeranssi.bookline.data.network.MAX_FIELDS
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.data.network.SyncException
import fi.pomeranssi.bookline.data.network.UserBookDto
import fi.pomeranssi.bookline.data.network.id
import fi.pomeranssi.bookline.data.network.listRowIds
import fi.pomeranssi.bookline.data.network.listsByBookId
import fi.pomeranssi.bookline.data.network.toBook
import fi.pomeranssi.bookline.data.network.toCatalogBook
import fi.pomeranssi.bookline.data.network.toCatalogBooks
import fi.pomeranssi.bookline.data.network.toEdition
import fi.pomeranssi.bookline.data.network.toReadings
import fi.pomeranssi.bookline.data.repository.BookRepository
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.BookList
import fi.pomeranssi.bookline.domain.model.CatalogBook
import fi.pomeranssi.bookline.domain.model.Edition
import fi.pomeranssi.bookline.domain.model.OrderRow
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import fi.pomeranssi.bookline.domain.model.ToReadOrder
import fi.pomeranssi.bookline.domain.model.fits
import fi.pomeranssi.bookline.domain.model.inDisplayOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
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

    /** The books that the app is adding to the library, by [Book.hardcoverBookId]. */
    private val _addingBookIds = MutableStateFlow(emptySet<Int>())
    val addingBookIds: StateFlow<Set<Int>> = _addingBookIds.asStateFlow()

    /** Why the last change failed, until the user dismisses it or makes a new change. */
    private val _lastError = MutableStateFlow<SyncError?>(null)
    val lastError: StateFlow<SyncError?> = _lastError.asStateFlow()

    /** The order that the user has made on the to-read list, until it is saved or fails. */
    private val _pendingOrder = MutableStateFlow<ToReadOrder?>(null)
    val pendingOrder: StateFlow<ToReadOrder?> = _pendingOrder.asStateFlow()

    /**
     * When each book was last saved from an answer, in the time of [SystemClock.elapsedRealtime]. Used
     * only inside a change, so one at a time.
     */
    private val savedAtMs = mutableMapOf<Int, Long>()

    /** When the app last added or removed each book, by [Book.hardcoverBookId]. Works like [savedAtMs]. */
    private val addedOrRemovedAtMs = mutableMapOf<Int, Long>()

    /** When the app last changed the lists of each book, by [Book.hardcoverBookId]. Works like [savedAtMs]. */
    private val listsChangedAtMs = mutableMapOf<Int, Long>()

    fun dismissError() {
        _lastError.value = null
    }

    /**
     * Searches the catalog of Hardcover.
     *
     * @throws SyncException when the search fails.
     */
    suspend fun search(text: String): List<CatalogBook> = syncCoordinator.read { hardcoverApi.search(it, text) }.toCatalogBooks()

    /**
     * Fetches one book of the catalog with the details that the search results lack.
     *
     * @throws SyncException when the request fails.
     */
    suspend fun fetchCatalogBook(hardcoverBookId: Int): CatalogBook =
        syncCoordinator.read { hardcoverApi.fetchCatalogBook(it, hardcoverBookId) }?.toCatalogBook()
            ?: throw SyncException(SyncError.Other("Hardcover didn't find the book"))

    /**
     * Fetches the editions that the user can choose from. [chosenEditionId] is always one of them, if
     * the book has it.
     *
     * @throws SyncException when the request fails.
     */
    suspend fun fetchEditions(
        hardcoverBookId: Int,
        chosenEditionId: Int?,
    ): List<Edition> =
        syncCoordinator
            .read { hardcoverApi.fetchEditions(it, hardcoverBookId, chosenEditionId) }
            .map { it.toEdition() }
            .inDisplayOrder()

    /**
     * Adds a book of the catalog to the library as one that the user wants to read. If the library in
     * Hardcover has the book already, this keeps the status, the rating and the readings.
     *
     * If [edition] is null, Hardcover chooses the edition of a new book, and an old one keeps its own.
     */
    fun addBook(
        hardcoverBookId: Int,
        edition: Edition? = null,
    ) = change(_addingBookIds, hardcoverBookId) {
        edition?.checkBook(hardcoverBookId)
        // Without the wait, a book that the user removed a moment ago can still look present. The
        // changes to other books don't matter, so adding many books in a row is quick.
        addedOrRemovedAtMs[hardcoverBookId]?.let { waitForReads(it) }
        val library = request { hardcoverApi.fetchLibraryFor(it, hardcoverBookId) }
        val existing = library.userBooks.firstOrNull()
        val row =
            if (existing == null) {
                request { hardcoverApi.addUserBook(it, hardcoverBookId, edition?.id) }
            } else {
                val changes =
                    buildJsonObject {
                        if (existing.statusId == IGNORED_STATUS_ID) put("status_id", ReadingStatus.WantToRead.id)
                        if (edition != null && edition.id != existing.edition?.id) put("edition_id", edition.id)
                    }
                if (changes.isEmpty()) existing else request { hardcoverApi.updateUserBook(it, existing.id, changes) }
            }
        addedOrRemovedAtMs[hardcoverBookId] = SystemClock.elapsedRealtime()
        saveRow(row, lists = library.listsByBookId()[hardcoverBookId].orEmpty())
    }

    /** Adds a reading only if the readings of the book don't fit the status yet. */
    fun setStatus(
        book: Book,
        status: ReadingStatus,
    ) {
        if (status == book.status) return
        changeBook(book.id) {
            val oldReadings = recentlySavedBook(book.id)?.readings ?: fetchRow(book.id).toReadings()
            val changes = buildJsonObject { put("status_id", status.id) }
            val row = request { hardcoverApi.updateUserBook(it, book.id, changes) }
            saveAnswer(row)

            // Hardcover can add a reading also when the user has added the right one already.
            if (status.fits(oldReadings)) {
                val oldIds = oldReadings.map { it.id }.toSet()
                row.toReadings().singleOrNull { it.id !in oldIds }?.let { deleteReading(book.id, it.id) }
            }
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

    fun setEdition(
        book: Book,
        edition: Edition,
    ) {
        if (edition.id == book.editionId) return
        changeBook(book.id) {
            edition.checkBook(book.hardcoverBookId)
            // Without the status, because Hardcover keeps it, and an old one could undo a change that the
            // user made elsewhere.
            val changes = buildJsonObject { put("edition_id", edition.id) }
            saveAnswer(request { hardcoverApi.updateUserBook(it, book.id, changes) })
        }
    }

    /** Hardcover accepts the edition of another book without an error. */
    private fun Edition.checkBook(expectedBookId: Int) {
        if (hardcoverBookId != expectedBookId) throw SyncException(SyncError.Other("The edition belongs to another book"))
    }

    /**
     * Puts a book on lists and takes it off others. If [newListName] isn't null, also makes a private
     * list with that name for the book.
     *
     * Each step is saved when it succeeds, because Hardcover keeps the earlier steps if a later one
     * fails.
     */
    fun changeLists(
        book: Book,
        listsToAdd: List<BookList>,
        listsToRemove: List<BookList>,
        newListName: String?,
    ) = changeBook(book.id) {
        val hardcoverBookId = book.hardcoverBookId
        // The row ids are fetched and not saved, because removing an old row id gives no error, and the
        // app would then show a book as removed although it is still on the list.
        listsChangedAtMs[hardcoverBookId]?.let { waitForReads(it) }
        val library = request { hardcoverApi.fetchLibraryFor(it, hardcoverBookId) }
        val rowIds = library.listRowIds(hardcoverBookId)
        var lists = library.listsByBookId()[hardcoverBookId].orEmpty()
        saveLists(book.id, lists)

        val rowsToDelete = listsToRemove.flatMap { rowIds[it.id].orEmpty() }
        if (rowsToDelete.isNotEmpty()) {
            rowsToDelete.chunked(MAX_FIELDS).forEach { ids ->
                request { hardcoverApi.deleteListRows(it, ids) }
                listsChangedAtMs[hardcoverBookId] = SystemClock.elapsedRealtime()
            }
            val removedIds = listsToRemove.map { it.id }.toSet()
            lists = lists.filter { it.id !in removedIds }
            saveLists(book.id, lists)
        }

        suspend fun add(list: BookList) {
            request { hardcoverApi.addListRows(it, list.id, listOf(hardcoverBookId)) }
            listsChangedAtMs[hardcoverBookId] = SystemClock.elapsedRealtime()
            lists = lists + list
            saveLists(book.id, lists)
        }
        // Adding a book again could move it on the list.
        listsToAdd.filter { it.id !in rowIds }.forEach { add(it) }
        if (newListName != null) {
            val newList = BookList(id = request { hardcoverApi.createList(it, newListName) }, name = newListName)
            save { bookRepository.saveList(newList) }
            add(newList)
        }
    }

    /** Doesn't set [savedAtMs], because the lists don't tell whether the saved status is up to date. */
    private suspend fun SyncCoordinator.Change.saveLists(
        bookId: Int,
        lists: List<BookList>,
    ) {
        savedBook(bookId)?.let { book -> save { bookRepository.saveBook(book.copy(lists = lists)) } }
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
    ) = changeBook(bookId) { deleteReading(bookId, readingId) }

    private suspend fun SyncCoordinator.Change.deleteReading(
        bookId: Int,
        readingId: Int,
    ) {
        request { hardcoverApi.deleteReading(it, readingId) }
        // The answer has no book. Hardcover changes nothing else in the book.
        savedBook(bookId)?.let { book ->
            save { bookRepository.saveBook(book.copy(readings = book.readings.filter { it.id != readingId })) }
            savedAtMs[bookId] = SystemClock.elapsedRealtime()
        }
    }

    fun removeBook(bookId: Int) =
        changeBook(bookId) {
            val hardcoverBookId = savedBook(bookId)?.hardcoverBookId
            request { hardcoverApi.deleteUserBook(it, bookId) }
            hardcoverBookId?.let { addedOrRemovedAtMs[it] = SystemClock.elapsedRealtime() }
            save { bookRepository.deleteBook(bookId) }
        }

    /**
     * Moves a book on the to-read list. The user can go on moving books while an earlier move is being
     * saved, and then only the newest order counts. [saved] is the order of the saved books.
     */
    fun moveToReadBook(
        saved: ToReadOrder,
        hardcoverBookId: Int,
        toIndex: Int,
    ) {
        _lastError.value = null
        _pendingOrder.update { (it?.updatedTo(saved) ?: saved).move(hardcoverBookId, toIndex) }
        scope.launch {
            syncCoordinator.change { savePendingOrder() }?.let { _lastError.value = it }
        }
    }

    private suspend fun SyncCoordinator.Change.savePendingOrder() {
        // Null when an earlier save has saved this move too, or has failed.
        val order = _pendingOrder.value ?: return
        var isSaved = false
        try {
            saveOrder(order)
            isSaved = true
        } finally {
            delay(SCREEN_UPDATE_MS)
            // After a failure, the screen shows what Hardcover has, so newer moves have to go too.
            if (isSaved) _pendingOrder.compareAndSet(order, null) else _pendingOrder.value = null
        }
    }

    private suspend fun SyncCoordinator.Change.saveOrder(order: ToReadOrder) {
        while (true) {
            val rowIds = bookRepository.unneededOrderRows().map { it.id }.take(MAX_FIELDS)
            if (rowIds.isEmpty()) break
            request { hardcoverApi.deleteListRows(it, rowIds) }
            save { bookRepository.deleteOrderRows(rowIds) }
        }

        while (true) {
            val saved = ToReadOrder.of(bookRepository.observeToReadBooks().first())
            val step = order.updatedTo(saved).nextStep(saved)
            if (step.placedIds == saved.placedIds) return

            val listId = orderListId()
            var rows = bookRepository.orderRows()
            if (step.idsToAdd.isNotEmpty()) {
                val newRowIds = request { hardcoverApi.addListRows(it, listId, step.idsToAdd) }
                val end = (rows.maxOfOrNull { it.position } ?: -1) + 1
                rows = rows + step.idsToAdd.mapIndexed { index, id -> OrderRow(newRowIds.getValue(id), id, end + index) }
                val rowsAfterAdd = rows
                save { bookRepository.replaceOrderRows(rowsAfterAdd) }
            }
            val rowsByBookId = rows.associateBy { it.hardcoverBookId }
            val newRows = step.placedIds.mapIndexed { index, id -> rowsByBookId.getValue(id).copy(position = index) }
            request { token -> hardcoverApi.setListOrder(token, listId, newRows.map { it.id }) }
            save { bookRepository.replaceOrderRows(newRows) }
        }
    }

    /** Finds the order list, or makes it if there is none. */
    private suspend fun SyncCoordinator.Change.orderListId(): Int {
        bookRepository.orderListId()?.let { return it }
        // The saved books can be old, and the app must not make a second list.
        waitForReads()
        val listId = request(hardcoverApi::fetchOrderListId) ?: request(hardcoverApi::createOrderList)
        save { bookRepository.setOrderListId(listId) }
        return listId
    }

    private fun changeBook(
        bookId: Int,
        block: suspend SyncCoordinator.Change.() -> Unit,
    ) = change(_savingBookIds, bookId, block)

    /** Runs a change, and keeps [id] in [unfinishedIds] until the change ends. */
    private fun change(
        unfinishedIds: MutableStateFlow<Set<Int>>,
        id: Int,
        block: suspend SyncCoordinator.Change.() -> Unit,
    ) {
        _lastError.value = null
        unfinishedIds.update { it + id }
        scope.launch {
            try {
                syncCoordinator.change(block)?.let { _lastError.value = it }
            } finally {
                unfinishedIds.update { it - id }
            }
        }
    }

    /** The status that the book has in Hardcover. */
    private suspend fun SyncCoordinator.Change.currentStatusId(bookId: Int): Int =
        recentlySavedBook(bookId)?.status?.id ?: fetchRow(bookId).statusId

    /**
     * The saved book, if the app changed it a moment ago. It is then newer than what a read may return.
     * Otherwise null, because the user can have changed the book elsewhere.
     */
    private suspend fun recentlySavedBook(bookId: Int): Book? {
        val savedMs = savedAtMs[bookId] ?: return null
        return if (SystemClock.elapsedRealtime() - savedMs < SyncCoordinator.READ_LAG_MS) savedBook(bookId) else null
    }

    private suspend fun SyncCoordinator.Change.fetchRow(bookId: Int): UserBookDto =
        request { hardcoverApi.fetchUserBook(it, bookId) }
            ?: throw SyncException(SyncError.Other("The book isn't in the library"))

    /** Saves the row of the library in the answer. The answer doesn't have the lists of the book. */
    private suspend fun SyncCoordinator.Change.saveAnswer(row: UserBookDto) = saveRow(row, lists = savedBook(row.id)?.lists.orEmpty())

    private suspend fun SyncCoordinator.Change.saveRow(
        row: UserBookDto,
        lists: List<BookList>,
    ) {
        val book = row.toBook(lists)
        save { bookRepository.saveBook(book) }
        savedAtMs[book.id] = SystemClock.elapsedRealtime()
    }

    private suspend fun savedBook(id: Int): Book? = bookRepository.observeBook(id).first()

    private companion object {
        /**
         * How long [pendingOrder] stays after the save. The screens get the saved books a moment later
         * than the database, and would show the old order in between.
         */
        const val SCREEN_UPDATE_MS = 300L
    }
}
