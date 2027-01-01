package fi.pomeranssi.bookline.data.network

import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.BookList
import fi.pomeranssi.bookline.domain.model.CatalogBook
import fi.pomeranssi.bookline.domain.model.EditionFormat
import fi.pomeranssi.bookline.domain.model.OrderList
import fi.pomeranssi.bookline.domain.model.OrderRow
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HardcoverMapperTest {
    @Test
    fun `the edition comes before the book`() {
        val book = map(userBook(edition = edition, book = book))

        assertEquals("Edition title", book.title)
        assertEquals("https://example.com/edition.jpg", book.coverUrl)
        assertEquals(200, book.pages)
        assertEquals("9780000000001", book.isbn)
    }

    @Test
    fun `the book fills in what the edition lacks`() {
        val emptyEdition =
            edition.copy(title = null, pages = null, releaseDate = null, isbn13 = null, isbn10 = null, image = null)

        for (edition in listOf(emptyEdition, null)) {
            val book = map(userBook(edition = edition, book = book))

            assertEquals("Book title", book.title)
            assertEquals("https://example.com/book.jpg", book.coverUrl)
            assertEquals(100, book.pages)
            assertNull(book.isbn)
        }
    }

    @Test
    fun `the short ISBN is used when there is no long one`() {
        assertEquals("0000000001", map(userBook(edition = edition.copy(isbn13 = null))).isbn)
    }

    @Test
    fun `the publication year comes from the book first`() {
        assertEquals(1954, map(userBook(edition = edition, book = book)).publishedYear)
        assertEquals(2007, map(userBook(edition = edition, book = book.copy(releaseDate = null))).publishedYear)
        assertNull(map(userBook(edition = null, book = book.copy(releaseDate = null))).publishedYear)
    }

    @Test
    fun `the format comes from the id or the text`() {
        fun formatOf(
            id: Int?,
            text: String?,
        ) = edition.copy(readingFormatId = id, editionFormat = text).toEdition().format

        assertEquals(EditionFormat.Audiobook, formatOf(2, "Dramatization"))
        assertEquals(EditionFormat.Ebook, formatOf(4, "Paperback"))
        assertEquals(EditionFormat.Audiobook, formatOf(1, "Audio CD"))
        assertEquals(EditionFormat.Audiobook, formatOf(1, "MP3 CD"))
        assertEquals(EditionFormat.Ebook, formatOf(1, "Kindle Edition"))
        assertEquals(EditionFormat.Hardcover, formatOf(3, "Hardback"))
        assertEquals(EditionFormat.Paperback, formatOf(1, "Mass Market Paperback"))
        assertEquals(EditionFormat.Print, formatOf(1, ""))
        assertNull(formatOf(null, null))
    }

    @Test
    fun `other contributors are not authors`() {
        val contributions = listOf(contribution("Narrator", "Nina"), contribution("Author", "Aino"), contribution(null, "Otso"))

        assertEquals(listOf("Aino", "Otso"), authorsOf(contributions))
    }

    @Test
    fun `the editors stand in for a missing author`() {
        assertEquals(listOf("Eero"), authorsOf(listOf(contribution("Narrator", "Nina"), contribution("Editor", "Eero"))))
        assertEquals(emptyList<String>(), authorsOf(listOf(contribution("Narrator", "Nina"))))
    }

    @Test
    fun `the main series comes first`() {
        val rows = listOf(series(id = 11, seriesId = 1, position = 1.0), series(id = 12, seriesId = 2, position = 4.0))

        val series = map(userBook(book = book.copy(bookSeries = rows, featuredBookSeriesId = 12))).series

        assertEquals(listOf(2, 1), series.map { it.seriesId })
        assertEquals(listOf(true, false), series.map { it.isMain })
    }

    @Test
    fun `a series that is listed twice is kept once`() {
        val rows = listOf(series(id = 11, seriesId = 1, position = 1.0), series(id = 12, seriesId = 1, position = 2.0))

        val series = map(userBook(book = book.copy(bookSeries = rows, featuredBookSeriesId = 12))).series

        assertEquals(listOf("2"), series.map { it.number })
    }

    @Test
    fun `the number of a series can be a range, a decimal or missing`() {
        fun numberOf(
            position: Double?,
            details: String?,
        ) = map(userBook(book = book.copy(bookSeries = listOf(series(1, 1, position, details))))).series.single().number

        assertEquals("1-3", numberOf(position = 1.0, details = "1-3"))
        assertEquals("3", numberOf(position = 3.0, details = null))
        assertEquals("0.5", numberOf(position = 0.5, details = ""))
        assertNull(numberOf(position = null, details = null))
    }

    @Test
    fun `a book has the lists that contain it, but not the internal one`() {
        val lists =
            listOf(
                list(id = 1, name = "Owned", slug = "owned", bookIds = listOf(100)),
                list(id = 2, name = "Favorites", slug = "favorites", bookIds = listOf(999, 100)),
                list(id = 3, name = "Other", slug = null, bookIds = listOf(999)),
            )

        val library = library(listOf(userBook()), lists).toLibrary()

        assertEquals(listOf(BookList(id = 2, name = "Favorites")), library.books.single().lists)
    }

    @Test
    fun `the lists of the library include an empty one, but not the internal one`() {
        val lists =
            listOf(
                list(id = 1, name = "Owned", slug = "owned", bookIds = listOf(100)),
                list(id = 2, name = "Favorites", slug = "favorites", bookIds = listOf(100)),
                list(id = 3, name = "Empty", slug = "empty", bookIds = emptyList()),
            )

        assertEquals(
            listOf(BookList(id = 2, name = "Favorites"), BookList(id = 3, name = "Empty")),
            library(listOf(userBook()), lists).toLibrary().lists,
        )
    }

    @Test
    fun `the row ids have every row of the book, but none of a hidden list`() {
        val lists =
            listOf(
                list(id = 1, name = "Owned", slug = "owned", bookIds = listOf(100)),
                list(id = 2, name = "Twice", slug = "twice", bookIds = listOf(100, 999, 100)),
                list(id = 3, name = "Other", slug = "other", bookIds = listOf(999)),
                list(id = 4, name = "Order", slug = "order", bookIds = listOf(100)).copy(description = ORDER_LIST_MARKER),
            )

        assertEquals(mapOf(2 to listOf(20, 22)), library(listOf(userBook()), lists).listRowIds(100))
    }

    @Test
    fun `the list with the marker gives the order and is on no book`() {
        val order =
            list(id = 5, name = "Renamed by the user", slug = "renamed", bookIds = listOf(999, 100))
                .copy(description = "My order. $ORDER_LIST_MARKER")

        val library = library(listOf(userBook()), listOf(order)).toLibrary()

        assertEquals(emptyList<BookList>(), library.books.single().lists)
        assertEquals(emptyList<BookList>(), library.lists)
        assertEquals(OrderList(id = 5, rows = listOf(OrderRow(50, 999, 0), OrderRow(51, 100, 1))), library.orderList)
    }

    @Test
    fun `of two lists with the marker, the older one gives the order and both are hidden`() {
        val lists =
            listOf(8, 6).map { id ->
                list(id = id, name = "Bookline to read", slug = null, bookIds = listOf(100)).copy(description = ORDER_LIST_MARKER)
            }

        val library = library(listOf(userBook()), lists).toLibrary()

        assertEquals(6, library.orderList?.id)
        assertEquals(emptyList<BookList>(), library.lists)
        assertEquals(emptyList<BookList>(), library.books.single().lists)
    }

    @Test
    fun `a list with only the same name is a normal list`() {
        val list = list(id = 5, name = "Bookline to read", slug = "bookline-to-read", bookIds = listOf(100))

        val library = library(listOf(userBook()), listOf(list)).toLibrary()

        assertNull(library.orderList)
        assertEquals(listOf(BookList(id = 5, name = "Bookline to read")), library.books.single().lists)
    }

    @Test
    fun `readings, rating and status are kept`() {
        val book =
            map(
                userBook().copy(
                    statusId = 4,
                    rating = 3.5,
                    reads = listOf(ReadDto(id = 7, startedAt = "2024-02-01", finishedAt = null)),
                ),
            )

        assertEquals(ReadingStatus.Paused, book.status)
        assertEquals(3.5, book.rating)
        assertEquals(listOf(Reading(id = 7, startedAt = LocalDate.of(2024, 2, 1), finishedAt = null)), book.readings)
    }

    @Test
    fun `an answer that lacks books or rows of a list fails`() {
        val tooFewBooks = library(listOf(userBook())).copy(userBooksAggregate = count(2))
        val shortList = list(id = 2, name = "Favorites", slug = null, bookIds = listOf(100)).copy(booksAggregate = count(2))

        assertFails(tooFewBooks)
        assertFails(library(listOf(userBook()), listOf(shortList)))
    }

    @Test
    fun `an unreadable date fails`() {
        assertFails(library(listOf(userBook().copy(dateAdded = "yesterday"))))
    }

    @Test
    fun `a book in the search results can lack all but its id and title`() {
        val body =
            """
            {"data":{"result":{"error":null,"results":{"found":2,"hits":[
              {"document":{"id":"7","title":"Rain Atlas","author_names":["Ines Valtamo"],"release_year":2025,
                "image":{"url":"https://example.com/7.jpg","color":"#fff"}}},
              {"document":{"id":"8","title":"Snow Atlas","image":{}}}
            ]}}}}
            """.trimIndent()

        assertEquals(
            listOf(
                CatalogBook(7, "Rain Atlas", listOf("Ines Valtamo"), 2025, "https://example.com/7.jpg"),
                CatalogBook(8, "Snow Atlas", emptyList(), publishedYear = null, coverUrl = null),
            ),
            parseAnswer<ResultDto<SearchDto>>(status = 200, body = body, retryAfter = null).hits().toCatalogBooks(),
        )
    }

    @Test
    fun `search results without an author come last and the rest keep their order`() {
        fun hit(
            id: Int,
            vararg authors: String,
        ) = SearchHitDto(SearchDocumentDto(id = "$id", title = "Rain Atlas", authorNames = authors.toList()))

        val hits = listOf(hit(1), hit(2, "Ines"), hit(3), hit(4, "Aino"))

        assertEquals(listOf(2, 4, 1, 3), hits.toCatalogBooks().map { it.hardcoverBookId })
    }

    @Test
    fun `a translated title wins over a partial match of the main title`() {
        val titles = listOf("Rain Atlas", "Atlas de pluie", "Sateen ja tuulen atlas")
        val highlights =
            """
            [{"field":"title","matched_tokens":["Atlas"]},
             {"field":"alternative_titles","indices":[0,1,2],"matched_tokens":[["Atlas"],["Atlas"],["Sateen","ja","atlas"]]}]
            """

        assertEquals("Sateen ja tuulen atlas", matchingTitle(titles, highlights))
    }

    @Test
    fun `on a tie, the first matching title wins`() {
        val highlights = """[{"field":"alternative_titles","indices":[1,0],"matched_tokens":[["Sade"],["Sade"]]}]"""

        assertEquals("Sade II", matchingTitle(listOf("Sade I", "Sade II"), highlights))
    }

    @Test
    fun `a title that matches only the author is not shown`() {
        val highlights =
            """
            [{"field":"author_names","indices":[0],"matched_tokens":[["Valtamo"]]},
             {"field":"alternative_titles","indices":[0],"matched_tokens":[["VALTAMO"]]}]
            """

        assertNull(matchingTitle(listOf("Ines Valtamo: Sadekartasto"), highlights))
    }

    @Test
    fun `accents and case don't make a title or a word different`() {
        val sameWord =
            """
            [{"field":"title","matched_tokens":["Rain"]},
             {"field":"alternative_titles","indices":[0],"matched_tokens":[["räin"]]}]
            """
        val sameTitle = """[{"field":"alternative_titles","indices":[0],"matched_tokens":[["ATLÁS"]]}]"""

        assertNull(matchingTitle(listOf("Räin"), sameWord))
        assertNull(matchingTitle(listOf("RAIN ATLÁS"), sameTitle))
    }

    @Test
    fun `missing or odd highlights give no title`() {
        assertNull(matchingTitle(listOf("Sadekartasto"), "null"))
        assertNull(matchingTitle(listOf("Sadekartasto"), "[]"))
        assertNull(matchingTitle(listOf("Sadekartasto"), """[{"field":"alternative_titles"}]"""))
        assertNull(
            matchingTitle(listOf("Sadekartasto"), """[{"field":"alternative_titles","indices":[5],"matched_tokens":[["Sade"]]}]"""),
        )
    }

    /** The extra title of a search result whose main title is "Rain Atlas". [highlights] is JSON. */
    private fun matchingTitle(
        alternativeTitles: List<String>,
        highlights: String,
    ): String? {
        val hit = """{"document":{"id":"7","title":"Rain Atlas"},"highlights":$highlights}"""
        val body = """{"data":{"result":{"results":{"hits":[$hit]}}}}"""
        return parseAnswer<ResultDto<SearchDto>>(status = 200, body = body, retryAfter = null)
            .hits()
            .map { it.copy(document = it.document.copy(alternativeTitles = alternativeTitles)) }
            .toCatalogBooks()
            .single()
            .matchingTitle
    }

    private fun assertFails(library: LibraryDto) {
        val error = assertThrows(SyncException::class.java) { library.toLibrary() }.error
        assertTrue(error is SyncError.Other)
    }

    private fun map(userBook: UserBookDto): Book = library(listOf(userBook)).toLibrary().books.single()

    private fun authorsOf(contributions: List<ContributionDto>) = map(userBook(book = book.copy(contributions = contributions))).authors

    private val edition =
        EditionDto(
            id = 10,
            bookId = 100,
            title = "Edition title",
            pages = 200,
            releaseDate = "2007-05-01",
            isbn13 = "9780000000001",
            isbn10 = "0000000001",
            editionFormat = "Hardcover",
            readingFormatId = 1,
            usersCount = 3,
            language = LanguageDto(code = "fi", name = "Finnish"),
            image = ImageDto("https://example.com/edition.jpg"),
        )

    private val book =
        BookDto(
            id = 100,
            title = "Book title",
            description = null,
            pages = 100,
            releaseDate = "1954-07-29",
            rating = 4.1,
            image = ImageDto("https://example.com/book.jpg"),
            contributions = emptyList(),
            featuredBookSeriesId = null,
            bookSeries = emptyList(),
        )

    private fun userBook(
        edition: EditionDto? = null,
        book: BookDto = this.book,
    ) = UserBookDto(
        id = 1,
        statusId = 3,
        rating = null,
        dateAdded = "2024-01-01",
        reads = emptyList(),
        edition = edition,
        book = book,
    )

    private fun contribution(
        role: String?,
        name: String,
    ) = ContributionDto(contribution = role, author = AuthorDto(name))

    private fun series(
        id: Long,
        seriesId: Int,
        position: Double?,
        details: String? = null,
    ) = BookSeriesDto(id = id, position = position, details = details, series = SeriesDto(id = seriesId, name = "Series $seriesId"))

    private fun list(
        id: Int,
        name: String,
        slug: String?,
        bookIds: List<Int>,
    ) = ListDto(
        id = id,
        name = name,
        slug = slug,
        description = null,
        books = bookIds.mapIndexed { index, bookId -> ListBookDto(id = id * 10 + index, bookId = bookId, position = index) },
        booksAggregate = count(bookIds.size),
    )

    private fun library(
        books: List<UserBookDto>,
        lists: List<ListDto> = emptyList(),
    ) = LibraryDto(userBooks = books, userBooksAggregate = count(books.size), lists = lists)

    private fun count(count: Int) = AggregateDto(CountDto(count))
}
