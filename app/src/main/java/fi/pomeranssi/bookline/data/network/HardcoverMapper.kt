package fi.pomeranssi.bookline.data.network

import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.BookList
import fi.pomeranssi.bookline.domain.model.CatalogBook
import fi.pomeranssi.bookline.domain.model.Edition
import fi.pomeranssi.bookline.domain.model.EditionFormat
import fi.pomeranssi.bookline.domain.model.EditionLanguage
import fi.pomeranssi.bookline.domain.model.OrderList
import fi.pomeranssi.bookline.domain.model.OrderRow
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import fi.pomeranssi.bookline.domain.model.SeriesEntry
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import java.text.Normalizer
import java.time.DateTimeException
import java.time.LocalDate

/**
 * What a sync saves. [lists] has also the lists without books. [orderList] is null until the user
 * changes the order of the to-read list.
 */
data class Library(
    val books: List<Book>,
    val lists: List<BookList>,
    val orderList: OrderList?,
)

/**
 * Turns the answer of Hardcover into books, lists and the order of the to-read list.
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
        lists = visibleLists.map { it.toBookList() },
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
    visibleLists
        .flatMap { list -> list.books.map { it.bookId to list.toBookList() } }
        .distinct()
        .groupBy({ it.first }, { it.second })

/**
 * The ids of the rows that a book of the catalog has on the user's lists, by the id of the list. A book
 * can be on a list twice.
 */
fun LibraryDto.listRowIds(hardcoverBookId: Int): Map<Int, List<Int>> =
    visibleLists
        .associate { list -> list.id to list.books.filter { it.bookId == hardcoverBookId }.map { it.id } }
        .filterValues { it.isNotEmpty() }

/** The lists that the app shows to the user. */
private val LibraryDto.visibleLists: List<ListDto>
    get() = lists.filter { it.slug != INTERNAL_LIST_SLUG && !it.isOrderList }

private fun ListDto.toBookList() = BookList(id = id, name = name)

/** @throws SyncException when the app can't read a value. */
fun UserBookDto.toBook(lists: List<BookList>): Book {
    val edition = edition?.toEdition()
    return Book(
        id = id,
        hardcoverBookId = book.id,
        status = STATUSES[statusId] ?: throw SyncException(SyncError.Other("Unknown reading status $statusId")),
        rating = rating?.takeIf { it > 0 },
        dateAdded = parseDate(dateAdded),
        title = edition?.title ?: book.title.orEmpty(),
        authors = book.authorNames(),
        coverUrl = edition?.coverUrl ?: book.image?.url.orNullIfBlank(),
        pages = edition?.pages ?: book.pages.orNullIfZero(),
        // The year when the book came out, not the year of a reprint.
        publishedYear = yearOf(book.releaseDate) ?: edition?.publishedYear,
        // Only editions have an ISBN. The ISBN of another edition would be wrong.
        isbn = edition?.isbn,
        editionId = edition?.id,
        editionLanguage = edition?.language,
        editionFormat = edition?.format,
        averageRating = book.rating?.takeIf { it > 0 },
        description = book.description.orNullIfBlank(),
        readings = toReadings(),
        series = book.seriesEntries(),
        lists = lists,
    )
}

fun EditionDto.toEdition(): Edition =
    Edition(
        id = id,
        hardcoverBookId = bookId,
        title = title.orNullIfBlank(),
        coverUrl = image?.url.orNullIfBlank(),
        pages = pages.orNullIfZero(),
        publishedYear = yearOf(releaseDate),
        isbn = isbn13.orNullIfBlank() ?: isbn10.orNullIfBlank(),
        language = language?.let { language -> language.code.orNullIfBlank()?.let { EditionLanguage(code = it, name = language.name) } },
        format = format(),
        userCount = usersCount,
    )

/** Some audio CDs and e-books have the id of print, so the text comes before that id. */
private fun EditionDto.format(): EditionFormat? {
    val text = editionFormat.orEmpty().lowercase()

    fun textHas(vararg words: String) = words.any { it in text }

    return when {
        readingFormatId == 2 -> EditionFormat.Audiobook
        readingFormatId == 4 -> EditionFormat.Ebook
        textHas("audi", "cassette", "mp3") -> EditionFormat.Audiobook
        textHas("ebook", "e-book", "epub", "kindle", "kobo") -> EditionFormat.Ebook
        textHas("hardcover", "hardback") -> EditionFormat.Hardcover
        textHas("paperback") -> EditionFormat.Paperback
        readingFormatId == 1 -> EditionFormat.Print
        else -> null
    }
}

/** @throws SyncException when the app can't read a date. */
fun UserBookDto.toReadings(): List<Reading> =
    reads.map {
        Reading(
            id = it.id,
            startedAt = it.startedAt?.let(::parseDate),
            finishedAt = it.finishedAt?.let(::parseDate),
        )
    }

/**
 * Leaves out a book whose id isn't a number, because the app couldn't add it. The books without an
 * author come last, because they are often stray copies of another book.
 */
fun List<SearchHitDto>.toCatalogBooks(): List<CatalogBook> =
    mapNotNull { hit ->
        val document = hit.document
        document.id.toIntOrNull()?.let { id ->
            CatalogBook(
                hardcoverBookId = id,
                title = document.title,
                authors = document.authorNames.orEmpty(),
                publishedYear = document.releaseYear.orNullIfZero(),
                coverUrl = document.image?.url.orNullIfBlank(),
                matchingTitle = hit.matchingTitle(),
            )
        }
    }.distinctBy { it.hardcoverBookId }
        .sortedBy { it.authors.isEmpty() }

/**
 * The alternative title that explains why the search found the book, or null if the main title and
 * the authors explain it. A translated search often matches some words of the main title too, so this
 * counts only the words that the main title and the authors don't match.
 */
private fun SearchHitDto.matchingTitle(): String? {
    fun highlightOf(field: String) = highlights?.firstOrNull { it.field == field }

    val alternatives = highlightOf("alternative_titles") ?: return null
    val knownWords = listOf("title", "author_names").flatMap { highlightOf(it)?.matchedTokens.words() }.toSet()
    // On a tie, this takes the first one, which is the best match.
    val (index, newWordCount) =
        alternatives.indices
            .orEmpty()
            .zip(alternatives.matchedTokens.orEmpty()) { index, words -> index to (words.words() - knownWords).size }
            .maxByOrNull { it.second }
            ?: return null
    if (newWordCount == 0) return null
    return document.alternativeTitles
        ?.getOrNull(index)
        ?.takeIf { it.simplified() != document.title.simplified() }
}

/** The different words in a list, or in a list of lists. */
private fun JsonElement?.words(): Set<String> =
    when (this) {
        is JsonArray -> flatMap { it.words() }.toSet()
        is JsonPrimitive -> setOf(content.simplified())
        else -> emptySet()
    }

/** The text without accents and in lowercase, for comparing. */
private fun String.simplified(): String = Normalizer.normalize(this, Normalizer.Form.NFD).replace(ACCENTS, "").lowercase()

private val ACCENTS = Regex("\\p{M}+")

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
