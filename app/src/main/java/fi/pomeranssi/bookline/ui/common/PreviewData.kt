package fi.pomeranssi.bookline.ui.common

import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.domain.model.BookList
import fi.pomeranssi.bookline.domain.model.Edition
import fi.pomeranssi.bookline.domain.model.EditionFormat
import fi.pomeranssi.bookline.domain.model.EditionLanguage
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
 * The public books cover the reading statuses; tweak per-preview details with
 * `copy()` at the call site.
 */
internal object PreviewData {
    private val fantasy = BookList(id = 1, name = "Fantasy")
    private val sciFi = BookList(id = 2, name = "Sci-fi")
    val lists = listOf(fantasy, sciFi)

    private val finnish = EditionLanguage(code = "fi", name = "Finnish")
    private val english = EditionLanguage(code = "en", name = "English")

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
            editionId = 1002,
            editionLanguage = english,
            editionFormat = EditionFormat.Hardcover,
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

    /** Unannounced: no ISBN, page count, year, cover, or details of the edition. */
    val bookToRead =
        bookRead.copy(
            id = 3,
            status = ReadingStatus.WantToRead,
            rating = null,
            title = "Crown of Thornspire",
            coverUrl = null,
            pages = null,
            publishedYear = null,
            editionLanguage = null,
            editionFormat = null,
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
            coverUrl = "preview://preview_cover_hollow_crossing",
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

    private val bookAshenRoad =
        bookToRead.copy(
            id = 6,
            hardcoverBookId = 106,
            dateAdded = LocalDate.of(2025, 10, 12),
            title = "The Ashen Road",
            authors = listOf("E. V. Hale"),
            coverUrl = "preview://preview_cover_ashen_road",
            pages = 388,
            publishedYear = 2015,
            averageRating = 4.05,
            series = listOf(ashenRoads(1)),
            lists = listOf(fantasy),
        )

    private val bookEmberGate =
        bookToRead.copy(
            id = 7,
            hardcoverBookId = 107,
            dateAdded = LocalDate.of(2025, 10, 11),
            title = "The Ember Gate",
            authors = listOf("E. V. Hale"),
            coverUrl = "preview://preview_cover_ember_gate",
            pages = 421,
            publishedYear = 2018,
            averageRating = 4.12,
            series = listOf(ashenRoads(2)),
            lists = listOf(fantasy),
        )

    private val bookLowOrbit =
        bookToRead.copy(
            id = 8,
            hardcoverBookId = 108,
            status = ReadingStatus.Read,
            rating = 4.5,
            dateAdded = LocalDate.of(2025, 12, 20),
            title = "Low Orbit Lullaby",
            authors = listOf("Mirela Santor"),
            coverUrl = "preview://preview_cover_low_orbit_lullaby",
            pages = 298,
            publishedYear = 2022,
            averageRating = 4.27,
            readings =
                listOf(
                    Reading(id = 6, startedAt = LocalDate.of(2026, 1, 30), finishedAt = LocalDate.of(2026, 2, 14)),
                ),
            series = listOf(kestrelStation(1)),
            lists = listOf(sciFi),
        )

    private val bookQuietAirlock =
        bookToRead.copy(
            id = 9,
            hardcoverBookId = 109,
            status = ReadingStatus.CurrentlyReading,
            dateAdded = LocalDate.of(2026, 2, 15),
            title = "The Quiet Airlock",
            authors = listOf("Mirela Santor"),
            coverUrl = "preview://preview_cover_quiet_airlock",
            pages = 344,
            publishedYear = 2024,
            averageRating = 4.18,
            readings = listOf(Reading(id = 7, startedAt = LocalDate.of(2026, 4, 2), finishedAt = null)),
            series = listOf(kestrelStation(2)),
            lists = listOf(sciFi),
        )

    private val bookLanternPier =
        bookToRead.copy(
            id = 10,
            hardcoverBookId = 110,
            status = ReadingStatus.Read,
            rating = 4.0,
            dateAdded = LocalDate.of(2025, 12, 18),
            title = "Murder at Lantern Pier",
            authors = listOf("Nell Ashbyrne"),
            coverUrl = "preview://preview_cover_murder_at_lantern_pier",
            pages = 287,
            publishedYear = 2018,
            averageRating = 3.94,
            readings =
                listOf(
                    Reading(id = 8, startedAt = LocalDate.of(2025, 12, 27), finishedAt = LocalDate.of(2026, 1, 6)),
                ),
            series = listOf(lanternPier(1)),
        )

    private val bookClockmaker =
        bookToRead.copy(
            id = 11,
            hardcoverBookId = 111,
            status = ReadingStatus.Read,
            rating = 4.0,
            dateAdded = LocalDate.of(2026, 1, 7),
            title = "The Drowned Clockmaker",
            authors = listOf("Nell Ashbyrne"),
            coverUrl = "preview://preview_cover_drowned_clockmaker",
            pages = 312,
            publishedYear = 2020,
            averageRating = 4.02,
            readings =
                listOf(
                    Reading(id = 9, startedAt = LocalDate.of(2026, 3, 21), finishedAt = LocalDate.of(2026, 3, 28)),
                ),
            series = listOf(lanternPier(2)),
        )

    private val bookPaperLanterns =
        bookToRead.copy(
            id = 12,
            hardcoverBookId = 112,
            status = ReadingStatus.Read,
            rating = 4.5,
            dateAdded = LocalDate.of(2025, 11, 1),
            title = "Paper Lanterns in Winter",
            authors = listOf("Sora Minemoto"),
            coverUrl = "preview://preview_cover_paper_lanterns_in_winter",
            pages = 224,
            publishedYear = 2016,
            averageRating = 4.35,
            readings =
                listOf(
                    Reading(id = 10, startedAt = LocalDate.of(2025, 11, 16), finishedAt = LocalDate.of(2025, 11, 29)),
                ),
            series = emptyList(),
        )

    private val bookGlasshouse =
        bookToRead.copy(
            id = 13,
            hardcoverBookId = 113,
            status = ReadingStatus.Read,
            rating = 3.0,
            dateAdded = LocalDate.of(2025, 6, 30),
            title = "Glasshouse Summer",
            authors = listOf("Priya Lindholt"),
            coverUrl = "preview://preview_cover_glasshouse_summer",
            pages = 336,
            publishedYear = 2023,
            averageRating = 3.62,
            readings =
                listOf(
                    Reading(id = 11, startedAt = LocalDate.of(2025, 7, 19), finishedAt = LocalDate.of(2025, 8, 3)),
                ),
            series = emptyList(),
        )

    private val bookSmallStorms =
        bookToRead.copy(
            id = 14,
            hardcoverBookId = 114,
            dateAdded = LocalDate.of(2026, 3, 29),
            title = "A Field Guide to Small Storms",
            authors = listOf("Ines Valtamo"),
            coverUrl = "preview://preview_cover_field_guide_small_storms",
            pages = 256,
            publishedYear = 2025,
            averageRating = 4.08,
            series = emptyList(),
        )

    private val bookOrchard =
        bookToRead.copy(
            id = 15,
            hardcoverBookId = 115,
            dateAdded = LocalDate.of(2026, 1, 18),
            title = "The Cartographer's Orchard",
            authors = listOf("Tomas Weirling"),
            coverUrl = "preview://preview_cover_cartographers_orchard",
            pages = 468,
            publishedYear = 2021,
            averageRating = 4.21,
            series = emptyList(),
            lists = listOf(fantasy),
        )

    /** All books in the order of the library, which is by title. */
    val books =
        listOf(
            bookSmallStorms,
            bookRead,
            bookToRead,
            bookGlasshouse,
            bookLowOrbit,
            bookLanternPier,
            bookPaperLanterns,
            bookAshenRoad,
            bookOrchard,
            bookClockmaker,
            bookEmberGate,
            bookPaused,
            bookQuietAirlock,
            bookDidNotFinish,
            bookCurrentlyReading,
        )

    /** Latest added first. */
    val toReadBooks = listOf(bookSmallStorms, bookOrchard, bookAshenRoad, bookEmberGate, bookToRead)

    /** The editions of [bookRead], in the order of the list. The last one lacks most details. */
    val editions =
        listOf(
            Edition(
                id = 1001,
                hardcoverBookId = bookRead.hardcoverBookId,
                title = "Horisontin tuolla puolen",
                coverUrl = null,
                pages = 448,
                publishedYear = 2021,
                isbn = null,
                language = finnish,
                format = EditionFormat.Paperback,
                userCount = 12,
            ),
            Edition(
                id = 1002,
                hardcoverBookId = bookRead.hardcoverBookId,
                title = bookRead.title,
                coverUrl = bookRead.coverUrl,
                pages = bookRead.pages,
                publishedYear = bookRead.publishedYear,
                isbn = null,
                language = english,
                format = EditionFormat.Hardcover,
                userCount = 941,
            ),
            Edition(
                id = 1003,
                hardcoverBookId = bookRead.hardcoverBookId,
                title = null,
                coverUrl = null,
                pages = null,
                publishedYear = null,
                isbn = null,
                language = null,
                format = EditionFormat.Audiobook,
                userCount = 0,
            ),
        )

    val series =
        Series(id = 1, name = "The Horizon Cycle", books = listOf(bookRead, bookCurrentlyReading, bookToRead))

    /** Latest read first. */
    val seriesList =
        listOf(
            Series(id = 4, name = "Lantern Pier Mysteries", books = listOf(bookLanternPier, bookClockmaker)),
            Series(id = 3, name = "The Salt Marches", books = listOf(bookDidNotFinish)),
            Series(id = 5, name = "Kestrel Station", books = listOf(bookLowOrbit, bookQuietAirlock)),
            series,
            Series(id = 2, name = "The Ashen Roads", books = listOf(bookAshenRoad, bookEmberGate)),
        )

    private fun horizonCycle(number: Int) = seriesEntry(seriesId = 1, name = "The Horizon Cycle", number = number)

    private fun ashenRoads(number: Int) = seriesEntry(seriesId = 2, name = "The Ashen Roads", number = number)

    private fun lanternPier(number: Int) = seriesEntry(seriesId = 4, name = "Lantern Pier Mysteries", number = number)

    private fun kestrelStation(number: Int) = seriesEntry(seriesId = 5, name = "Kestrel Station", number = number)

    private fun seriesEntry(
        seriesId: Int,
        name: String,
        number: Int,
    ) = SeriesEntry(
        seriesId = seriesId,
        name = name,
        position = number.toDouble(),
        number = "$number",
        isMain = true,
    )
}
