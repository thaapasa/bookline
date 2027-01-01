package fi.pomeranssi.bookline.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import kotlinx.coroutines.flow.Flow

@Dao
abstract class LibraryDao {
    @Transaction
    @Query("SELECT * FROM books")
    abstract fun observeBooks(): Flow<List<BookRow>>

    @Query("SELECT * FROM user_lists")
    abstract fun observeUserLists(): Flow<List<UserListEntity>>

    @Upsert
    abstract suspend fun saveUserLists(rows: List<UserListEntity>)

    /** Null when no sync has succeeded since the books were last deleted. */
    @Query("SELECT syncedAtMs FROM sync_info")
    abstract suspend fun syncedAtMs(): Long?

    /** Makes the last sync look old, so that the next check fetches the books again. */
    @Query("UPDATE sync_info SET syncedAtMs = 0")
    abstract suspend fun expireSync()

    @Query("SELECT * FROM to_read_places")
    abstract suspend fun places(): List<ToReadPlaceEntity>

    @Query("SELECT hardcoverBookId FROM books WHERE status = :status")
    protected abstract suspend fun bookIdsWithStatus(status: ReadingStatus): List<Int>

    /** The rows of the order list, and the ids of the books that the user wants to read. */
    @Transaction
    open suspend fun placesAndToReadBookIds(): Pair<List<ToReadPlaceEntity>, List<Int>> =
        places() to bookIdsWithStatus(ReadingStatus.WantToRead)

    @Transaction
    open suspend fun replacePlaces(rows: List<ToReadPlaceEntity>) {
        deletePlaces()
        insertPlaces(rows)
    }

    @Query("SELECT orderListId FROM sync_info")
    abstract suspend fun orderListId(): Int?

    @Query("UPDATE sync_info SET orderListId = :id")
    abstract suspend fun setOrderListId(id: Int)

    @Query("DELETE FROM to_read_places WHERE rowId IN (:rowIds)")
    abstract suspend fun deletePlaces(rowIds: List<Int>)

    @Transaction
    open suspend fun replaceAll(
        rows: List<BookRow>,
        userLists: List<UserListEntity>,
        places: List<ToReadPlaceEntity>,
        syncInfo: SyncInfoEntity,
    ) {
        deleteAll()
        insertBooks(rows.map { it.book })
        insertReadings(rows.flatMap { it.readings })
        insertSeries(rows.flatMap { it.series })
        insertLists(rows.flatMap { it.lists })
        saveUserLists(userLists)
        insertPlaces(places)
        insertSyncInfo(syncInfo)
    }

    /** Saves a book over its old version, if there is one. Keeps its place on the to-read list. */
    @Transaction
    open suspend fun replaceBook(row: BookRow) {
        deleteBook(row.book.id)
        insertBooks(listOf(row.book))
        insertReadings(row.readings)
        insertSeries(row.series)
        insertLists(row.lists)
    }

    @Transaction
    open suspend fun deleteBook(id: Int) {
        deleteBookRow(id)
        deleteReadingsOf(id)
        deleteSeriesOf(id)
        deleteListsOf(id)
    }

    @Transaction
    open suspend fun deleteAll() {
        deleteBooks()
        deleteReadings()
        deleteSeries()
        deleteLists()
        deleteUserLists()
        deletePlaces()
        deleteSyncInfo()
    }

    @Insert
    protected abstract suspend fun insertBooks(rows: List<BookEntity>)

    @Insert
    protected abstract suspend fun insertReadings(rows: List<ReadingEntity>)

    @Insert
    protected abstract suspend fun insertSeries(rows: List<BookSeriesEntity>)

    @Insert
    protected abstract suspend fun insertLists(rows: List<BookListEntity>)

    @Insert
    protected abstract suspend fun insertPlaces(rows: List<ToReadPlaceEntity>)

    @Insert
    protected abstract suspend fun insertSyncInfo(row: SyncInfoEntity)

    @Query("DELETE FROM books WHERE id = :id")
    protected abstract suspend fun deleteBookRow(id: Int)

    @Query("DELETE FROM readings WHERE bookId = :bookId")
    protected abstract suspend fun deleteReadingsOf(bookId: Int)

    @Query("DELETE FROM book_series WHERE bookId = :bookId")
    protected abstract suspend fun deleteSeriesOf(bookId: Int)

    @Query("DELETE FROM book_lists WHERE bookId = :bookId")
    protected abstract suspend fun deleteListsOf(bookId: Int)

    @Query("DELETE FROM books")
    protected abstract suspend fun deleteBooks()

    @Query("DELETE FROM readings")
    protected abstract suspend fun deleteReadings()

    @Query("DELETE FROM book_series")
    protected abstract suspend fun deleteSeries()

    @Query("DELETE FROM book_lists")
    protected abstract suspend fun deleteLists()

    @Query("DELETE FROM user_lists")
    protected abstract suspend fun deleteUserLists()

    @Query("DELETE FROM to_read_places")
    protected abstract suspend fun deletePlaces()

    @Query("DELETE FROM sync_info")
    protected abstract suspend fun deleteSyncInfo()
}
