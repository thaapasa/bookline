package fi.pomeranssi.bookline.ui.timeline

import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import java.time.LocalDate

/** A card on the timeline. A book that was read many times has a card for each reading. */
data class TimelineEntry(
    /** Unique on the timeline, which the id of the book isn't. */
    val key: String,
    val book: Book,
    /** The status of this reading. An earlier reading of a book can differ from the book. */
    val status: ReadingStatus,
    /** Null for a book in the first section, and for a book without readings. */
    val reading: Reading?,
) {
    val date: LocalDate?
        get() = reading?.finishedAt

    /** Whether the card belongs in the first section. */
    val isInProgress: Boolean
        get() = status.isInProgress
}

private val ReadingStatus.isInProgress: Boolean
    get() = this == ReadingStatus.CurrentlyReading || this == ReadingStatus.Paused

/**
 * Makes the cards of the timeline in the order in which it shows them: the books in progress, the
 * readings with an end date, and then the rest.
 */
fun timelineEntries(books: List<Book>): List<TimelineEntry> {
    val inProgress =
        books
            .filter { it.status.isInProgress }
            .sortedWith(
                compareBy<Book> { it.status == ReadingStatus.Paused }
                    .thenByDescending { it.latestReading?.startedAt }
                    .thenByDescending { it.dateAdded }
                    .thenByDescending { it.id },
            ).map { TimelineEntry(key = "now-${it.id}", book = it, status = it.status, reading = null) }
    val (dated, undated) = books.flatMap(::pastEntries).partition { it.date != null }

    return inProgress +
        dated.sortedWith(
            compareByDescending<TimelineEntry> { it.date }
                .thenByDescending { it.reading?.startedAt }
                .thenByDescending { it.reading?.id },
        ) +
        undated.sortedWith(
            compareByDescending<TimelineEntry> { it.book.dateAdded }
                .thenByDescending { it.book.id }
                .thenByDescending { it.reading?.id },
        )
}

/** The readings that have ended. */
private fun pastEntries(book: Book): List<TimelineEntry> =
    when (book.status) {
        ReadingStatus.WantToRead, ReadingStatus.CurrentlyReading, ReadingStatus.Paused -> {
            book.readings
                .filter { it.finishedAt != null }
                .map { readingEntry(book, it, ReadingStatus.Read) }
        }

        // The user has read or given up the book, so a reading without an end date has ended too.
        ReadingStatus.Read, ReadingStatus.DidNotFinish -> {
            book.readings
                .map { reading ->
                    readingEntry(book, reading, if (reading == book.latestReading) book.status else ReadingStatus.Read)
                }.ifEmpty { listOf(TimelineEntry(key = "book-${book.id}", book = book, status = book.status, reading = null)) }
        }
    }

private fun readingEntry(
    book: Book,
    reading: Reading,
    status: ReadingStatus,
) = TimelineEntry(key = "reading-${reading.id}", book = book, status = status, reading = reading)
