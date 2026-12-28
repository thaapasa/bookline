package fi.pomeranssi.bookline.ui.timeline

import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class TimelineEntriesTest {
    @Test
    fun `each reading of a read book has a card, latest first`() {
        val book = book(1, ReadingStatus.Read, reading(1, "2020-01-01", "2020-02-01"), reading(2, "2024-01-01", "2024-02-01"))

        assertEquals(listOf("reading-2 Read 2024-02-01", "reading-1 Read 2020-02-01"), cards(book))
    }

    @Test
    fun `a read book without readings has one card without a date`() {
        assertEquals(listOf("book-1 Read null"), cards(book(1, ReadingStatus.Read)))
    }

    @Test
    fun `a reading of a read book without an end date has a card without a date`() {
        val book = book(1, ReadingStatus.Read, reading(1, null, null), reading(2, "2024-01-01", "2024-02-01"))

        assertEquals(listOf("reading-2 Read 2024-02-01", "reading-1 Read null"), cards(book))
    }

    @Test
    fun `a book that is being read again is in progress and has a card for the earlier reading`() {
        val book =
            book(1, ReadingStatus.CurrentlyReading, reading(1, "2020-01-01", "2020-02-01"), reading(2, "2024-01-01", null))

        assertEquals(listOf("now-1 CurrentlyReading null", "reading-1 Read 2020-02-01"), cards(book))
    }

    @Test
    fun `paused books come after the books that are being read`() {
        val paused = book(1, ReadingStatus.Paused, reading(1, "2024-03-01", null))
        val current = book(2, ReadingStatus.CurrentlyReading, reading(2, "2024-01-01", null))

        assertEquals(listOf("now-2 CurrentlyReading null", "now-1 Paused null"), cards(paused, current))
    }

    @Test
    fun `a book to read has cards only for its earlier readings`() {
        val book = book(1, ReadingStatus.WantToRead, reading(1, "2020-01-01", "2020-02-01"), reading(2, null, null))

        assertEquals(listOf("reading-1 Read 2020-02-01"), cards(book))
        assertEquals(emptyList<String>(), cards(book(2, ReadingStatus.WantToRead)))
    }

    @Test
    fun `only the latest reading of a book that was given up looks unfinished`() {
        val book =
            book(1, ReadingStatus.DidNotFinish, reading(1, "2020-01-01", "2020-02-01"), reading(2, "2024-01-01", "2024-01-05"))

        assertEquals(listOf("reading-2 DidNotFinish 2024-01-05", "reading-1 Read 2020-02-01"), cards(book))
        assertEquals(LocalDate.of(2024, 1, 5), book.statusDate)
    }

    @Test
    fun `a book that was given up without an end date has no date`() {
        val book =
            book(1, ReadingStatus.DidNotFinish, reading(1, "2020-01-01", "2020-02-01"), reading(2, "2024-01-01", null))

        assertEquals(listOf("reading-1 Read 2020-02-01", "reading-2 DidNotFinish null"), cards(book))
        assertEquals(null, book.statusDate)
    }

    @Test
    fun `cards without a date are ordered by the date when the book was added`() {
        val older = book(5, ReadingStatus.Read).copy(dateAdded = LocalDate.of(2020, 1, 1))
        val newer = book(1, ReadingStatus.Read).copy(dateAdded = LocalDate.of(2021, 1, 1))

        assertEquals(listOf("book-1 Read null", "book-5 Read null"), cards(older, newer))
    }

    @Test
    fun `every card has its own key`() {
        val readings = arrayOf(reading(1, "2020-01-01", "2020-02-01"), reading(2, "2021-01-01", "2021-02-01"))
        val books = listOf(book(1, ReadingStatus.CurrentlyReading, *readings), book(2, ReadingStatus.Read))

        val keys = timelineEntries(books).map { it.key }

        assertEquals(4, keys.size)
        assertEquals(keys.distinct(), keys)
    }

    private fun cards(vararg books: Book) = timelineEntries(books.toList()).map { "${it.key} ${it.status} ${it.date}" }

    private fun reading(
        id: Int,
        startedAt: String?,
        finishedAt: String?,
    ) = Reading(id = id, startedAt = startedAt?.let(LocalDate::parse), finishedAt = finishedAt?.let(LocalDate::parse))

    private fun book(
        id: Int,
        status: ReadingStatus,
        vararg readings: Reading,
    ) = Book(
        id = id,
        hardcoverBookId = id,
        status = status,
        rating = null,
        dateAdded = LocalDate.of(2020, 1, 1),
        title = "Book $id",
        authors = emptyList(),
        coverUrl = null,
        pages = null,
        publishedYear = null,
        isbn = null,
        editionId = null,
        editionLanguage = null,
        editionFormat = null,
        averageRating = null,
        description = null,
        readings = readings.toList(),
        series = emptyList(),
        lists = emptyList(),
    )
}
