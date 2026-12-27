package fi.pomeranssi.bookline.ui.common

import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.BookList
import fi.pomeranssi.bookline.domain.model.Reading
import fi.pomeranssi.bookline.domain.model.ReadingStatus
import fi.pomeranssi.bookline.domain.model.Series
import fi.pomeranssi.bookline.domain.model.SeriesEntry
import java.time.LocalDate

/**
 * Shared fixture data for `@Preview` composables. Never used at runtime.
 *
 * All books, authors, and series are fictional. Cover images resolve via the
 * `preview://` scheme to drawables in `src/debug/res/drawable-nodpi/` (see
 * `BookCover`), so neither the fixtures' images nor this data reaches the
 * release APK.
 *
 * Base books cover the reading statuses; tweak per-preview details with
 * `copy()` at the call site.
 */
internal object PreviewData {
    private val fantasy = BookList(id = 1, name = "Fantasy")
    val lists = listOf(fantasy, BookList(id = 2, name = "Sci-fi"))

    /** Read twice, and rated with a half star. */
    val bookRead =
        Book(
            id = 1,
            hardcoverBookId = 101,
            status = ReadingStatus.Read,
            rating = 4.5,
            dateAdded = LocalDate.of(2023, 10, 1),
            title = "Beyond the Horizon",
            authors = listOf("A. J. Morgan"),
            coverUrl = "preview://preview_cover_beyond_horizon",
            pages = 432,
            publishedYear = 2019,
            isbn = null,
            averageRating = 4.32,
            description =
                "Kael Draven swore he would never return to the ruins of " +
                    "Thornspire Keep. But when the river valleys fall silent and the last " +
                    "caravan out of the borderlands vanishes, he straps on his father's sword " +
                    "and climbs toward the citadel one final time.<br><br><i>Every journey " +
                    "leaves a mark.</i> Some are carved in stone. <b>His</b> may be carved in " +
                    "the world itself.",
            readings =
                listOf(
                    Reading(id = 1, startedAt = LocalDate.of(2023, 11, 2), finishedAt = LocalDate.of(2023, 11, 20)),
                    Reading(id = 2, startedAt = LocalDate.of(2025, 12, 1), finishedAt = LocalDate.of(2025, 12, 15)),
                ),
            series = listOf(horizonCycle(1)),
            lists = listOf(fantasy),
        )

    val bookCurrentlyReading =
        bookRead.copy(
            id = 2,
            status = ReadingStatus.CurrentlyReading,
            rating = null,
            title = "The Silent Valleys",
            coverUrl = "preview://preview_cover_silent_valleys",
            pages = 518,
            publishedYear = 2021,
            averageRating = 4.41,
            description = null,
            readings = listOf(Reading(id = 3, startedAt = LocalDate.of(2026, 1, 4), finishedAt = null)),
            series = listOf(horizonCycle(2)),
        )

    /** Unannounced: no ISBN, page count, year, or cover. */
    val bookToRead =
        bookRead.copy(
            id = 3,
            status = ReadingStatus.WantToRead,
            rating = null,
            title = "Crown of Thornspire",
            coverUrl = null,
            pages = null,
            publishedYear = null,
            averageRating = null,
            description = null,
            readings = emptyList(),
            series = listOf(horizonCycle(3)),
            lists = emptyList(),
        )

    val bookPaused =
        bookToRead.copy(
            id = 4,
            status = ReadingStatus.Paused,
            title = "The Hollow Crossing",
            pages = 356,
            publishedYear = 2023,
            averageRating = 3.98,
            readings = listOf(Reading(id = 4, startedAt = LocalDate.of(2025, 9, 7), finishedAt = null)),
            series = emptyList(),
        )

    val bookDidNotFinish =
        bookRead.copy(
            id = 5,
            status = ReadingStatus.DidNotFinish,
            rating = 2.0,
            title = "The Salt Marches",
            authors = listOf("R. Okonkwo"),
            coverUrl = "preview://preview_cover_salt_marches",
            pages = 612,
            publishedYear = 2017,
            averageRating = 3.71,
            description = null,
            readings =
                listOf(
                    Reading(id = 5, startedAt = LocalDate.of(2026, 2, 2), finishedAt = LocalDate.of(2026, 3, 20)),
                ),
            series =
                listOf(
                    SeriesEntry(seriesId = 3, name = "The Salt Marches", position = null, number = null, isMain = true),
                ),
        )

    private val bookInAnotherSeries =
        bookToRead.copy(
            id = 6,
            title = "The Ashen Road",
            authors = listOf("E. V. Hale"),
            pages = 388,
            publishedYear = 2015,
            averageRating = 4.05,
            series =
                listOf(
                    SeriesEntry(seriesId = 2, name = "The Ashen Roads", position = 1.0, number = "1", isMain = true),
                ),
        )

    val books = listOf(bookRead, bookCurrentlyReading, bookToRead)

    /** The first book is the second of The Horizon Cycle, so that the list shows a cover image. */
    val toReadBooks =
        listOf(
            bookCurrentlyReading.copy(status = ReadingStatus.WantToRead, readings = emptyList()),
            bookInAnotherSeries,
            bookToRead,
        )

    val series = Series(id = 1, name = "The Horizon Cycle", books = books)

    val seriesList = listOf(series, Series(id = 2, name = "The Ashen Roads", books = listOf(bookInAnotherSeries)))

    private fun horizonCycle(number: Int) =
        SeriesEntry(
            seriesId = 1,
            name = "The Horizon Cycle",
            position = number.toDouble(),
            number = "$number",
            isMain = true,
        )
}
