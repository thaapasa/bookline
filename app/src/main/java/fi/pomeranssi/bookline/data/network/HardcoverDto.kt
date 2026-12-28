package fi.pomeranssi.bookline.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray

// The answers to the requests in HardcoverApi. The properties without a default value are always in
// the answer, because the requests ask for them.

@Serializable
internal data class ResponseDto<T>(
    val data: T? = null,
    val errors: List<GraphQlErrorDto> = emptyList(),
)

@Serializable
internal data class GraphQlErrorDto(
    val message: String,
)

/** The body of an answer whose HTTP status isn't 200. */
@Serializable
internal data class HttpErrorDto(
    val error: String? = null,
    val scope: String? = null,
)

@Serializable
internal data class MeDto<T>(
    val me: List<T>,
)

/** The answer to a change. The mutations give their only field the alias `result`. */
@Serializable
internal data class ResultDto<T>(
    val result: T? = null,
)

@Serializable
internal data class UserBookChangeDto(
    val error: String? = null,
    @SerialName("user_book") val userBook: UserBookDto? = null,
)

@Serializable
internal data class ReadingChangeDto(
    val error: String? = null,
    @SerialName("user_book_read") val reading: ReadingOwnerDto? = null,
)

@Serializable
internal data class ReadingOwnerDto(
    @SerialName("user_book") val userBook: UserBookDto? = null,
)

@Serializable
internal data class DeletedDto(
    /** Only the deletion of a reading has this. */
    val error: String? = null,
    val id: Int? = null,
)

@Serializable
internal data class CreatedListDto(
    val errors: List<String>? = null,
    val id: Int? = null,
)

@Serializable
internal data class AddedRowDto(
    @SerialName("list_book") val row: RowIdDto? = null,
)

@Serializable
internal data class RowIdDto(
    val id: Int,
    @SerialName("book_id") val bookId: Int,
)

@Serializable
internal data class AffectedRowsDto(
    @SerialName("affected_rows") val affectedRows: Int,
)

@Serializable
internal data class ListIdsDto(
    val lists: List<ListIdDto>,
)

@Serializable
internal data class ListIdDto(
    val id: Int,
    val description: String?,
) {
    val isOrderList: Boolean
        get() = hasOrderListMarker(description)
}

@Serializable
internal data class UserBooksDto(
    @SerialName("user_books") val userBooks: List<UserBookDto>,
)

@Serializable
internal data class BooksDto(
    val books: List<BookDto>,
)

@Serializable
internal data class EditionsDto(
    val editions: List<EditionDto>,
)

@Serializable
data class LibraryDto(
    @SerialName("user_books") val userBooks: List<UserBookDto>,
    @SerialName("user_books_aggregate") val userBooksAggregate: AggregateDto,
    val lists: List<ListDto>,
)

@Serializable
data class AggregateDto(
    val aggregate: CountDto,
)

@Serializable
data class CountDto(
    val count: Int,
)

@Serializable
data class UserBookDto(
    val id: Int,
    @SerialName("status_id") val statusId: Int,
    val rating: Double?,
    @SerialName("date_added") val dateAdded: String,
    @SerialName("user_book_reads") val reads: List<ReadDto>,
    val edition: EditionDto?,
    val book: BookDto,
)

@Serializable
data class ReadDto(
    val id: Int,
    @SerialName("started_at") val startedAt: String?,
    @SerialName("finished_at") val finishedAt: String?,
)

@Serializable
data class EditionDto(
    val id: Int,
    @SerialName("book_id") val bookId: Int,
    val title: String?,
    val pages: Int?,
    @SerialName("release_date") val releaseDate: String?,
    @SerialName("isbn_13") val isbn13: String?,
    @SerialName("isbn_10") val isbn10: String?,
    /** Free text, such as "Audio CD". */
    @SerialName("edition_format") val editionFormat: String?,
    /** 1 for print, 2 for audio, 3 for both and 4 for e-books. */
    @SerialName("reading_format_id") val readingFormatId: Int?,
    @SerialName("users_count") val usersCount: Int,
    val language: LanguageDto?,
    val image: ImageDto?,
)

@Serializable
data class LanguageDto(
    @SerialName("code2") val code: String?,
    @SerialName("language") val name: String,
)

@Serializable
data class BookDto(
    val id: Int,
    val title: String?,
    val description: String?,
    val pages: Int?,
    @SerialName("release_date") val releaseDate: String?,
    val rating: Double?,
    val image: ImageDto?,
    val contributions: List<ContributionDto>,
    @SerialName("featured_book_series_id") val featuredBookSeriesId: Long?,
    @SerialName("book_series") val bookSeries: List<BookSeriesDto>,
)

@Serializable
data class ImageDto(
    val url: String? = null,
)

@Serializable
data class ContributionDto(
    val contribution: String?,
    val author: AuthorDto?,
)

@Serializable
data class AuthorDto(
    val name: String,
)

@Serializable
data class BookSeriesDto(
    val id: Long,
    val position: Double?,
    val details: String?,
    val series: SeriesDto?,
)

@Serializable
data class SeriesDto(
    val id: Int,
    val name: String,
)

@Serializable
data class ListDto(
    val id: Int,
    val name: String,
    val slug: String?,
    val description: String?,
    @SerialName("list_books") val books: List<ListBookDto>,
    @SerialName("list_books_aggregate") val booksAggregate: AggregateDto,
)

@Serializable
data class ListBookDto(
    val id: Int,
    @SerialName("book_id") val bookId: Int,
    val position: Int?,
)

@Serializable
internal data class SearchDto(
    val error: String? = null,
    val results: SearchResultsDto? = null,
)

@Serializable
internal data class SearchResultsDto(
    val hits: List<SearchHitDto> = emptyList(),
)

@Serializable
data class SearchHitDto(
    val document: SearchDocumentDto,
    val highlights: List<HighlightDto>? = null,
)

// The schema of the API doesn't describe the fields of the two classes below.

/** Tells which words of the search a field of the document matched. */
@Serializable
data class HighlightDto(
    /** The name of the field in the JSON of [SearchDocumentDto]. */
    val field: String? = null,
    /** The places of the matching values, when the field is a list. */
    val indices: List<Int>? = null,
    /** The matched words. When the field is a list, this has a list of words for each of [indices]. */
    @SerialName("matched_tokens") val matchedTokens: JsonArray? = null,
)

/** A book in the search index of Hardcover. */
@Serializable
data class SearchDocumentDto(
    /** The id of the book in the catalog, as text. */
    val id: String,
    val title: String,
    /** The titles of the editions in all languages, and other names of the book. */
    @SerialName("alternative_titles") val alternativeTitles: List<String>? = null,
    @SerialName("author_names") val authorNames: List<String>? = null,
    @SerialName("release_year") val releaseYear: Int? = null,
    val image: ImageDto? = null,
)
