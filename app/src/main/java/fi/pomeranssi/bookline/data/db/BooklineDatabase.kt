package fi.pomeranssi.bookline.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        BookEntity::class,
        ReadingEntity::class,
        BookSeriesEntity::class,
        BookListEntity::class,
        UserListEntity::class,
        ToReadPlaceEntity::class,
        SyncInfoEntity::class,
    ],
    version = 8,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class BooklineDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao

    companion object {
        /** Needs no migrations. When the version changes, Room deletes the books and a sync fetches them again. */
        fun create(context: Context): BooklineDatabase =
            Room
                .databaseBuilder(context, BooklineDatabase::class.java, "bookline.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
