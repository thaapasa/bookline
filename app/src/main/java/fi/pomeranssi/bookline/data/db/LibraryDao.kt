package fi.pomeranssi.bookline.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class LibraryDao {
    @Transaction
    @Query("SELECT * FROM books")
    abstract fun observeBooks(): Flow<List<BookRow>>

    /** Null when no sync has succeeded since the books were last deleted. */
    @Query("SELECT syncedAtMs FROM sync_info")
    abstract suspend fun syncedAtMs(): Long?

    /** Makes the last sync look old, so that the next check fetches the books again. */
    @Query("UPDATE sync_info SET syncedAtMs = 0")
    abstract suspend fun expireSync()

    @Transaction
    open suspend fun replaceAll(
        rows: List<BookRow>,
        syncedAtMs: Long,
    ) {
        deleteAll()
        insertBooks(rows.map { it.book })
        insertReadings(rows.flatMap { it.readings })
        insertSeries(rows.flatMap { it.series })
        insertLists(rows.flatMap { it.lists })
        insertSyncInfo(SyncInfoEntity(syncedAtMs = syncedAtMs))
    }

    @Transaction
    open suspend fun deleteAll() {
        deleteBooks()
        deleteReadings()
        deleteSeries()
        deleteLists()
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
    protected abstract suspend fun insertSyncInfo(row: SyncInfoEntity)

    @Query("DELETE FROM books")
    protected abstract suspend fun deleteBooks()

    @Query("DELETE FROM readings")
    protected abstract suspend fun deleteReadings()

    @Query("DELETE FROM book_series")
    protected abstract suspend fun deleteSeries()

    @Query("DELETE FROM book_lists")
    protected abstract suspend fun deleteLists()

    @Query("DELETE FROM sync_info")
    protected abstract suspend fun deleteSyncInfo()
}
