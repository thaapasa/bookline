package fi.pomeranssi.bookline.data.repository

import fi.pomeranssi.bookline.data.db.BookRow
import fi.pomeranssi.bookline.data.db.LibraryDao
import fi.pomeranssi.bookline.data.db.SyncInfoEntity
import fi.pomeranssi.bookline.data.db.ToReadPlaceEntity
import fi.pomeranssi.bookline.data.db.UserListEntity
import fi.pomeranssi.bookline.data.network.Library
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.BookList
import fi.pomeranssi.bookline.domain.model.OrderRow
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import fi.pomeranssi.bookline.domain.model.Series
import fi.pomeranssi.bookline.domain.model.unneededRows
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** The books that are saved on the device. All screens get their books from [observeBooks]. */
class BookRepository(
    private val libraryDao: LibraryDao,
) {
    fun observeBooks(): Flow<List<Book>> =
        libraryDao
            .observeBooks()
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    fun observeBook(id: Int): Flow<Book?> = observeBooks().map { books -> books.firstOrNull { it.id == id } }

    /** The user's lists in no special order, also the ones without books. */
    fun observeLists(): Flow<List<BookList>> =
        libraryDao.observeUserLists().map { rows ->
            rows.map { BookList(id = it.id, name = it.name) }
        }

    /** The books to read. The ones without a place come first, with the latest added first. */
    fun observeToReadBooks(): Flow<List<Book>> =
        observeBooks().map { books ->
            books
                .filter { it.status == ReadingStatus.WantToRead }
                .sortedWith(
                    compareBy<Book> { it.toReadPosition ?: -1 }
                        .thenByDescending { it.dateAdded }
                        .thenByDescending { it.id },
                )
        }

    /**
     * The series that are the main series of at least one book, with the most recently read first.
     * Hardcover also has series for other reading orders and for wider universes, which would show the
     * same books many times.
     */
    fun observeMainSeries(): Flow<List<Series>> =
        observeAllSeries().map { allSeries ->
            allSeries.filter { series -> series.books.any { it.mainSeries?.seriesId == series.id } }
        }

    private fun observeAllSeries(): Flow<List<Series>> =
        observeBooks().map { books ->
            books
                .flatMap { book -> book.series.map { it to book } }
                .groupBy { (entry, _) -> entry.seriesId }
                .map { (seriesId, members) ->
                    Series(
                        id = seriesId,
                        name = members.first().first.name,
                        books =
                            members
                                .sortedWith(
                                    compareBy(
                                        { (entry, _) -> entry.position ?: Double.MAX_VALUE },
                                        { (_, book) -> book.title.lowercase() },
                                    ),
                                ).map { (_, book) -> book },
                    )
                }.sortedWith(compareByDescending<Series> { it.lastReadAt }.thenBy { it.name })
        }

    /** Finds any series of the books, because the book page links to all of them. */
    fun observeSeries(id: Int): Flow<Series?> = observeAllSeries().map { series -> series.firstOrNull { it.id == id } }

    /** The time of the last successful sync, or null if the books have to be fetched again. */
    suspend fun lastSyncMs(): Long? = libraryDao.syncedAtMs()

    /** Makes the next check for old books fetch them again. */
    suspend fun expireSync() = libraryDao.expireSync()

    /** Replaces all saved books in one step. */
    suspend fun replaceLibrary(library: Library) =
        libraryDao.replaceAll(
            rows = library.books.map(BookRow::fromDomain),
            userLists = library.lists.map { it.toEntity() },
            places =
                library.orderList
                    ?.rows
                    .orEmpty()
                    .map { it.toEntity() },
            syncInfo = SyncInfoEntity(syncedAtMs = System.currentTimeMillis(), orderListId = library.orderList?.id),
        )

    /** The rows that don't belong on the order list any more. */
    suspend fun unneededOrderRows(): List<OrderRow> {
        val (places, toReadBookIds) = libraryDao.placesAndToReadBookIds()
        return places.map { it.toDomain() }.unneededRows(toReadBookIds.toSet())
    }

    /** The rows of the order list in Hardcover. */
    suspend fun orderRows(): List<OrderRow> = libraryDao.places().map { it.toDomain() }

    suspend fun replaceOrderRows(rows: List<OrderRow>) = libraryDao.replacePlaces(rows.map { it.toEntity() })

    /** The id of the order list in Hardcover, or null if the last sync found none. */
    suspend fun orderListId(): Int? = libraryDao.orderListId()

    suspend fun setOrderListId(id: Int) = libraryDao.setOrderListId(id)

    suspend fun deleteOrderRows(rowIds: List<Int>) = libraryDao.deletePlaces(rowIds)

    /** Saves [book] over its old version, if there is one. */
    suspend fun saveBook(book: Book) = libraryDao.replaceBook(BookRow.fromDomain(book))

    suspend fun saveList(list: BookList) = libraryDao.saveUserLists(listOf(list.toEntity()))

    suspend fun deleteBook(id: Int) = libraryDao.deleteBook(id)

    suspend fun deleteAll() = libraryDao.deleteAll()
}

private fun BookList.toEntity() = UserListEntity(id = id, name = name)

private fun OrderRow.toEntity() = ToReadPlaceEntity(rowId = id, hardcoverBookId = hardcoverBookId, position = position)

private fun ToReadPlaceEntity.toDomain() = OrderRow(id = rowId, hardcoverBookId = hardcoverBookId, position = position)
