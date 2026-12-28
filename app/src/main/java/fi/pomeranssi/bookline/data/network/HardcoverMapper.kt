package fi.pomeranssi.bookline.data.network

import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.BookList
import fi.pomeranssi.bookline.domain.model.CatalogBook
import fi.pomeranssi.bookline.domain.model.OrderList
import fi.pomeranssi.bookline.domain.model.OrderRow
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import fi.pomeranssi.bookline.domain.model.SeriesEntry
import java.time.DateTimeException
import java.time.LocalDate

/** What a sync saves. [orderList] is null until the user changes the order of the to-read list. */
data class Library(
    val books: List<Book>,
    val orderList: OrderList?,
)

/**
 * Turns the answer of Hardcover into books and the order of the to-read list.
 *
 * @throws SyncException when books or rows of lists are missing from the answer, because the sync
 * would then delete them from the device.
 */
fun LibraryDto.toLibrary(): Library {
    val isComplete =
        userBooks.size == userBooksAggregate.aggregate.count &&
            lists.all { it.books.size == it.booksAggregate.aggregate.count }
    if (!isComplete) throw SyncException(SyncError.Other("Hardcover sent only a part of the library"))

    val listsByBookId = listsByBookId()
    return Library(
        books = userBooks.map { it.toBook(lists = listsByBookId[it.book.id].orEmpty()) },
        orderList = lists.filter { it.isOrderList }.minByOrNull { it.id }?.toOrderList(),
    )
}

private fun ListDto.toOrderList(): OrderList =
    OrderList(
        id = id,
        rows = books.map { OrderRow(id = it.id, hardcoverBookId = it.bookId, position = it.position ?: Int.MAX_VALUE) },
    )

/** The user's lists that have each book, by the id of the book in the catalog. */
fun LibraryDto.listsByBookId(): Map<Int, List<BookList>> =
    lists
        .filter { it.slug != INTERNAL_LIST_SLUG && !it.isOrderList }
        .flatMap { list -> list.books.map { it.bookId to BookList(id = list.id, name = list.name) } }
        .distinct()
        .groupBy({ it.first }, { it.second })

/** @throws SyncException when the app can't read a value. */
fun UserBookDto.toBook(lists: List<BookList>): Book =
    Book(
        id = id,
        hardcoverBookId = book.id,
        status = STATUSES[statusId] ?: throw SyncException(SyncError.Other("Unknown reading status $statusId")),
        rating = rating?.takeIf { it > 0 },
        dateAdded = parseDate(dateAdded),
        title = edition?.title.orNullIfBlank() ?: book.title.orEmpty(),
        authors = book.authorNames(),
        coverUrl = edition?.image?.url.orNullIfBlank() ?: book.image?.url.orNullIfBlank(),
        pages = edition?.pages.orNullIfZero() ?: book.pages.orNullIfZero(),
        // The year when the book came out, not the year of a reprint.
        publishedYear = yearOf(book.releaseDate) ?: yearOf(edition?.releaseDate),
        // Only editions have an ISBN. The ISBN of another edition would be wrong.
        isbn = edition?.isbn13.orNullIfBlank() ?: edition?.isbn10.orNullIfBlank(),
        averageRating = book.rating?.takeIf { it > 0 },
        description = book.description.orNullIfBlank(),
        readings = toReadings(),
        series = book.seriesEntries(),
        lists = lists,
    )

/** @throws SyncException when the app can't read a date. */
fun UserBookDto.toReadings(): List<Reading> =
    reads.map {
        Reading(
            id = it.id,
            startedAt = it.startedAt?.let(::parseDate),
            finishedAt = it.finishedAt?.let(::parseDate),
        )
    }

/** Leaves out a book whose id isn't a number, because the app couldn't add it. */
fun List<SearchDocumentDto>.toCatalogBooks(): List<CatalogBook> =
    mapNotNull { document ->
        document.id.toIntOrNull()?.let { id ->
            CatalogBook(
                hardcoverBookId = id,
                title = document.title,
                authors = document.authorNames.orEmpty(),
                publishedYear = document.releaseYear.orNullIfZero(),
                coverUrl = document.image?.url.orNullIfBlank(),
            )
        }
    }.distinctBy { it.hardcoverBookId }

fun BookDto.toCatalogBook(): CatalogBook =
    CatalogBook(
        hardcoverBookId = id,
        title = title.orEmpty(),
        authors = authorNames(),
        publishedYear = yearOf(releaseDate),
        coverUrl = image?.url.orNullIfBlank(),
        pages = pages.orNullIfZero(),
        averageRating = rating?.takeIf { it > 0 },
        description = description.orNullIfBlank(),
        series = seriesEntries(),
    )

private fun parseDate(date: String): LocalDate =
    try {
        LocalDate.parse(date)
    } catch (_: DateTimeException) {
        throw SyncException(SyncError.Other("Hardcover sent a date that the app can't read"))
    }

/** The authors, or the editors of a book that has no author, such as an anthology. */
private fun BookDto.authorNames(): List<String> {
    fun namesWithRole(vararg roles: String?) = contributions.filter { it.contribution in roles }.mapNotNull { it.author?.name }.distinct()

    return namesWithRole("Author", null).ifEmpty { namesWithRole("Editor") }
}

private fun BookDto.seriesEntries(): List<SeriesEntry> {
    val main = bookSeries.firstOrNull { it.id == featuredBookSeriesId } ?: bookSeries.firstOrNull()
    return bookSeries
        .sortedByDescending { it == main }
        .mapNotNull { row ->
            row.series?.let { series ->
                SeriesEntry(
                    seriesId = series.id,
                    name = series.name,
                    position = row.position,
                    number = row.details.orNullIfBlank() ?: row.position?.let(::formatPosition),
                    isMain = row == main,
                )
            }
        }.distinctBy { it.seriesId }
}

/** Shows 1.0 as "1", and 0.5 as "0.5". */
private fun formatPosition(position: Double): String = position.toString().removeSuffix(".0")

private fun yearOf(date: String?): Int? = date?.take(4)?.toIntOrNull()

private fun String?.orNullIfBlank(): String? = this?.takeIf { it.isNotBlank() }

private fun Int?.orNullIfZero(): Int? = this?.takeIf { it > 0 }

private val ListDto.isOrderList: Boolean
    get() = hasOrderListMarker(description)

internal fun hasOrderListMarker(description: String?): Boolean = description.orEmpty().contains(ORDER_LIST_MARKER)

/**
 * Identifies the list that has the order of the to-read list, by its description. The user can rename
 * the list, or have another list with the same name, so the name can't identify it.
 */
internal const val ORDER_LIST_MARKER = "[bookline:to-read-order]"

/** Hardcover makes this list itself, and doesn't show it as a list of the user. */
private const val INTERNAL_LIST_SLUG = "owned"

private val STATUSES =
    mapOf(
        1 to ReadingStatus.WantToRead,
        2 to ReadingStatus.CurrentlyReading,
        3 to ReadingStatus.Read,
        4 to ReadingStatus.Paused,
        5 to ReadingStatus.DidNotFinish,
    )

/** The user has hidden the book. The app doesn't show such books. */
const val IGNORED_STATUS_ID = 6

/** The number of the status in the API. */
internal val ReadingStatus.id: Int
    get() = STATUSES.entries.first { it.value == this }.key
