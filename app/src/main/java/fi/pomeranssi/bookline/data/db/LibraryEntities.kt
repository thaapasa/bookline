package fi.pomeranssi.bookline.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.TypeConverter
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.BookList
import fi.pomeranssi.bookline.domain.model.EditionFormat
import fi.pomeranssi.bookline.domain.model.EditionLanguage
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import fi.pomeranssi.bookline.domain.model.SeriesEntry
import java.time.LocalDate

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: Int,
    val hardcoverBookId: Int,
    val status: ReadingStatus,
    val rating: Double?,
    val dateAdded: LocalDate,
    val title: String,
    val authors: List<String>,
    val coverUrl: String?,
    val pages: Int?,
    val publishedYear: Int?,
    val isbn: String?,
    val editionId: Int?,
    @Embedded(prefix = "editionLanguage_") val editionLanguage: EditionLanguage?,
    val editionFormat: EditionFormat?,
    val averageRating: Double?,
    val description: String?,
)

@Entity(tableName = "readings", indices = [Index("bookId")])
data class ReadingEntity(
    @PrimaryKey val id: Int,
    val bookId: Int,
    val startedAt: LocalDate?,
    val finishedAt: LocalDate?,
)

@Entity(tableName = "book_series", primaryKeys = ["bookId", "seriesId"])
data class BookSeriesEntity(
    val bookId: Int,
    val seriesId: Int,
    val name: String,
    val position: Double?,
    val number: String?,
    val isMain: Boolean,
)

@Entity(tableName = "book_lists", primaryKeys = ["bookId", "listId"])
data class BookListEntity(
    val bookId: Int,
    val listId: Int,
    val name: String,
)

/** A Hardcover list of the user. Unlike `book_lists`, the table also has the lists without books. */
@Entity(tableName = "user_lists")
data class UserListEntity(
    @PrimaryKey val id: Int,
    val name: String,
)

/**
 * A row of the Hardcover list that has the order of the to-read list. The table has every row, also of
 * a book that isn't in the library.
 */
@Entity(tableName = "to_read_places", indices = [Index("hardcoverBookId")])
data class ToReadPlaceEntity(
    @PrimaryKey val rowId: Int,
    val hardcoverBookId: Int,
    val position: Int,
)

/**
 * The time of the last successful sync, in the only row of the table. It is in the database and not
 * in the preferences, so that it disappears together with the books when Room deletes the tables.
 */
@Entity(tableName = "sync_info")
data class SyncInfoEntity(
    @PrimaryKey val id: Int = 0,
    val syncedAtMs: Long,
    /** The Hardcover list that has the order of the to-read list, or null if there is none. */
    val orderListId: Int?,
)

/** A book with everything that belongs to it. */
data class BookRow(
    @Embedded val book: BookEntity,
    @Relation(parentColumn = "id", entityColumn = "bookId") val readings: List<ReadingEntity>,
    @Relation(parentColumn = "id", entityColumn = "bookId") val series: List<BookSeriesEntity>,
    @Relation(parentColumn = "id", entityColumn = "bookId") val lists: List<BookListEntity>,
    /** At most one, except when the book is on the order list twice. */
    @Relation(parentColumn = "hardcoverBookId", entityColumn = "hardcoverBookId") val places: List<ToReadPlaceEntity>,
) {
    fun toDomain(): Book =
        Book(
            id = book.id,
            hardcoverBookId = book.hardcoverBookId,
            status = book.status,
            rating = book.rating,
            dateAdded = book.dateAdded,
            title = book.title,
            authors = book.authors,
            coverUrl = book.coverUrl,
            pages = book.pages,
            publishedYear = book.publishedYear,
            isbn = book.isbn,
            editionId = book.editionId,
            editionLanguage = book.editionLanguage,
            editionFormat = book.editionFormat,
            averageRating = book.averageRating,
            description = book.description,
            readings = readings.map { Reading(id = it.id, startedAt = it.startedAt, finishedAt = it.finishedAt) },
            series =
                series
                    .sortedWith(compareByDescending<BookSeriesEntity> { it.isMain }.thenBy { it.name })
                    .map {
                        SeriesEntry(
                            seriesId = it.seriesId,
                            name = it.name,
                            position = it.position,
                            number = it.number,
                            isMain = it.isMain,
                        )
                    },
            lists = lists.map { BookList(id = it.listId, name = it.name) }.sortedBy { it.name.lowercase() },
            toReadPosition = places.minByOrNull { it.rowId }?.position,
        )

    companion object {
        fun fromDomain(book: Book): BookRow =
            BookRow(
                book =
                    BookEntity(
                        id = book.id,
                        hardcoverBookId = book.hardcoverBookId,
                        status = book.status,
                        rating = book.rating,
                        dateAdded = book.dateAdded,
                        title = book.title,
                        authors = book.authors,
                        coverUrl = book.coverUrl,
                        pages = book.pages,
                        publishedYear = book.publishedYear,
                        isbn = book.isbn,
                        editionId = book.editionId,
                        editionLanguage = book.editionLanguage,
                        editionFormat = book.editionFormat,
                        averageRating = book.averageRating,
                        description = book.description,
                    ),
                readings =
                    book.readings.map {
                        ReadingEntity(id = it.id, bookId = book.id, startedAt = it.startedAt, finishedAt = it.finishedAt)
                    },
                series =
                    book.series.map {
                        BookSeriesEntity(
                            bookId = book.id,
                            seriesId = it.seriesId,
                            name = it.name,
                            position = it.position,
                            number = it.number,
                            isMain = it.isMain,
                        )
                    },
                lists = book.lists.map { BookListEntity(bookId = book.id, listId = it.id, name = it.name) },
                // The places come from the order list and not from the book, so they are saved separately.
                places = emptyList(),
            )
    }
}

class Converters {
    @TypeConverter
    fun toDate(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun fromDate(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toNames(text: String): List<String> = if (text.isEmpty()) emptyList() else text.split("\n")

    @TypeConverter
    fun fromNames(names: List<String>): String = names.joinToString("\n")
}
