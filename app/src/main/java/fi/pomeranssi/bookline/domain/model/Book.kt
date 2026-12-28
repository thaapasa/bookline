package fi.pomeranssi.bookline.domain.model

import java.time.LocalDate

enum class ReadingStatus { WantToRead, CurrentlyReading, Read, Paused, DidNotFinish }

/** One time that the user read a book. The dates are null when the user hasn't set them. */
data class Reading(
    val id: Int,
    val startedAt: LocalDate?,
    val finishedAt: LocalDate?,
)

/**
 * Whether the readings of a book tell already that it has this status, so that the status needs no new
 * reading. A reading without dates counts as read, because the user can have forgotten the dates.
 */
fun ReadingStatus.fits(readings: List<Reading>): Boolean =
    when (this) {
        ReadingStatus.CurrentlyReading -> readings.any { it.startedAt != null && it.finishedAt == null }
        ReadingStatus.Read -> readings.isNotEmpty()
        ReadingStatus.WantToRead, ReadingStatus.Paused, ReadingStatus.DidNotFinish -> true
    }

/** A list that the user has made in Hardcover. */
data class BookList(
    val id: Int,
    val name: String,
)

/** A book in the user's Hardcover library. */
data class Book(
    /** The id of the row in the user's library, which isn't the same as [hardcoverBookId]. */
    val id: Int,
    val hardcoverBookId: Int,
    val status: ReadingStatus,
    /** From 0.5 to 5, with halves. */
    val rating: Double?,
    val dateAdded: LocalDate,
    val title: String,
    val authors: List<String>,
    val coverUrl: String?,
    val pages: Int?,
    val publishedYear: Int?,
    val isbn: String?,
    /** The edition that the user has chosen in Hardcover. */
    val editionId: Int?,
    val editionLanguage: EditionLanguage?,
    val editionFormat: EditionFormat?,
    val averageRating: Double?,
    val description: String?,
    val readings: List<Reading>,
    /** The main series comes first. */
    val series: List<SeriesEntry>,
    val lists: List<BookList>,
    /** The place on the to-read list, or null if the user hasn't given the book a place. */
    val toReadPosition: Int? = null,
) {
    val mainSeries: SeriesEntry?
        get() = series.firstOrNull()

    /** The end date of the latest finished reading. */
    val lastReadAt: LocalDate?
        get() = readings.mapNotNull { it.finishedAt }.maxOrNull()

    /** Latest first. The readings without dates come last. */
    val sortedReadings: List<Reading>
        get() =
            readings.sortedWith(
                compareByDescending<Reading> { it.startedAt ?: it.finishedAt }.thenByDescending { it.id },
            )

    val latestReading: Reading?
        get() = sortedReadings.firstOrNull()

    /**
     * The date to show with [status]. When the user has given up a book that they finished earlier,
     * this isn't the date when they finished it.
     */
    val statusDate: LocalDate?
        get() = if (status == ReadingStatus.DidNotFinish) latestReading?.finishedAt else lastReadAt

    val hardcoverUrl: String
        get() = hardcoverUrl(hardcoverBookId)
}

/** Hardcover redirects this to the page of the book. */
internal fun hardcoverUrl(hardcoverBookId: Int): String = "https://hardcover.app/id/book/$hardcoverBookId"
